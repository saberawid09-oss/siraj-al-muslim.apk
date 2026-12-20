package com.saber.muslimgift;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;

public class DhikrNotifier extends BroadcastReceiver {
    public static final String ACTION_SHOW = "com.saber.muslimgift.SHOW_DHIKR";
    private static final int REQUEST_CODE = 9102;
    private static final long INTERVAL_MS = 30 * 60 * 1000L;

    @Override
    public void onReceive(Context context, Intent intent) {
        Prefs prefs = new Prefs(context);
        if (!prefs.getBoolean("dhikr_notifications_enabled", true)) return;
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int hour = cal.get(java.util.Calendar.HOUR_OF_DAY);
        boolean morning = hour >= 4 && hour < 12;
        boolean evening = hour >= 16 || hour < 4;
        int g;
        if (morning) g = 0; // أذكار الصباح
        else if (evening) g = 1; // أذكار المساء
        else {
            int index = prefs.getInt("dhikr_notification_index", 0);
            g = 2 + (Math.abs(index) % Math.max(1, DhikrData.GROUPS.length - 2));
            prefs.putInt("dhikr_notification_index", index + 1);
        }
        int i = (int) ((System.currentTimeMillis() / INTERVAL_MS) % Math.max(1, DhikrData.ITEMS[g].length));
        String title = DhikrData.GROUPS[g];
        String text = DhikrData.item(g, i);

        Intent open = new Intent(context, AzkarActivity.class);
        open.putExtra("group_index", g);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, g, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(context, "dhikr_channel");
        } else {
            b = new Notification.Builder(context);
        }
        b.setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(Notification.PRIORITY_LOW);
        if (Build.VERSION.SDK_INT >= 16) b.setStyle(new Notification.BigTextStyle().bigText(text));
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(9102, b.build());
        } catch (Exception ignored) {}
        scheduleNext(context);
    }

    public static void scheduleNext(Context ctx) {
        Prefs p = new Prefs(ctx);
        if (!p.getBoolean("dhikr_notifications_enabled", true)) return;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, DhikrNotifier.class);
        i.setAction(ACTION_SHOW);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(ctx, REQUEST_CODE, i, flags);
        long first = SystemClock.elapsedRealtime() + INTERVAL_MS;
        try {
            am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME, first, INTERVAL_MS, pi);
        } catch (Exception ignored) {}
    }

    public static void cancel(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, DhikrNotifier.class);
        i.setAction(ACTION_SHOW);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        try { am.cancel(PendingIntent.getBroadcast(ctx, REQUEST_CODE, i, flags)); } catch (Exception ignored) {}
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(9102);
    }
}
