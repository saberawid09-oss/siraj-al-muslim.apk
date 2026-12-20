package com.saber.muslimgift;

import android.app.DownloadManager;
import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;

public final class SoundDownloads {
    private SoundDownloads() {}

    public static JSONArray all(Context ctx) {
        try {
            return new JSONArray(new Prefs(ctx).getString("sound_downloads", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static JSONObject find(Context ctx, String url) {
        if (url == null) return null;
        JSONArray arr = all(ctx);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && url.equals(o.optString("url"))) return o;
        }
        return null;
    }

    public static boolean has(Context ctx, String url) {
        return find(ctx, url) != null;
    }

    public static String localUri(Context ctx, String url) {
        JSONObject item = find(ctx, url);
        if (item == null) return null;
        Cursor c = null;
        try {
            DownloadManager dm = (DownloadManager) ctx.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return null;
            DownloadManager.Query query = new DownloadManager.Query();
            query.setFilterById(item.getLong("id"));
            c = dm.query(query);
            if (c != null && c.moveToFirst()) {
                int statusIdx = c.getColumnIndex(DownloadManager.COLUMN_STATUS);
                if (statusIdx >= 0 && c.getInt(statusIdx) == DownloadManager.STATUS_SUCCESSFUL) {
                    int idx = c.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI);
                    if (idx >= 0) return c.getString(idx);
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return null;
    }

    public static String resolve(Context ctx, String url) {
        String local = localUri(ctx, url);
        return local == null || local.isEmpty() ? url : local;
    }

    public static long download(Context ctx, String url, String name, String category) {
        try {
            if (url == null || url.trim().isEmpty()) return -1;
            if (find(ctx, url) != null) return -2;
            DownloadManager dm = (DownloadManager) ctx.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return -1;
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(encodeUrl(url)));
            req.setTitle(name == null ? "صوت سراج المسلم" : name);
            req.setDescription("تنزيل صوت من مكتبة سراج المسلم");
            req.addRequestHeader("User-Agent", "Mozilla/5.0");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                    "SirajAlMuslim/" + safeFileName(name) + ".mp3");
            long id = dm.enqueue(req);
            JSONObject item = new JSONObject();
            item.put("name", name);
            item.put("url", url);
            item.put("id", id);
            item.put("category", category == null ? categoryFor(url) : category);
            JSONArray arr = all(ctx);
            arr.put(item);
            new Prefs(ctx).putString("sound_downloads", arr.toString());
            return id;
        } catch (Exception e) {
            return -1;
        }
    }

    public static boolean delete(Context ctx, String url) {
        JSONObject item = find(ctx, url);
        if (item == null) return false;
        String local = localUri(ctx, url);
        if (local != null && !local.isEmpty()) {
            try {
                Uri uri = Uri.parse(local);
                if (ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
                    ctx.getContentResolver().delete(uri, null, null);
                } else if (ContentResolver.SCHEME_FILE.equals(uri.getScheme())) {
                    String path = uri.getPath();
                    if (path != null && !path.isEmpty()) {
                        File file = new File(path);
                        if (file.exists()) file.delete();
                    }
                }
            } catch (Exception ignored) {
            }
        }
        try {
            DownloadManager dm = (DownloadManager) ctx.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm != null) dm.remove(item.getLong("id"));
        } catch (Exception ignored) {
        }
        try {
            JSONArray arr = all(ctx);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null && url.equals(o.optString("url"))) {
                    arr.remove(i);
                    break;
                }
            }
            new Prefs(ctx).putString("sound_downloads", arr.toString());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static String categoryFor(String url) {
        if (url == null) return SoundCatalog.CATEGORY_MUEZZINS;
        if (url.startsWith("content:") || url.startsWith("file:") || url.startsWith("local:")) {
            return SoundCatalog.CATEGORY_MUEZZINS;
        }
        String[] categories = {
                SoundCatalog.CATEGORY_MUEZZINS,
                SoundCatalog.CATEGORY_TAKBEER,
                SoundCatalog.CATEGORY_QURAN,
                SoundCatalog.CATEGORY_RAMADAN,
                SoundCatalog.CATEGORY_DHIKR,
                "إقامة"
        };
        for (String category : categories) {
            String[] urls = SoundCatalog.urlsFor(category);
            for (String candidate : urls) {
                if (candidate.equals(url)) return category;
            }
        }
        return SoundCatalog.CATEGORY_MUEZZINS;
    }

    public static boolean isLocal(String url) {
        return url != null && (url.startsWith("asset:") || url.startsWith("android.resource://")
                || url.startsWith("file:") || url.startsWith("content:") || url.startsWith("tts:"));
    }

    public static String encodeUrl(String url) {
        try {
            java.net.URL u = new java.net.URL(url);
            String path = encodePreservingEscapes(u.getPath());
            String q = u.getQuery() != null ? "?" + encodePreservingEscapes(u.getQuery()) : "";
            return u.getProtocol() + "://" + u.getHost() + (u.getPort() > 0 ? ":" + u.getPort() : "") + path + q;
        } catch (Exception e) {
            return encodePreservingEscapes(url);
        }
    }

    private static String encodePreservingEscapes(String raw) {
        if (raw == null) return "";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '%' && i + 2 < raw.length() && isHex(raw.charAt(i + 1)) && isHex(raw.charAt(i + 2))) {
                out.append(raw, i, i + 3);
                i += 2;
            } else if (c == ' ') {
                out.append("%20");
            } else if (c <= 0x20 || c == '"' || c == '<' || c == '>' || c == '\\' || c == '^' || c == '`' || c == '{' || c == '|' || c == '}') {
                out.append(Uri.encode(String.valueOf(c)));
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private static boolean isHex(char c) {
        return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
    }

    private static String safeFileName(String name) {
        String safe = name == null ? "sound" : name.replaceAll("[^\\p{L}\\p{N}_\\- ]", "_").trim();
        if (safe.length() > 80) safe = safe.substring(0, 80);
        return safe.isEmpty() ? "sound" : safe;
    }

    public static void showDownloadResult(Context ctx, long id, String name) {
        if (id > 0) Toast.makeText(ctx, "بدأ تنزيل: " + name, Toast.LENGTH_SHORT).show();
        else if (id == -2) Toast.makeText(ctx, "تم تنزيل هذا الصوت مسبقاً أو هو قيد التنزيل", Toast.LENGTH_SHORT).show();
        else Toast.makeText(ctx, "تعذر بدء التنزيل", Toast.LENGTH_SHORT).show();
    }
}
