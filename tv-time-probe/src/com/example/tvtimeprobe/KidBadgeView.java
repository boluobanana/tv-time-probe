package com.example.tvtimeprobe;

import android.content.Context;
import android.graphics.*;
import android.view.View;

public final class KidBadgeView extends View {
    private GuardPolicy policy;
    private boolean paused,expanded=true,recovering;
    public KidBadgeView(Context context) {super(context);}
    public void update(GuardPolicy p,String state,boolean full) {
        policy=p;paused=!"PLAYING".equals(state);expanded=full;
        recovering="PAUSED".equals(state) && p.enabled && !p.blocked() && p.usedMs>0 && p.watchLeft()<p.dayLeft();
        invalidate();
        setContentDescription((recovering?"暂停，本轮时间恢复中":paused?"暂停":"观看剩余")+GuardPanel.time(KidTimeModel.watchLeft(p)));
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);if(policy==null)return;
        if(!expanded) {
            c.save();c.scale(getWidth()/116f,getHeight()/36f);
            KidArt.round(c,0,0,116,36,18,Color.argb(230,255,248,234));
            ring(c,19,18,10,3);
            KidArt.text(c,GuardPanel.time(KidTimeModel.watchLeft(policy)),37,26,23,KidArt.INK,true,false);
            c.restore();return;
        }
        c.save();c.scale(getWidth()/254f,getHeight()/98f);
        KidArt.round(c,0,0,254,98,19,Color.argb(243,255,248,234));
        KidArt.bunny(c,33,43,.24f,paused,0);
        long left=KidTimeModel.watchLeft(policy);
        KidArt.text(c,recovering?"暂停啦，补补时间":paused?"暂停啦，歇一歇":left<=60000?"快要休息啦":"圆圈空了就休息",65,24,13,KidArt.INK,true,false);
        KidArt.text(c,GuardPanel.time(left),65,54,27,KidArt.INK,true,false);
        KidArt.text(c,recovering?"慢慢补，最多补满":paused?"时间不扣啦":"剩余观看时间",65,78,11,KidArt.INK,false,false);
        ring(c,211,55,29,7);
        KidArt.text(c,recovering?"+":paused?"休":"看",211,62,19,KidArt.INK,true,true);
        c.restore();
    }
    private void ring(Canvas c,float x,float y,float radius,float stroke) {
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);paint.setColor(Color.rgb(227,218,201));c.drawCircle(x,y,radius,paint);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(KidTimeModel.watchLeft(policy)<=60000?KidArt.CORAL:KidArt.MINT);
        c.drawArc(new RectF(x-radius,y-radius,x+radius,y+radius),-90,360*KidTimeModel.watchFraction(policy),false,paint);
    }
}
