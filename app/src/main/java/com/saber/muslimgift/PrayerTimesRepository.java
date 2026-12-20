package com.saber.muslimgift;

import android.content.Context;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Calendar;
import java.util.Locale;

public final class PrayerTimesRepository {
    private static JSONObject calendars;

    private PrayerTimesRepository() {}

    public static PrayerCalc.Times getTimes(Context ctx, Calendar cal) {
        Prefs prefs = new Prefs(ctx);
        double lat = Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(21.4225)));
        double lon = Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(39.8262)));
        int method = PrayerUtil.fajrIshaMethod(ctx);
        int asrMethod = PrayerUtil.asrMethod(ctx);
        double tz = PrayerUtil.timezoneHours(ctx);

        String city = prefs.getString("city_name", "");
        if (city == null) city = "";
        city = normalizeCity(city.trim());
        boolean yemen = isYemenCity(city) || isYemenCountry(prefs);
        if (yemen && !prefs.getBoolean("override_calc_method", false)) {
            method = PrayerCalc.METHOD_MWL; // matches Yemen/Lahj (e.g. Fajr 05:01, Isha 18:50)
        }

        PrayerCalc.Times calc = PrayerCalc.calculate(cal, lat, lon, tz, method, asrMethod);
        // Coordinate-based calculation is used for exact user location accuracy.
        // Bundled calendar is only a fallback when calculation inputs are missing.
        if (lat == 0.0 && lon == 0.0) {
            try {
                JSONObject root = load(ctx);
                JSONObject cityObj = root.optJSONObject(city);
                if (cityObj == null) {
                    int idx = prefs.getInt("city_index", 0);
                    if (idx >= 0 && idx < CityIndex.NAMES.length) cityObj = root.optJSONObject(CityIndex.NAMES[idx]);
                }
                if (cityObj != null) {
                    String y = String.valueOf(cal.get(Calendar.YEAR));
                    JSONObject yearObj = cityObj.optJSONObject(y);
                    if (yearObj != null) {
                        String m = String.format(Locale.US, "%02d", cal.get(Calendar.MONTH) + 1);
                        String d = String.format(Locale.US, "%02d", cal.get(Calendar.DAY_OF_MONTH));
                        JSONObject monthObj = yearObj.optJSONObject(m);
                        if (monthObj != null) {
                            org.json.JSONArray arr = monthObj.optJSONArray(d);
                            if (arr != null && arr.length() >= 5) {
                                calc.fajr = parseHHMM(arr.optString(0));
                                calc.dhuhr = parseHHMM(arr.optString(1));
                                calc.asr = parseHHMM(arr.optString(2));
                                calc.maghrib = parseHHMM(arr.optString(3));
                                calc.isha = parseHHMM(arr.optString(4));
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        return calc;
    }

    private static boolean isYemenCity(String city) {
        if (city == null) return false;
        for (String y : new String[]{"عدن","صنعاء","تعز","إب","الحديدة","المكلا","ذمار","لحج","لحج - تبن (الوهط)","الضالع","زبيد","سيئون"}) {
            if (y.equals(city)) return true;
        }
        return false;
    }

    private static boolean isYemenCountry(Prefs prefs) {
        String cc = prefs.getString("auto_location_country_code", "");
        String c = (prefs.getString("auto_location_country", "") + " " + prefs.getString("location_detail", "")).toLowerCase(Locale.US);
        return "YE".equalsIgnoreCase(cc.trim()) || c.contains("اليمن") || c.contains("yemen");
    }

    private static String normalizeCity(String city) {
        if (city == null) return "";
        // keep as-is; Yemen cities mapped to Aden calendar in bundled data
        return city;
    }

    private static double parseHHMM(String s) {
        try {
            String[] p = s.trim().split(":");
            int h = Integer.parseInt(p[0]);
            int m = Integer.parseInt(p[1]);
            return h + (m / 60.0);
        } catch (Exception e) {
            return 0;
        }
    }

    private static synchronized JSONObject load(Context ctx) {
        if (calendars != null) return calendars;
        try {
            InputStream is = ctx.getAssets().open("prayer_calendars.json");
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            calendars = new JSONObject(sb.toString());
        } catch (Exception e) {
            calendars = new JSONObject();
        }
        return calendars;
    }
}
