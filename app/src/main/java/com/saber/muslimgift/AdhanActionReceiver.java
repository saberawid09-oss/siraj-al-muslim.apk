package com.saber.muslimgift;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AdhanActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (AdhanService.ACTION_STOP.equals(action) || "stop".equals(action)) {
            AdhanPlayer.stop();
            AdhanService.stopService(context);
        }
    }
}
