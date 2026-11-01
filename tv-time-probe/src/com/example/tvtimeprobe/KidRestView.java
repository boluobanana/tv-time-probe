package com.example.tvtimeprobe;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** Quiet, slow movement; the flowers represent elapsed rest time, not a clickable reward. */
public final class KidRestView extends View {
    private final GuardStore store;
    public KidRestView(Context context) {super(context);store=GuardStore.get(context);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}
    @Override protected void onDraw(Canvas real) {
        super.onDraw(real);
        float s=Math.min(getWidth()/900f,getHeight()/420f);
        real.save();real.translate((getWidth()-900*s)/2,(getHeight()-420*s)/2);real.scale(s,s);
        Canvas c=real;boolean day=store.policy.dailyExhausted();
        KidArt.round(c,30,8,153,29,14,Color.rgb(232,237,213));
        KidArt.text(c,"小兔的休息小站",106,28,16,KidArt.MINT,true,true);
        KidArt.text(c,day?"今天看够啦，明天再见":"小眼睛，歇一会儿",30,84,39,KidArt.INK,true,false);
        KidArt.text(c,"动画片先睡一觉，我们去玩吧",32,115,20,Color.rgb(137,114,91),false,false);
        KidArt.oval(c,32,180,333,216,Color.rgb(226,234,205));
        KidArt.oval(c,12,303,370,91,Color.rgb(212,225,185));
        KidArt.sleepingTv(c,47,144);
        float breath=(float)Math.sin(SystemClock.elapsedRealtime()/1300.0)*1.6f;
        KidArt.bunny(c,243,277,.93f,true,breath);
        KidArt.flower(c,62,363,.8f);KidArt.flower(c,345,344,.6f);
        KidArt.round(c,405,140,453,175,24,Color.rgb(255,254,248));
        KidArt.text(c,day?"今天的观看时间用完啦":"和小花一起慢慢等",631,173,19,Color.rgb(137,114,91),false,true);
        KidArt.text(c,day?"明天再看":GuardPanel.time(store.restLeft()),631,231,49,KidArt.INK,true,true);
        float progress=KidTimeModel.restFraction(store.restLeft(),store.policy.restDurationMs);
        if(day) {
            for(int i=0;i<5;i++)KidArt.star(c,547+i*42,269,12,0);
            KidArt.text(c,"现在去做别的开心事吧",631,302,17,KidArt.MINT,false,true);
        } else {
            for(int i=0;i<5;i++)KidArt.flower(c,531+i*50,267,KidTimeModel.clamp(progress*5-i));
            KidArt.text(c,"小花开满，再回来",631,310,17,KidArt.MINT,false,true);
        }
        String[] labels={"喝口水","伸伸腰","玩一会儿"};
        for(int i=0;i<3;i++) {
            float x=405+i*155;
            KidArt.round(c,x,333,143,78,15,Color.rgb(244,233,210));
            if(i==0)KidArt.water(c,x+71,357);
            if(i==1)KidArt.stretch(c,x+71,357);
            if(i==2)KidArt.ball(c,x+71,357);
            KidArt.text(c,labels[i],x+71,400,17,KidArt.INK,true,true);
        }
        real.restore();
    }
    public void refresh() {
        setContentDescription(store.policy.dailyExhausted()?"今天观看时间用完，明天再看":"正在休息，还剩 "+GuardPanel.time(store.restLeft())+"。喝水、伸腰、去玩一会儿。");
        invalidate();
    }
}
