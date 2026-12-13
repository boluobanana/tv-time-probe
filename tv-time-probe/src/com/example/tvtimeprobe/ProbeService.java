package com.example.tvtimeprobe;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.Rect;
import android.media.*;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.view.accessibility.*;
import android.widget.TextView;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class ProbeService extends AccessibilityService {
    public static final String TARGET="com.zentraedi.zspace.tv";
    public static ProbeService instance;
    public static String status="无障碍服务尚未启用";
    private final Handler handler=new Handler();
    private final TimerEngine engine=new TimerEngine();
    private AudioManager audio;
    private KidBadgeView badge;
    private final BadgePresentation badgePresentation=new BadgePresentation();
    private final Runnable badgeRefresh=() -> inspect();
    private GuardPanel lockPanel;
    private WindowManager windows;
    private GuardStore store;
    private String state="UNKNOWN",lastSignature="",foreground="",action="";
    private long lastLog,lastHome,navigationUntil;
    private boolean target,player,paused,buffering,music,pauseInFlight;
    private final Rect videoBounds=new Rect();
    private final Runnable ticker=new Runnable() {
        @Override public void run() {
            try {inspect();} catch(Exception e) {record("INSPECT_ERROR "+e);}
            handler.postDelayed(this,500);
        }
    };

    @Override public void onServiceConnected() {
        instance=this;store=GuardStore.get(this);
        audio=(AudioManager)getSystemService(AUDIO_SERVICE);
        windows=(WindowManager)getSystemService(WINDOW_SERVICE);
        badge=new KidBadgeView(this);
        float density=getResources().getDisplayMetrics().density;
        WindowManager.LayoutParams p=new WindowManager.LayoutParams((int)(254*density),(int)(98*density),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            android.graphics.PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.RIGHT;p.x=(int)(12*density);p.y=(int)(12*density);windows.addView(badge,p);
        record("SERVICE_CONNECTED uid="+android.os.Process.myUid());handler.post(ticker);
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() {record("INTERRUPTED");}

    private AccessibilityNodeInfo applicationRoot() {
        // Our overlay owns focus during rest. Inspect the underlying app, but let
        // focused system windows (including Sony's input chooser) take precedence.
        AccessibilityNodeInfo best=null;int layer=Integer.MIN_VALUE;
        boolean focused=false;
        for(AccessibilityWindowInfo window:getWindows()) {
            boolean app=window.getType()==AccessibilityWindowInfo.TYPE_APPLICATION;
            boolean system=window.getType()==AccessibilityWindowInfo.TYPE_SYSTEM && window.isFocused();
            boolean take=(app || system) && ((!focused && window.isFocused()) || (focused==window.isFocused() && window.getLayer()>layer));
            if(take) {
                AccessibilityNodeInfo root=window.getRoot();
                if(root!=null) {if(best!=null)best.recycle();best=root;layer=window.getLayer();focused=window.isFocused();}
            }
            window.recycle();
        }
        return best!=null ? best : getRootInActiveWindow();
    }
    private void readPlayback() {
        target=false;player=false;paused=false;buffering=false;foreground="";
        AccessibilityNodeInfo root=applicationRoot();
        if(root!=null) {
            foreground=String.valueOf(root.getPackageName());target=TARGET.equals(foreground);
            if(target)visit(root,0);root.recycle();
        }
        music=false;
        try {
            for(AudioPlaybackConfiguration c:audio.getActivePlaybackConfigurations()) {
                int usage=c.getAudioAttributes().getUsage();
                if(usage==AudioAttributes.USAGE_MEDIA || usage==AudioAttributes.USAGE_GAME)music=true;
            }
        } catch(Exception e) {action="音频接口暂不可读";}
        // Our own rest reminder must never be mistaken for the cartoon's soundtrack.
        if(RestReminder.get(this).active())music=false;
        state=TimerEngine.classify(target,player,paused,buffering,music);
    }
    private void inspect() {
        store.tick();readPlayback();
        GuardPolicy p=store.policy;
        long previous=engine.watchedMs,previousPause=engine.pausedMs,now=SystemClock.elapsedRealtime();
        engine.sample(now,state,store.hasPin() && p.enabled && !p.blocked());
        boolean entered=store.hasPin() && p.addPlayback(engine.watchedMs-previous,now,System.currentTimeMillis(),store.boot);
        long recovered=p.recoverPause(engine.pausedMs-previousPause);
        if(entered) {store.save();record("LIMIT_REACHED used="+p.usedMs+" today="+p.todayMs);}
        else if((engine.watchedMs!=previous || recovered>0) && p.enabled)store.checkpoint();
        if(shouldCover()) {
            if(lockPanel==null && !pauseInFlight) {
                if("PLAYING".equals(state))pauseThenLock();else showLock();
            } else if(lockPanel!=null && "PLAYING".equals(state) && now-lastHome>1500) {
                lastHome=now;performGlobalAction(GLOBAL_ACTION_HOME);action="休息期间检测到重播，已退回主页";record(action);
            }
        } else hideLock();
        status="STATE="+state+" ENABLED="+p.enabled+" LOCKED="+p.blocked()+" OVERLAY="+(lockPanel!=null)+" WHOLE_TV="+p.wholeTv
            +" USED_MS="+p.usedMs+" TODAY_MS="+p.todayMs+" REST_MS="+store.restLeft()
            +" AUDIO="+music+" PAUSED_NODE="+paused+" FOREGROUND="+foreground+" ACTION="+action;
        status+=" REMINDER="+RestReminder.get(this).status();
        boolean badgeVisible=target && lockPanel==null && p.enabled && !p.blocked();
        badgePresentation.update(badgeVisible,state,KidTimeModel.watchLeft(p),now);
        boolean full=badgePresentation.expanded;
        WindowManager.LayoutParams badgeParams=(WindowManager.LayoutParams)badge.getLayoutParams();
        float density=getResources().getDisplayMetrics().density;
        int width=(int)((full?254:116)*density),height=(int)((full?98:36)*density);
        if(badgeParams.width!=width || badgeParams.height!=height) {
            badgeParams.width=width;badgeParams.height=height;windows.updateViewLayout(badge,badgeParams);
        }
        badge.setVisibility(badgeVisible ? View.VISIBLE : View.GONE);
        badge.update(p,state,full);
        handler.removeCallbacks(badgeRefresh);
        if(badgePresentation.refreshInMs>0)handler.postDelayed(badgeRefresh,badgePresentation.refreshInMs);
        status+=" BADGE="+(!badgeVisible?"HIDDEN":full?"FULL":"COMPACT");
        if(lockPanel!=null)lockPanel.update();
        String signature=state+"|"+p.blocked()+"|"+(lockPanel!=null)+"|"+foreground+"|"+action+"|"+full;
        if(!signature.equals(lastSignature)||now-lastLog>=5000) {
            record("SAMPLE "+status);lastSignature=signature;lastLog=now;
        }
    }
    private void visit(AccessibilityNodeInfo n,int depth) {
        if(depth>30)return;
        String id=n.getViewIdResourceName();
        if(id!=null && n.isVisibleToUser()) {
            if(id.endsWith(":id/surface_video")) {player=true;n.getBoundsInScreen(videoBounds);}
            if(id.endsWith(":id/pause_view_root"))paused=true;
            if(n.getClassName()!=null && n.getClassName().toString().endsWith("ProgressBar"))buffering=true;
        }
        for(int i=0;i<n.getChildCount();i++) {
            AccessibilityNodeInfo child=n.getChild(i);if(child!=null){visit(child,depth+1);child.recycle();}
        }
    }
    private void pauseThenLock() {
        pauseInFlight=true;
        tapVideo(() -> {
            pauseInFlight=false;
            if(store.policy.blocked()) {
                readPlayback();
                if(!paused && music && target) {
                    performGlobalAction(GLOBAL_ACTION_HOME);
                    if(!store.policy.wholeTv)navigationUntil=SystemClock.elapsedRealtime()+2000;
                    action="暂停未确认，已退回主页";
                }
                else action="播放已停止，进入休息锁定";
                showLock();record(action);
            }
        });
    }
    private void tapVideo(Runnable after) {
        if(!target||!player||videoBounds.isEmpty()) {if(after!=null)after.run();return;}
        Path path=new Path();path.moveTo(videoBounds.centerX(),videoBounds.centerY());
        boolean accepted=dispatchGesture(new GestureDescription.Builder().addStroke(
            new GestureDescription.StrokeDescription(path,0,100)).build(),new GestureResultCallback() {
                @Override public void onCompleted(GestureDescription d) {
                    action="播放器点击完成";record(action);if(after!=null)handler.postDelayed(after,900);
                }
                @Override public void onCancelled(GestureDescription d) {
                    action="播放器点击被取消";record(action);if(after!=null)after.run();
                }
            },handler);
        if(!accepted && after!=null)after.run();
    }
    private void showLock() {
        if(lockPanel!=null || !shouldCover())return;
        lockPanel=new GuardPanel(this,true,null);
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(-1,-1,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_FULLSCREEN,
            android.graphics.PixelFormat.OPAQUE);
        p.gravity=Gravity.TOP|Gravity.LEFT;windows.addView(lockPanel,p);lockPanel.requestFocus();record("LOCK_SHOWN");
        RestReminder.get(this).announceOnce();
    }
    private void hideLock() {
        if(lockPanel==null)return;
        windows.removeView(lockPanel);lockPanel=null;RestReminder.get(this).stop();record("LOCK_HIDDEN");
    }
    private boolean shouldCover() {
        return LockScope.covers(store.policy.blocked(),store.policy.wholeTv,target,
            SystemClock.elapsedRealtime()<navigationUntil);
    }
    public void leaveForHome() {
        if(store.policy.wholeTv)return;
        navigationUntil=SystemClock.elapsedRealtime()+2000;hideLock();
        performGlobalAction(GLOBAL_ACTION_HOME);
    }
    @Override protected boolean onKeyEvent(KeyEvent event) {
        if(store!=null && store.policy.blocked()) {
            int code=event.getKeyCode();
            boolean input=code==KeyEvent.KEYCODE_TV_INPUT ||
                (code>=KeyEvent.KEYCODE_TV_INPUT_HDMI_1 && code<=KeyEvent.KEYCODE_TV_INPUT_VGA_1);
            if(input && !store.policy.wholeTv) {
                if(event.getAction()==KeyEvent.ACTION_DOWN) {
                    navigationUntil=SystemClock.elapsedRealtime()+2000;hideLock();
                }
                return false;
            }
            if(shouldCover() && (code==KeyEvent.KEYCODE_MEDIA_PLAY||code==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                ||code==KeyEvent.KEYCODE_MEDIA_PAUSE||code==KeyEvent.KEYCODE_MEDIA_NEXT
                ||code==KeyEvent.KEYCODE_MEDIA_PREVIOUS||code==KeyEvent.KEYCODE_MEDIA_FAST_FORWARD
                ||code==KeyEvent.KEYCODE_MEDIA_REWIND)) {
                if(event.getAction()==KeyEvent.ACTION_DOWN)record("BLOCK_MEDIA_KEY "+code);return true;
            }
        }
        return false;
    }
    public void changed(String reason) {
        store.save();record("PARENT_ACTION "+reason);handler.post(() -> inspect());
    }
    /** Test component requires DUMP permission. Never log PINs. */
    public void command(Intent intent) {
        String cmd=intent.getStringExtra("cmd"),pin=intent.getStringExtra("pin");
        if("snapshot".equals(cmd)) {inspect();return;}
        if("setup_test".equals(cmd)) {
            boolean ok=store.setupTest(pin,Math.max(2,Math.min(60,intent.getIntExtra("seconds",5))),
                Math.max(5,Math.min(120,intent.getIntExtra("rest",15))));
            action="TEST_SETUP="+ok;
        } else if("clear_test".equals(cmd)) {action="TEST_CLEARED="+store.clearTest(pin);
        } else if("test_limits".equals(cmd)) {
            if(store.isTestSetup() && store.verify(pin)) {
                store.policy.watchLimitMs=Math.max(2,Math.min(60,intent.getIntExtra("seconds",5)))*1000L;
                store.policy.restDurationMs=Math.max(5,Math.min(120,intent.getIntExtra("rest",15)))*1000L;
                store.policy.dailyLimitMs=Math.max(5,Math.min(600,intent.getIntExtra("daily",600)))*1000L;
                store.policy.dailyBonusMs=0;
                store.policy.newRound();action="TEST_LIMITS_SET";
            } else action="PIN_REJECTED";
        } else if("parent".equals(cmd)) {
            if(!store.verify(pin))action="PIN_REJECTED";
            else {
                String op=intent.getStringExtra("operation");
                if("preview_sound".equals(op))RestReminder.get(this).play();
                else if("sound_off".equals(op)) {store.setReminderEnabled(false);RestReminder.get(this).stop();}
                else if("sound_on".equals(op))store.setReminderEnabled(true);
                else applyParent(op);
                action="PARENT_ACCEPTED";
            }
        } else if("gesture".equals(cmd)) {
            if(store.policy.blocked())action="休息期间禁止切换播放";else {readPlayback();tapVideo(null);}
        }
        store.save();record("COMMAND "+cmd+" "+action);inspect();
    }
    public void applyParent(String operation) {
        GuardPolicy p=store.policy;
        if("skip".equals(operation))p.newRound();
        else if("extra".equals(operation))p.addFiveMinutes();
        else if("disable".equals(operation))p.setEnabled(false);
        else if("enable".equals(operation))p.setEnabled(true);
        else if("rest".equals(operation))p.startRest(SystemClock.elapsedRealtime(),System.currentTimeMillis(),store.boot);
        else if("scope_on".equals(operation))p.wholeTv=true;
        else if("scope_off".equals(operation))p.wholeTv=false;
        changed(String.valueOf(operation));
    }
    private void record(String line) {
        String text=System.currentTimeMillis()+" elapsed="+SystemClock.elapsedRealtime()+" "+line;
        Log.i("TvTimeProbe",text);
        File file=new File(getFilesDir(),"guard.log");
        if(file.length()>512000)file.renameTo(new File(getFilesDir(),"guard.previous.log"));
        try(FileOutputStream out=openFileOutput("guard.log",MODE_APPEND)) {
            out.write((text+"\n").getBytes(StandardCharsets.UTF_8));
        } catch(Exception e) {Log.e("TvTimeProbe","log",e);}
    }
    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);if(store!=null)store.save();hideLock();
        if(badge!=null)windows.removeView(badge);instance=null;status="无障碍服务已停止";super.onDestroy();
        RestReminder.get(this).stop();
    }
}
