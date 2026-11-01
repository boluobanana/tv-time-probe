package com.example.tvtimeprobe;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;

public class MainActivity extends Activity {
    private final Handler handler=new Handler();
    private GuardPanel panel;
    private final Runnable refresh=new Runnable() {
        @Override public void run() {panel.update();handler.postDelayed(this,500);}
    };
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        panel=new GuardPanel(this,false,() -> {
            Intent i=getPackageManager().getLeanbackLaunchIntentForPackage(ProbeService.TARGET);
            if(i==null)i=getPackageManager().getLaunchIntentForPackage(ProbeService.TARGET);
            if(i!=null){startActivity(i);finish();}
        });setContentView(panel);
    }
    @Override protected void onResume() {super.onResume();if(panel!=null)handler.post(refresh);}
    @Override protected void onPause() {handler.removeCallbacks(refresh);if(panel!=null)panel.landing();super.onPause();}
}
