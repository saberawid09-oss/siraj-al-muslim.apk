package com.saber.muslimgift;

import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

public class PrayerCalc {
    public static final int METHOD_UMM_AL_QURA = 0;
    public static final int METHOD_MWL = 1;
    public static final int METHOD_EGYPT = 2;
    public static final int METHOD_KARACHI = 3;
    public static final int METHOD_ISNA = 4;
    public static final int METHOD_MOONSIGHTING = 5;

    public static class Times {
        public double fajr, sunrise, dhuhr, asr, maghrib, isha;
    }

    public static String methodName(int m) {
        switch (m) {
            case METHOD_MWL: return "رابطة العالم الإسلامي";
            case METHOD_EGYPT: return "الهيئة المصرية العامة للمساحة";
            case METHOD_KARACHI: return "جامعة العلوم الإسلامية بكراتشي";
            case METHOD_ISNA: return "أمريكا الشمالية (ISNA)";
            case METHOD_MOONSIGHTING: return "لجنة رؤية الهلال";
            default: return "أم القرى (مكة المكرمة)";
        }
    }

    public static final int ASR_STANDARD = 1;
    public static final int ASR_HANAFI = 2;

    public static Times calculate(Calendar cal, double lat, double lon, double timezone, int method) {
        return calculate(cal, lat, lon, timezone, method, ASR_STANDARD);
    }

    public static Times calculate(Calendar cal, double lat, double lon, double timezone, int method, int asrMethod) {
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1;
        int day = cal.get(Calendar.DAY_OF_MONTH);
        double jd = julianDate(year, month, day);
        double d = jd - 2451545.0;

        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double L = fixAngle(q + 1.915 * sin(g) + 0.020 * sin(2 * g));
        double e = 23.439 - 0.00000036 * d;
        double RA = arctan2(cos(e) * sin(L), cos(L)) / 15.0;
        RA = fixHour(RA);
        double eqT = q / 15.0 - RA;
        double decl = arcsin(sin(e) * sin(L));

        double Dhuhr = 12 + timezone - lon / 15.0 - eqT;
        double SunAngle = 0.833;
        double Sunrise = Dhuhr - timeDiff(90 + SunAngle, lat, decl);
        double Sunset = Dhuhr + timeDiff(90 + SunAngle, lat, decl);

        double fajrAngle = 18.5;
        double ishaAngle = -1; // negative means minutes after maghrib
        double ishaMinutes = 90;
        switch (method) {
            case METHOD_MWL: fajrAngle = 18; ishaAngle = 17; break;
            case METHOD_EGYPT: fajrAngle = 19.5; ishaAngle = 17.5; break;
            case METHOD_KARACHI: fajrAngle = 18; ishaAngle = 18; break;
            case METHOD_ISNA: fajrAngle = 15; ishaAngle = 15; break;
            case METHOD_MOONSIGHTING: fajrAngle = 18; ishaAngle = 18; break;
            default: fajrAngle = 18.5; ishaAngle = -1; ishaMinutes = 90; break; // Umm Al-Qura
        }
        double Fajr = Dhuhr - timeDiff(90 + fajrAngle, lat, decl);
        double Asr = Dhuhr + asrTime(asrMethod == ASR_HANAFI ? 2 : 1, lat, decl);
        double Maghrib = Sunset;
        double Isha;
        if (ishaAngle < 0) {
            Isha = Maghrib + ishaMinutes / 60.0;
        } else {
            Isha = Dhuhr + timeDiff(90 + ishaAngle, lat, decl);
        }

        Times t = new Times();
        t.fajr = Fajr; t.sunrise = Sunrise; t.dhuhr = Dhuhr; t.asr = Asr; t.maghrib = Maghrib; t.isha = Isha;
        return t;
    }

    public static Times calculate(Calendar cal, double lat, double lon, double timezone) {
        return calculate(cal, lat, lon, timezone, METHOD_UMM_AL_QURA);
    }

    public static String formatTime(double time) {
        double t = fixHour(time + 0.5 / 60.0);
        int h = (int) Math.floor(t);
        int m = (int) Math.floor((t - h) * 60);
        return String.format("%02d:%02d", h, m);
    }

    public static double getTimeZoneHours() {
        TimeZone tz = TimeZone.getDefault();
        return tz.getOffset(new Date().getTime()) / 3600000.0;
    }

    public static Calendar timeToCalendar(Calendar base, double time) {
        double rounded = time + 0.5 / 60.0;
        double t = fixHour(rounded);
        int h = (int) Math.floor(t);
        int m = (int) Math.floor((t - h) * 60);
        Calendar c = (Calendar) base.clone();
        int dayShift = (int) Math.floor(rounded / 24.0);
        if (dayShift != 0) c.add(Calendar.DAY_OF_MONTH, dayShift);
        c.set(Calendar.HOUR_OF_DAY, h);
        c.set(Calendar.MINUTE, m);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    private static double asrTime(int factor, double lat, double decl) {
        // altitude of sun at Asr: A = arccot(factor + tan(|lat-decl|))
        double A = arccot(factor + tan(Math.abs(lat - decl)));
        return timeDiff(90.0 - A, lat, decl);
    }

    private static double timeDiff(double angle, double lat, double decl) {
        double v = (cos(angle) - sin(decl) * sin(lat)) / (cos(decl) * cos(lat));
        v = Math.max(-1, Math.min(1, v));
        return arccos(v) / 15.0;
    }

    private static double julianDate(int year, int month, int day) {
        if (month <= 2) { year -= 1; month += 12; }
        double A = Math.floor(year / 100.0);
        double B = 2 - A + Math.floor(A / 4.0);
        return Math.floor(365.25 * (year + 4716)) + Math.floor(30.6001 * (month + 1)) + day + B - 1524.5;
    }

    private static double fixAngle(double a) { a = a - 360.0 * Math.floor(a / 360.0); return a < 0 ? a + 360 : a; }
    private static double fixHour(double a) { a = a - 24.0 * Math.floor(a / 24.0); return a < 0 ? a + 24 : a; }
    private static double d2r(double d) { return d * Math.PI / 180.0; }
    private static double r2d(double r) { return r * 180.0 / Math.PI; }
    private static double sin(double d) { return Math.sin(d2r(d)); }
    private static double cos(double d) { return Math.cos(d2r(d)); }
    private static double tan(double d) { return Math.tan(d2r(d)); }
    private static double arcsin(double x) { return r2d(Math.asin(x)); }
    private static double arccos(double x) { return r2d(Math.acos(x)); }
    private static double arctan2(double y, double x) { return r2d(Math.atan2(y, x)); }
    private static double arccot(double x) { return r2d(Math.atan2(1.0, x)); }
}
