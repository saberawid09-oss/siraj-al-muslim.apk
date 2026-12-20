package com.saber.muslimgift;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.Iterator;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class BackupActivity extends Activity {
    private static final int REQ_EXPORT_SETTINGS = 9101;
    private static final int REQ_IMPORT = 9102;
    private static final int REQ_EXPORT_FULL = 9103;
    private Prefs prefs;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_backup);
        prefs = new Prefs(this);
        tvStatus = findViewById(R.id.tvBackupStatus);
        ((Button) findViewById(R.id.btnExportSettings)).setOnClickListener(v -> exportBackup(false));
        ((Button) findViewById(R.id.btnExportFiles)).setOnClickListener(v -> exportBackup(true));
        ((Button) findViewById(R.id.btnImportSettings)).setOnClickListener(v -> importBackup());
    }

    private JSONObject settingsJson() {
        JSONObject root = new JSONObject();
        Map<String, ?> all = prefs.getAll();
        for (Map.Entry<String, ?> e : all.entrySet()) {
            Object v = e.getValue();
            try {
                if (v instanceof Boolean) root.put(e.getKey(), ((Boolean) v) ? "b:true" : "b:false");
                else if (v instanceof Integer) root.put(e.getKey(), "i:" + v);
                else if (v instanceof Long) root.put(e.getKey(), "l:" + v);
                else if (v instanceof Float) root.put(e.getKey(), "f:" + v);
                else if (v != null) root.put(e.getKey(), "s:" + String.valueOf(v));
            } catch (Exception ignored) {
            }
        }
        return root;
    }

    private void exportBackup(boolean full) {
        try {
            String json = settingsJson().toString(2);
            getSharedPreferences("_backup_tmp", MODE_PRIVATE).edit()
                    .putString("json", json).putBoolean("full", full).apply();
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType(full ? "application/zip" : "application/json");
            intent.putExtra(Intent.EXTRA_TITLE, full ? "siraj-muslim-full-backup.zip" : "siraj-muslim-settings.json");
            startActivityForResult(intent, full ? REQ_EXPORT_FULL : REQ_EXPORT_SETTINGS);
        } catch (Exception e) {
            Toast.makeText(this, "تعذر تجهيز النسخة", Toast.LENGTH_SHORT).show();
        }
    }

    private void importBackup() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQ_IMPORT);
        } catch (Exception e) {
            Toast.makeText(this, "تعذر فتح الملف", Toast.LENGTH_SHORT).show();
        }
    }

    private void writeExport(Uri uri, boolean full) throws Exception {
        String json = getSharedPreferences("_backup_tmp", MODE_PRIVATE).getString("json", "{}");
        OutputStream out = getContentResolver().openOutputStream(uri);
        if (out == null) throw new java.io.IOException("No output");
        if (!full) {
            out.write(json.getBytes("UTF-8"));
            out.close();
            tvStatus.setText("تم نسخ الإعدادات فقط.");
            return;
        }
        ZipOutputStream zip = new ZipOutputStream(out);
        zip.putNextEntry(new ZipEntry("settings.json"));
        zip.write(json.getBytes("UTF-8"));
        zip.closeEntry();
        addTree(getFilesDir(), "files/", zip);
        addTree(getExternalFilesDir(null), "external-files/", zip);
        zip.close();
        tvStatus.setText("تم نسخ الإعدادات مع الملفات التي تم تحميلها.");
    }

    private void addTree(File dir, String prefix, ZipOutputStream zip) {
        if (dir == null || !dir.exists()) return;
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File kid : kids) {
            String name = prefix + kid.getName();
            if (kid.isDirectory()) {
                addTree(kid, name + "/", zip);
            } else {
                try {
                    zip.putNextEntry(new ZipEntry(name));
                    InputStream in = new FileInputStream(kid);
                    copy(in, zip, false);
                    zip.closeEntry();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private void restore(Uri uri) throws Exception {
        InputStream raw = getContentResolver().openInputStream(uri);
        if (raw == null) throw new java.io.IOException("No input");
        java.io.ByteArrayOutputStream copy = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = raw.read(buf)) > 0) copy.write(buf, 0, n);
        raw.close();
        byte[] data = copy.toByteArray();
        boolean isZip = data.length >= 2 && data[0] == (byte) 0x50 && data[1] == (byte) 0x4B;
        if (isZip) {
            restoreZip(new java.io.ByteArrayInputStream(data));
        } else {
            applyJson(new String(data, "UTF-8"));
        }
        tvStatus.setText("تمت الاستعادة. أعد فتح التطبيق لتطبيق كل الإعدادات.");
        Toast.makeText(this, "تمت الاستعادة", Toast.LENGTH_LONG).show();
    }

    private void restoreZip(InputStream raw) throws Exception {
        ZipInputStream zip = new ZipInputStream(raw);
        ZipEntry entry;
        boolean settingsFound = false;
        while ((entry = zip.getNextEntry()) != null) {
            String name = entry.getName();
            if ("settings.json".equals(name)) {
                applyJson(readText(zip));
                settingsFound = true;
            } else if (name.startsWith("files/")) {
                writeEntry(zip, getFilesDir(), name.substring("files/".length()));
            } else if (name.startsWith("external-files/")) {
                writeEntry(zip, getExternalFilesDir(null), name.substring("external-files/".length()));
            }
            zip.closeEntry();
        }
        zip.close();
        if (!settingsFound) applyJson("{}");
    }

    private void writeEntry(InputStream in, File root, String relative) throws Exception {
        if (root == null || relative == null || relative.trim().isEmpty()) return;
        File out = new File(root, relative);
        if (!out.getCanonicalPath().startsWith(root.getCanonicalPath())) return;
        File parent = out.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        OutputStream os = new FileOutputStream(out);
        copy(in, os, false);
    }

    private void applyJson(String text) throws Exception {
        JSONObject root = new JSONObject(text);
        Iterator<String> keys = root.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            String value = root.optString(key, "");
            if (value.startsWith("b:")) prefs.putBoolean(key, "true".equals(value.substring(2)));
            else if (value.startsWith("i:")) prefs.putInt(key, Integer.parseInt(value.substring(2)));
            else if (value.startsWith("l:")) prefs.putLong(key, Long.parseLong(value.substring(2)));
            else if (value.startsWith("f:")) prefs.putFloat(key, Float.parseFloat(value.substring(2)));
            else if (value.startsWith("s:")) prefs.putString(key, value.substring(2));
            else prefs.putString(key, value);
        }
    }

    private String readText(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int n;
        while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        return new String(out.toByteArray(), "UTF-8");
    }

    private void copy(InputStream in, OutputStream out, boolean closeOut) throws Exception {
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        in.close();
        if (closeOut) out.close();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        try {
            if (requestCode == REQ_EXPORT_SETTINGS) {
                writeExport(data.getData(), false);
                Toast.makeText(this, "تم نسخ الإعدادات", Toast.LENGTH_SHORT).show();
            } else if (requestCode == REQ_EXPORT_FULL) {
                writeExport(data.getData(), true);
                Toast.makeText(this, "تم نسخ الإعدادات والملفات", Toast.LENGTH_SHORT).show();
            } else if (requestCode == REQ_IMPORT) {
                restore(data.getData());
            }
        } catch (Exception e) {
            Toast.makeText(this, "تعذر إكمال العملية", Toast.LENGTH_LONG).show();
        }
    }
}
