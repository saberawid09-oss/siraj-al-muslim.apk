package com.saber.muslimgift;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class AzkarActivity extends Activity {
    private ListView lv;
    private EditText etSearch;
    private Switch swNotifications;
    private Prefs prefs;
    private final List<String> display = new ArrayList<>();
    private final List<int[]> refs = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private int currentGroup = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_azkar);
        prefs = new Prefs(this);
        ((TextView) findViewById(R.id.tvTitle)).setText("الأذكار اليومية");
        TextView sub = findViewById(R.id.tvSubtitle);
        sub.setVisibility(View.VISIBLE);
        sub.setText("مكتبة الأذكار المكتوبة والصوتية - " + DhikrData.count() + " ذكراً مكتوباً في " + DhikrData.GROUPS.length + " قسماً");

        lv = findViewById(R.id.listView);
        etSearch = findViewById(R.id.etZikrSearch);
        swNotifications = findViewById(R.id.swZikrNotifications);
        Button btnSalawat = findViewById(R.id.btnOpenSalawat);
        Button btnAll = findViewById(R.id.btnAllAzkarGroups);
        btnAll.setOnClickListener(v -> { currentGroup = -1; etSearch.setText(""); showGroups(); });

        swNotifications.setChecked(prefs.getBoolean("dhikr_notifications_enabled", true));
        swNotifications.setContentDescription("عرض الأذكار في إشعارات الهاتف؛ مفعّل أو متوقف");
        swNotifications.setOnCheckedChangeListener((b, on) -> {
            prefs.putBoolean("dhikr_notifications_enabled", on);
            if (on) {
                try { DhikrNotifier.scheduleNext(getApplicationContext()); } catch (Exception ignored) {}
                Toast.makeText(this, "سيتم عرض الأذكار في الإشعارات", Toast.LENGTH_SHORT).show();
            } else {
                try { DhikrNotifier.cancel(getApplicationContext()); } catch (Exception ignored) {}
                Toast.makeText(this, "تم إيقاف عرض الأذكار في الإشعارات", Toast.LENGTH_SHORT).show();
            }
        });

        btnSalawat.setOnClickListener(v -> startActivity(new android.content.Intent(this, SalawatActivity.class)));

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, display);
        lv.setAdapter(adapter);
        lv.setContentDescription("قائمة الأذكار، اختر فئّةً أو ابحث ثم اضغط على الذكر لعرضه واستماع صوته");
        lv.setOnItemClickListener((parent, view, pos, id) -> {
            if (pos < 0 || pos >= refs.size()) return;
            int[] ref = refs.get(pos);
            if (ref[0] < 0) {
                currentGroup = ref[1];
                etSearch.setText("");
                showGroup(currentGroup);
            } else {
                showDhikrDialog(ref[0], ref[1]);
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { filter(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });
        etSearch.setContentDescription("ابحث في الأذكار المكتوبة");

        int openGroup = getIntent() != null ? getIntent().getIntExtra("group_index", -1) : -1;
        if (openGroup < 0) {
            java.util.Calendar cal = java.util.Calendar.getInstance();
            int hour = cal.get(java.util.Calendar.HOUR_OF_DAY);
            if (hour >= 4 && hour < 12) openGroup = 0;
            else if (hour >= 16 || hour < 4) openGroup = 1;
        }
        if (openGroup >= 0 && openGroup < DhikrData.GROUPS.length) {
            currentGroup = openGroup;
            showGroup(openGroup);
        } else {
            showGroups();
        }
        if (prefs.getBoolean("dhikr_notifications_enabled", true)) {
            try { DhikrNotifier.scheduleNext(getApplicationContext()); } catch (Exception ignored) {}
        }
    }

    private void showGroups() {
        display.clear(); refs.clear();
        for (int i = 0; i < DhikrData.GROUPS.length; i++) {
            display.add(DhikrData.GROUPS[i] + " (" + DhikrData.ITEMS[i].length + ")");
            refs.add(new int[]{-1, i});
        }
        adapter.notifyDataSetChanged();
    }

    private void showGroup(int g) {
        display.clear(); refs.clear();
        display.add("« العودة إلى الأقسام");
        refs.add(new int[]{-2, -1});
        for (int i = 0; i < DhikrData.ITEMS[g].length; i++) {
            String t = DhikrData.ITEMS[g][i];
            display.add((i + 1) + ". " + (t.length() > 90 ? t.substring(0, 90) + "..." : t));
            refs.add(new int[]{i, g});
        }
        adapter.notifyDataSetChanged();
    }

    private void filter(String q) {
        if (q == null || q.trim().isEmpty()) { showGroups(); return; }
        String lower = q.trim().toLowerCase();
        display.clear(); refs.clear();
        for (int g = 0; g < DhikrData.GROUPS.length; g++) {
            for (int i = 0; i < DhikrData.ITEMS[g].length; i++) {
                String t = DhikrData.ITEMS[g][i];
                if (t.toLowerCase().contains(lower) || DhikrData.GROUPS[g].contains(q.trim())) {
                    display.add(DhikrData.GROUPS[g] + ": " + (t.length() > 90 ? t.substring(0, 90) + "..." : t));
                    refs.add(new int[]{i, g});
                }
            }
        }
        if (display.isEmpty()) { display.add("لا توجد نتائج"); refs.add(new int[]{-3, -1}); }
        adapter.notifyDataSetChanged();
    }

    private void showDhikrDialog(int index, int group) {
        String text = DhikrData.item(group, index);
        String sound = DhikrData.SOUND[group];
        TextView body = new TextView(this);
        body.setText(text);
        body.setTextSize(18f);
        body.setTextIsSelectable(true);
        body.setPadding(24, 16, 24, 16);
        body.setContentDescription(text);
        new AlertDialog.Builder(this)
                .setTitle(DhikrData.GROUPS[group])
                .setView(body)
                .setPositiveButton("استماع", (d, w) -> {
                    AdhanPlayer.play(getApplicationContext(), sound, DhikrData.GROUPS[group], "اضغط لإيقاف الصوت", "preview", null);
                })
                .setNeutralButton("نسخ", (d, w) -> copyText(text))
                .setNegativeButton("مشاركة", (d, w) -> shareText(text))
                .show();
    }

    private void copyText(String text) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("dhikr", text));
            Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
        } catch (Exception e) { Toast.makeText(this, "تعذر النسخ", Toast.LENGTH_SHORT).show(); }
    }
    private void shareText(String text) {
        try {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(android.content.Intent.EXTRA_TEXT, text);
            startActivity(android.content.Intent.createChooser(i, "مشاركة"));
        } catch (Exception e) { Toast.makeText(this, "تعذر المشاركة", Toast.LENGTH_SHORT).show(); }
    }
}
