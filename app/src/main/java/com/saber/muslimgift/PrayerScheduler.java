package com.saber.muslimgift;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

public final class PrayerScheduler {
    private static final String[] KEYS = PrayerUtil.prayerKeys();
    private static final String[] NAMES = PrayerUtil.prayerNames();

    private PrayerScheduler() {}

    public static void scheduleAll(Context ctx) {
        cancelAll(ctx);
        Prefs prefs = new Prefs(ctx);
        double lat = Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(21.4225)));
        double lon = Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(39.8262)));
        int method = prefs.getInt("calc_method", PrayerCalc.METHOD_UMM_AL_QURA);
        int asrMethod = PrayerUtil.asrMethod(ctx);
        double tz = PrayerUtil.timezoneHours(ctx);
        long now = System.currentTimeMillis();
        for (int dayOffset = 0; dayOffset <= 1; dayOffset++) {
            Calendar day = Calendar.getInstance();
            day.add(Calendar.DAY_OF_MONTH, dayOffset);
            PrayerCalc.Times t = PrayerTimesRepository.getTimes(ctx, day);
            if (prefs.getBoolean("sunrise_enabled", false)) {
                Calendar at = PrayerCalc.timeToCalendar(day, t.sunrise);
                if (at.getTimeInMillis() > now) {
                    String sunriseSound = prefs.getString("sunrise_sound", "");
                    if (sunriseSound == null || sunriseSound.trim().isEmpty()) sunriseSound = "asset:imported/deek.mp3";
                    scheduleAt(ctx, at.getTimeInMillis(), dayOffset * 100 + 90, "الشروق", sunriseSound, null, false);
                }
            }
            double[] values = {t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha};
            for (int i = 0; i < KEYS.length; i++) {
                String key = KEYS[i];
                if (!PrayerUtil.enabledFor(ctx, key)) continue;
                int requestBase = dayOffset * 100 + i * 10;
                Calendar at = PrayerCalc.timeToCalendar(day, values[i]);
                at.add(Calendar.MINUTE, PrayerUtil.offsetFor(ctx, key));

                boolean fajrTwo = "fajr".equals(key) && prefs.getBoolean("fajr_second_enabled", true);
                int fajrGap = PrayerUtil.fajrSecondGap(ctx);

                if (fajrTwo) {
                    // الأذان الأول (قبل الفجر) للسحور/التنبيه المبكر
                    Calendar first = (Calendar) at.clone();
                    first.add(Calendar.MINUTE, -fajrGap);
                    if (first.getTimeInMillis() > now) {
                        String firstSound = prefs.getString("prayer_sound_fajr", prefs.getString("muezzin_url", "asset:adhan_makkah.m4a"));
                        if (firstSound == null || firstSound.trim().isEmpty()) firstSound = "asset:adhan_fajr_mishary.mp3";
                        scheduleAt(ctx, first.getTimeInMillis(), requestBase + 2, NAMES[i], firstSound, "fajr_first", false);
                    }
                    // الأذان الثاني (وقت الفجر الفعلي)
                    if (at.getTimeInMillis() > now) {
                        String secondSound = prefs.getString("fajr_second_sound", "");
                        if (secondSound == null || secondSound.trim().isEmpty()) secondSound = prefs.getString("muezzin_url", "asset:adhan_makkah.m4a");
                        scheduleAt(ctx, at.getTimeInMillis(), requestBase + 1, NAMES[i], secondSound, null, true);
                    }
                } else {
                    if (at.getTimeInMillis() > now) {
                        scheduleAt(ctx, at.getTimeInMillis(), requestBase + 1, NAMES[i], PrayerUtil.soundFor(ctx, key), null, false);
                    }
                }

                if (prefs.getBoolean("pre_alert_enabled", true)) {
                    int preMinutes = Math.max(1, prefs.getInt("pre_alert_minutes", 10));
                    Calendar preBase = (Calendar) at.clone(); // before actual prayer time (second fajr)
                    preBase.add(Calendar.MINUTE, -preMinutes);
                    if (preBase.getTimeInMillis() > now) {
                        String preSound = prefs.getString("pre_alert_" + key, "");
                        if (preSound == null || preSound.trim().isEmpty() || preSound.startsWith("tts:")) preSound = prefs.getString("pre_alert_sound", "");
                        if (preSound == null || preSound.trim().isEmpty() || preSound.startsWith("tts:")) preSound = "asset:pre_alert_" + key + ".mp3";
                        scheduleAt(ctx, preBase.getTimeInMillis(), requestBase + 7, NAMES[i], preSound, "pre_alert", false);
                    }
                }
                if ("dhuhr".equals(key) && day.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY && prefs.getBoolean("friday_first_adhan_enabled", false)) {
                    Calendar first = (Calendar) at.clone();
                    int off = prefs.getInt("friday_first_adhan_minutes", 35);
                    if (off < 5) off = 35;
                    first.add(Calendar.MINUTE, -off);
                    if (first.getTimeInMillis() > now) {
                        String sound = prefs.getString("friday_first_adhan_sound", "asset:adhan_mishary.mp3");
                        if (sound == null || sound.trim().isEmpty()) sound = "asset:adhan_mishary.mp3";
                        scheduleAt(ctx, first.getTimeInMillis(), requestBase + 5, "الجمعة", sound, "friday_first", false);
                    }
                }
                if ("fajr".equals(key) && prefs.getBoolean("ramadan_suhoor_alert", false)) {
                    Calendar suhoor = (Calendar) at.clone();
                    suhoor.add(Calendar.MINUTE, -Math.max(10, prefs.getInt("ramadan_suhoor_minutes", 30)));
                    if (suhoor.getTimeInMillis() > now) {
                        String suhoorSound = prefs.getString("suhoor_alert_sound", "");
                        if (suhoorSound == null || suhoorSound.trim().isEmpty()) suhoorSound = prefs.getString("ramadan_suhoor_sound", "");
                        if (suhoorSound == null || suhoorSound.trim().isEmpty()) suhoorSound = "asset:suhoor_mesaharaty.mp3";
                        scheduleAt(ctx, suhoor.getTimeInMillis(), requestBase + 3, "السحور", suhoorSound, "ramadan_suhoor", false);
                    }
                }
                if ("maghrib".equals(key) && prefs.getBoolean("ramadan_iftar_alert", false)) {
                    Calendar iftar = (Calendar) at.clone();
                    iftar.add(Calendar.SECOND, -10);
                    if (iftar.getTimeInMillis() > now) {
                        String iftarSound = prefs.getString("iftar_alert_sound", "");
                        if (iftarSound == null || iftarSound.trim().isEmpty()) iftarSound = prefs.getString("ramadan_iftar_sound", "");
                        if (iftarSound == null || iftarSound.trim().isEmpty()) iftarSound = "asset:iftar_cannon.mp3";
                        scheduleAt(ctx, iftar.getTimeInMillis(), requestBase + 4, "الإفطار", iftarSound, "ramadan_iftar", false);
                    }
                }
            }
        }
    }

    private static void scheduleAt(Context ctx, long when, int requestCode, String prayer, String sound, String action, boolean secondFajr) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, PrayerAlarmReceiver.class);
        i.putExtra("prayer_name", prayer);
        i.putExtra("sound_url", sound);
        i.putExtra("second_fajr", secondFajr);
        if (action != null) i.putExtra("action", action);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, requestCode, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
            else am.set(AlarmManager.RTC_WAKEUP, when, pi);
        } catch (Exception ignored) {
            am.set(AlarmManager.RTC_WAKEUP, when, pi);
        }
    }

    public static void cancelAll(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int dayOffset = 0; dayOffset <= 1; dayOffset++) {
            for (int i = 0; i < KEYS.length; i++) {
                int base = dayOffset * 100 + i * 10;
                for (int variant : new int[]{1, 2, 3, 4, 7, 90}) {
                    Intent i2 = new Intent(ctx, PrayerAlarmReceiver.class);
                    PendingIntent pi = PendingIntent.getBroadcast(ctx, base + variant, i2, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                    am.cancel(pi);
                }
            }
        }
    }
}
