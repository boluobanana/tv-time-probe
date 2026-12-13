package com.example.tvtimeprobe;

/** Restrict the target app by default; whole-TV coverage is a parent choice. */
public final class LockScope {
    public static boolean covers(boolean blocked,boolean wholeTv,boolean target,boolean navigating) {
        return blocked && (wholeTv || (target && !navigating));
    }
}
