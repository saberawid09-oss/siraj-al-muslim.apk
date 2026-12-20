package com.saber.muslimgift;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

public class AdhanService extends Service {
    public static final String ACTION_PLAY = "com.saber.muslimgift.action.PLAY";
    public static final String ACTION_STOP = "com.saber.muslimgift.action.STOP";
    public static final String EXTRA_URL = "url";
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_TEXT = "text";
    public static final String EXTRA_KIND = "kind";
    private static final int NOTIF_ID = 7711;

    public static void start(Context ctx, String url, String title, String text, String kind) {
        try {
            Intent i = new Intent(ctx, AdhanService.class);
            i.setAction(ACTION_PLAY);
            i.putExtra(EXTRA_URL, url);
            i.putExtra(EXTRA_TITLE, title);
            i.putExtra(EXTRA_TEXT, text);
            i.putExtra(EXTRA_KIND, kind);
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i);
            else ctx.startService(i);
        } catch (Exception e) {
            try { AdhanPlayer.playInternal(ctx.getApplicationContext(), url, null); } catch (Exception ignored2) {}
        }
    }

    public static void stopService(Context ctx) {
        try {
            Intent i = new Intent(ctx, AdhanService.class);
            ctx.stopService(i);
        } catch (Exception ignored) {}
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_STOP : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            AdhanPlayer.stopPlaybackOnly();
            stopForegroundCompat();
            stopSelf();
            return START_NOT_STICKY;
        }
        String url = intent.getStringExtra(EXTRA_URL);
        String title = intent.getStringExtra(EXTRA_TITLE);
        String text = intent.getStringExtra(EXTRA_TEXT);
        String kind = intent.getStringExtra(EXTRA_KIND);
        if (title == null || title.trim().isEmpty()) title = "سراج المسلم";
        if (text == null || text.trim().isEmpty()) text = "تشغيل صوت";
        startForegroundCompat(buildNotification(title, text, kind));
        AdhanPlayer.playInternal(this, url, () -> {
            stopForegroundCompat();
            stopSelf();
        });
        return START_NOT_STICKY;
    }

    private Notification buildNotification(String title, String text, String kind) {
        Intent open = new Intent(this, "iqama".equals(kind) ? PrayerTimesActivity.class : MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 10, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent stopIntent = new Intent(this, AdhanActionReceiver.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getBroadcast(this, 11, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent alertIntent = new Intent(this, AdhanAlertActivity.class);
        alertIntent.putExtra("title", title);
        alertIntent.putExtra("text", text);
        alertIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent fullPi = PendingIntent.getActivity(this, 12, alertIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) b = new Notification.Builder(this, MuslimGiftApp.CHANNEL_PRAYER);
        else b = new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(text)
                .setOngoing(true)
                .setAutoCancel(false)
                .setContentIntent(pi)
                .setPriority(Notification.PRIORITY_MAX)
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC);
        if (Build.VERSION.SDK_INT >= 21) b.setFullScreenIntent(fullPi, true);
        if (Build.VERSION.SDK_INT >= 16) {
            b.setStyle(new Notification.BigTextStyle().bigText(title + "\n" + text));
            b.addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف الصوت", stopPi);
        }
        return b.build();
    }

    private void startForegroundCompat(Notification n) {
        try { startForeground(NOTIF_ID, n); } catch (Exception ignored) {}
    }

    private void stopForegroundCompat() {
        try {
            if (Build.VERSION.SDK_INT >= 33) stopForeground(STOP_FOREGROUND_REMOVE);
            else stopForeground(true);
        } catch (Exception ignored) {}
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NOTIF_ID);
        } catch (Exception ignored) {}
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public void onDestroy() {
        AdhanPlayer.stopPlaybackOnly();
        super.onDestroy();
    }
}
