package com.example.tvtimeprobe;

/** Quota state; clocks and the local calendar day are supplied by the caller. */
public final class GuardPolicy {
    public boolean enabled;
    public boolean wholeTv;
    public long watchLimitMs=15*60000L, restDurationMs=15*60000L, dailyLimitMs=45*60000L;
    public long usedMs, todayMs, roundBonusMs, dailyBonusMs;
    public boolean resting;
    public long restEndElapsed, restEndWall;
    public int restBoot;
    public String day="";

    public long watchLeft() {return Math.max(0,watchLimitMs+roundBonusMs-usedMs);}
    public long dayLeft() {return Math.max(0,dailyLimitMs+dailyBonusMs-todayMs);}
    public boolean dailyExhausted() {return enabled && dayLeft()==0;}
    public boolean blocked() {return enabled && (resting || dailyExhausted());}
    public long restLeft(long elapsed,long wall,int boot) {
        if(!resting) return 0;
        long left=(boot==restBoot ? restEndElapsed-elapsed : restEndWall-wall);
        return Math.max(0,Math.min(restDurationMs,left));
    }
    public boolean tick(long elapsed,long wall,int boot,String localDay) {
        boolean changed=false;
        // Moving the date backwards must not grant another daily budget.
        if(localDay.compareTo(day)>0) {day=localDay;todayMs=0;dailyBonusMs=0;changed=true;}
        if(resting && restLeft(elapsed,wall,boot)==0) {newRound();changed=true;}
        return changed;
    }
    public boolean addPlayback(long ms,long elapsed,long wall,int boot) {
        if(!enabled || blocked() || ms<=0) return false;
        long credit=Math.min(ms,Math.min(watchLeft(),dayLeft()));
        usedMs+=credit;todayMs+=credit;
        if(watchLeft()==0 || dayLeft()==0) {startRest(elapsed,wall,boot);return true;}
        return false;
    }
    /** Pause replenishes the round only; actual daily viewing is never refunded. */
    public long recoverPause(long ms) {
        if(!enabled || blocked() || ms<=0)return 0;
        long recovered=Math.min(ms,usedMs);usedMs-=recovered;return recovered;
    }
    public void startRest(long elapsed,long wall,int boot) {
        resting=true;restBoot=boot;restEndElapsed=elapsed+restDurationMs;restEndWall=wall+restDurationMs;
    }
    public void newRound() {resting=false;usedMs=0;roundBonusMs=0;restEndElapsed=0;restEndWall=0;}
    public void addFiveMinutes() {resting=false;roundBonusMs+=300000;dailyBonusMs+=300000;}
    public void setEnabled(boolean value) {enabled=value;if(!value)newRound();}
}
