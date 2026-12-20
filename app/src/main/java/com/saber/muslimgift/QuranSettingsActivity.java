package com.saber.muslimgift;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

public class QuranSettingsActivity extends Activity {
    private static final String[] TEXT_IDS = {
            "quran-uthmani", "quran-simple", "quran-tajweed", "quran-uthmani-min", "quran-simple-enhanced"
    };
    private static final String[] TEXT_LABELS = {
            "حفص - رسم عثماني", "حفص - نص مبسط", "حفص - تجويد", "حفص - رسم مصغّر", "نص مبسط منقّح"
    };

    private Prefs prefs;
    private Button written;
    private Button audio;
    private Button text;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quran_settings);
        prefs = new Prefs(this);
        written = findViewById(R.id.btnQuranWrittenReciter);
        audio = findViewById(R.id.btnQuranAudioReciter);
        text = findViewById(R.id.btnQuranTextEdition);
        status = findViewById(R.id.tvQuranSettingsStatus);

        written.setOnClickListener(v -> pickReciter("quran_written_reciter", written, "قارئ المصحف المكتوب"));
        audio.setOnClickListener(v -> pickReciter("quran_audio_reciter", audio, "القارئ المختار للمصحف المسموع"));
        text.setOnClickListener(v -> pickTextEdition());
        findViewById(R.id.btnQuranSettingsClose).setOnClickListener(v -> finish());
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        String writtenId = prefs.getString("quran_written_reciter", "ar.alafasy");
        String audioId = prefs.getString("quran_audio_reciter", "ar.alafasy");
        String edition = prefs.getString("quran_text_edition", TEXT_IDS[0]);
        written.setText("قارئ المصحف المكتوب: " + QuranReciters.find(writtenId).name);
        written.setContentDescription(written.getText().toString());
        audio.setText("القارئ المختار للمصحف المسموع: " + QuranReciters.find(audioId).name);
        audio.setContentDescription(audio.getText().toString());
        text.setText("رسم المصحف المكتوب: " + labelFor(edition));
        text.setContentDescription(text.getText().toString());
    }

    private void pickReciter(String key, Button button, String title) {
        String[] names = new String[QuranReciters.all().size()];
        for (int i = 0; i < names.length; i++) names[i] = QuranReciters.all().get(i).name;
        String current = prefs.getString(key, "ar.alafasy");
        int checked = QuranReciters.indexOf(current);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setSingleChoiceItems(names, checked, (dialog, which) -> {
                    prefs.putString(key, QuranReciters.all().get(which).id);
                    dialog.dismiss();
                    refresh();
                    status.setText("تم الحفظ: " + QuranReciters.all().get(which).name);
                    status.setContentDescription(status.getText().toString());
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void pickTextEdition() {
        String current = prefs.getString("quran_text_edition", TEXT_IDS[0]);
        int checked = 0;
        for (int i = 0; i < TEXT_IDS.length; i++) {
            if (TEXT_IDS[i].equals(current)) checked = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("رسم المصحف المكتوب")
                .setSingleChoiceItems(TEXT_LABELS, checked, (dialog, which) -> {
                    prefs.putString("quran_text_edition", TEXT_IDS[which]);
                    dialog.dismiss();
                    refresh();
                    status.setText("تم الحفظ: " + TEXT_LABELS[which]);
                    status.setContentDescription(status.getText().toString());
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static String labelFor(String id) {
        for (int i = 0; i < TEXT_IDS.length; i++) {
            if (TEXT_IDS[i].equals(id)) return TEXT_LABELS[i];
        }
        return TEXT_LABELS[0];
    }
}
