package com.saber.muslimgift;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class MiniStatusScheduler {
    public static final String ACTION_REFRESH = "com.saber.muslimgift.MINI_STATUS_REFRESH";
    private static final int REQUEST_CODE = 1001;

    public static void schedule(Context context) {
        try {
            Context app = context.getApplicationContext();
            if (!new Prefs(app).getBoolean("mini_status_enabled", true)) {
                cancel(app);
                MiniStatusNotification.cancel(app);
                return;
            }
            AlarmManager alarm = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
            if (alarm == null) return;
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            Intent intent = new Intent(ACTION_REFRESH);
            intent.setPackage(app.getPackageName());
            PendingIntent pending = PendingIntent.getBroadcast(app, REQUEST_CODE, intent, flags);
            long now = System.currentTimeMillis();
            if (Build.VERSION.SDK_INT >= 19) alarm.setInexactRepeating(AlarmManager.RTC, now + 60000, 60000, pending);
            else alarm.setRepeating(AlarmManager.RTC, now + 60000, 60000, pending);
        } catch (Exception ignored) {
        }
    }

    public static void cancel(Context context) {
        try {
            Context app = context.getApplicationContext();
            AlarmManager alarm = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
            if (alarm == null) return;
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            Intent intent = new Intent(ACTION_REFRESH);
            intent.setPackage(app.getPackageName());
            PendingIntent pending = PendingIntent.getBroadcast(app, REQUEST_CODE, intent, flags);
            alarm.cancel(pending);
        } catch (Exception ignored) {
        }
    }
}
