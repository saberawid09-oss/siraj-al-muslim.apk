package com.saber.muslimgift;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class DownloadsActivity extends Activity {
    private final List<String> display = new ArrayList<>();
    private final List<JSONObject> items = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private Prefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);
        ((TextView) findViewById(R.id.tvTitle)).setText("التنزيلات والمحفوظات");
        TextView sub = findViewById(R.id.tvSubtitle);
        sub.setVisibility(TextView.VISIBLE);
        sub.setText("التنزيلات الصوتية والعناصر المحفوظة — اضغط لإدارة العنصر");
        prefs = new Prefs(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, display);
        ListView lv = findViewById(R.id.listView);
        lv.setAdapter(adapter);
        lv.setOnItemClickListener((p, v, pos, id) -> showOptions(pos));
        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        display.clear();
        items.clear();
        try {
            JSONArray saved = new JSONArray(prefs.getString("downloads", "[]"));
            for (int i = 0; i < saved.length(); i++) {
                JSONObject o = new JSONObject(saved.getJSONObject(i).toString());
                o.put("kind", "saved");
                o.put("itemIndex", i);
                items.add(o);
                display.add(o.optString("title", "بدون عنوان") + "\n"
                        + o.optString("type", "") + " • " + o.optString("date", ""));
            }
        } catch (Exception ignored) {}
        try {
            JSONArray sounds = new JSONArray(prefs.getString("sound_downloads", "[]"));
            for (int i = 0; i < sounds.length(); i++) {
                JSONObject o = new JSONObject(sounds.getJSONObject(i).toString());
                o.put("kind", "sound");
                items.add(o);
                String name = o.optString("name", "صوت");
                String category = o.optString("category", "");
                String state = downloadState(o.optLong("id", -1));
                display.add(name + "\n" + category + " • " + state);
            }
        } catch (Exception ignored) {}
        try {
            JSONArray quran = new JSONArray(prefs.getString("quran_downloads", "[]"));
            for (int i = 0; i < quran.length(); i++) {
                JSONObject o = new JSONObject(quran.getJSONObject(i).toString());
                o.put("kind", "quran");
                items.add(o);
                display.add(o.optString("title", "آية من المصحف") + "\n"
                        + o.optString("type", "مصحف مسموع") + " • " + o.optString("date", ""));
            }
        } catch (Exception ignored) {}
        if (display.isEmpty()) display.add("لا توجد تنزيلات أو عناصر محفوظة بعد");
        adapter.notifyDataSetChanged();
    }

    private String downloadState(long id) {
        DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null || id < 0) return "حالة غير معروفة";
        Cursor c = null;
        try {
            DownloadManager.Query q = new DownloadManager.Query();
            q.setFilterById(id);
            c = dm.query(q);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(DownloadManager.COLUMN_STATUS);
                if (idx < 0) return "حالة غير معروفة";
                int status = c.getInt(idx);
                if (status == DownloadManager.STATUS_SUCCESSFUL) return "تم التنزيل";
                if (status == DownloadManager.STATUS_FAILED) return "تعذر التنزيل";
                if (status == DownloadManager.STATUS_PENDING || status == DownloadManager.STATUS_RUNNING) return "قيد التنزيل";
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return "حالة غير معروفة";
    }

    private void showOptions(int pos) {
        if (pos < 0 || pos >= items.size()) return;
        JSONObject o = items.get(pos);
        boolean sound = "sound".equals(o.optString("kind", ""));
        boolean quran = "quran".equals(o.optString("kind", ""));
        String[] opts = new String[]{"فتح داخل التطبيق", "نسخ الرابط", "مشاركة", "حذف"};
        new AlertDialog.Builder(this).setTitle(o.optString("title", o.optString("name", "خيارات")))
                .setItems(opts, (d, which) -> {
                    String url = o.optString("url", "");
                    String title = o.optString("title", o.optString("name", "سراج المسلم"));
                    if (which == 0) {
                        if (sound) openSound(o, url);
                        else if (quran) openQuran(url);
                        else openInApp(url, title);
                    } else if (which == 1) {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("link", url));
                        Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
                    } else if (which == 2) {
                        Intent i = new Intent(Intent.ACTION_SEND);
                        i.setType("text/plain");
                        i.putExtra(Intent.EXTRA_TEXT, title + "\n" + url);
                        startActivity(Intent.createChooser(i, "مشاركة"));
                    } else {
                        if (sound) deleteSound(o, url);
                        else if (quran) deleteQuran(url);
                        else deleteSaved(o.optInt("itemIndex", pos));
                        load();
                        Toast.makeText(this, "تم الحذف", Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private void openSound(JSONObject o, String url) {
        try {
            String local = localUriFor(o.optLong("id", -1));
            String target = (local != null && !local.isEmpty()) ? local : url;
            AdhanPlayer.play(this, target);
            Toast.makeText(this, "جارٍ تشغيل الصوت داخل التطبيق", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "تعذر تشغيل الصوت", Toast.LENGTH_SHORT).show();
        }
    }

    private void openQuran(String url) {
        try {
            AdhanPlayer.play(this, url);
            Toast.makeText(this, "جارٍ تشغيل التلاوة داخل التطبيق", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "تعذر تشغيل التلاوة", Toast.LENGTH_SHORT).show();
        }
    }

    private String localUriFor(long id) {
        DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null || id < 0) return null;
        Cursor c = null;
        try {
            DownloadManager.Query q = new DownloadManager.Query();
            q.setFilterById(id);
            c = dm.query(q);
            if (c != null && c.moveToFirst()) {
                int si = c.getColumnIndex(DownloadManager.COLUMN_STATUS);
                int li = c.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI);
                if (si >= 0 && li >= 0 && c.getInt(si) == DownloadManager.STATUS_SUCCESSFUL) return c.getString(li);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return null;
    }

    private void openInApp(String url, String title) {
        try {
            Intent i = new Intent(this, WebViewActivity.class);
            i.putExtra("url", url);
            i.putExtra("title", title);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "تعذر فتح المحتوى داخل التطبيق", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteSaved(int pos) {
        try {
            JSONArray arr = new JSONArray(prefs.getString("downloads", "[]"));
            if (pos < arr.length()) arr.remove(pos);
            prefs.putString("downloads", arr.toString());
        } catch (Exception ignored) {}
    }

    private void deleteQuran(String url) {
        try {
            JSONArray arr = new JSONArray(prefs.getString("quran_downloads", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null && url.equals(o.optString("url", ""))) {
                    arr.remove(i);
                    break;
                }
            }
            prefs.putString("quran_downloads", arr.toString());
        } catch (Exception ignored) {}
    }

    private void deleteSound(JSONObject target, String url) {
        try {
            long id = target.optLong("id", -1);
            if (id >= 0) {
                DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                if (dm != null) dm.remove(id);
            }
            JSONArray arr = new JSONArray(prefs.getString("sound_downloads", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null && url.equals(o.optString("url", ""))) {
                    arr.remove(i);
                    break;
                }
            }
            prefs.putString("sound_downloads", arr.toString());
        } catch (Exception ignored) {}
    }
}
