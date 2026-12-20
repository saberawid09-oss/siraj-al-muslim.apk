package com.saber.muslimgift;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;

public class AutoLocationReceiver extends BroadcastReceiver {
    public static final String ACTION_CHECK = "com.saber.muslimgift.AUTO_LOCATION_CHECK";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? "" : intent.getAction();
        if (!ACTION_CHECK.equals(action)
                && !ConnectivityManager.CONNECTIVITY_ACTION.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                && !Intent.ACTION_TIME_CHANGED.equals(action)) {
            return;
        }
        final PendingResult pending = goAsync();
        scheduleAndUpdate(context.getApplicationContext(), pending);
    }

    public static void scheduleAndUpdate(final Context ctx, final PendingResult pending) {
        AutoLocationScheduler.ensureScheduled(ctx);
        AutoLocationUpdater.updateAsync(ctx, false, () -> {
            if (pending != null) pending.finish();
        });
    }
}
