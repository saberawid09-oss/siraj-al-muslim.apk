package com.saber.muslimgift;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class SoundLibraryActivity extends Activity {
    private static final int REQ_PICK_SOUND = 310;

    private Prefs prefs;
    private Spinner spCategory;
    private EditText etSearch;
    private ListView lvSounds;
    private TextView tvStatus;
    private ArrayAdapter<String> adapter;
    private final List<String> visibleNames = new ArrayList<>();
    private final List<String> visibleUrls = new ArrayList<>();
    private String currentCategory = SoundCatalog.CATEGORY_MUEZZINS;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sound_library);
        prefs = new Prefs(this);
        spCategory = findViewById(R.id.spSoundCategory);
        etSearch = findViewById(R.id.etSoundSearch);
        lvSounds = findViewById(R.id.listSounds);
        tvStatus = findViewById(R.id.tvSoundStatus);

        String savedDefault = prefs.getString("muezzin_name", "");
        if (savedDefault != null && !savedDefault.trim().isEmpty()) {
            tvStatus.setText("المؤذن المختار: " + savedDefault);
        }

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, visibleNames);
        lvSounds.setAdapter(adapter);
        spCategory.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, SoundCatalog.CATEGORIES));
        spCategory.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                currentCategory = SoundCatalog.CATEGORIES[position];
                reload();
            }
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { reload(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        lvSounds.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= visibleUrls.size()) return;
            showOptions(visibleNames.get(position), visibleUrls.get(position));
        });
        findViewById(R.id.btnPickLocalSound).setOnClickListener(v -> pickLocalSound());
        findViewById(R.id.btnStopSoundLibrary).setOnClickListener(v -> AdhanPlayer.stop());
        applyIntentFilters();
    }

    private void applyIntentFilters() {
        String category = getIntent().getStringExtra("category");
        if (category != null) {
            for (int i = 0; i < SoundCatalog.CATEGORIES.length; i++) {
                if (category.equals(SoundCatalog.CATEGORIES[i])) {
                    currentCategory = category;
                    spCategory.setSelection(i);
                    break;
                }
            }
        }
        String query = getIntent().getStringExtra("search");
        if (query != null && !query.trim().isEmpty()) etSearch.setText(query);
        reload();
    }

    private void reload() {
        visibleNames.clear();
        visibleUrls.clear();
        String[] names = SoundCatalog.namesFor(currentCategory);
        String[] urls = SoundCatalog.urlsFor(currentCategory);
        String query = etSearch.getText().toString().trim().toLowerCase(Locale.getDefault());
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < names.length; i++) order.add(i);
        Collections.sort(order, (a, b) -> soundRank(names[a], urls[a]) - soundRank(names[b], urls[b]));
        for (Integer index : order) {
            int i = index;
            if (query.isEmpty() || names[i].toLowerCase(Locale.getDefault()).contains(query)) {
                String label = names[i];
                String url = urls[i];
                visibleNames.add(label);
                visibleUrls.add(url);
            }
        }
        String localUri = prefs.getString("local_sound_uri_" + currentCategory, "");
        String localName = prefs.getString("local_sound_name_" + currentCategory, "");
        if (localUri != null && !localUri.trim().isEmpty()) {
            String label = "ملف محلي: " + (localName == null || localName.trim().isEmpty() ? "صوت من الجهاز" : localName);
            if (query.isEmpty() || label.toLowerCase(Locale.getDefault()).contains(query)) {
                visibleNames.add(0, label);
                visibleUrls.add(0, localUri);
            }
        }
        if (query.isEmpty()) {
            visibleNames.add("+ ملف صوتي من الجهاز");
            visibleUrls.add("local:");
        }
        adapter.notifyDataSetChanged();
    }

    private int soundRank(String name, String url) {
        boolean builtIn = url.startsWith("asset:") || url.startsWith("tts:");
        if (SoundCatalog.CATEGORY_TAKBEER.equals(currentCategory)) {
            if (builtIn) return 2;
            return findDownload(url) != null ? 0 : 1;
        }
        if (builtIn) return 0;
        return findDownload(url) != null ? 1 : 2;
    }

    private void showOptions(String name, String url) {
        if ("local:".equals(url)) {
            pickLocalSound();
            return;
        }
        boolean builtIn = url.startsWith("asset:") || url.startsWith("tts:");
        boolean localFile = url.startsWith("content:") || url.startsWith("file:");
        String itemCategory = categoryForUrl(url);
        boolean isMuezzin = SoundCatalog.CATEGORY_MUEZZINS.equals(itemCategory);
        boolean isTakbeer = SoundCatalog.CATEGORY_TAKBEER.equals(itemCategory);
        boolean isAfterAdhanDua = SoundCatalog.CATEGORY_DHIKR.equals(itemCategory) && url.startsWith("tts:after_adhan_");
        List<String> options = new ArrayList<>();
        options.add("تشغيل");
        options.add("إيقاف");
        if (AdhanPlayer.isPlaying()) options.add("إيقاف مؤقت");
        else if (AdhanPlayer.isPaused()) options.add("استئناف");
        if (isMuezzin || isTakbeer || isAfterAdhanDua) options.add("تعيين");
        if (!isMuezzin && !isTakbeer) options.add("تعيين كتنبيه اقتراب الصلاة");
        if (SoundCatalog.CATEGORY_RAMADAN.equals(itemCategory)) { options.add("تعيين كصوت السحور/المسحراتي"); options.add("تعيين كصوت الإفطار/المدفع"); }
        if (!builtIn && !localFile) {
            if (findDownload(url) == null) {
                options.add("تنزيل");
            } else {
                options.add("فتح");
                options.add("حذف");
            }
        }
        final List<String> opts = options;
        new AlertDialog.Builder(this)
                .setTitle(cleanLabel(name))
                .setItems(opts.toArray(new String[0]), (dialog, which) -> handleOption(name, url, opts.get(which)))
                .show();
    }

    private String cleanLabel(String name) {
        return name;
    }

    private void handleOption(String name, String url, String option) {
        String clean = cleanLabel(name);
        if ("تشغيل".equals(option)) {
            playUrl(clean, url);
        } else if ("إيقاف".equals(option)) {
            AdhanPlayer.stop();
            Toast.makeText(this, "تم إيقاف الصوت", Toast.LENGTH_SHORT).show();
        } else if ("إيقاف مؤقت".equals(option)) {
            AdhanPlayer.pause();
            Toast.makeText(this, "تم إيقاف الصوت مؤقتاً", Toast.LENGTH_SHORT).show();
        } else if ("استئناف".equals(option)) {
            AdhanPlayer.resume();
            Toast.makeText(this, "تمت استعادة الصوت", Toast.LENGTH_SHORT).show();
        } else if ("تعيين".equals(option)) {
            setDefault(clean, url);
        } else if ("تنزيل".equals(option)) {
            download(clean, url);
        } else if ("فتح".equals(option)) {
            openDownload(url);
        } else if ("تعيين كتنبيه اقتراب الصلاة".equals(option)) {
            prefs.putString("pre_alert_sound", resolvePlayableUrl(url));
            prefs.putString("pre_alert_sound_name", clean);
            PrayerScheduler.scheduleAll(this);
            Toast.makeText(this, "تم تعيين تنبيه اقتراب الصلاة", Toast.LENGTH_SHORT).show();
        } else if ("تعيين كصوت السحور/المسحراتي".equals(option)) {
            prefs.putString("ramadan_suhoor_sound", resolvePlayableUrl(url));
            PrayerScheduler.scheduleAll(this);
            Toast.makeText(this, "تم تعيين صوت المسحراتي", Toast.LENGTH_SHORT).show();
        } else if ("تعيين كصوت الإفطار/المدفع".equals(option)) {
            prefs.putString("ramadan_iftar_sound", resolvePlayableUrl(url));
            PrayerScheduler.scheduleAll(this);
            Toast.makeText(this, "تم تعيين صوت مدفع الإفطار", Toast.LENGTH_SHORT).show();
        } else if ("حذف".equals(option)) {
            deleteDownload(url);
        }
    }

    private void playUrl(String name, String url) {
        if (url.startsWith("tts:")) {
            TtsUtil.speak(this, TtsUtil.phraseFor(url));
            Toast.makeText(this, "التشغيل: " + name, Toast.LENGTH_SHORT).show();
            return;
        }
        AdhanPlayer.play(this, resolvePlayableUrl(url));
        Toast.makeText(this, "التشغيل: " + name, Toast.LENGTH_SHORT).show();
    }

    private void setDefault(String name, String url) {
        String itemCategory = categoryForUrl(url);
        String storedUrl = resolvePlayableUrl(url);
        if (SoundCatalog.CATEGORY_MUEZZINS.equals(itemCategory)) {
            final String[] keys = {"fajr","fajr2","dhuhr","asr","maghrib","isha"};
            final String[] labels = {"الفجر (الأول)","الفجر (الثاني)","الظهر","العصر","المغرب","العشاء","جميع الصلوات"};
            final boolean[] checked = {true,true,true,true,true,true};
            new android.app.AlertDialog.Builder(this)
                    .setTitle("تثبيت المؤذن")
                    .setMultiChoiceItems(labels, new boolean[]{true,true,true,true,true,true,false}, (d, which, isChecked) -> {
                        // handled on positive
                    })
                    .setPositiveButton("تثبيت", (d,w) -> {
                        android.app.AlertDialog ad = (android.app.AlertDialog)d;
                        boolean all = ad.getListView().isItemChecked(6);
                        for (int i=0;i<keys.length;i++) {
                            if (all || ad.getListView().isItemChecked(i)) {
                                prefs.putString("prayer_sound_" + keys[i], storedUrl);
                                prefs.putString("prayer_sound_name_" + keys[i], name);
                            }
                        }
                        prefs.putString("muezzin_name", name);
                        prefs.putString("muezzin_url", storedUrl);
                        PrayerScheduler.scheduleAll(this);
                        tvStatus.setText("المختار: " + name);
                        Toast.makeText(this, "تم تثبيت المؤذن للصلوات المحددة", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("إلغاء", null)
                    .show();
            return;
        } else if (SoundCatalog.CATEGORY_TAKBEER.equals(itemCategory)) {
            final String[] keys = {"eid_takbeer","dhh_takbeer","dhh_takbeer_restricted","default"};
            final String[] labels = {"تكبيرات عيد الفطر","تكبيرات عيد الأضحى / عشر ذي الحجة","تكبيرات أيام التشريق","عام"};
            final boolean[] checked = new boolean[keys.length];
            new android.app.AlertDialog.Builder(this)
                .setTitle("تثبيت التكبير لمهمة")
                .setMultiChoiceItems(labels, checked, (d, which, isChecked) -> checked[which]=isChecked)
                .setPositiveButton("تثبيت", (d,w) -> {
                    boolean any=false;
                    for (int i=0;i<keys.length;i++) if (checked[i]) { prefs.putString("takbeer_sound_"+keys[i], storedUrl); any=true; }
                    if (!any) prefs.putString("takbeer_sound_default", storedUrl);
                    prefs.putString("takbeer_sound", storedUrl);
                    prefs.putString("takbeer_title", name);
                    TakbeerScheduler.scheduleNext(this);
                    tvStatus.setText("المختار: " + name);
                    Toast.makeText(this, "تم تثبيت صوت التكبير", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("إلغاء", null)
                .show();
            return;
        } else if (SoundCatalog.CATEGORY_DHIKR.equals(itemCategory) && url.startsWith("tts:after_adhan_")) {
            prefs.putString("after_adhan_dua", storedUrl);
            prefs.putString("after_adhan_dua_name", name);
            PrayerScheduler.scheduleAll(this);
        } else {
            prefs.putString("sound_default_" + itemCategory, storedUrl);
            prefs.putString("sound_default_name_" + itemCategory, name);
        }
        tvStatus.setText("المختار: " + name);
        Toast.makeText(this, "تم التعيين", Toast.LENGTH_SHORT).show();
    }

    private String encodeUrl(String url) {
        try {
            java.net.URL u = new java.net.URL(url);
            String path = encodePreservingEscapes(u.getPath());
            String q = u.getQuery() != null ? "?" + encodePreservingEscapes(u.getQuery()) : "";
            return u.getProtocol() + "://" + u.getHost() + (u.getPort() > 0 ? ":" + u.getPort() : "") + path + q;
        } catch (Exception e) {
            return encodePreservingEscapes(url);
        }
    }

    private String encodePreservingEscapes(String raw) {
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

    private boolean isHex(char c) {
        return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
    }

    private void download(String name, String url) {
        try {
            JSONObject existing = findDownload(url);
            if (existing != null) {
                Toast.makeText(this, "هذا الصوت تم تنزيله مسبقاً أو قيد التنزيل", Toast.LENGTH_SHORT).show();
                return;
            }
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return;
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(encodeUrl(url)));
            req.setTitle(name);
            req.setDescription("تنزيل صوت من مكتبة سراج المسلم");
            req.addRequestHeader("User-Agent", "Mozilla/5.0");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "SirajAlMuslim/" + safeFileName(name) + ".mp3");
            long id = dm.enqueue(req);
            JSONArray arr = downloads();
            JSONObject o = new JSONObject();
            o.put("name", name);
            o.put("url", url);
            o.put("id", id);
            o.put("category", categoryForUrl(url));
            arr.put(o);
            prefs.putString("sound_downloads", arr.toString());
            Toast.makeText(this, "بدأ التنزيل", Toast.LENGTH_LONG).show();
            reload();
        } catch (Exception e) {
            Toast.makeText(this, "تعذر بدء التنزيل", Toast.LENGTH_SHORT).show();
        }
    }

    private void openDownload(String url) {
        try {
            String local = localUriFor(url);
            String target = (local != null && !local.isEmpty()) ? local : url;
            AdhanPlayer.play(this, target);
            Toast.makeText(this, "جارٍ تشغيل الصوت داخل التطبيق", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "تعذر تشغيل الصوت", Toast.LENGTH_SHORT).show();
        }
    }

    private String resolvePlayableUrl(String url) {
        if (url == null || url.startsWith("local:")) return url;
        String local = localUriFor(url);
        return local == null || local.isEmpty() ? url : local;
    }

    private String localUriFor(String url) {
        JSONObject item = findDownload(url);
        if (item == null) return null;
        Cursor c = null;
        try {
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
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

    private String categoryForUrl(String url) {
        if (url != null && (url.startsWith("content:") || url.startsWith("file:") || url.startsWith("local:"))) return currentCategory;
        String[] categories = {
            SoundCatalog.CATEGORY_MUEZZINS,
            SoundCatalog.CATEGORY_TAKBEER,
            SoundCatalog.CATEGORY_QURAN,
            SoundCatalog.CATEGORY_RAMADAN,
            SoundCatalog.CATEGORY_DHIKR,
        };
        for (String category : categories) {
            String[] urls = SoundCatalog.urlsFor(category);
            for (String candidate : urls) {
                if (candidate.equals(url)) return category;
            }
        }
        return currentCategory;
    }

    private void deleteDownload(String url) {
        JSONObject item = findDownload(url);
        if (item == null) return;
        try {
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm != null) dm.remove(item.getLong("id"));
            JSONArray arr = downloads();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (url.equals(o.optString("url"))) {
                    arr.remove(i);
                    break;
                }
            }
            prefs.putString("sound_downloads", arr.toString());
            reload();
            Toast.makeText(this, "تم حذف العنصر", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "تعذر حذف العنصر", Toast.LENGTH_SHORT).show();
        }
    }

    private JSONArray downloads() {
        try {
            return new JSONArray(prefs.getString("sound_downloads", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private JSONObject findDownload(String url) {
        JSONArray arr = downloads();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && url.equals(o.optString("url"))) return o;
        }
        return null;
    }

    private String safeFileName(String name) {
        String safe = name.replaceAll("[^\\p{L}\\p{N}_\\- ]", "_").trim();
        if (safe.length() > 80) safe = safe.substring(0, 80);
        return safe.isEmpty() ? "sound" : safe;
    }

    private void pickLocalSound() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("audio/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(intent, "اختر ملفاً صوتياً"), REQ_PICK_SOUND);
        } catch (Exception e) {
            Toast.makeText(this, "لا يوجد تطبيق لاختيار الملفات", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK_SOUND || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (Build.VERSION.SDK_INT >= 19) {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
        } catch (Exception ignored) {}
        String name = uri.getLastPathSegment();
        if (name == null || name.trim().isEmpty()) name = "صوت من الجهاز";
        final String localName = name;
        final String localUri = uri.toString();
        prefs.putString("local_sound_uri_" + currentCategory, localUri);
        prefs.putString("local_sound_name_" + currentCategory, localName);
        reload();
        new AlertDialog.Builder(this)
                .setTitle("الملف المحلي")
                .setMessage(localName + "\nتم حفظ الملف لهذا القسم.")
                .setPositiveButton("تشغيل", (d, w) -> playUrl(localName, localUri))
                .setNeutralButton("تعيين", (d, w) -> setDefault(localName, localUri))
                .setNegativeButton("إغلاق", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        AdhanPlayer.stop();
        super.onDestroy();
    }
}
