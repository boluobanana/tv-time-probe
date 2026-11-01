package com.example.tvtimeprobe;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.*;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.io.File;

/** Local, one-shot audio. Never changes the TV's volume or loops a recording. */
public final class RestReminder {
    private static RestReminder shared;
    private final Context context;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private MediaPlayer player;
    private boolean active;
    private long starts,completions;
    private String state="IDLE",source="";
    public static synchronized RestReminder get(Context c) {
        if(shared==null)shared=new RestReminder(c.getApplicationContext());return shared;
    }
    private RestReminder(Context c) {context=c;}
    public boolean active() {return active;}
    public String status() {return state+"_"+source+"_STARTS:"+starts+"_DONE:"+completions;}
    public String label() {return custom().isFile()?"家长录音":"轻柔铃声";}
    private File custom() {return new File(context.getFilesDir(),"rest-reminder.mp3");}
    public void announceOnce() {
        GuardStore store=GuardStore.get(context);
        if(!store.reminderEnabled())return;
        String key=store.policy.dailyExhausted()?"day:"+store.policy.day:"rest:"+store.policy.restEndWall;
        if(store.claimReminder(key))play();
    }
    public void play() {
        stop();player=new MediaPlayer();final MediaPlayer current=player;
        active=true;state="PREPARING";source=custom().isFile()?"MP3":"CHIME";
        try {
            current.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            current.setLooping(false);current.setVolume(.65f,.65f);
            current.setOnPreparedListener(p -> {
                if(player!=p)return;
                state="PLAYING";starts++;p.start();Log.i("TvTimeProbe","REMINDER_START "+source);
                handler.postDelayed(() -> {if(player==p)stop();},30000);
            });
            current.setOnCompletionListener(p -> {
                if(player!=p)return;
                completions++;finish("COMPLETED");Log.i("TvTimeProbe","REMINDER_COMPLETED "+source);
            });
            current.setOnErrorListener((p,what,extra) -> {
                if(player==p)finish("ERROR_"+what+"_"+extra);
                Log.w("TvTimeProbe","REMINDER_ERROR "+what+" "+extra);return true;
            });
            if(custom().isFile())current.setDataSource(custom().getAbsolutePath());
            else try(AssetFileDescriptor descriptor=context.getResources().openRawResourceFd(R.raw.rest_chime)) {
                current.setDataSource(descriptor.getFileDescriptor(),descriptor.getStartOffset(),descriptor.getLength());
            }
            current.prepareAsync();
        } catch(Exception e) {finish("ERROR_"+e.getClass().getSimpleName());Log.w("TvTimeProbe","REMINDER_OPEN",e);}
    }
    private void finish(String result) {
        handler.removeCallbacksAndMessages(null);MediaPlayer previous=player;player=null;active=false;state=result;
        if(previous!=null)previous.release();
    }
    public void stop() {finish("STOPPED");}
}
