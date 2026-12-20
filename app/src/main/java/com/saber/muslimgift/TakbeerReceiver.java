package com.saber.muslimgift;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

public class TakbeerReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getStringExtra("action");
        if ("stop".equals(action)) {
            AdhanPlayer.stop();
            return;
        }
        Prefs prefs = new Prefs(context);
        int offset = prefs.getInt("hijri_offset_days", 0);
        int[] h = HijriUtils.getHijriToday(offset);
        int hm = h[1], hd = h[2];

        String title = intent.getStringExtra("title");
        String type = intent.getStringExtra("type");
        if (title == null) title = "التكبير";
        boolean shouldPlay = false;

        if ("eid_takbeer".equals(type) && prefs.getBoolean("eid_takbeer_enabled", true)) {
            if (hm == 10 && hd == 1) {
                Calendar now = Calendar.getInstance();
                if (now.get(Calendar.HOUR_OF_DAY) < 8) shouldPlay = true;
            } else if (hm == 9 && hd >= 29) {
                shouldPlay = true;
            }
        } else if ("dhh_takbeer".equals(type) && prefs.getBoolean("dhh_takbeer_enabled", true)) {
            if (hm == 12 && hd >= 1 && hd <= 9) shouldPlay = true;
        } else if ("dhh_takbeer_restricted".equals(type) && prefs.getBoolean("dhh_takbeer_enabled", true)) {
            if (hm == 12 && hd >= 9 && hd <= 13) shouldPlay = true;
        }

        if (!shouldPlay) {
            TakbeerScheduler.scheduleNext(context);
            return;
        }

        String phrase = "dhh_takbeer".equals(type) || "dhh_takbeer_restricted".equals(type)
                ? TtsUtil.DHH_TAKBEER : TtsUtil.EID_TAKBEER;
        showNotification(context, title, phrase);
        String sound = prefs.getString("takbeer_sound_" + (type == null ? "default" : type), "");
        if (sound == null || sound.trim().isEmpty() || sound.startsWith("tts:")) sound = prefs.getString("takbeer_sound", "");
        if (sound == null || sound.trim().isEmpty() || sound.startsWith("tts:")) {
            sound = "dhh_takbeer".equals(type) || "dhh_takbeer_restricted".equals(type)
                    ? "asset:takbeer_dhul_hijjah.mp3" : "asset:takbeer_eid_fitr.mp3";
        }
        AdhanPlayer.play(context, sound, title, "اضغط لإيقاف التكبيرات", "takbeer", null);

        int interval = prefs.getInt("takbeer_interval_min", 10);
        if ("dhh_takbeer".equals(type)) interval = prefs.getInt("dhh_interval_min", 30);
        if ("dhh_takbeer_restricted".equals(type)) interval = prefs.getInt("dhh_restricted_interval_min", 15);
        reschedule(context, interval, title, type);
    }

    private void reschedule(Context context, int intervalMinutes, String title, String type) {
        android.app.AlarmManager am = (android.app.AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(context, TakbeerReceiver.class);
        i.putExtra("title", title);
        i.putExtra("type", type);
        PendingIntent pi = PendingIntent.getBroadcast(context, 7001, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        long start = System.currentTimeMillis() + intervalMinutes * 60L * 1000L;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, start, pi);
            else am.set(android.app.AlarmManager.RTC_WAKEUP, start, pi);
        } catch (Exception ignored) {
            am.set(android.app.AlarmManager.RTC_WAKEUP, start, pi);
        }
    }

    private void showNotification(Context context, String title, String text) {
        Intent stopIntent = new Intent(context, TakbeerReceiver.class);
        stopIntent.putExtra("action", "stop");
        PendingIntent stopPi = PendingIntent.getBroadcast(context, 7002, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) b = new Notification.Builder(context, MuslimGiftApp.CHANNEL_PRAYER);
        else b = new Notification.Builder(context);
        b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true);
        if (Build.VERSION.SDK_INT >= 16) {
            b.setStyle(new Notification.BigTextStyle().bigText(title + ". " + text));
            b.setTicker(title);
            b.addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف الصوت", stopPi);
        }
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify((int) System.currentTimeMillis(), b.build());
    }
}
