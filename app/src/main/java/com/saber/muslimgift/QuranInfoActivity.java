package com.saber.muslimgift;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class QuranInfoActivity extends Activity {
    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_GLOBAL = "global";
    public static final String EXTRA_SURAH = "surah";
    public static final String EXTRA_AYAH = "ayah";
    public static final String EXTRA_PAGE = "page";

    private Prefs prefs;
    private TextView tvTitle;
    private TextView tvBody;
    private String body;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        Intent intent = getIntent();
        String mode = intent.getStringExtra(EXTRA_MODE);
        int global = intent.getIntExtra(EXTRA_GLOBAL, 0);
        int surah = intent.getIntExtra(EXTRA_SURAH, 1);
        int ayah = intent.getIntExtra(EXTRA_AYAH, 1);
        int page = intent.getIntExtra(EXTRA_PAGE, 1);

        boolean night = prefs.getBoolean("quran_night", false);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(night ? Color.parseColor("#101810") : Color.parseColor("#F6F8F5"));
        int pad = dp(14);

        tvTitle = new TextView(this);
        tvTitle.setTextSize(20);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setTextColor(night ? Color.WHITE : Color.parseColor("#14532D"));
        tvTitle.setPadding(pad, pad, pad, dp(8));
        if (android.os.Build.VERSION.SDK_INT >= 17) tvTitle.setTextDirection(android.view.View.TEXT_DIRECTION_RTL);
        root.addView(tvTitle);

        tvBody = new TextView(this);
        tvBody.setTextSize(16);
        tvBody.setTextColor(night ? Color.WHITE : Color.parseColor("#1A1A1A"));
        tvBody.setPadding(pad, dp(6), pad, pad);
        tvBody.setLineSpacing(4f, 1f);
        tvBody.setTextIsSelectable(true);
        if (android.os.Build.VERSION.SDK_INT >= 17) tvBody.setTextDirection(android.view.View.TEXT_DIRECTION_RTL);
        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        scroll.addView(tvBody);
        root.addView(scroll);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER);
        buttons.setPadding(pad, dp(6), pad, pad);
        Button copy = new Button(this);
        copy.setText("نسخ المعلومات");
        copy.setOnClickListener(v -> copyBody());
        Button close = new Button(this);
        close.setText("إغلاق");
        close.setOnClickListener(v -> finish());
        buttons.addView(copy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        buttons.addView(close, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(buttons);
        setContentView(root);

        if ("surah".equals(mode)) {
            renderSurah(surah);
        } else if ("page".equals(mode)) {
            renderPage(page);
        } else {
            renderAyah(global, surah, ayah);
        }
    }

    private void renderSurah(int surah) {
        tvTitle.setText("معلومات عن سورة " + QuranMeta.surahName(this, surah));
        StringBuilder sb = new StringBuilder();
        sb.append("اسم السورة: ").append(QuranMeta.surahName(this, surah)).append('\n');
        sb.append("رقم السورة في المصحف: ").append(surah).append('\n');
        sb.append("ترتيب النزول: ").append(QuranMeta.surahRevelationOrder(this, surah)).append('\n');
        sb.append("عدد الآيات: ").append(QuranMeta.surahAyahCount(this, surah)).append('\n');
        sb.append("مكية أم مدنية: ").append(QuranMeta.revelationLabel(this, surah)).append('\n');
        sb.append("مكان النزول: ").append(QuranMeta.revelationPlace(this, surah)).append('\n');
        sb.append("وقت النزول: ").append(QuranMeta.revelationTime(this, surah)).append('\n');
        sb.append("الصفحات: من ").append(QuranMeta.surahFirstPage(this, surah))
                .append(" إلى ").append(QuranMeta.surahLastPage(this, surah)).append('\n');
        sb.append("الأجزاء: من ").append(QuranMeta.surahJuzStart(this, surah))
                .append(" إلى ").append(QuranMeta.surahJuzEnd(this, surah)).append('\n');
        sb.append("الأحزاب: من ").append(QuranMeta.surahHizbStart(this, surah))
                .append(" إلى ").append(QuranMeta.surahHizbEnd(this, surah)).append('\n');
        sb.append("الأرباع: من ").append(QuranMeta.surahQuarterStart(this, surah))
                .append(" إلى ").append(QuranMeta.surahQuarterEnd(this, surah)).append('\n');
        sb.append("\nمن تفسير الميسر - مجمع الملك فهد:\n")
                .append(clip(QuranMeta.surahIntro(this, surah), 3000)).append('\n');
        sb.append("\nسبب النزول والفوائد من تفسير البغوي:\n")
                .append(clip(QuranMeta.surahReason(this, surah), 3000));
        setBody(sb.toString());
    }

    private void renderPage(int page) {
        tvTitle.setText("معلومات عن صفحة " + page);
        JSONArray ayahs = QuranMeta.pageAyahs(this, page);
        StringBuilder sb = new StringBuilder();
        sb.append("رقم الصفحة: ").append(page).append('\n');
        sb.append("عدد الآيات: ").append(ayahs.length()).append('\n');
        if (ayahs.length() > 0) {
            JSONObject first = ayahs.optJSONObject(0);
            JSONObject last = ayahs.optJSONObject(ayahs.length() - 1);
            sb.append("أول آية: ").append(first == null ? 1 : first.optInt("g", 1)).append('\n');
            sb.append("آخر آية: ").append(last == null ? 1 : last.optInt("g", 1)).append('\n');
            Set<String> names = new LinkedHashSet<>();
            int minJuz = 31;
            int maxJuz = 0;
            int minQuarter = 241;
            int maxQuarter = 0;
            for (int i = 0; i < ayahs.length(); i++) {
                JSONObject ayah = ayahs.optJSONObject(i);
                if (ayah == null) continue;
                names.add(QuranMeta.surahName(this, ayah.optInt("s", 1)));
                minJuz = Math.min(minJuz, ayah.optInt("j", 1));
                maxJuz = Math.max(maxJuz, ayah.optInt("j", 1));
                minQuarter = Math.min(minQuarter, ayah.optInt("q", 1));
                maxQuarter = Math.max(maxQuarter, ayah.optInt("q", 1));
            }
            sb.append("السور في الصفحة: ").append(join(names)).append('\n');
            if (maxJuz > 0) sb.append("الأجزاء: ").append(minJuz).append(" - ").append(maxJuz).append('\n');
            if (maxQuarter > 0) {
                sb.append("الأحزاب: ").append(QuranMeta.hizbFromQuarter(minQuarter))
                        .append(" - ").append(QuranMeta.hizbFromQuarter(maxQuarter)).append('\n');
                sb.append("الأرباع: ").append(QuranMeta.quarterInHizb(minQuarter))
                        .append(" - ").append(QuranMeta.quarterInHizb(maxQuarter)).append('\n');
            }
        }
        sb.append("\nجارٍ تحميل تفسير أول آية في الصفحة...");
        setBody(sb.toString());
        JSONObject first = ayahs.length() > 0 ? ayahs.optJSONObject(0) : null;
        final int global = first == null ? 1 : first.optInt("g", 1);
        final String prefix = sb.toString();
        QuranInfoUtil.load(this, prefs, global, result -> {
            String text = prefix.replace("جارٍ تحميل تفسير أول آية في الصفحة...", "معلومات أول آية في الصفحة:");
            text += "\n\n" + wording(result);
            setBody(text);
        });
    }

    private void renderAyah(int global, int surah, int ayah) {
        JSONObject meta = QuranMeta.ayahByGlobal(this, global);
        if (meta == null) {
            meta = new JSONObject();
            try {
                meta.put("s", surah);
                meta.put("a", ayah);
                meta.put("g", global);
                meta.put("p", QuranMeta.surahFirstPage(this, surah));
                meta.put("j", 1);
                meta.put("q", 1);
            } catch (Exception ignored) {}
        }
        int actualSurah = meta.optInt("s", surah);
        int actualAyah = meta.optInt("a", ayah);
        tvTitle.setText("آية " + actualAyah + " من سورة " + QuranMeta.surahName(this, actualSurah));
        String prefix = "رقم الآية: " + actualAyah + "\n"
                + "الرقم العالمي: " + (global > 0 ? global : meta.optInt("g", 1)) + "\n"
                + QuranMeta.ayahLocationLine(this, meta)
                + "\n\nجارٍ تحميل التفسير والإعراب وسبب النزول...";
        setBody(prefix);
        QuranInfoUtil.load(this, prefs, global, result -> {
            String text = prefix.replace("جارٍ تحميل التفسير والإعراب وسبب النزول...", wording(result));
            setBody(text);
        });
    }

    private String wording(QuranInfoUtil.Result result) {
        if (result == null) return "تعذر تحميل المعلومات.";
        StringBuilder sb = new StringBuilder();
        sb.append("سبب النزول (من تفسير البغوي):\n").append(result.reason).append('\n');
        sb.append("\nالتفسير الميسر - مجمع الملك فهد:\n").append(result.tafsir).append('\n');
        sb.append("\nالإعراب والفوائد (من تفسير البغوي):\n").append(result.irab);
        return sb.toString();
    }

    private void setBody(String text) {
        body = text == null ? "" : text;
        tvBody.setText(body);
    }

    private void copyBody() {
        try {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null) return;
            clipboard.setPrimaryClip(ClipData.newPlainText("معلومات المصحف", body));
            Toast.makeText(this, "تم نسخ المعلومات", Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {}
    }

    private static String join(Set<String> values) {
        List<String> list = new ArrayList<>(values);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append("، ");
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    private static String clip(String text, int limit) {
        String value = text == null ? "" : text.trim();
        if (value.length() <= limit) return value;
        return value.substring(0, limit).trim() + "...";
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
