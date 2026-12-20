package com.saber.muslimgift;

import android.app.Application;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.os.Build;

public class MuslimGiftApp extends Application {
    public static final String CHANNEL_PRAYER = "prayer_channel";
    public static final String CHANNEL_MINI_STATUS = "mini_status_channel_v2";

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        try {
            MiniStatusScheduler.schedule(this);
            MiniStatusNotification.start(this);
        } catch (Exception ignored) {
        }
        applyDefaultMuezzinScheme();
        AutoLocationScheduler.ensureScheduled(this);
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                registerReceiver(new AutoLocationReceiver(), new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
            } catch (Exception ignored) {
            }
        }
    }

    private void applyDefaultMuezzinScheme() {
        Prefs prefs = new Prefs(this);
        int v = prefs.getInt("default_muezzin_scheme_version", 0);
        String abdul = "asset:adhan_abdulmajid_1.mp3";
        String misharyFajr = "asset:adhan_fajr_mishary.mp3";
        if (v < 3) {
            prefs.putString("muezzin_name", "أذان مكة المكرمة");
            prefs.putString("muezzin_url", "asset:adhan_makkah.m4a");
            prefs.putInt("muezzin_index", 0);
            prefs.putBoolean("muezzin_random", false);
            prefs.putString("prayer_sound_fajr", misharyFajr);
            prefs.putString("prayer_sound_name_fajr", "مشاري راشد العفاسي - أذان الفجر");
            String[] keys = {"fajr2", "dhuhr", "asr", "maghrib", "isha"};
            for (String key : keys) {
                prefs.putString("prayer_sound_" + key, abdul);
                prefs.putString("prayer_sound_name_" + key, "أذان مكة المكرمة");
            }
            prefs.putString("fajr_second_sound", "asset:adhan_makkah.m4a");
        }
        if (v < 4) {
            prefs.putBoolean("fajr_second_enabled", true);
            if (prefs.getInt("fajr_second_offset", 0) <= 0) prefs.putInt("fajr_second_offset", 10);
            if (prefs.getString("fajr_second_sound", "").trim().isEmpty()) prefs.putString("fajr_second_sound", "asset:adhan_makkah.m4a");
            prefs.putBoolean("pre_alert_enabled", true);
            if (prefs.getInt("pre_alert_minutes", 0) <= 0) prefs.putInt("pre_alert_minutes", 5);
        }
        if (v < 5) {
            prefs.putBoolean("pre_alert_enabled", true);
            if (prefs.getInt("pre_alert_minutes", 0) <= 0) prefs.putInt("pre_alert_minutes", 5);
            prefs.putBoolean("after_adhan_dua_enabled", true);
            if (prefs.getString("after_adhan_dua", "").trim().isEmpty()) prefs.putString("after_adhan_dua", "https://archive.org/download/doaa-old/doaa-after-azan.mp3");
            String preSound = prefs.getString("pre_alert_sound", "");
            if (preSound.trim().isEmpty() || "tts:pre:".equals(preSound.trim())) prefs.putString("pre_alert_sound", "https://www.islamcan.com/audio/adhan/azan2.mp3");
            prefs.putBoolean("adhan_enabled", true);
        }
        if (v < 6) {
            // Use real audio for pre-alert and after-adhan by default (downloadable from library)
            prefs.putString("pre_alert_sound", "https://www.islamcan.com/audio/adhan/azan2.mp3");
            prefs.putString("after_adhan_dua", "https://archive.org/download/doaa-old/doaa-after-azan.mp3");
            prefs.putString("takbeer_sound_eid_takbeer", "https://archive.org/download/Album_Eid_Takbeer/1-Eid_Takbeer.mp3");
            prefs.putString("takbeer_sound_dhh_takbeer", "https://archive.org/download/Album_Eid_Takbeer/2-Eid_Takbeer.mp3");
            prefs.putString("takbeer_sound_dhh_takbeer_restricted", "https://archive.org/download/Album_Eid_Takbeer/11-Eid_Takbeer.mp3");
            prefs.putString("ramadan_iftar_sound", "https://archive.org/download/10049_www.qurani.info/10049_www.qurani.info.mp3");
            prefs.putString("ramadan_suhoor_sound", "https://archive.org/download/almesaharaty_bokra_mp3/almesaharaty_bokra.mp3");
        }
        if (v < 7) {
            // Bundled offline defaults (real sounds)
            prefs.putString("pre_alert_sound", "asset:pre_alert_default.mp3");
            prefs.putString("pre_alert_sound_name", "تنبيه اقتراب الصلاة");
            prefs.putString("after_adhan_dua", "asset:dua_after_adhan.mp3");
            prefs.putString("after_adhan_dua_name", "دعاء بعد الأذان");
            prefs.putString("takbeer_sound_eid_takbeer", "asset:takbeer_eid_fitr.mp3");
            prefs.putString("takbeer_sound_dhh_takbeer", "asset:takbeer_dhul_hijjah.mp3");
            prefs.putString("takbeer_sound_dhh_takbeer_restricted", "asset:takbeer_tashreeq.mp3");
            prefs.putString("takbeer_sound_default", "asset:takbeer_eid_adha.mp3");
            prefs.putString("takbeer_sound", "asset:takbeer_eid_fitr.mp3");
            prefs.putString("ramadan_iftar_sound", "asset:iftar_cannon.mp3");
            prefs.putString("ramadan_suhoor_sound", "asset:suhoor_mesaharaty.mp3");
            // Correct gap between first and second fajr adhan (20 minutes default)
            prefs.putBoolean("fajr_second_enabled", true);
            prefs.putInt("fajr_second_offset", 20);
            if (prefs.getString("fajr_second_sound", "").trim().isEmpty()) prefs.putString("fajr_second_sound", "asset:adhan_fajr_mishary.mp3");
        }
        if (v < 7) {
            prefs.putInt("default_muezzin_scheme_version", 7);
            final android.content.Context app = this;
            new Thread(() -> { try { PrayerScheduler.scheduleAll(app); } catch (Exception ignored) {} }).start();
        }
        if (v < 8) {
            // Fix Hijri date default: previous builds used +1 day by default.
            if (prefs.getInt("hijri_offset_days", 0) == 1) prefs.putInt("hijri_offset_days", 0);
            prefs.putInt("default_muezzin_scheme_version", 8);
        }
        if (v < 9) {
            // Force all real MP3 defaults; remove any TTS values saved by older builds.
            String[] keys = {"pre_alert_sound", "after_adhan_dua", "takbeer_sound", "takbeer_sound_default",
                    "takbeer_sound_eid_takbeer", "takbeer_sound_dhh_takbeer", "takbeer_sound_dhh_takbeer_restricted",
                    "ramadan_iftar_sound", "ramadan_suhoor_sound", "intro_sound"};
            for (String k : keys) {
                String val = prefs.getString(k, "");
                if (val == null || val.trim().isEmpty() || val.startsWith("tts:")) prefs.putString(k, "");
            }
            if (isBlank(prefs.getString("pre_alert_sound", ""))) prefs.putString("pre_alert_sound", "asset:adhan_alert_default.mp3");
            if (isBlank(prefs.getString("pre_alert_fajr", ""))) prefs.putString("pre_alert_fajr", "asset:pre_alert_fajr.mp3");
            if (isBlank(prefs.getString("pre_alert_dhuhr", ""))) prefs.putString("pre_alert_dhuhr", "asset:pre_alert_dhuhr.mp3");
            if (isBlank(prefs.getString("pre_alert_asr", ""))) prefs.putString("pre_alert_asr", "asset:pre_alert_asr.mp3");
            if (isBlank(prefs.getString("pre_alert_maghrib", ""))) prefs.putString("pre_alert_maghrib", "asset:pre_alert_maghrib.mp3");
            if (isBlank(prefs.getString("pre_alert_isha", ""))) prefs.putString("pre_alert_isha", "asset:pre_alert_isha.mp3");
            if (prefs.getInt("pre_alert_minutes", 0) == 5) prefs.putInt("pre_alert_minutes", 10);
            if (!prefs.contains("dhikr_notifications_enabled")) prefs.putBoolean("dhikr_notifications_enabled", true);
            if (!prefs.contains("stop_by_flip")) prefs.putBoolean("stop_by_flip", true);
            if (!prefs.contains("stop_by_volume")) prefs.putBoolean("stop_by_volume", true);
            if (!prefs.contains("stop_by_buttons")) prefs.putBoolean("stop_by_buttons", true);
            if (!prefs.contains("stop_by_biometric")) prefs.putBoolean("stop_by_biometric", true);
            if (!prefs.contains("charity_notifications_enabled")) prefs.putBoolean("charity_notifications_enabled", true);
            if (!prefs.contains("friday_notifications_enabled")) prefs.putBoolean("friday_notifications_enabled", true);
            if (isBlank(prefs.getString("after_adhan_dua", ""))) prefs.putString("after_adhan_dua", "asset:dua_after_adhan.mp3");
            if (isBlank(prefs.getString("takbeer_sound", ""))) prefs.putString("takbeer_sound", "asset:takbeer_eid_fitr.mp3");
            if (isBlank(prefs.getString("takbeer_sound_default", ""))) prefs.putString("takbeer_sound_default", "asset:takbeer_eid_adha.mp3");
            if (isBlank(prefs.getString("takbeer_sound_eid_takbeer", ""))) prefs.putString("takbeer_sound_eid_takbeer", "asset:takbeer_eid_fitr.mp3");
            if (isBlank(prefs.getString("takbeer_sound_dhh_takbeer", ""))) prefs.putString("takbeer_sound_dhh_takbeer", "asset:takbeer_dhul_hijjah.mp3");
            if (isBlank(prefs.getString("takbeer_sound_dhh_takbeer_restricted", ""))) prefs.putString("takbeer_sound_dhh_takbeer_restricted", "asset:takbeer_tashreeq.mp3");
            if (isBlank(prefs.getString("ramadan_iftar_sound", ""))) prefs.putString("ramadan_iftar_sound", "asset:iftar_cannon.mp3");
            if (isBlank(prefs.getString("ramadan_suhoor_sound", ""))) prefs.putString("ramadan_suhoor_sound", "asset:suhoor_mesaharaty.mp3");
            prefs.putInt("default_muezzin_scheme_version", 9);
        }
        if (v < 10) {
            prefs.putString("pre_alert_sound", "asset:adhan_alert_default.mp3");
            prefs.putString("pre_alert_fajr", "asset:pre_alert_fajr.mp3");
            prefs.putString("pre_alert_dhuhr", "asset:pre_alert_dhuhr.mp3");
            prefs.putString("pre_alert_asr", "asset:pre_alert_asr.mp3");
            prefs.putString("pre_alert_maghrib", "asset:pre_alert_maghrib.mp3");
            prefs.putString("pre_alert_isha", "asset:pre_alert_isha.mp3");
            String[] iqamaKeys = {"iqama_sound", "iqama_1", "iqama_2", "iqama_3"};
            for (String key : iqamaKeys) {
                String value = prefs.getString(key, "");
                if (value != null && value.endsWith(".wav")) prefs.putString(key, value.substring(0, value.length() - 4) + ".mp3");
            }
            prefs.putString("pre_alert_sound_name", "اقتربت الصلاة");
            prefs.putInt("default_muezzin_scheme_version", 10);
        }
        if (v < 11) {
            prefs.putString("pre_alert_sound", "asset:imported/fagrsoon.mp3");
            prefs.putString("pre_alert_sound_name", "اقتربت الصلاة");
            prefs.putString("pre_alert_fajr", "asset:imported/fagrsoon.mp3");
            prefs.putString("pre_alert_dhuhr", "asset:imported/zohrsoon.mp3");
            prefs.putString("pre_alert_asr", "asset:imported/asrsoon.mp3");
            prefs.putString("pre_alert_maghrib", "asset:imported/maghribsoon.mp3");
            prefs.putString("pre_alert_isha", "asset:imported/eshaasoon.mp3");
            prefs.putString("iqama_sound", "asset:imported/e1_hosary.mp3");
            prefs.putString("iqama_sound_name", "إقامة");
            prefs.putString("ramadan_iftar_sound", "asset:imported/madfa3.mp3");
            prefs.putString("iftar_alert_sound", "asset:imported/madfa3.mp3");
            prefs.putString("iftar_alert_name", "مدفع الإفطار");
            prefs.putString("ramadan_suhoor_sound", "asset:imported/sayed_mekawy_5al_3wad.mp3");
            prefs.putString("suhoor_alert_sound", "asset:imported/sayed_mekawy_5al_3wad.mp3");
            prefs.putString("suhoor_alert_name", "المسحراتي");
            prefs.putString("sunrise_sound", "asset:imported/deek.mp3");
            prefs.putString("sunrise_sound_name", "صوت ديك الشروق");
            prefs.putString("after_adhan_dua", "asset:imported/after_azan_short.mp3");
            prefs.putString("after_adhan_dua_name", "دعاء بعد الأذان");
            prefs.putInt("default_muezzin_scheme_version", 11);
        }
        if (v < 12) {
            String iq = prefs.getString("iqama_sound", "");
            if (isBlank(iq) || iq.contains("after_azan_short") || iq.contains("after_azan_shaarawy")) {
                prefs.putString("iqama_sound", "asset:imported/e1_hosary.mp3");
                prefs.putString("iqama_sound_name", "إقامة");
            }
            String dua = prefs.getString("after_adhan_dua", "");
            if (isBlank(dua) || "asset:dua_after_adhan.mp3".equals(dua)) {
                prefs.putString("after_adhan_dua", "asset:imported/after_azan_short.mp3");
                prefs.putString("after_adhan_dua_name", "دعاء بعد الأذان");
            }
            prefs.putInt("default_muezzin_scheme_version", 12);
        }

        if (v < 13) {
            if (!prefs.contains("friday_first_adhan_enabled")) prefs.putBoolean("friday_first_adhan_enabled", false);
            if (prefs.getInt("friday_first_adhan_minutes", 0) <= 0) prefs.putInt("friday_first_adhan_minutes", 35);
            if (isBlank(prefs.getString("friday_first_adhan_sound", ""))) prefs.putString("friday_first_adhan_sound", "asset:adhan_mishary.mp3");
            // أذان الفجر الأول: مشاري
            if (isBlank(prefs.getString("prayer_sound_fajr", ""))) {
                prefs.putString("prayer_sound_fajr", "asset:adhan_fajr_mishary.mp3");
            }
            if (!prefs.contains("ramadan_random_quran_enabled")) prefs.putBoolean("ramadan_random_quran_enabled", false);
            prefs.putInt("default_muezzin_scheme_version", 13);
        }
        if (v < 14) {
            // زيادة الفرق بين الأذان الأول والثاني للفجر
            int gap = prefs.getInt("fajr_second_offset", 20);
            if (gap < 30) prefs.putInt("fajr_second_offset", 30);
            prefs.putBoolean("fajr_second_enabled", true);
            if (isBlank(prefs.getString("prayer_sound_fajr", ""))) prefs.putString("prayer_sound_fajr", "asset:adhan_fajr_mishary.mp3");
            prefs.putInt("default_muezzin_scheme_version", 14);
        }
        if (v < 15) {
            int gap = prefs.getInt("fajr_second_offset", 20);
            if (gap < 30) prefs.putInt("fajr_second_offset", 30);
            double lat = Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(21.4225)));
            double lon = Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(39.8262)));
            if (!prefs.getBoolean("override_location", false)) prefs.putInt("city_index", CityIndex.nearest(lat, lon));
            prefs.putInt("default_muezzin_scheme_version", 15);
            final android.content.Context app = this;
            new Thread(() -> { try { PrayerScheduler.scheduleAll(app); } catch (Exception ignored) {} }).start();
        }
    }

    private static boolean isBlank(String v) {
        return v == null || v.trim().isEmpty() || v.startsWith("tts:");
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_PRAYER,
                    "تنبيهات الصلاة",
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("تنبيهات مواقيت الصلاة والأذان");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
            NotificationChannel zChannel = new NotificationChannel(
                    "dhikr_channel", "الأذكار والصلاة على النبي", NotificationManager.IMPORTANCE_LOW);
            zChannel.setDescription("عروض الأذكار والصلاة على النبي في الإشعارات");
            if (manager != null) manager.createNotificationChannel(zChannel);
            NotificationChannel miniChannel = new NotificationChannel(
                    CHANNEL_MINI_STATUS, "لوحة سراج المسلم", NotificationManager.IMPORTANCE_DEFAULT);
            miniChannel.setDescription("التاريخ والوقت والمتبقي على الصلاة والمواسم والموقع في الإشعارات وشاشة القفل");
            if (Build.VERSION.SDK_INT >= 21) miniChannel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            if (manager != null) manager.createNotificationChannel(miniChannel);
        }
    }
}
