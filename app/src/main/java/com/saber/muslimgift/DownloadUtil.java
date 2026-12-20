package com.saber.muslimgift;

import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

public class DownloadUtil {
    public static long download(Context ctx, String url, String title) {
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            req.setTitle(title);
            req.setDescription("جارٍ تنزيل الملف - سراج المسلم");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, sanitize(title) + guessExt(url));
            req.allowScanningByMediaScanner();
            DownloadManager dm = (DownloadManager) ctx.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm != null) {
                long id = dm.enqueue(req);
                Toast.makeText(ctx, "بدأ التنزيل...", Toast.LENGTH_SHORT).show();
                return id;
            }
        } catch (Exception e) {
            Toast.makeText(ctx, "تعذر بدء التنزيل. تحقق من الرابط أو الإذن.", Toast.LENGTH_LONG).show();
        }
        return -1;
    }

    private static String sanitize(String s) {
        return s.replaceAll("[^\\p{L}\\p{N}_\\- ]", "_").trim();
    }

    private static String guessExt(String url) {
        String u = url.toLowerCase();
        if (u.contains(".mp3")) return ".mp3";
        if (u.contains(".mp4")) return ".mp4";
        if (u.contains(".pdf")) return ".pdf";
        if (u.contains(".png")) return ".png";
        if (u.contains(".jpg") || u.contains(".jpeg")) return ".jpg";
        return "";
    }
}
