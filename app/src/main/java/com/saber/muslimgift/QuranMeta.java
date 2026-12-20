package com.saber.muslimgift;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

public final class QuranMeta {
    private static JSONArray surahs;
    private static JSONArray pages;
    private static Map<Integer, JSONObject> ayahsByGlobal;

    public static JSONArray surahs(Context context) {
        if (surahs == null) surahs = readArray(context, "quran_surahs.json");
        return surahs;
    }

    public static JSONArray pages(Context context) {
        if (pages == null) pages = readArray(context, "quran_pages.json");
        return pages;
    }

    public static JSONObject surah(Context context, int number) {
        JSONArray array = surahs(context);
        int index = Math.max(1, Math.min(114, number)) - 1;
        if (array == null || index >= array.length()) return null;
        return array.optJSONObject(index);
    }

    public static JSONObject meta(Context context, int number) { return surah(context, number); }

    public static String surahName(Context context, int number) {
        JSONObject s = surah(context, number);
        if (s == null) return "سورة " + number;
        return displayName(s.optString("name", "سورة " + number));
    }

    public static int surahAyahCount(Context context, int number) {
        JSONObject s = surah(context, number);
        return s == null ? 1 : Math.max(1, s.optInt("ayahs", 1));
    }

    public static int surahFirstPage(Context context, int number) {
        JSONObject s = surah(context, number);
        return s == null ? 1 : Math.max(1, s.optInt("page", 1));
    }

    public static int surahLastPage(Context context, int number) {
        JSONObject s = surah(context, number);
        if (s != null && s.optInt("p2", 0) > 0) return s.optInt("p2");
        int first = surahFirstPage(context, number);
        if (number >= 114) return 604;
        int next = surahFirstPage(context, number + 1);
        if (next <= first) return first;
        return next - 1;
    }

    public static int surahJuzStart(Context context, int number) {
        JSONObject s = surah(context, number);
        return s == null ? 1 : Math.max(1, s.optInt("j1", 1));
    }

    public static int surahJuzEnd(Context context, int number) {
        JSONObject s = surah(context, number);
        return s == null ? 1 : Math.max(surahJuzStart(context, number), s.optInt("j2", 1));
    }

    public static int surahQuarterStart(Context context, int number) {
        JSONObject s = surah(context, number);
        return s == null ? 1 : Math.max(1, s.optInt("q1", 1));
    }

    public static int surahQuarterEnd(Context context, int number) {
        JSONObject s = surah(context, number);
        return s == null ? 1 : Math.max(surahQuarterStart(context, number), s.optInt("q2", 1));
    }

    public static int surahHizbStart(Context context, int number) { return hizbFromQuarter(surahQuarterStart(context, number)); }
    public static int surahHizbEnd(Context context, int number) { return hizbFromQuarter(surahQuarterEnd(context, number)); }

    public static int surahRevelationOrder(Context context, int number) {
        JSONObject s = surah(context, number);
        return s == null ? 0 : s.optInt("order", 0);
    }

    public static boolean isMeccan(Context context, int number) {
        JSONObject s = surah(context, number);
        return s == null || !"Medinan".equalsIgnoreCase(s.optString("type", ""));
    }

    public static String revelationLabel(Context context, int number) {
        return isMeccan(context, number) ? "مكية" : "مدنية";
    }

    public static String revelationPlace(Context context, int number) {
        return isMeccan(context, number) ? "مكة المكرمة" : "المدينة المنورة";
    }

    public static String revelationTime(Context context, int number) {
        return isMeccan(context, number) ? "قبل الهجرة النبوية" : "بعد الهجرة النبوية";
    }

    public static String surahIntro(Context context, int number) {
        JSONObject s = surah(context, number);
        return s == null ? "" : s.optString("intro", "");
    }

    public static String surahReason(Context context, int number) {
        JSONObject s = surah(context, number);
        return s == null ? "" : s.optString("reason", "");
    }

    public static String[] surahNames(Context context) {
        String[] names = new String[114];
        for (int i = 0; i < 114; i++) names[i] = (i + 1) + " - " + surahName(context, i + 1);
        return names;
    }

    public static String[] pageLabels(Context context, int surah) {
        int first = surahFirstPage(context, surah);
        int last = surahLastPage(context, surah);
        int count = Math.max(1, last - first + 1);
        String[] labels = new String[count];
        for (int i = 0; i < count; i++) labels[i] = "صفحة " + (first + i);
        return labels;
    }

    public static int pageAt(Context context, int surah, int index) {
        return surahFirstPage(context, surah) + Math.max(0, index);
    }

    public static JSONArray pageAyahs(Context context, int page) {
        JSONArray all = pages(context);
        if (all == null) return new JSONArray();
        int target = Math.max(1, Math.min(604, page));
        for (int i = 0; i < all.length(); i++) {
            JSONObject p = all.optJSONObject(i);
            if (p != null && p.optInt("page", 0) == target) {
                JSONArray ayahs = p.optJSONArray("ayahs");
                return ayahs == null ? new JSONArray() : ayahs;
            }
        }
        return new JSONArray();
    }

    public static JSONObject ayahByGlobal(Context context, int global) {
        if (ayahsByGlobal == null) {
            Map<Integer, JSONObject> map = new HashMap<>();
            JSONArray all = pages(context);
            for (int i = 0; all != null && i < all.length(); i++) {
                JSONObject page = all.optJSONObject(i);
                if (page == null) continue;
                JSONArray ayahs = page.optJSONArray("ayahs");
                for (int j = 0; ayahs != null && j < ayahs.length(); j++) {
                    JSONObject ayah = ayahs.optJSONObject(j);
                    if (ayah != null) map.put(ayah.optInt("g", 0), ayah);
                }
            }
            ayahsByGlobal = map;
        }
        return ayahsByGlobal.get(global);
    }

    public static String ayahLabel(Context context, JSONObject ayah) {
        if (ayah == null) return "آية 1";
        return "آية " + ayah.optInt("a", 1) + " من سورة " + surahName(context, ayah.optInt("s", 1));
    }

    public static String ayahLocationLine(Context context, JSONObject ayah) {
        if (ayah == null) return "";
        int surah = ayah.optInt("s", 1);
        int quarter = ayah.optInt("q", 1);
        return "السورة: " + surahName(context, surah)
                + "\nالصفحة: " + ayah.optInt("p", 1)
                + "\nالجزء: " + ayah.optInt("j", 1)
                + "\nالحزب: " + hizbFromQuarter(quarter)
                + "\nالربع: " + quarterInHizb(quarter)
                + "\nالمكية/المدنية: " + revelationLabel(context, surah)
                + "\nمكان النزول: " + revelationPlace(context, surah)
                + "\nوقت النزول: " + revelationTime(context, surah)
                + "\nترتيب نزول السورة: " + surahRevelationOrder(context, surah);
    }

    public static int hizbFromQuarter(int quarter) {
        return (Math.max(1, quarter) + 7) / 8;
    }

    public static int quarterInHizb(int quarter) {
        int q = Math.max(1, quarter);
        return ((q - 1) % 8) + 1;
    }

    public static String displayName(String name) {
        if (name == null) return "";
        String result = name.replaceFirst("^سُورَةُ\\s*", "");
        result = result.replaceFirst("^سورة\\s*", "");
        return result.trim().isEmpty() ? name : result;
    }

    private static JSONArray readArray(Context context, String file) {
        InputStream stream = null;
        try {
            stream = context.getAssets().open(file);
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            return new JSONArray(sb.toString());
        } catch (Exception ignored) {
            return new JSONArray();
        } finally {
            if (stream != null) {
                try { stream.close(); } catch (Exception ignored) {}
            }
        }
    }
}
