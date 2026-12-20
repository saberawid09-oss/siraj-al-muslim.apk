package com.saber.muslimgift;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class MiniStatusNotification {
    private static final int ID = 1702;

    public static void start(Context context) {
        try {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return;
            String[] lines = MiniStatusUtil.buildLines(context);
            StringBuilder title = new StringBuilder();
            title.append(lines[0]).append(" | ").append(lines[1]);

            Intent open = new Intent(context, MainActivity.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pending = PendingIntent.getActivity(context, 1004, open, flags);

            Notification.Builder builder;
            if (Build.VERSION.SDK_INT >= 26) builder = new Notification.Builder(context, MuslimGiftApp.CHANNEL_MINI_STATUS);
            else builder = new Notification.Builder(context);
            builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("سراج المسلم")
                    .setContentText(title.toString())
                    .setOngoing(true)
                    .setAutoCancel(false)
                    .setContentIntent(pending);
            if (Build.VERSION.SDK_INT >= 16) {
                builder.setOnlyAlertOnce(true);
                builder.setPriority(Notification.PRIORITY_DEFAULT);
                builder.setStyle(new Notification.BigTextStyle().bigText(
                        lines[0] + "\n" + lines[1] + "\n" + lines[2] + "\n" + lines[3]
                                + "\n" + lines[4] + "\n" + lines[5]));
            }
            if (Build.VERSION.SDK_INT >= 21) {
                builder.setVisibility(Notification.VISIBILITY_PUBLIC);
                builder.setCategory(Notification.CATEGORY_STATUS);
            }
            manager.notify(ID, builder.build());
        } catch (Exception ignored) {
        }
    }

    public static void cancel(Context context) {
        try {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) manager.cancel(ID);
        } catch (Exception ignored) {
        }
    }
}
