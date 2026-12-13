package com.example.tvtimeprobe;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.Locale;

/** Same remote-friendly parent UI in the launcher activity and the accessibility lock window. */
public final class GuardPanel extends ScrollView {
    private final GuardStore store;
    private final boolean overlay;
    private final Runnable exit;
    private final LinearLayout body;
    private TextView live,pinDots,message;
    private Button firstButton;
    private KidRestView restArt;
    private String screen="",digits="",firstPin;
    private boolean authenticated,changingPin;
    private long authUntil;

    public GuardPanel(Context context,boolean overlay,Runnable exit) {
        super(context);this.overlay=overlay;this.exit=exit;store=GuardStore.get(context);
        setFillViewport(true);setBackgroundColor(Color.rgb(17,26,44));
        setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        body=new LinearLayout(context);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(32),dp(20),dp(32),dp(20));addView(body,new LayoutParams(-1,-1));
        landing();
    }
    private int dp(int n) {return (int)(n*getResources().getDisplayMetrics().density);}
    public static String time(long ms) {long seconds=(ms+999)/1000;return String.format(Locale.US,"%02d:%02d",seconds/60,seconds%60);}
    private void reset(String name,String title) {
        screen=name;live=null;restArt=null;firstButton=null;body.removeAllViews();scrollTo(0,0);
        setBackgroundColor(Color.rgb(17,26,44));body.setPadding(dp(32),dp(20),dp(32),dp(20));
        if(title!=null)text(title,28,Color.WHITE);
    }
    private TextView text(String value,int size,int color) {
        TextView t=new TextView(getContext());t.setText(value);t.setTextSize(size);t.setTextColor(color);
        t.setPadding(0,dp(3),0,dp(3));body.addView(t);return t;
    }
    private Button button(LinearLayout row,String label,Runnable action) {
        Button b=new Button(getContext());b.setText(label);b.setTextSize(17);b.setAllCaps(false);
        b.setFocusable(true);b.setFocusableInTouchMode(true);
        android.graphics.drawable.StateListDrawable background=new android.graphics.drawable.StateListDrawable();
        for(int state:new int[]{android.R.attr.state_focused,android.R.attr.state_pressed,0}) {
            android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
            shape.setCornerRadius(dp(6));shape.setColor(state==0?Color.rgb(38,54,78):Color.rgb(112,222,211));
            background.addState(state==0?new int[]{}:new int[]{state},shape);
        }
        b.setBackground(background);
        b.setTextColor(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_focused},{}},
            new int[]{Color.rgb(17,26,44),Color.WHITE}));
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams params=row==body?new LinearLayout.LayoutParams(-1,dp(50)):new LinearLayout.LayoutParams(0,dp(50),1);
        params.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(b,params);
        if(firstButton==null) {firstButton=b;post(() -> b.requestFocus());}
        return b;
    }
    private LinearLayout row() {
        LinearLayout row=new LinearLayout(getContext());row.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(row,new LinearLayout.LayoutParams(-1,-2));return row;
    }
    private String summary() {
        GuardPolicy p=store.policy;
        return "每轮 "+(p.watchLimitMs/60000)+" 分钟  ·  休息 "+(p.restDurationMs/60000)+" 分钟  ·  每日 "+(p.dailyLimitMs/60000)+" 分钟"
            +"\n本轮剩余 "+time(p.watchLeft())+"  ·  今日已看 "+time(p.todayMs)+"  ·  今日剩余 "+time(p.dayLeft());
    }
    public void landing() {
        authenticated=false;firstPin=null;changingPin=false;
        GuardPolicy p=store.policy;
        if(overlay) {
            reset("landing",null);setBackgroundColor(KidArt.CREAM);body.setPadding(dp(16),dp(8),dp(16),dp(8));
            restArt=new KidRestView(getContext());body.addView(restArt,new LinearLayout.LayoutParams(-1,dp(420)));
            LinearLayout footer=row();
            TextView hint=new TextView(getContext());hint.setText("休息好后，和爸爸妈妈一起回来");hint.setTextSize(15);hint.setTextColor(KidArt.INK);
            hint.setGravity(Gravity.CENTER_VERTICAL);footer.addView(hint,new LinearLayout.LayoutParams(0,dp(50),2));
            button(footer,"家长入口 · PIN",() -> pin(false));
            if(!p.wholeTv)button(body,"返回电视主页 / 切换信号源",() -> {
                if(ProbeService.instance!=null)ProbeService.instance.leaveForHome();
            });
        } else {
            reset("landing","小小观影管家");
            live=text("",20,Color.rgb(112,222,211));
            text("只累计极空间实际播放；暂停 1 分钟恢复 1 分钟本轮额度，最多补满。\n今日已看不回退；正式休息不回涨。建议家长陪看。",17,Color.LTGRAY);
            button(body,store.hasPin()?"家长设置 / 加时 / 关闭":"首次使用：设置家长 PIN",() -> pin(false));
            button(body,"返回极空间",() -> {if(exit!=null)exit.run();});
            button(body,"无障碍服务设置",() -> {
                if(store.hasPin()) {pin(false);return;}
                openAccessibility();
            });
        }
        update();
    }
    private void openAccessibility() {
        Intent i=new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);getContext().startActivity(i);
    }
    public void update() {
        store.tick();
        if(authenticated && SystemClock.elapsedRealtime()>authUntil) {landing();return;}
        if(restArt!=null)restArt.refresh();
        if(live==null)return;
        if(overlay) live.setText(store.policy.dailyExhausted()?"明天再看吧":"剩余 "+time(store.restLeft()));
        else live.setText((ProbeService.instance==null?"服务未启用，管控不生效":store.policy.enabled?"管控已开启":"管控已关闭")
            +(store.hasPin()?"":" · 请先设置家长 PIN")+"\n"+summary());
    }
    private void pin(boolean change) {
        changingPin=change;digits="";firstPin=null;renderPin();
    }
    private void renderPin() {
        boolean setup=!store.hasPin()||changingPin;
        reset("pin",setup?(firstPin==null?"设置 4 位家长 PIN":"再次输入，确认 PIN"):"请输入家长 PIN");
        text("用方向键选择数字，按确认键输入。",16,Color.LTGRAY);
        pinDots=text("○ ○ ○ ○",28,Color.rgb(112,222,211));
        message=text("",16,Color.LTGRAY);
        for(int r=0;r<3;r++) {
            LinearLayout row=row();
            for(int c=0;c<3;c++) {final int value=r*3+c+1;button(row,String.valueOf(value),() -> digit(value));}
        }
        LinearLayout row=row();
        button(row,"删除",() -> {if(!digits.isEmpty())digits=digits.substring(0,digits.length()-1);dots();});
        button(row,"0",() -> digit(0));button(row,"确认",() -> submitPin(setup));
        button(body,"取消",() -> landing());
    }
    private void digit(int value) {if(digits.length()<4)digits+=value;dots();}
    private void dots() {
        StringBuilder b=new StringBuilder();for(int i=0;i<4;i++)b.append(i<digits.length()?"● ":"○ ");pinDots.setText(b);
    }
    private void submitPin(boolean setup) {
        if(digits.length()!=4) {message.setText("请输入完整的 4 位数字");return;}
        if(setup) {
            if(firstPin==null) {firstPin=digits;digits="";renderPin();return;}
            if(!firstPin.equals(digits)) {digits="";dots();message.setText("两次输入不一致，请重新确认");return;}
            boolean first=!store.hasPin();store.setPin(digits);digits="";firstPin=null;changingPin=false;
            if(first)store.policy.setEnabled(true);
            changed("pin_configured");
        } else if(!store.verify(digits)) {
            digits="";dots();long wait=store.pinWaitSeconds();
            message.setText(wait>0?"尝试次数过多，请 "+wait+" 秒后再试":"PIN 不正确，请重试");return;
        }
        digits="";authenticated=true;authUntil=SystemClock.elapsedRealtime()+60000;controls();
    }
    private boolean authorized() {
        if(!authenticated||SystemClock.elapsedRealtime()>authUntil){pin(false);return false;}
        authUntil=SystemClock.elapsedRealtime()+60000;return true;
    }
    private void controls() {
        reset("controls","家长模式");text(summary(),17,Color.LTGRAY);
        LinearLayout first=row();
        button(first,"加时 5 分钟",() -> operate("extra"));
        button(first,"跳过本次休息",() -> operate("skip"));
        LinearLayout second=row();
        button(second,"结束本轮，开始休息",() -> operate("rest"));
        button(second,store.policy.enabled?"关闭管控":"开启管控",() -> operate(store.policy.enabled?"disable":"enable"));
        LinearLayout third=row();
        button(third,"修改时长规则",() -> {if(authorized())rules();});
        button(third,"修改 PIN",() -> {if(authorized())pin(true);});
        LinearLayout sound=row();
        button(sound,"休息声音："+(store.reminderEnabled()?"开启":"关闭"),() -> {
            if(!authorized())return;store.setReminderEnabled(!store.reminderEnabled());
            if(!store.reminderEnabled())RestReminder.get(getContext()).stop();controls();
        });
        button(sound,"试听："+RestReminder.get(getContext()).label(),() -> {
            if(authorized())RestReminder.get(getContext()).play();
        });
        button(body,"休息时限制整台电视："+(store.policy.wholeTv?"开启":"关闭"),() -> {
            if(!authorized())return;
            store.policy.wholeTv=!store.policy.wholeTv;changed("lock_scope_changed");controls();
        });
        text(store.policy.wholeTv?"开启：休息遮罩覆盖整台电视，HDMI 也会被遮挡。":
            "关闭：仅限制极空间，主页和 HDMI 正常使用；切回极空间继续休息。",16,Color.LTGRAY);
        text("跳过休息不会重置今日累计；加时同时增加本轮和今日额度。\n家长模式闲置 60 秒会退出。",16,Color.LTGRAY);
        if(!overlay)button(body,"无障碍服务设置",() -> {if(authorized())openAccessibility();});
        button(body,"退出家长模式",() -> landing());
    }
    private void operate(String op) {
        if(!authorized())return;
        if(ProbeService.instance!=null)ProbeService.instance.applyParent(op);
        else {
            GuardPolicy p=store.policy;
            if("extra".equals(op))p.addFiveMinutes();
            else if("skip".equals(op))p.newRound();
            else if("rest".equals(op))p.startRest(SystemClock.elapsedRealtime(),System.currentTimeMillis(),store.boot);
            else p.setEnabled("enable".equals(op));
            store.save();
        }
        controls();
    }
    private void rules() {
        reset("rules","设置观看与休息时长");
        final long[] values={Math.max(5,store.policy.watchLimitMs/60000),Math.max(5,store.policy.restDurationMs/60000),Math.max(5,store.policy.dailyLimitMs/60000)};
        String[] labels={"每轮观看","每次休息","每日上限"};
        for(int i=0;i<3;i++) {
            final int index=i;TextView label=text(labels[i]+"："+values[i]+" 分钟",19,Color.WHITE);
            LinearLayout row=row();
            button(row,"－ 5 分钟",() -> {values[index]=Math.max(5,values[index]-5);label.setText(labels[index]+"："+values[index]+" 分钟");});
            button(row,"＋ 5 分钟",() -> {values[index]=Math.min(180,values[index]+5);label.setText(labels[index]+"："+values[index]+" 分钟");});
        }
        button(body,"保存规则",() -> {
            if(!authorized())return;
            store.policy.watchLimitMs=values[0]*60000;store.policy.restDurationMs=values[1]*60000;store.policy.dailyLimitMs=values[2]*60000;
            changed("rules_saved");controls();
        });
        button(body,"返回",() -> controls());
    }
    private void changed(String action) {
        store.save();if(ProbeService.instance!=null)ProbeService.instance.changed(action);
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if(event.getKeyCode()==KeyEvent.KEYCODE_BACK) {
            if(overlay && "landing".equals(screen) && !store.policy.wholeTv) {
                if(event.getAction()==KeyEvent.ACTION_UP && ProbeService.instance!=null)ProbeService.instance.leaveForHome();
                return true;
            }
            if(event.getAction()==KeyEvent.ACTION_UP && !"landing".equals(screen))landing();
            if(overlay||!"landing".equals(screen))return true;
        }
        if("pin".equals(screen) && event.getAction()==KeyEvent.ACTION_DOWN
            && event.getKeyCode()>=KeyEvent.KEYCODE_0 && event.getKeyCode()<=KeyEvent.KEYCODE_9) {
            digit(event.getKeyCode()-KeyEvent.KEYCODE_0);return true;
        }
        return super.dispatchKeyEvent(event);
    }
}
