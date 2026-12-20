package com.saber.muslimgift;

public final class CityIndex {
    private CityIndex() {}

    public static final String[] NAMES = {
            "مكة المكرمة", "المدينة المنورة", "الرياض", "جدة", "الدمام", "أبها",
            "صنعاء", "عدن", "تعز", "إب", "الحديدة", "المكلا", "ذمار", "لحج", "لحج - تبن (الوهط)", "الضالع", "زبيد", "سيئون",
            "القاهرة", "الإسكندرية", "دبي", "أبوظبي", "القدس", "عمّان", "بغداد", "الخرطوم", "الدار البيضاء",
            "إسطنبول", "جاكرتا", "كوالالمبور", "لندن", "باريس", "برلين", "نيويورك"
    };

    public static final double[][] COORDS = {
            {21.4225, 39.8262}, {24.4672, 39.6111}, {24.7136, 46.6753}, {21.4858, 39.1925}, {26.4207, 50.0888}, {18.2164, 42.5053},
            {15.3694, 44.1910}, {12.7855, 45.0187}, {13.5795, 44.0209}, {14.1447, 44.1800}, {14.7979, 42.9545}, {14.5404, 49.1272}, {14.5425, 44.4051}, {13.0582, 44.8838}, {13.0582, 44.8838}, {13.6957, 44.7314}, {14.1951, 43.3152}, {15.9540, 48.7873},
            {30.0444, 31.2357}, {31.2001, 29.9187}, {25.2048, 55.2708}, {24.4539, 54.3773}, {31.7683, 35.2137},
            {31.9454, 35.9284}, {33.3152, 44.3661}, {15.5007, 32.5599}, {33.5731, -7.5898},
            {41.0082, 28.9784}, {-6.2088, 106.8456}, {3.1390, 101.6869}, {51.5074, -0.1278}, {48.8566, 2.3522},
            {52.5200, 13.4050}, {40.7128, -74.0060}
    };

    public static int nearest(double lat, double lon) {
        int best = 0;
        double bestD = Double.MAX_VALUE;
        double scale = Math.cos(Math.toRadians(lat));
        for (int i = 0; i < COORDS.length; i++) {
            double dLat = lat - COORDS[i][0];
            double dLon = (lon - COORDS[i][1]) * scale;
            double d = dLat * dLat + dLon * dLon;
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    public static int indexOfName(String name) {
        if (name == null) return -1;
        String t = name.trim();
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i].equals(t) || t.contains(NAMES[i])) return i;
        }
        return -1;
    }
}
