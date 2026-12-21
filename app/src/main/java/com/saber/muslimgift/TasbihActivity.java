package com.saber.muslimgift;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.app.Activity;

public class TasbihActivity extends Activity {
    private int count = 0;
    private int phraseIndex = 0;
    private final String[] phrases = {
            "سبحان الله",
            "الحمد لله",
            "الله أكبر",
            "لا إله إلا الله",
            "أستغفر الله",
            "لا حول ولا قوة إلا بالله",
            "سبحان الله وبحمده سبحان الله العظيم",
            "اللهم صل وسلم على نبينا محمد"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tasbih);
        TextView tvPhrase = findViewById(R.id.tvTasbihPhrase);
        TextView tvCount = findViewById(R.id.tvCount);
        Button tap = findViewById(R.id.btnTap);
        Button reset = findViewById(R.id.btnReset);
        Button next = findViewById(R.id.btnNextPhrase);

        tap.setOnClickListener(v -> { count++; tvCount.setText(String.valueOf(count)); tvCount.announceForAccessibility("العدد " + count); });
        reset.setOnClickListener(v -> { count = 0; tvCount.setText("0"); });
        next.setOnClickListener(v -> {
            phraseIndex = (phraseIndex + 1) % phrases.length;
            tvPhrase.setText(phrases[phraseIndex]);
            count = 0; tvCount.setText("0");
        });
        Button copy = findViewById(R.id.btnCopyCount);
        if (copy != null) copy.setOnClickListener(v -> copyText(phrases[phraseIndex] + ": " + count));
        Button share = findViewById(R.id.btnShareCount);
        if (share != null) share.setOnClickListener(v -> shareText(phrases[phraseIndex] + ": " + count));
    }

    private void copyText(String text) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("tasbih", text));
            android.widget.Toast.makeText(this, "تم النسخ", android.widget.Toast.LENGTH_SHORT).show();
        } catch (Exception e) { android.widget.Toast.makeText(this, "تعذر النسخ", android.widget.Toast.LENGTH_SHORT).show(); }
    }

    private void shareText(String text) {
        try {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(android.content.Intent.EXTRA_TEXT, text);
            startActivity(android.content.Intent.createChooser(i, "مشاركة العدد"));
        } catch (Exception e) { android.widget.Toast.makeText(this, "تعذر المشاركة", android.widget.Toast.LENGTH_SHORT).show(); }
    }
}
