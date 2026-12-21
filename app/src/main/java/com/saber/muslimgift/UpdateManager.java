package com.saber.muslimgift;

import android.app.AlertDialog;
import android.app.DownloadManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class UpdateManager {
    public static final String PREF_UPDATE_URL = "update_json_url";
    public static final String DEFAULT_UPDATE_URL = "https://raw.githubusercontent.com/saberawid09-oss/siraj-al-muslim.apk/main/update.json";
    public static final String PREF_LAST_UPDATE_CHECK = "last_update_check";
    public static final String PREF_LAST_SEEN_VERSION = "last_seen_version_code";
    public static final String PREF_LATEST_NOTES = "latest_update_notes";
    public static final String PREF_LATEST_VERSION_NAME = "latest_update_version_name";
    public static final String PREF_LATEST_VERSION_CODE = "latest_update_version_code";
    public static final String PREF_LATEST_APK_URL = "latest_update_apk_url";
    public static final String PREF_LATEST_DATE = "latest_update_date";
    public static final String PREF_PENDING_DOWNLOAD_ID = "pending_update_download_id";
    public static final String PREF_PENDING_APK_NAME = "pending_update_apk_name";
    private static final String APK_MIME = "application/vnd.android.package-archive";
    private static final ExecutorService EX = Executors.newSingleThreadExecutor();

    private UpdateManager() {}

    public static void checkAsync(final Context context, final boolean force, final boolean showNoUpdate) {
        final Context app = context.getApplicationContext();
        EX.execute(() -> {
            Prefs prefs = new Prefs(app);
            String url = prefs.getString(PREF_UPDATE_URL, DEFAULT_UPDATE_URL).trim();
            if (url.isEmpty()) url = DEFAULT_UPDATE_URL;
            long now = System.currentTimeMillis();
            long last = prefs.getLong(PREF_LAST_UPDATE_CHECK, 0L);
            if (!force && now - last < 6 * 60 * 60 * 1000L) return;
            prefs.putLong(PREF_LAST_UPDATE_CHECK, now);
            try {
                JSONObject o = fetchJson(url);
                if (o == null) throw new Exception("no json");
                int latestCode = o.optInt("versionCode", -1);
                String latestName = o.optString("versionName", "");
                String notes = o.optString("notes", o.optString("whatsNew", ""));
                String apkUrl = o.optString("apkUrl", o.optString("url", ""));
                String date = o.optString("date", o.optString("releaseDate", ""));
                if (latestCode <= 0 || apkUrl.trim().isEmpty()) throw new Exception("bad json");
                prefs.putInt(PREF_LATEST_VERSION_CODE, latestCode);
                prefs.putString(PREF_LATEST_VERSION_NAME, latestName);
                prefs.putString(PREF_LATEST_NOTES, notes);
                prefs.putString(PREF_LATEST_APK_URL, apkUrl);
                prefs.putString(PREF_LATEST_DATE, date);
                int current = currentVersionCode(app);
                if (latestCode > current) {
                    post(() -> showUpdateAvailable(app, latestName, latestCode, notes));
                } else if (showNoUpdate) {
                    post(() -> Toast.makeText(app, "أنت على آخر إصدار (" + currentVersionName(app) + ")", Toast.LENGTH_LONG).show());
                }
            } catch (Exception e) {
                if (showNoUpdate) post(() -> Toast.makeText(app, "تعذر التحقق من التحديث. تحقق من رابط update.json والإنترنت.", Toast.LENGTH_LONG).show());
            }
        });
    }

    public static void showPostUpdateIfNeeded(final Context context) {
        Prefs prefs = new Prefs(context);
        int current = currentVersionCode(context);
        int seen = prefs.getInt(PREF_LAST_SEEN_VERSION, -1);
        if (seen == -1) {
            prefs.putInt(PREF_LAST_SEEN_VERSION, current);
            return;
        }
        if (current != seen) {
            int old = seen;
            prefs.putInt(PREF_LAST_SEEN_VERSION, current);
            String notes = prefs.getString(PREF_LATEST_NOTES, "");
            String date = prefs.getString(PREF_LATEST_DATE, "");
            String msg = "تم تحديث سراج المسلم إلى الإصدار " + currentVersionName(context) + " (" + current + ")."
                    + (old > 0 ? "\nالإصدار السابق: " + old : "")
                    + ((date == null || date.trim().isEmpty()) ? "" : "\nتاريخ التحديث: " + date)
                    + (notes == null || notes.trim().isEmpty() ? "" : "\n\nما الجديد في هذا الإصدار:\n" + notes);
            new AlertDialog.Builder(context)
                    .setTitle("تم التحديث")
                    .setMessage(msg)
                    .setPositiveButton("حسناً", null)
                    .setNegativeButton("التحديثات", (d, w) -> context.startActivity(new Intent(context, AboutActivity.class).putExtra("open_updates", true)))
                    .show();
        }
    }

    private static void showUpdateAvailable(final Context app, final String name, final int code, final String notes) {
        Intent open = new Intent(app, AboutActivity.class);
        open.putExtra("open_updates", true);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(app, 9102, open, PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        String title = "يتوفر تحديث لسراج المسلم " + (name == null ? "" : name);
        String body = "الإصدار " + code + " جاهز للتنزيل. اضغط للاطلاع والتثبيت.";
        String big = "الإصدار الجديد: " + name + " (" + code + ")\n" + (notes == null ? "" : notes);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(app, MuslimGiftApp.CHANNEL_PRAYER) : new Notification.Builder(app);
        b.setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setContentIntent(pi);
        if (Build.VERSION.SDK_INT >= 16) {
            b.setStyle(new Notification.BigTextStyle().bigText(big));
            b.setTicker(title);
        }
        NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(7701, b.build());
        try { Toast.makeText(app, "يتوفر تحديث جديد " + name + " - افتح حول التطبيق للتحديث", Toast.LENGTH_LONG).show(); } catch (Exception ignored) {}
    }

    public static void downloadAndInstall(final Context context, final String apkUrl, final String versionName, final int versionCode) {
        try {
            DownloadManager dm = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                Toast.makeText(context, "تعذر بدء التنزيل", Toast.LENGTH_LONG).show();
                return;
            }
            String safeName = "siraj-al-muslim-" + versionCode + "-" + System.currentTimeMillis() + ".apk";
            Prefs prefs = new Prefs(context);
            prefs.putString(PREF_PENDING_APK_NAME, safeName);
            prefs.putLong(PREF_PENDING_DOWNLOAD_ID, -1L);
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(apkUrl));
            req.setTitle("تحديث سراج المسلم " + versionName);
            req.setDescription("جارٍ تنزيل الإصدار " + versionCode);
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName);
            req.setMimeType(APK_MIME);
            long id = dm.enqueue(req);
            prefs.putLong(PREF_PENDING_DOWNLOAD_ID, id);
            Toast.makeText(context, "بدأ التنزيل إلى مجلد Downloads. بعد اكتماله سيفتح مثبت التطبيق تلقائياً.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(context, "تعذر تنزيل التحديث: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    public static void installApk(Context context, File apk) {
        try {
            installContentUri(context, fileUri(context, apk));
        } catch (Exception e) {
            Toast.makeText(context, "تعذر فتح مثبت التطبيق. الملف: " + apk.getAbsolutePath(), Toast.LENGTH_LONG).show();
        }
    }

    public static void installContentUri(Context context, Uri uri) {
        try {
            if (Build.VERSION.SDK_INT >= 26 && !context.getPackageManager().canRequestPackageInstalls()) {
                Intent s = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                s.setData(Uri.parse("package:" + context.getPackageName()));
                s.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(s);
                post(() -> Toast.makeText(context, "فعّل السماح بتثبيت التطبيقات من هذا التطبيق ثم أعد المحاولة", Toast.LENGTH_LONG).show());
                return;
            }
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, APK_MIME);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(context, "تعذر فتح مثبت التطبيق: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    public static long pendingDownloadId(Context context) {
        return new Prefs(context).getLong(PREF_PENDING_DOWNLOAD_ID, -1L);
    }

    public static String pendingApkName(Context context) {
        return new Prefs(context).getString(PREF_PENDING_APK_NAME, "");
    }

    public static void clearPendingDownload(Context context) {
        Prefs prefs = new Prefs(context);
        prefs.putLong(PREF_PENDING_DOWNLOAD_ID, -1L);
        prefs.putString(PREF_PENDING_APK_NAME, "");
    }

    private static Uri fileUri(Context context, File file) {
        if (Build.VERSION.SDK_INT >= 24) {
            return Uri.parse("content://" + AppFileProvider.AUTHORITY + "/external_files/" + file.getAbsolutePath());
        }
        return Uri.fromFile(file);
    }

    public static ArrayList<File> listDownloadedApks(Context context) {
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        ArrayList<File> out = new ArrayList<>();
        File[] dirs = new File[]{
                new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "SirajAlMuslim"),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                new File(Environment.getExternalStorageDirectory(), "Download"),
                new File(context.getExternalFilesDir(null), "updates")
        };
        for (File dir : dirs) {
            if (dir == null || !dir.exists()) continue;
            File[] files = dir.listFiles();
            if (files == null) continue;
            for (File f : files) {
                String n = f.getName();
                if (!n.endsWith(".apk") || !n.startsWith("siraj-al-muslim")) continue;
                if (seen.add(f.getAbsolutePath())) out.add(f);
            }
        }
        Collections.sort(out, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return out;
    }

    public static int currentVersionCode(Context context) {
        try {
            PackageInfo p = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? (int) p.getLongVersionCode() : p.versionCode;
        } catch (Exception e) { return 0; }
    }

    public static String currentVersionName(Context context) {
        try {
            PackageInfo p = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return p.versionName == null ? "" : p.versionName;
        } catch (Exception e) { return ""; }
    }

    private static JSONObject fetchJson(String spec) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(spec).openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "SirajAlMuslim/update-check");
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line; while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            return new JSONObject(sb.toString());
        } catch (Exception e) {
            return null;
        } finally { try { if (conn != null) conn.disconnect(); } catch (Exception ignored) {} }
    }

    private static void post(Runnable r) { new Handler(Looper.getMainLooper()).post(r); }
}
