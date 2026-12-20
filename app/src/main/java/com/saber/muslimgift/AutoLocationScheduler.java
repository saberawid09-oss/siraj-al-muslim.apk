package com.saber.muslimgift;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;

public final class AutoLocationScheduler {
    private static final int REQUEST_CODE = 9001;
    private static final long INTERVAL_MS = 60 * 1000L;

    private AutoLocationScheduler() {}

    public static void ensureScheduled(Context ctx) {
        Prefs p = new Prefs(ctx);
        if (!p.getBoolean("auto_location_enabled", true)) return;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, AutoLocationReceiver.class);
        i.setAction(AutoLocationReceiver.ACTION_CHECK);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, REQUEST_CODE, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + 15 * 1000L, INTERVAL_MS, pi);
        } catch (Exception ignored) {
            try { am.setRepeating(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + 15 * 1000L, INTERVAL_MS, pi); } catch (Exception ignored2) {}
        }
    }

    public static void cancel(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, AutoLocationReceiver.class);
        i.setAction(AutoLocationReceiver.ACTION_CHECK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(ctx, REQUEST_CODE, i, flags);
        try { am.cancel(pi); } catch (Exception ignored) {}
    }
}
