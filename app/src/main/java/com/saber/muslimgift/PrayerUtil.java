package com.saber.muslimgift;

import android.content.Context;

public final class PrayerUtil {
    private PrayerUtil() {}

    public static final int FAJR_SECOND_DEFAULT_GAP = 30;
    public static final int FAJR_SECOND_MIN_GAP = 20;

    public static int fajrSecondGap(Context ctx) {
        int gap = new Prefs(ctx).getInt("fajr_second_offset", FAJR_SECOND_DEFAULT_GAP);
        if (gap < FAJR_SECOND_MIN_GAP) gap = FAJR_SECOND_DEFAULT_GAP;
        return gap;
    }

    public static int fajrIshaMethod(Context ctx) {
        Prefs p = new Prefs(ctx);
        int method = p.getInt("calc_method", PrayerCalc.METHOD_UMM_AL_QURA);
        if (p.getBoolean("override_calc_method", false)) return method;
        String cc = p.getString("auto_location_country_code", "");
        String country = p.getString("auto_location_country", "");
        String city = p.getString("city_name", "") + " " + p.getString("location_detail", "");
        String info = (country + " " + city).toLowerCase(java.util.Locale.US);
        if ("YE".equalsIgnoreCase(cc.trim()) || info.contains("اليمن") || info.contains("yemen")) {
            return PrayerCalc.METHOD_MWL;
        }
        return method;
    }

    public static double timezoneHours(Context ctx) {
        Prefs prefs = new Prefs(ctx);
        int minutes = prefs.getInt("timezone_offset_minutes", -999);
        double hours;
        if (minutes == -999) {
            hours = PrayerCalc.getTimeZoneHours();
        } else {
            hours = minutes / 60.0;
        }
        if (prefs.getBoolean("summer_time_enabled", false)) hours += 1.0;
        return hours;
    }

    public static String[] prayerKeys() {
        return new String[]{"fajr", "dhuhr", "asr", "maghrib", "isha"};
    }

    public static String[] prayerNames() {
        return new String[]{"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
    }

    public static int offsetFor(Context ctx, String key) {
        return new Prefs(ctx).getInt("prayer_offset_" + key, 0);
    }

    public static boolean enabledFor(Context ctx, String key) {
        return new Prefs(ctx).getBoolean("prayer_enabled_" + key, true);
    }

    public static int asrMethod(Context ctx) {
        int v = new Prefs(ctx).getInt("asr_method", PrayerCalc.ASR_STANDARD);
        return v == PrayerCalc.ASR_HANAFI ? PrayerCalc.ASR_HANAFI : PrayerCalc.ASR_STANDARD;
    }

    public static String asrMethodName(int v) {
        return v == PrayerCalc.ASR_HANAFI ? "حنفي" : "شافعي + مالكي + حنبلي";
    }

    public static String soundFor(Context ctx, String key) {
        Prefs prefs = new Prefs(ctx);
        String custom = prefs.getString("prayer_sound_" + key, "");
        if (custom != null && !custom.trim().isEmpty()) return custom;
        if (prefs.getBoolean("muezzin_random", false)) {
            String[] urls = SoundCatalog.MUEZZIN_URLS;
            if (urls.length > 0) return urls[(int) (Math.random() * urls.length)];
        }
        return prefs.getString("muezzin_url", "asset:adhan_abdulmajid_1.mp3");
    }
}
