package com.saber.muslimgift;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class MiniStatusReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (action == null) return;
        if (MiniStatusScheduler.ACTION_REFRESH.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            MiniStatusScheduler.schedule(context);
            MiniStatusUtil.refresh(context);
        }
    }
}
