package com.example.tvtimeprobe;

/** Pure monotonic clock accounting. Uncertain samples never earn playback time. */
public final class TimerEngine {
    public long watchedMs;
    public long pausedMs;
    private boolean previousRecoveryEligible;
    private long previousTime = -1;
    private String previousState = "UNKNOWN";

    public static String classify(boolean target, boolean player, boolean paused, boolean buffering, boolean audio) {
        if (!target) return "OUTSIDE";
        if (!player) return "BROWSING";
        if (paused) return "PAUSED";
        if (buffering) return "BUFFERING";
        return audio ? "PLAYING" : "UNKNOWN";
    }

    public void sample(long now, String state) {
        sample(now,state,false);
    }
    public void sample(long now,String state,boolean recoveryEligible) {
        long delta = now - previousTime;
        if (previousTime >= 0 && delta >= 0 && delta <= 2000 && "PLAYING".equals(state)
                && "PLAYING".equals(previousState)) watchedMs += delta;
        if(previousTime>=0 && delta>=0 && delta<=2000 && recoveryEligible && previousRecoveryEligible
                && "PAUSED".equals(state) && "PAUSED".equals(previousState))pausedMs+=delta;
        previousTime = now;
        previousState = state;
        previousRecoveryEligible=recoveryEligible;
    }
}
