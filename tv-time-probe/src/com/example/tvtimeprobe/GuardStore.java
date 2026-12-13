package com.example.tvtimeprobe;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class GuardStore {
    private static GuardStore shared;
    public final GuardPolicy policy=new GuardPolicy();
    private final SharedPreferences prefs;
    public final int boot;
    private long checkpointAt;
    public static synchronized GuardStore get(Context context) {
        if(shared==null)shared=new GuardStore(context.getApplicationContext());return shared;
    }
    private GuardStore(Context c) {
        prefs=c.getSharedPreferences("guard",Context.MODE_PRIVATE);
        boot=Settings.Global.getInt(c.getContentResolver(),"boot_count",0);
        policy.enabled=prefs.getBoolean("enabled",false);
        policy.wholeTv=prefs.getBoolean("wholeTv",false);
        policy.watchLimitMs=prefs.getLong("watch",15*60000L);
        policy.restDurationMs=prefs.getLong("rest",15*60000L);
        policy.dailyLimitMs=prefs.getLong("daily",45*60000L);
        policy.usedMs=prefs.getLong("used",0);policy.todayMs=prefs.getLong("today",0);
        policy.roundBonusMs=prefs.getLong("roundBonus",0);policy.dailyBonusMs=prefs.getLong("dailyBonus",0);
        policy.day=prefs.getString("day","");policy.resting=prefs.getBoolean("resting",false);
        policy.restEndElapsed=prefs.getLong("restEndE",0);policy.restEndWall=prefs.getLong("restEndW",0);
        policy.restBoot=prefs.getInt("restBoot",0);
        tick();
    }
    public boolean hasPin() {return prefs.contains("pinHash");}
    public boolean reminderEnabled() {return prefs.getBoolean("reminderEnabled",true);}
    public void setReminderEnabled(boolean value) {prefs.edit().putBoolean("reminderEnabled",value).commit();}
    public boolean claimReminder(String key) {
        if(key.equals(prefs.getString("reminderKey","")))return false;
        prefs.edit().putString("reminderKey",key).commit();return true;
    }
    public boolean isTestSetup() {return prefs.getBoolean("testSetup",false);}
    public void setPin(String pin) {
        if(!pin.matches("[0-9]{4}"))throw new IllegalArgumentException("4 digits required");
        String salt=PinCrypto.salt();
        prefs.edit().putString("pinSalt",salt).putString("pinHash",PinCrypto.hash(pin,salt))
            .putInt("pinFailures",0).putLong("pinUntil",0).commit();
    }
    public long pinWaitSeconds() {return Math.max(0,(prefs.getLong("pinUntil",0)-System.currentTimeMillis()+999)/1000);}
    public boolean verify(String pin) {
        if(!hasPin() || pinWaitSeconds()>0) return false;
        boolean valid=pin!=null && pin.matches("[0-9]{4}") && PinCrypto.verify(pin,prefs.getString("pinSalt",""),prefs.getString("pinHash",""));
        if(valid) prefs.edit().putInt("pinFailures",0).putLong("pinUntil",0).commit();
        else {
            int failures=prefs.getInt("pinFailures",0)+1;
            prefs.edit().putInt("pinFailures",failures>=5?0:failures)
                .putLong("pinUntil",failures>=5?System.currentTimeMillis()+30000:0).commit();
        }
        return valid;
    }
    public boolean tick() {
        boolean changed=policy.tick(SystemClock.elapsedRealtime(),System.currentTimeMillis(),boot,
            new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date()));
        if(changed)save();return changed;
    }
    public long restLeft() {return policy.restLeft(SystemClock.elapsedRealtime(),System.currentTimeMillis(),boot);}
    public void checkpoint() {if(SystemClock.elapsedRealtime()-checkpointAt>=1000)save();}
    public void save() {
        GuardPolicy p=policy;
        prefs.edit().putBoolean("enabled",p.enabled).putBoolean("wholeTv",p.wholeTv).putLong("watch",p.watchLimitMs).putLong("rest",p.restDurationMs)
            .putLong("daily",p.dailyLimitMs).putLong("used",p.usedMs).putLong("today",p.todayMs)
            .putLong("roundBonus",p.roundBonusMs).putLong("dailyBonus",p.dailyBonusMs).putString("day",p.day)
            .putBoolean("resting",p.resting).putLong("restEndE",p.restEndElapsed).putLong("restEndW",p.restEndWall)
            .putInt("restBoot",p.restBoot).commit();
        checkpointAt=SystemClock.elapsedRealtime();
    }
    /** Restricted diagnostic provisioning, used only while no family PIN has been configured. */
    public boolean setupTest(String pin,int watchSeconds,int restSeconds) {
        if(hasPin())return false;
        setPin(pin);prefs.edit().putBoolean("testSetup",true).commit();
        policy.watchLimitMs=watchSeconds*1000L;policy.restDurationMs=restSeconds*1000L;
        policy.dailyLimitMs=600000;policy.todayMs=0;policy.dailyBonusMs=0;
        policy.newRound();policy.enabled=true;policy.wholeTv=false;save();return true;
    }
    public boolean clearTest(String pin) {
        if(!prefs.getBoolean("testSetup",false) || !verify(pin))return false;
        prefs.edit().remove("pinHash").remove("pinSalt").remove("testSetup").commit();
        policy.setEnabled(false);policy.watchLimitMs=900000;policy.restDurationMs=900000;policy.dailyLimitMs=2700000;
        policy.todayMs=0;policy.dailyBonusMs=0;policy.wholeTv=false;save();return true;
    }
}
