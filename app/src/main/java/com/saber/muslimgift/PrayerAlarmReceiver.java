package com.saber.muslimgift;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class PrayerAlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getStringExtra("action");
        if ("stop".equals(action)) {
            AdhanPlayer.stop();
            return;
        }

        String prayer = intent.getStringExtra("prayer_name");
        if (prayer == null) prayer = "الصلاة";
        Prefs prefs = new Prefs(context);
        String detail = prefs.getString("location_detail", prefs.getString("city_name", ""));
        String loc = (detail == null || detail.trim().isEmpty()) ? "موقعك الحالي" : detail;
        String timeNow = new java.text.SimpleDateFormat("hh:mm a", new java.util.Locale("ar")).format(new java.util.Date());
        boolean preAlert = "pre_alert".equals(action);
        boolean fridayFirst = "friday_first".equals(action);
        boolean fajrFirst = "fajr_first".equals(action);
        String title;
        String text;
        if (fridayFirst) {
            title = "الأذان الأول لصلاة الجمعة";
            text = "الأذان الأول لصلاة الجمعة. الموقع: " + loc;
        } else if (fajrFirst) {
            title = "الأذان الأول لصلاة الفجر";
            text = "الأذان الأول لصلاة الفجر. الموقع: " + loc;
        } else if (preAlert) {
            title = "اقتربت صلاة " + prayer;
            text = "اقتربت صلاة " + prayer + "، تأهبوا للصلاة. الموقع: " + loc;
        } else {
            title = "حان الآن موعد صلاة " + prayer;
            text = "حان الآن موعد صلاة " + prayer + "، بتوقيت " + timeNow + "، الموقع: " + loc;
        }

        Intent open = new Intent(context, PrayerTimesActivity.class);
        PendingIntent pi = PendingIntent.getActivity(context, preAlert ? 1001 : 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = notificationBuilder(context);
        b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(Notification.PRIORITY_MAX)
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC);
        if (Build.VERSION.SDK_INT >= 16) {
            b.setStyle(new Notification.BigTextStyle().bigText(title + ". " + text));
            b.setTicker(title);
        }
        Intent stopIntent = new Intent(context, AdhanActionReceiver.class);
        stopIntent.setAction(AdhanService.ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getBroadcast(context, 999, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (Build.VERSION.SDK_INT >= 16) {
            b.addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف الصوت", stopPi);
        }
        try {
            Intent alert = new Intent(context, AdhanAlertActivity.class);
            alert.putExtra("title", title);
            alert.putExtra("text", text);
            alert.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent full = PendingIntent.getActivity(context, preAlert ? 1002 : 2, alert, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            if (Build.VERSION.SDK_INT >= 21) b.setFullScreenIntent(full, true);
        } catch (Exception ignored) {}
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify((int) System.currentTimeMillis(), b.build());

        if ("iqama".equals(action)) {
            Notification.Builder b2 = notificationBuilder(context);
            b2.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("حان وقت إقامة صلاة " + prayer)
                    .setContentText("أقيمت صلاة " + prayer)
                    .setAutoCancel(true);
            if (Build.VERSION.SDK_INT >= 16) {
                b2.setStyle(new Notification.BigTextStyle().bigText("حان وقت إقامة صلاة " + prayer + ". أقيمت صلاة " + prayer + "."));
                b2.setTicker("حان وقت إقامة صلاة " + prayer);
            }
            NotificationManager nm2 = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm2 != null) nm2.notify((int) System.currentTimeMillis(), b2.build());
            String iq = prefs.getString("iqama_sound_" + prayerKey(prayer), prefs.getString("iqama_sound", ""));
            if (iq == null || iq.trim().isEmpty() || iq.startsWith("tts:")) iq = iqamaFallback();
            AdhanPlayer.play(context, iq, "إقامة صلاة " + prayer, "اضغط لإيقاف الصوت", "iqama", null);
            return;
        }

        if ("ramadan_iftar".equals(action) || "ramadan_suhoor".equals(action)) {
            String rs = intent.getStringExtra("sound_url");
            String rTitle = "ramadan_iftar".equals(action) ? "موعد الإفطار" : "تنبيه السحور";
            String rText = "ramadan_iftar".equals(action) ? "حان وقت الإفطار - مدفع الإفطار" : "حان وقت السحور - المسحراتي";
            showSimpleNotification(context, rTitle, rText);
            if (rs == null || rs.trim().isEmpty() || rs.startsWith("tts:")) {
                rs = "ramadan_iftar".equals(action)
                    ? prefs.getString("iftar_alert_sound", prefs.getString("ramadan_iftar_sound", ""))
                    : prefs.getString("suhoor_alert_sound", prefs.getString("ramadan_suhoor_sound", ""));
            }
            if (rs == null || rs.trim().isEmpty() || rs.startsWith("tts:")) rs = iftarFallback("ramadan_iftar".equals(action));
            AdhanPlayer.play(context, rs, rTitle, rText, action, null);
            return;
        }

        if (preAlert) {
            String preSound = intent.getStringExtra("sound_url");
            if (preSound == null || preSound.trim().isEmpty() || preSound.startsWith("tts:")) preSound = preAlertSoundFor(prefs, prayer);
            if (preSound == null || preSound.trim().isEmpty() || preSound.startsWith("tts:")) preSound = preAlertFallback(prayerKey(prayer));
            if (prefs.getBoolean("adhan_enabled", true)) {
                AdhanPlayer.play(context, preSound, title, "اضغط لإيقاف التنبيه", "pre_alert", null);
            }
            return;
        }

        String sound = intent.getStringExtra("sound_url");
        if (sound == null || sound.trim().isEmpty()) sound = prefs.getString("muezzin_url", "asset:adhan_makkah.m4a");
        boolean secondFajr = intent.getBooleanExtra("second_fajr", false);
        if (sound == null || sound.trim().isEmpty() || sound.startsWith("tts:")) sound = "asset:adhan_makkah.m4a";
        if (prefs.getBoolean("adhan_enabled", true)) {
            String playTitle = fridayFirst ? "الأذان الأول لصلاة الجمعة" : (fajrFirst ? "الأذان الأول لصلاة الفجر" : "حان الآن موعد صلاة " + prayer);
            AdhanPlayer.play(context, sound, playTitle, "اضغط لإيقاف الأذان", "adhan", (fridayFirst || fajrFirst) ? null : () -> playAfterAdhanDua(context, prefs));
        }

        if (!secondFajr && !fridayFirst && !fajrFirst && prefs.getBoolean("iqama_enabled", false)) {
            int mins = prefs.getInt("iqama_minutes", 20);
            try {
                android.app.AlarmManager am = (android.app.AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
                Intent iq = new Intent(context, PrayerAlarmReceiver.class);
                iq.putExtra("action", "iqama");
                iq.putExtra("prayer_name", prayer);
                PendingIntent ipi = PendingIntent.getBroadcast(context, 5001, iq, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                long when = System.currentTimeMillis() + mins * 60L * 1000L;
                if (am != null) {
                    if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, when, ipi);
                    else am.set(android.app.AlarmManager.RTC_WAKEUP, when, ipi);
                }
            } catch (Exception ignored) {}
        }
    }

    private void playAfterAdhanDua(Context context, Prefs prefs) {
        if (!prefs.getBoolean("after_adhan_dua_enabled", true)) return;
        String dua = prefs.getString("after_adhan_dua", "asset:dua_after_adhan.mp3");
        if (dua == null || dua.trim().isEmpty() || dua.startsWith("tts:")) dua = "asset:dua_after_adhan.mp3";
        AdhanPlayer.play(context, dua, "دعاء بعد الأذان", "اضغط لإيقاف الصوت", "dua", null);
    }

    private static String preAlertSoundFor(Prefs prefs, String prayer) {
        String key = prayerKey(prayer);
        String s = prefs.getString("pre_alert_" + key, "");
        if (s == null || s.trim().isEmpty() || s.startsWith("tts:")) s = prefs.getString("pre_alert_sound", "");
        if (s == null || s.trim().isEmpty() || s.startsWith("tts:")) s = preAlertFallback(key);
        return s;
    }

    private static String preAlertFallback(String key) {
        if ("fajr".equals(key)) return "asset:imported/fagrsoon.mp3";
        if ("dhuhr".equals(key)) return "asset:imported/zohrsoon.mp3";
        if ("asr".equals(key)) return "asset:imported/asrsoon.mp3";
        if ("maghrib".equals(key)) return "asset:imported/maghribsoon.mp3";
        if ("isha".equals(key)) return "asset:imported/eshaasoon.mp3";
        return "asset:imported/fagrsoon.mp3";
    }

    private static String iqamaFallback() { return "asset:imported/e1_hosary.mp3"; }

    private static String iftarFallback(boolean iftar) {
        return iftar ? "asset:imported/madfa3.mp3" : "asset:imported/sayed_mekawy_5al_3wad.mp3";
    }

    private static String prayerKey(String prayer) {
        if ("الفجر".equals(prayer)) return "fajr";
        if ("الظهر".equals(prayer)) return "dhuhr";
        if ("العصر".equals(prayer)) return "asr";
        if ("المغرب".equals(prayer)) return "maghrib";
        if ("العشاء".equals(prayer)) return "isha";
        return "default";
    }

    private void showSimpleNotification(Context context, String title, String text) {
        Intent open = new Intent(context, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(context, (int)(System.currentTimeMillis()%10000), open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent stopIntent = new Intent(context, AdhanActionReceiver.class);
        stopIntent.setAction(AdhanService.ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getBroadcast(context, 998, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = notificationBuilder(context);
        b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title).setContentText(text).setAutoCancel(true).setContentIntent(pi)
                .setPriority(Notification.PRIORITY_MAX).setCategory(Notification.CATEGORY_ALARM);
        if (Build.VERSION.SDK_INT >= 16) {
            b.setStyle(new Notification.BigTextStyle().bigText(title + ". " + text));
            b.addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف الصوت", stopPi);
        }
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify((int) System.currentTimeMillis(), b.build());
    }

    private Notification.Builder notificationBuilder(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return new Notification.Builder(context, MuslimGiftApp.CHANNEL_PRAYER);
        }
        return new Notification.Builder(context);
    }
}
