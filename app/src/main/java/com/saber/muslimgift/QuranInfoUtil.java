package com.saber.muslimgift;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public final class QuranInfoUtil {
    private static final String API = "https://api.alquran.cloud/v1/ayah/";
    public static final String CACHE_KEY = "quran_info_cache";

    public static final class Result {
        public final String tafsir;
        public final String irab;
        public final String reason;

        Result(String tafsir, String irab, String reason) {
            this.tafsir = tafsir;
            this.irab = irab;
            this.reason = reason;
        }
    }

    public interface Callback {
        void done(Result result);
    }

    private QuranInfoUtil() {}

    public static void load(Context context, Prefs prefs, int global, Callback callback) {
        Result cached = read(prefs, global);
        if (cached != null) {
            callback.done(cached);
            return;
        }
        final Handler ui = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            Result result = new Result("", "", "");
            try {
                String tafsir = fetch(global, "ar.muyassar");
                String baghawi = fetch(global, "ar.baghawi");
                result = new Result(clip(tafsir, 3000), clip(extractIrab(baghawi), 1600), clip(extractReason(baghawi), 1200));
                save(prefs, global, result);
            } catch (Exception ignored) {}
            final Result finalResult = result;
            ui.post(() -> callback.done(finalResult));
        }).start();
    }

    private static Result read(Prefs prefs, int global) {
        try {
            JSONObject root = new JSONObject(prefs.getString(CACHE_KEY, "{}"));
            JSONObject item = root.optJSONObject(String.valueOf(global));
            if (item == null) return null;
            return new Result(item.optString("t", ""), item.optString("i", ""), item.optString("r", ""));
        } catch (Exception ignored) {
            return null;
        }
    }

    private static void save(Prefs prefs, int global, Result result) {
        try {
            JSONObject root = new JSONObject(prefs.getString(CACHE_KEY, "{}"));
            JSONObject item = new JSONObject();
            item.put("t", result.tafsir);
            item.put("i", result.irab);
            item.put("r", result.reason);
            root.put(String.valueOf(global), item);
            prefs.putString(CACHE_KEY, root.toString());
        } catch (Exception ignored) {}
    }

    private static String fetch(int global, String edition) throws Exception {
        String body = get(API + global + "/" + edition);
        JSONObject root = new JSONObject(body);
        JSONObject data = root.optJSONObject("data");
        if (data == null) return "";
        return stripBom(data.optString("text", ""));
    }

    private static String extractReason(String text) {
        String clean = clean(text);
        if (clean.trim().isEmpty()) return "لم يتوفر في التفسير المتاح نص صريح في سبب النزول لهذه الآية.";
        int pos = indexOfAny(clean, "سبب نزول", "سبب النزول", "نزلت هذه الآية", "نزلت", "نزل");
        if (pos < 0) return "لم يتوفر في التفسير المتاح نص صريح في سبب النزول لهذه الآية.";
        int start = Math.max(0, pos - 120);
        int end = Math.min(clean.length(), pos + 800);
        return clean.substring(start, end).trim();
    }

    private static String extractIrab(String text) {
        String clean = clean(text);
        if (clean.trim().isEmpty()) return "لم يتوفر في التفسير المتاح نص في إعراب هذه الآية.";
        int pos = clean.indexOf("الإعراب");
        if (pos < 0) pos = clean.indexOf("إعراب");
        if (pos < 0) pos = 0;
        int end = Math.min(clean.length(), pos + 1000);
        return clean.substring(pos, end).trim();
    }

    private static int indexOfAny(String text, String... needles) {
        int found = -1;
        for (String needle : needles) {
            int pos = text.indexOf(needle);
            if (pos >= 0 && (found < 0 || pos < found)) found = pos;
        }
        return found;
    }

    private static String clean(String text) {
        if (text == null) return "";
        return text.replace('\ufeff', ' ').replace('\n', ' ').replaceAll("\\s+", " ").trim();
    }

    private static String clip(String text, int limit) {
        String value = text == null ? "" : text.trim();
        if (value.length() <= limit) return value;
        return value.substring(0, limit).trim() + "...";
    }

    private static String stripBom(String text) {
        if (text == null) return "";
        if (text.length() > 0 && text.charAt(0) == '\ufeff') return text.substring(1);
        return text;
    }

    private static String get(String urlString) throws Exception {
        HttpURLConnection connection = null;
        InputStream stream = null;
        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(20000);
            connection.setReadTimeout(30000);
            connection.setRequestMethod("GET");
            connection.setInstanceFollowRedirects(true);
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
            stream = connection.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            return sb.toString();
        } finally {
            if (stream != null) {
                try { stream.close(); } catch (Exception ignored) {}
            }
            if (connection != null) connection.disconnect();
        }
    }
}
