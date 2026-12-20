package com.saber.muslimgift;

import android.app.DownloadManager;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class QuranOfflineStore {
    public static String key(QuranReciters.Reciter reciter, String scope, int surah, int page, int ayah) {
        return reciter.id + "|" + scope + "|" + surah + "|" + page + "|" + ayah;
    }

    public static List<String> paths(Prefs prefs, String key) {
        List<String> result = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(prefs.getString("quran_offline", "{}"));
            JSONArray arr = root.optJSONArray(key);
            if (arr == null) return result;
            for (int i = 0; i < arr.length(); i++) {
                String path = arr.optString(i, "");
                if (!path.trim().isEmpty()) result.add(path);
            }
        } catch (Exception ignored) {}
        return result;
    }

    public static List<String> localPaths(Context context, Prefs prefs, String key) {
        List<String> stored = paths(prefs, key);
        Set<String> pending = pendingPaths(context);
        List<String> result = new ArrayList<>();
        for (String path : stored) {
            if (path == null) continue;
            File file = new File(path);
            if (file.exists() && file.length() > 0 && !pending.contains(path) && !pending.contains(Uri.fromFile(file).toString())) {
                result.add(path);
            }
        }
        return result;
    }

    private static Set<String> pendingPaths(Context context) {
        Set<String> result = new HashSet<>();
        try {
            DownloadManager manager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
            if (manager == null) return result;
            DownloadManager.Query query = new DownloadManager.Query();
            query.setFilterByStatus(DownloadManager.STATUS_PENDING | DownloadManager.STATUS_RUNNING | DownloadManager.STATUS_PAUSED);
            Cursor cursor = manager.query(query);
            if (cursor == null) return result;
            try {
                int column = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI);
                if (column < 0) return result;
                while (cursor.moveToNext()) {
                    String uri = cursor.getString(column);
                    if (uri == null) continue;
                    result.add(uri);
                    if (uri.startsWith("file://")) result.add(Uri.decode(uri.substring(7)));
                }
            } finally {
                cursor.close();
            }
        } catch (Exception ignored) {}
        return result;
    }

    public static void save(Prefs prefs, String key, List<String> paths) {
        try {
            JSONObject root = new JSONObject(prefs.getString("quran_offline", "{}"));
            JSONArray arr = new JSONArray();
            for (String path : paths) {
                if (path != null && !path.trim().isEmpty()) arr.put(path);
            }
            root.put(key, arr);
            prefs.putString("quran_offline", root.toString());
        } catch (Exception ignored) {}
    }

    public static int download(Context context, Prefs prefs, QuranReciters.Reciter reciter, String key,
                               List<String> urls, String title) {
        List<String> paths = paths(prefs, key);
        List<String> ready = localPaths(context, prefs, key);
        int added = 0;
        for (int i = 0; i < urls.size(); i++) {
            String url = urls.get(i);
            if (url == null || url.trim().isEmpty()) continue;
            String relative = relativePath(reciter, key, fileName(url, i));
            File dir = baseDir(context);
            String absolute = new File(dir, relative).getAbsolutePath();
            if (ready.contains(absolute)) continue;
            try {
                DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
                req.setTitle(title);
                req.setDescription("جارٍ تنزيل تلاوة المصحف - سراج المسلم");
                req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                req.setDestinationInExternalFilesDir(context, Environment.DIRECTORY_MUSIC, relative);
                req.allowScanningByMediaScanner();
                DownloadManager manager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
                if (manager == null) continue;
                manager.enqueue(req);
                if (!paths.contains(absolute)) paths.add(absolute);
                added++;
            } catch (Exception ignored) {}
        }
        save(prefs, key, paths);
        return added;
    }

    private static String relativePath(QuranReciters.Reciter reciter, String key, String fileName) {
        String safeReciter = safe(reciter.id);
        String safeKey = safe(key);
        return "quran/" + safeReciter + "/" + safeKey + "/" + fileName;
    }

    private static String fileName(String url, int index) {
        String name = url;
        int q = name.indexOf('?');
        if (q > 0) name = name.substring(0, q);
        name = name.substring(name.lastIndexOf('/') + 1);
        name = safe(name);
        if (name.isEmpty()) name = "part_" + index;
        String lower = name.toLowerCase(Locale.US);
        if (!lower.endsWith(".mp3") && !lower.endsWith(".m4a")) name = name + ".mp3";
        return name;
    }

    private static String safe(String value) {
        if (value == null) return "";
        return value.replaceAll("[^A-Za-z0-9_.-]", "_");
    }

    private static File baseDir(Context context) {
        File dir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC);
        if (dir == null) dir = context.getFilesDir();
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }
}
