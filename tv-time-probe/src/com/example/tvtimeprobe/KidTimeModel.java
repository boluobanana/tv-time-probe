package com.example.tvtimeprobe;

/** Visual time always respects both quotas; decoration never grants playback. */
public final class KidTimeModel {
    public static long watchLeft(GuardPolicy policy) {return Math.min(policy.watchLeft(),policy.dayLeft());}
    public static float clamp(float n) {return Math.max(0,Math.min(1,n));}
    public static float watchFraction(GuardPolicy policy) {
        return clamp((float)watchLeft(policy)/Math.max(1,policy.watchLimitMs+policy.roundBonusMs));
    }
    public static float restFraction(long left,long duration) {return clamp(1f-(float)left/Math.max(1,duration));}
}
