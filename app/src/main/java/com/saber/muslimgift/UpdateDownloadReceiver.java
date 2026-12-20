package com.saber.muslimgift;

import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

import java.io.File;

public class UpdateDownloadReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction())) return;
        long pending = UpdateManager.pendingDownloadId(context);
        if (pending < 0L) return;
        long done = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
        if (done >= 0L && done != pending) return;

        DownloadManager dm = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null) return;
        DownloadManager.Query q = new DownloadManager.Query();
        q.setFilterById(pending);
        Cursor c = dm.query(q);
        try {
            if (c == null || !c.moveToFirst()) {
                Toast.makeText(context, "تعذر العثور على ملف التحديث الذي تم تنزيله.", Toast.LENGTH_LONG).show();
                return;
            }
            int status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                String local = null;
                try { local = c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI)); } catch (Exception ignored) {}
                Uri uri = local == null ? null : Uri.parse(local);
                if (uri != null && "content".equals(uri.getScheme())) {
                    UpdateManager.installContentUri(context, uri);
                } else {
                    File apk = null;
                    if (uri != null && "file".equals(uri.getScheme())) apk = new File(uri.getPath());
                    if (apk == null || !apk.exists()) {
                        String name = UpdateManager.pendingApkName(context);
                        if (name != null && !name.trim().isEmpty()) {
                            apk = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), name);
                        }
                    }
                    if (apk != null && apk.exists()) UpdateManager.installApk(context, apk);
                    else Toast.makeText(context, "تم التنزيل لكن ملف APK غير موجود. افتح مجلد Downloads وابحث عن siraj-al-muslim.", Toast.LENGTH_LONG).show();
                }
            } else {
                int reason = 0;
                try { reason = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)); } catch (Exception ignored) {}
                Toast.makeText(context, "فشل تنزيل التحديث (" + reason + "). تأكد من رابط APK والإنترنت، ثم أعد المحاولة.", Toast.LENGTH_LONG).show();
            }
        } finally {
            if (c != null) c.close();
            UpdateManager.clearPendingDownload(context);
        }
    }
}
