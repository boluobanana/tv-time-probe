package com.example.tvtimeprobe;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ProbeReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        ProbeService service = ProbeService.instance;
        if (service == null) { setResultData("service unavailable"); return; }
        service.command(intent);
        setResultData(ProbeService.status);
    }
}
