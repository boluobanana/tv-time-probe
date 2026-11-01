package com.example.tvtimeprobe;

/** Monotonic playback burst; pausing always expands the child's reminder. */
public final class BadgePresentation {
    public static final long INTRO_MS=2000, WARNING_MS=60000;
    private long playingSince=-1;
    public boolean expanded;
    public long refreshInMs;
    public void update(boolean visible,String state,long left,long now) {
        refreshInMs=0;
        if(!visible) {playingSince=-1;expanded=false;return;}
        if(!"PLAYING".equals(state)) {playingSince=-1;expanded=true;return;}
        if(playingSince<0)playingSince=now;
        long introLeft=INTRO_MS-(now-playingSince);
        expanded=left<=WARNING_MS || introLeft>0;
        if(left>WARNING_MS && introLeft>0)refreshInMs=introLeft;
    }
}
