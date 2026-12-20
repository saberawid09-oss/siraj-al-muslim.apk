package com.saber.muslimgift;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class QuranActivity extends Activity {
    private static final String API = "https://api.alquran.cloud/v1/";
    private static final String[] TEXT_IDS = {
            "quran-uthmani", "quran-simple", "quran-tajweed", "quran-uthmani-min", "quran-simple-enhanced"
    };
    private static final String[] TEXT_LABELS = {
            "حفص - رسم عثماني", "حفص - نص مبسط", "حفص - تجويد", "حفص - رسم مصغّر", "نص مبسط منقّح"
    };
    private static final String[] MODE_LABELS = {"السور", "الصفحات", "الآيات"};
    private static final String[] MODE_KEYS = {"surah", "page", "ayah"};

    private final List<AyahRow> rows = new ArrayList<>();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private List<String> playSources = new ArrayList<>();
    private List<String> remoteSources = new ArrayList<>();

    private Prefs prefs;
    private Button btnKind, btnCategory, btnReciter, btnText, btnPick, btnPlay, btnDownload, btnNight, btnRepeat, btnSurahInfo;
    private TextView tvStatus;
    private ListView listAyahs;
    private LinearLayout root, fontRow;
    private AyahAdapter adapter;
    private MediaPlayer player;

    private boolean audioMode;
    private boolean restoringSilently;
    private boolean repeat;
    private boolean night;
    private int category;
    private int reciterIndex;
    private int selectedSurah = 1;
    private int selectedPage = 1;
    private int selectedAyah = 1;
    private int fontSize = 22;
    private int playIndex;
    private int loadGeneration;
    private String textEdition = TEXT_IDS[0];
    private String currentScopeKey = "";
    private String currentTitle = "";
    private String currentPlayLabel = "";
    private String lastTextEdition = TEXT_IDS[0];
    private String lastWrittenReciter = "ar.alafasy";
    private String lastAudioReciter = "ar.alafasy";

    private final AudioManager.OnAudioFocusChangeListener focusListener = focusChange -> {
        if (focusChange == AudioManager.AUDIOFOCUS_LOSS) stopPlaybackOnly();
    };

    private interface IntAction {
        void run(int value);
    }

    private interface AyahAction {
        void run(JSONObject ayah);
    }

    private static class AyahRow {
        final int global;
        final int inSurah;
        final int surahNumber;
        final String surahName;
        final String text;
        String audio;

        AyahRow(int global, int inSurah, int surahNumber, String surahName, String text) {
            this.global = global;
            this.inSurah = inSurah;
            this.surahNumber = surahNumber;
            this.surahName = surahName;
            this.text = text;
        }
    }

    private final class AyahAdapter extends ArrayAdapter<AyahRow> {
        AyahAdapter(List<AyahRow> items) {
            super(QuranActivity.this, android.R.layout.simple_list_item_1, items);
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            TextView tv = convertView instanceof TextView ? (TextView) convertView : new TextView(QuranActivity.this);
            AyahRow row = getItem(position);
            if (row == null) return tv;
            tv.setText("آية " + row.inSurah + "\n" + row.text);
            tv.setTextSize(fontSize);
            tv.setTextColor(night ? Color.WHITE : Color.parseColor("#1A1A1A"));
            tv.setPadding(14, 12, 14, 12);
            tv.setLineSpacing(4f, 1f);
            if (Build.VERSION.SDK_INT >= 17) tv.setTextDirection(View.TEXT_DIRECTION_RTL);
            tv.setFocusable(true);
            if (Build.VERSION.SDK_INT >= 16) tv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            tv.setContentDescription("آية " + row.inSurah + " من سورة " + row.surahName + ". " + row.text);
            return tv;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quran);
        prefs = new Prefs(this);
        root = findViewById(R.id.quranRoot);
        fontRow = findViewById(R.id.rowQuranFonts);
        btnKind = findViewById(R.id.btnQuranKind);
        btnCategory = findViewById(R.id.btnQuranCategory);
        btnReciter = findViewById(R.id.btnQuranReciter);
        btnText = findViewById(R.id.btnQuranText);
        btnPick = findViewById(R.id.btnQuranPick);
        btnPlay = findViewById(R.id.btnQuranPlayAll);
        btnDownload = findViewById(R.id.btnQuranDownload);
        btnNight = findViewById(R.id.btnQuranNight);
        btnRepeat = findViewById(R.id.btnQuranRepeat);
        btnSurahInfo = findViewById(R.id.btnQuranSurahInfo);
        tvStatus = findViewById(R.id.tvQuranStatus);
        listAyahs = findViewById(R.id.listQuranAyahs);

        audioMode = prefs.getBoolean("quran_audio_mode", false);
        category = prefs.getInt("quran_category", 0);
        reciterIndex = QuranReciters.indexOf(prefs.getString("quran_audio_reciter", "ar.alafasy"));
        textEdition = prefs.getString("quran_text_edition", TEXT_IDS[0]);
        lastTextEdition = textEdition;
        lastWrittenReciter = prefs.getString("quran_written_reciter", "ar.alafasy");
        lastAudioReciter = QuranReciters.all().get(reciterIndex).id;
        fontSize = prefs.getInt("quran_font_size", 22);
        night = prefs.getBoolean("quran_night", false);
        repeat = prefs.getBoolean("quran_repeat", false);
        selectedPage = QuranMeta.surahFirstPage(this, selectedSurah);

        adapter = new AyahAdapter(rows);
        listAyahs.setAdapter(adapter);
        listAyahs.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= rows.size()) return;
            AyahRow row = rows.get(position);
            selectedAyah = row.inSurah;
            selectedSurah = row.surahNumber;
            if (category == 1) showPageOptions();
            else showAyahOptions(row);
        });
        listAyahs.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < rows.size()) {
                AyahRow row = rows.get(position);
                selectedAyah = row.inSurah;
                selectedSurah = row.surahNumber;
                showAyahOptions(row);
            }
            return true;
        });

        btnKind.setOnClickListener(v -> pickKind());
        btnCategory.setOnClickListener(v -> pickCategory());
        btnReciter.setOnClickListener(v -> pickReciter());
        btnText.setOnClickListener(v -> pickTextEdition());
        btnPick.setOnClickListener(v -> startPickFlow());
        btnPlay.setOnClickListener(v -> playSelection());
        findViewById(R.id.btnQuranStop).setOnClickListener(v -> stopPlayback());
        btnRepeat.setOnClickListener(v -> toggleRepeat());
        btnSurahInfo.setOnClickListener(v -> openSurahInfo());
        findViewById(R.id.btnQuranPageActions).setOnClickListener(v -> showPageOptions());
        findViewById(R.id.btnQuranAyahActions).setOnClickListener(v -> openSelectedAyahActions());
        btnDownload.setOnClickListener(v -> downloadSelection());
        findViewById(R.id.btnQuranBookmark).setOnClickListener(v -> saveBookmark());
        findViewById(R.id.btnQuranRestore).setOnClickListener(v -> restoreBookmark());
        findViewById(R.id.btnQuranSettings).setOnClickListener(v ->
                startActivity(new Intent(QuranActivity.this, QuranSettingsActivity.class)));
        findViewById(R.id.btnQuranFontMinus).setOnClickListener(v -> changeFont(-2));
        findViewById(R.id.btnQuranFontPlus).setOnClickListener(v -> changeFont(2));
        btnNight.setOnClickListener(v -> toggleNight());

        applyTheme();
        updateRepeatButton();
        updateButtons();
        restoreBookmarkSilently(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        String storedText = prefs.getString("quran_text_edition", TEXT_IDS[0]);
        String storedWritten = prefs.getString("quran_written_reciter", "ar.alafasy");
        String storedAudio = prefs.getString("quran_audio_reciter", "ar.alafasy");
        boolean changed = !storedText.equals(lastTextEdition)
                || !storedWritten.equals(lastWrittenReciter)
                || !storedAudio.equals(lastAudioReciter);
        lastTextEdition = storedText;
        lastWrittenReciter = storedWritten;
        lastAudioReciter = storedAudio;
        if (changed) {
            textEdition = storedText;
            reciterIndex = QuranReciters.indexOf(storedAudio);
            loadSelection();
        }
        updateButtons();
    }

    private void pickKind() {
        String[] items = {"المصحف المكتوب", "المصحف المسموع"};
        new AlertDialog.Builder(this)
                .setTitle("نوع المصحف")
                .setSingleChoiceItems(items, audioMode ? 1 : 0, (dialog, which) -> {
                    dialog.dismiss();
                    if (restoringSilently) return;
                    audioMode = which == 1;
                    prefs.putBoolean("quran_audio_mode", audioMode);
                    updateButtons();
                    loadSelection();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void pickCategory() {
        new AlertDialog.Builder(this)
                .setTitle("اختر الفئة")
                .setSingleChoiceItems(MODE_LABELS, category, (dialog, which) -> {
                    dialog.dismiss();
                    category = which;
                    prefs.putInt("quran_category", category);
                    updateButtons();
                    setStatus("اضغط " + btnPick.getText() + " لفتح القائمة.");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void pickReciter() {
        List<QuranReciters.Reciter> all = QuranReciters.all();
        String[] names = new String[all.size()];
        for (int i = 0; i < names.length; i++) names[i] = all.get(i).name;
        new AlertDialog.Builder(this)
                .setTitle("اختر القارئ")
                .setSingleChoiceItems(names, reciterIndex, (dialog, which) -> {
                    dialog.dismiss();
                    reciterIndex = which;
                    prefs.putString("quran_audio_reciter", all.get(which).id);
                    lastAudioReciter = all.get(which).id;
                    updateButtons();
                    loadSelection();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void pickTextEdition() {
        int checked = 0;
        for (int i = 0; i < TEXT_IDS.length; i++) {
            if (TEXT_IDS[i].equals(textEdition)) checked = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("رسم المصحف المكتوب")
                .setSingleChoiceItems(TEXT_LABELS, checked, (dialog, which) -> {
                    dialog.dismiss();
                    textEdition = TEXT_IDS[which];
                    prefs.putString("quran_text_edition", textEdition);
                    lastTextEdition = textEdition;
                    updateButtons();
                    loadSelection();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void startPickFlow() {
        if (category == 0) {
            showSurahPicker(surah -> {
                selectedSurah = surah;
                selectedPage = QuranMeta.surahFirstPage(this, surah);
                selectedAyah = 1;
                loadSelection();
            });
            return;
        }
        showSurahPicker(surah -> {
            selectedSurah = surah;
            if (category == 1) {
                showPagePicker(surah, page -> {
                    selectedPage = page;
                    selectedAyah = 1;
                    loadSelection();
                });
            } else {
                showPagePicker(surah, page -> {
                    selectedPage = page;
                    showAyahPicker(page, ayah -> {
                        selectedPage = page;
                        selectedSurah = ayah.optInt("s", surah);
                        selectedAyah = ayah.optInt("a", 1);
                        loadSelection();
                    });
                });
            }
        });
    }

    private void showSurahPicker(IntAction action) {
        String[] names = QuranMeta.surahNames(this);
        if (names.length == 0) return;
        new AlertDialog.Builder(this)
                .setTitle("اختر السورة")
                .setSingleChoiceItems(names, Math.max(0, selectedSurah - 1), (dialog, which) -> {
                    dialog.dismiss();
                    action.run(which + 1);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showPagePicker(int surah, IntAction action) {
        String[] labels = QuranMeta.pageLabels(this, surah);
        if (labels.length == 0) return;
        int checked = selectedPage - QuranMeta.surahFirstPage(this, surah);
        if (checked < 0 || checked >= labels.length) checked = 0;
        new AlertDialog.Builder(this)
                .setTitle("اختر صفحة من سورة " + QuranMeta.surahName(this, surah))
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    action.run(QuranMeta.pageAt(this, surah, which));
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showAyahPicker(int page, AyahAction action) {
        JSONArray ayahs = QuranMeta.pageAyahs(this, page);
        if (ayahs.length() == 0) {
            Toast.makeText(this, "لا توجد بيانات للصفحة " + page, Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[ayahs.length()];
        int checked = 0;
        for (int i = 0; i < ayahs.length(); i++) {
            JSONObject ayah = ayahs.optJSONObject(i);
            int inSurah = ayah == null ? 1 : ayah.optInt("a", 1);
            int surah = ayah == null ? selectedSurah : ayah.optInt("s", selectedSurah);
            labels[i] = "آية " + inSurah + " - سورة " + QuranMeta.surahName(this, surah);
            if (inSurah == selectedAyah && surah == selectedSurah) checked = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("اختر آية من صفحة " + page)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    action.run(ayahs.optJSONObject(which));
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void loadSelection() {
        final int generation = ++loadGeneration;
        final QuranReciters.Reciter reciter = activeReciter();
        currentScopeKey = QuranOfflineStore.key(reciter, MODE_KEYS[category], selectedSurah, selectedPage, selectedAyah);
        currentTitle = scopeTitle();
        setStatus("جارٍ تحميل " + currentTitle + "...");
        stopPlaybackOnly();
        playSources.clear();
        remoteSources.clear();
        updateButtons();

        new Thread(() -> {
            try {
                String body = get(textUrlForScope());
                JSONObject root = new JSONObject(body);
                final List<AyahRow> loaded = dataRows(root);
                final List<String> remote = remoteSources(reciter, loaded);
                final List<String> effective = effectiveSources(reciter, loaded, remote);
                ui.post(() -> {
                    if (generation != loadGeneration) return;
                    rows.clear();
                    rows.addAll(loaded);
                    remoteSources = remote;
                    playSources = effective;
                    playIndex = 0;
                    adapter.notifyDataSetChanged();
                    String source = effective.isEmpty() ? "بدون صوت" :
                            (effective.get(0).startsWith("/") ? "متاح دون إنترنت" : "متصل بالإنترنت");
                    setStatus("تم تحميل " + currentTitle + " - " + rows.size() + " آية، " + source + ".");
                });
            } catch (Exception e) {
                ui.post(() -> {
                    if (generation != loadGeneration) return;
                    setStatus("تعذر تحميل المصحف. تحقق من الإنترنت ثم حاول مجدداً.");
                    Toast.makeText(QuranActivity.this, "تعذر تحميل المصحف", Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    private String textUrlForScope() {
        if (category == 0) return API + "surah/" + selectedSurah + "/" + textEdition;
        if (category == 1) return API + "page/" + selectedPage + "/" + textEdition;
        return API + "ayah/" + selectedGlobalAyah() + "/" + textEdition;
    }

    private int selectedGlobalAyah() {
        JSONArray ayahs = QuranMeta.pageAyahs(this, selectedPage);
        for (int i = 0; i < ayahs.length(); i++) {
            JSONObject ayah = ayahs.optJSONObject(i);
            if (ayah == null) continue;
            if (ayah.optInt("a", 0) == selectedAyah && ayah.optInt("s", 0) == selectedSurah) {
                return ayah.optInt("g", 1);
            }
        }
        for (int i = 0; i < ayahs.length(); i++) {
            JSONObject ayah = ayahs.optJSONObject(i);
            if (ayah != null && ayah.optInt("a", 0) == selectedAyah) return ayah.optInt("g", 1);
        }
        return 1;
    }

    private List<AyahRow> dataRows(JSONObject root) {
        List<AyahRow> result = new ArrayList<>();
        Object dataObject = root.opt("data");
        JSONArray data;
        if (dataObject instanceof JSONArray) {
            data = (JSONArray) dataObject;
        } else if (dataObject instanceof JSONObject) {
            JSONArray nested = ((JSONObject) dataObject).optJSONArray("ayahs");
            data = nested == null ? new JSONArray().put(dataObject) : nested;
        } else {
            data = new JSONArray();
        }
        for (int i = 0; i < data.length(); i++) {
            JSONObject ayah = data.optJSONObject(i);
            if (ayah == null) continue;
            int global = ayah.optInt("number", 0);
            if (global == 0) global = ayah.optInt("numberInGlobal", 0);
            int inSurah = ayah.optInt("numberInSurah", global == 0 ? 1 : global);
            JSONObject surah = ayah.optJSONObject("surah");
            int surahNumber = surah == null ? selectedSurah : surah.optInt("number", selectedSurah);
            String surahName = surah == null ? QuranMeta.surahName(this, surahNumber)
                    : QuranMeta.displayName(surah.optString("name", ""));
            if (surahName.trim().isEmpty()) surahName = QuranMeta.surahName(this, surahNumber);
            result.add(new AyahRow(global, inSurah, surahNumber, surahName, stripBom(ayah.optString("text", ""))));
        }
        if (result.isEmpty()) {
            result.add(new AyahRow(selectedGlobalAyah(), selectedAyah, selectedSurah,
                    QuranMeta.surahName(this, selectedSurah), ""));
        }
        return result;
    }

    private List<String> remoteSources(QuranReciters.Reciter reciter, List<AyahRow> loaded) {
        Set<String> unique = new LinkedHashSet<>();
        if (reciter.type == QuranReciters.TYPE_VERSE) {
            for (AyahRow row : loaded) {
                row.audio = reciter.audioForAyah(row.global, row.surahNumber);
                unique.add(row.audio);
            }
        } else {
            for (AyahRow row : loaded) row.audio = reciter.audioForSurah(row.surahNumber);
            Set<Integer> surahs = new LinkedHashSet<>();
            for (AyahRow row : loaded) surahs.add(row.surahNumber);
            if (surahs.isEmpty()) surahs.add(selectedSurah);
            for (int surah : surahs) unique.add(reciter.audioForSurah(surah));
        }
        return new ArrayList<>(unique);
    }

    private List<String> effectiveSources(QuranReciters.Reciter reciter, List<AyahRow> loaded, List<String> remote) {
        List<String> local = QuranOfflineStore.localPaths(this, prefs, currentScopeKey);
        if (local.size() == remote.size() && !remote.isEmpty()) return local;
        return remote;
    }

    private void playSelection() {
        if (playSources.isEmpty()) {
            Toast.makeText(this, "حمّل المصحف أولاً", Toast.LENGTH_SHORT).show();
            return;
        }
        playSourcesList(playSources, currentTitle);
    }

    private void playSourcesList(List<String> sources, String label) {
        if (sources == null || sources.isEmpty()) {
            Toast.makeText(this, "لا يوجد رابط صوت لهذا العنصر", Toast.LENGTH_SHORT).show();
            return;
        }
        stopPlaybackOnly();
        playSources = new ArrayList<>(sources);
        playIndex = 0;
        currentPlayLabel = label;
        playCurrent();
    }

    private void playCurrent() {
        if (playIndex < 0 || playIndex >= playSources.size()) return;
        String source = playSources.get(playIndex);
        if (source == null || source.trim().isEmpty()) return;
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am != null) am.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
            player = new MediaPlayer();
            if (Build.VERSION.SDK_INT >= 21) {
                AudioAttributes attributes = new AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build();
                player.setAudioAttributes(attributes);
            } else {
                player.setAudioStreamType(AudioManager.STREAM_MUSIC);
            }
            if (source.startsWith("/")) player.setDataSource(source);
            else player.setDataSource(this, Uri.parse(source));
            player.setLooping(repeat);
            player.setOnPreparedListener(mp -> {
                mp.start();
                setStatus("جارٍ تشغيل " + currentPlayLabel);
            });
            player.setOnCompletionListener(mp -> {
                if (repeat) {
                    try { mp.seekTo(0); mp.start(); } catch (Exception ignored) {}
                } else if (playIndex + 1 < playSources.size()) {
                    playIndex++;
                    playCurrent();
                } else {
                    setStatus("انتهى التشغيل");
                }
            });
            player.setOnErrorListener((mp, what, extra) -> {
                setStatus("تعذر تشغيل الصوت لهذا العنصر");
                Toast.makeText(QuranActivity.this, "تعذر تشغيل الصوت", Toast.LENGTH_SHORT).show();
                return true;
            });
            player.prepareAsync();
        } catch (Exception e) {
            setStatus("تعذر تشغيل الصوت لهذا العنصر");
            Toast.makeText(this, "تعذر تشغيل الصوت", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopPlayback() {
        stopPlaybackOnly();
        setStatus("تم إيقاف التشغيل");
    }

    private void stopPlaybackOnly() {
        try {
            if (player != null) {
                if (player.isPlaying()) player.stop();
                player.reset();
                player.release();
            }
        } catch (Exception ignored) {}
        player = null;
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (am != null) am.abandonAudioFocus(focusListener);
    }

    private void downloadSelection() {
        if (remoteSources.isEmpty()) {
            Toast.makeText(this, "حمّل المصحف أولاً", Toast.LENGTH_SHORT).show();
            return;
        }
        QuranReciters.Reciter reciter = activeReciter();
        int added = QuranOfflineStore.download(this, prefs, reciter, currentScopeKey, remoteSources, currentTitle);
        if (!remoteSources.isEmpty()) recordDownload(currentTitle, remoteSources.get(0));
        if (added > 0) {
            setStatus("تمت إضافة " + added + " ملف للتنزيل. يمكنك الاستماع دون إنترنت بعد اكتمال التنزيل.");
            Toast.makeText(this, "بدأ التنزيل للاستماع دون إنترنت", Toast.LENGTH_SHORT).show();
        } else {
            setStatus("العنصر محفوظ دون إنترنت أو طلبات التنزيل قائمة.");
        }
    }

    private void showAyahOptions(AyahRow row) {
        if (row == null) return;
        if (row.audio == null || row.audio.trim().isEmpty()) {
            row.audio = activeReciter().audioForAyah(row.global, row.surahNumber);
        }
        String[] items = {
                "نسخ الآية",
                "الاستماع بصوت القارئ المحدد",
                "تنزيل الآية بصوت القارئ المحدد",
                "معلومات الآية"
        };
        new AlertDialog.Builder(this)
                .setTitle("آية " + row.inSurah + " من سورة " + row.surahName)
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        copyText("آية " + row.inSurah, "آية " + row.inSurah + " من سورة " + row.surahName + "\n" + row.text);
                    } else if (which == 1) {
                        playSourcesList(single(row.audio), rowLabel(row));
                    } else if (which == 2) {
                        downloadSingle(row);
                    } else {
                        openAyahInfo(row);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void openSelectedAyahActions() {
        if (rows.isEmpty()) {
            Toast.makeText(this, "حمّل المحتوى أولاً", Toast.LENGTH_SHORT).show();
            return;
        }
        AyahRow selected = rows.get(0);
        for (AyahRow row : rows) {
            if (row.inSurah == selectedAyah && row.surahNumber == selectedSurah) { selected = row; break; }
        }
        showAyahOptions(selected);
    }

    private void showPageOptions() {
        if (rows.isEmpty()) {
            Toast.makeText(this, "حمّل الصفحة أولاً", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] items = {
                "نسخ الصفحة",
                "الاستماع بصوت القارئ المحدد",
                "تنزيل الصفحة بصوت القارئ المحدد",
                "معلومات الصفحة"
        };
        new AlertDialog.Builder(this)
                .setTitle("صفحة " + selectedPage)
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        StringBuilder sb = new StringBuilder("صفحة " + selectedPage + "\n");
                        for (AyahRow row : rows) sb.append("آية ").append(row.inSurah).append("\n").append(row.text).append("\n\n");
                        copyText("صفحة " + selectedPage, sb.toString());
                    } else if (which == 1) {
                        playSourcesList(remoteSources, currentTitle);
                    } else if (which == 2) {
                        downloadSelection();
                    } else {
                        openPageInfo();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void downloadSingle(AyahRow row) {
        if (row == null || row.audio == null || row.audio.trim().isEmpty()) return;
        String label = "آية " + row.inSurah + " من سورة " + row.surahName;
        QuranReciters.Reciter reciter = activeReciter();
        String key = QuranOfflineStore.key(reciter, "ayah", row.surahNumber, 0, row.global);
        int added = QuranOfflineStore.download(this, prefs, reciter, key, single(row.audio), label);
        recordDownload(label, row.audio);
        setStatus(added > 0 ? "تمت إضافة الآية للتنزيل دون إنترنت." : "الآية محفوظة أو طلب التنزيل قائم.");
    }

    private void openAyahInfo(AyahRow row) {
        Intent intent = new Intent(this, QuranInfoActivity.class);
        intent.putExtra(QuranInfoActivity.EXTRA_MODE, "ayah");
        intent.putExtra(QuranInfoActivity.EXTRA_GLOBAL, row.global);
        intent.putExtra(QuranInfoActivity.EXTRA_SURAH, row.surahNumber);
        intent.putExtra(QuranInfoActivity.EXTRA_AYAH, row.inSurah);
        startActivity(intent);
    }

    private void openPageInfo() {
        Intent intent = new Intent(this, QuranInfoActivity.class);
        intent.putExtra(QuranInfoActivity.EXTRA_MODE, "page");
        intent.putExtra(QuranInfoActivity.EXTRA_PAGE, selectedPage);
        intent.putExtra(QuranInfoActivity.EXTRA_GLOBAL, rows.isEmpty() ? selectedGlobalAyah() : rows.get(0).global);
        startActivity(intent);
    }

    private void openSurahInfo() {
        Intent intent = new Intent(this, QuranInfoActivity.class);
        intent.putExtra(QuranInfoActivity.EXTRA_MODE, "surah");
        intent.putExtra(QuranInfoActivity.EXTRA_SURAH, selectedSurah);
        startActivity(intent);
    }

    private void copyText(String label, String text) {
        try {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null) return;
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text));
            Toast.makeText(this, "تم نسخ " + label, Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {}
    }

    private void recordDownload(String title, String url) {
        try {
            JSONArray arr = new JSONArray(prefs.getString("quran_downloads", "[]"));
            JSONObject item = new JSONObject();
            item.put("title", title);
            item.put("url", url);
            item.put("type", "مصحف مسموع - دون إنترنت");
            item.put("date", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                    .format(java.util.Calendar.getInstance().getTime()));
            arr.put(item);
            prefs.putString("quran_downloads", arr.toString());
        } catch (Exception ignored) {}
    }

    private void toggleRepeat() {
        repeat = !repeat;
        prefs.putBoolean("quran_repeat", repeat);
        if (player != null) {
            try { player.setLooping(repeat); } catch (Exception ignored) {}
        }
        updateRepeatButton();
        setStatus(repeat ? "تم تفعيل التكرار" : "تم إيقاف التكرار");
    }

    private void updateRepeatButton() {
        String text = repeat ? "تكرار: نعم" : "تكرار: لا";
        btnRepeat.setText(text);
        btnRepeat.setContentDescription(text);
    }

    private void saveBookmark() {
        if (rows.isEmpty()) {
            Toast.makeText(this, "حمّل المصحف أولاً", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            JSONObject o = new JSONObject();
            o.put("audioMode", audioMode);
            o.put("kind", audioMode ? 1 : 0);
            o.put("category", category);
            o.put("mode", category);
            o.put("surah", selectedSurah);
            o.put("page", selectedPage);
            o.put("ayah", selectedAyah);
            o.put("value", category == 0 ? selectedSurah : (category == 1 ? selectedPage : selectedAyah));
            o.put("textEdition", textEdition);
            o.put("reciterId", QuranReciters.all().get(reciterIndex).id);
            o.put("audioValue", QuranReciters.all().get(reciterIndex).id);
            o.put("writtenReciter", prefs.getString("quran_written_reciter", "ar.alafasy"));
            o.put("rowLabel", scopeTitle());
            prefs.putString(audioMode ? "quran_audio_position" : "quran_text_position", o.toString());
            Toast.makeText(this, "تم حفظ الموضع", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "تعذر حفظ الموضع", Toast.LENGTH_SHORT).show();
        }
    }

    private void restoreBookmarkSilently(boolean load) {
        String preferredKey = audioMode ? "quran_audio_position" : "quran_text_position";
        String fallbackKey = audioMode ? "quran_text_position" : "quran_audio_position";
        String saved = prefs.getString(preferredKey, "");
        if (saved == null || saved.trim().isEmpty()) saved = prefs.getString(fallbackKey, "");
        if (saved == null || saved.trim().isEmpty()) {
            audioMode = prefs.getBoolean("quran_audio_mode", audioMode);
            category = prefs.getInt("quran_category", category);
            textEdition = prefs.getString("quran_text_edition", TEXT_IDS[0]);
            reciterIndex = QuranReciters.indexOf(prefs.getString("quran_audio_reciter", "ar.alafasy"));
            selectedSurah = 1;
            selectedPage = QuranMeta.surahFirstPage(this, 1);
            selectedAyah = 1;
            updateButtons();
            setStatus("اختر السورة أو الصفحة أو الآية من القوائم المنبثقة.");
            if (load) loadSelection();
            return;
        }
        try {
            JSONObject o = new JSONObject(saved);
            int kind = o.optInt("kind", o.optBoolean("audioMode", audioMode) ? 1 : 0);
            audioMode = kind == 1;
            category = o.optInt("category", o.optInt("mode", 0));
            if (category < 0 || category > 2) category = 0;
            selectedSurah = o.optInt("surah", 1);
            if (selectedSurah < 1 || selectedSurah > 114) selectedSurah = 1;
            selectedPage = o.optInt("page", QuranMeta.surahFirstPage(this, selectedSurah));
            if (selectedPage < 1 || selectedPage > 604) selectedPage = QuranMeta.surahFirstPage(this, selectedSurah);
            selectedAyah = o.optInt("ayah", 1);
            textEdition = o.optString("textEdition", TEXT_IDS[0]);
            String reciterId = o.optString("reciterId", o.optString("audioValue", "ar.alafasy"));
            reciterIndex = QuranReciters.indexOf(reciterId);
            String written = o.optString("writtenReciter", "");
            if (!written.trim().isEmpty()) prefs.putString("quran_written_reciter", written);
            lastTextEdition = textEdition;
            lastWrittenReciter = prefs.getString("quran_written_reciter", "ar.alafasy");
            lastAudioReciter = QuranReciters.all().get(reciterIndex).id;
            updateButtons();
            setStatus("آخر موضع محفوظ: " + scopeTitle());
            if (load) loadSelection();
        } catch (Exception ignored) {
            restoringSilently = false;
            selectedSurah = 1;
            selectedPage = QuranMeta.surahFirstPage(this, 1);
            selectedAyah = 1;
            updateButtons();
            if (load) loadSelection();
        }
    }

    private void restoreBookmark() {
        String key = audioMode ? "quran_audio_position" : "quran_text_position";
        String saved = prefs.getString(key, "");
        if (saved == null || saved.trim().isEmpty()) {
            Toast.makeText(this, "لا يوجد موضع محفوظ", Toast.LENGTH_SHORT).show();
            return;
        }
        restoreBookmarkSilently(false);
        loadSelection();
    }

    private QuranReciters.Reciter activeReciter() {
        if (!audioMode) return QuranReciters.find(prefs.getString("quran_written_reciter", "ar.alafasy"));
        return QuranReciters.all().get(reciterIndex);
    }

    private String scopeTitle() {
        if (category == 0) return "سورة " + QuranMeta.surahName(this, selectedSurah);
        if (category == 1) return "صفحة " + selectedPage;
        return "آية " + selectedAyah + " من سورة " + QuranMeta.surahName(this, selectedSurah);
    }

    private String downloadLabel() {
        if (category == 0) return "تنزيل السورة";
        if (category == 1) return "تنزيل الصفحة";
        return "تنزيل الآية";
    }

    private String pickLabel() {
        if (category == 0) return "اختر سورة من القائمة";
        if (category == 1) return "اختر سورة ثم صفحة من القائمة";
        return "اختر سورة ثم صفحة ثم آية من القائمة";
    }

    private void updateButtons() {
        String kindText = audioMode ? "النوع: مسموع" : "النوع: مكتوب";
        btnKind.setText(kindText);
        btnKind.setContentDescription("نوع المصحف الحالي. " + kindText);

        String categoryText = "الفئة: " + MODE_LABELS[category];
        btnCategory.setText(categoryText);
        btnCategory.setContentDescription("فئة العرض الحالية. " + categoryText);

        btnReciter.setVisibility(audioMode ? View.VISIBLE : View.GONE);
        btnText.setVisibility(audioMode ? View.GONE : View.VISIBLE);
        fontRow.setVisibility(audioMode ? View.GONE : View.VISIBLE);

        btnReciter.setText("القارئ: " + QuranReciters.all().get(reciterIndex).name);
        btnReciter.setContentDescription(btnReciter.getText().toString());
        btnText.setText("الرسم: " + textLabel(textEdition));
        btnText.setContentDescription(btnText.getText().toString());

        btnPick.setText(pickLabel());
        btnPick.setContentDescription(pickLabel());
        btnPlay.setText(audioMode ? "تشغيل الكل" : "استمع بالقارئ المختار");
        btnPlay.setContentDescription(btnPlay.getText().toString());
        btnDownload.setText(downloadLabel());
        btnDownload.setContentDescription(downloadLabel());

        btnNight.setText(night ? "الوضع النهاري" : "الوضع الليلي");
        btnNight.setContentDescription(btnNight.getText().toString());

        btnSurahInfo.setText("معلومات عن سورة " + QuranMeta.surahName(this, selectedSurah));
        btnSurahInfo.setContentDescription(btnSurahInfo.getText().toString());
    }

    private static String textLabel(String id) {
        for (int i = 0; i < TEXT_IDS.length; i++) {
            if (TEXT_IDS[i].equals(id)) return TEXT_LABELS[i];
        }
        return TEXT_LABELS[0];
    }

    private void changeFont(int delta) {
        fontSize = Math.max(14, Math.min(42, fontSize + delta));
        prefs.putInt("quran_font_size", fontSize);
        adapter.notifyDataSetChanged();
        setStatus("حجم الخط: " + fontSize);
    }

    private void toggleNight() {
        night = !night;
        prefs.putBoolean("quran_night", night);
        applyTheme();
    }

    private void applyTheme() {
        root.setBackgroundColor(night ? Color.parseColor("#101810") : Color.parseColor("#F6F8F5"));
        tvStatus.setTextColor(night ? Color.WHITE : Color.parseColor("#555555"));
        btnNight.setText(night ? "الوضع النهاري" : "الوضع الليلي");
        btnNight.setContentDescription(btnNight.getText().toString());
        adapter.notifyDataSetChanged();
    }

    private void setStatus(String text) {
        tvStatus.setText(text);
        tvStatus.setContentDescription(text);
    }

    private String rowLabel(AyahRow row) {
        if (row == null) return currentTitle;
        if (!audioMode) return "آية " + row.inSurah + " من سورة " + row.surahName;
        QuranReciters.Reciter reciter = activeReciter();
        if (reciter.isSurahOnly()) return "سورة " + row.surahNumber + " - " + row.surahName;
        return "آية " + row.inSurah + " من سورة " + row.surahName;
    }

    private static List<String> single(String value) {
        List<String> list = new ArrayList<>();
        list.add(value);
        return list;
    }

    private static String stripBom(String text) {
        if (text == null) return "";
        if (text.length() > 0 && text.charAt(0) == '\uFEFF') return text.substring(1);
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
            while ((line = reader.readLine()) != null) sb.append(line).append('\n');
            return sb.toString();
        } finally {
            if (stream != null) {
                try { stream.close(); } catch (Exception ignored) {}
            }
            if (connection != null) connection.disconnect();
        }
    }

    @Override
    protected void onDestroy() {
        stopPlaybackOnly();
        super.onDestroy();
    }
}
