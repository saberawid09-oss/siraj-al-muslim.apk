package com.saber.muslimgift;

import java.util.Calendar;

public class HijriUtils {
    private static final String[] HIJRI_MONTHS = {
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    };
    private static final String[] GREGORIAN_MONTHS = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    };
    private static final String[] WEEKDAYS = {
            "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    };

    public static int[] gregorianToHijri(int gy, int gm, int gd) {
        return gregorianToHijri(gy, gm, gd, 0);
    }

    // Civil/Tabular Kuwaiti algorithm - reliable for display
    public static int[] gregorianToHijri(int gy, int gm, int gd, int offsetDays) {
        long jd = gregorianToJulianDay(gy, gm, gd) + offsetDays;
        return hijriFromJulianDay(jd);
    }

    public static long gregorianToJulianDay(int gy, int gm, int gd) {
        int y = gy;
        int m = gm;
        if (m < 3) { y -= 1; m += 12; }
        int a = y / 100;
        int b = 2 - a + a / 4;
        return (long) (Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + gd + b - 1524);
    }

    public static int[] hijriFromJulianDay(long jd) {
        long l = jd - 1948440 + 10632;
        long n = (l - 1) / 10631;
        l = l - 10631 * n + 354;
        long j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238);
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29;
        int m = (int) ((24 * l) / 709);
        int d = (int) (l - (709L * m) / 24);
        int y = (int) (30 * n + j - 30);
        return new int[]{y, m, d};
    }

    public static String hijriDateString(Calendar cal) {
        return hijriDateString(cal, 0);
    }

    public static String hijriDateString(Calendar cal, int offsetDays) {
        int[] h = gregorianToHijri(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH), offsetDays);
        return h[2] + " " + HIJRI_MONTHS[h[1] - 1] + " " + h[0] + " هـ";
    }

    public static String fullHijriDate(Calendar cal, int offsetDays) {
        Calendar adjusted = (Calendar) cal.clone();
        adjusted.add(Calendar.DAY_OF_MONTH, offsetDays);
        int[] h = gregorianToHijri(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH), offsetDays);
        return weekdayName(adjusted) + " " + h[2] + " " + HIJRI_MONTHS[h[1] - 1] + " " + h[0] + " هـ";
    }

    public static String fullGregorianDate(Calendar cal) {
        return weekdayName(cal) + " " + cal.get(Calendar.DAY_OF_MONTH) + " "
                + GREGORIAN_MONTHS[cal.get(Calendar.MONTH)] + " " + cal.get(Calendar.YEAR) + " م";
    }

    private static String weekdayName(Calendar cal) {
        int day = cal.get(Calendar.DAY_OF_WEEK) - 1;
        if (day < 0 || day >= WEEKDAYS.length) return "";
        return WEEKDAYS[day];
    }

    public static String hijriDateString(int gy, int gm, int gd) {
        int[] h = gregorianToHijri(gy, gm, gd, 0);
        return h[2] + " " + HIJRI_MONTHS[h[1] - 1] + " " + h[0] + " هـ";
    }

    public static String hijriMonthName(int m) {
        if (m < 1 || m > 12) return "";
        return HIJRI_MONTHS[m - 1];
    }

    public static int[] getHijriToday() { return getHijriToday(0); }

    public static int[] getHijriToday(int offsetDays) {
        Calendar c = Calendar.getInstance();
        return gregorianToHijri(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), offsetDays);
    }

    public static int[] gregorianFromHijri(int hy, int hm, int hd) {
        long jd = julianDayFromHijri(hy, hm, hd);
        return gregorianFromJulianDay(jd);
    }

    public static long julianDayFromHijri(int hy, int hm, int hd) {
        // convert hijri to julian day using tabular algorithm inverse approximation
        long iy = hy;
        long im = hm;
        long id = hd;
        long jd = (long) Math.floor((11 * iy + 3) / 30.0) + 354L * iy + 30L * im - (long) Math.floor((im - 1) / 2.0) + id + 1948440 - 385;
        // refine by checking
        int[] check = hijriFromJulianDay(jd);
        long diff = dayNumberFromHijri(hy, hm, hd) - dayNumberFromHijri(check[0], check[1], check[2]);
        jd += diff;
        // refine again
        check = hijriFromJulianDay(jd);
        diff = dayNumberFromHijri(hy, hm, hd) - dayNumberFromHijri(check[0], check[1], check[2]);
        jd += diff;
        return jd;
    }

    public static int[] gregorianFromJulianDay(long jd) {
        long l = jd + 68569;
        long n = (4 * l) / 146097;
        l = l - (146097 * n + 3) / 4;
        long i = (4000 * (l + 1)) / 1461001;
        l = l - (1461 * i) / 4 + 31;
        long j = (80 * l) / 2447;
        int d = (int) (l - (2447 * j) / 80);
        l = j / 11;
        int m = (int) (j + 2 - 12 * l);
        int y = (int) (100 * (n - 49) + i + l);
        return new int[]{y, m, d};
    }

    public static long dayNumberFromHijri(int hy, int hm, int hd) {
        // tabular day count from epoch for comparison
        long days = 354L * hy + (long) Math.floor((3 + 11L * hy) / 30.0) + 30L * hm - (long) Math.floor((hm - 1) / 2.0) + hd;
        return days;
    }

    public static long dayNumber(int y, int m, int d) {
        long a = (14 - m) / 12;
        long yy = y + 4800 - a;
        long mm = m + 12 * a - 3;
        return d + (153 * mm + 2) / 5 + 365 * yy + yy / 4 - yy / 100 + yy / 400 - 32045;
    }
}
