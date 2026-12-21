package com.saber.muslimgift;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

public class AskMeActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ask_me);

        final EditText etDream = findViewById(R.id.etDream);
        final EditText etFatwa = findViewById(R.id.etFatwa);
        final TextView tvResult = findViewById(R.id.tvAskResult);

        Button btnDream = findViewById(R.id.btnSearchDream);
        Button btnFatwa = findViewById(R.id.btnSearchFatwa);

        btnDream.setOnClickListener(v -> {
            String q = etDream.getText().toString().trim();
            if (q.isEmpty()) { Toast.makeText(this, "اكتب الحلم أولاً", Toast.LENGTH_SHORT).show(); return; }
            String query = "تفسير حلم " + q + " site:islamweb.net OR site:binbaz.org.sa OR site:islamqa.info OR site:dorar.net";
            openSearch(query);
            tvResult.setText("تم فتح البحث عن تفسير الحلم في مصادر موثوقة. راجع النتيجة وتحقق من اسم العالم/المصدر/الكتاب أو رقم الفتوى داخل الصفحة.");
        });

        btnFatwa.setOnClickListener(v -> {
            String q = etFatwa.getText().toString().trim();
            if (q.isEmpty()) { Toast.makeText(this, "اكتب السؤال أولاً", Toast.LENGTH_SHORT).show(); return; }
            String query = "فتوى " + q + " site:islamweb.net OR site:binbaz.org.sa OR site:islamqa.info OR site:dorar.net";
            openSearch(query);
            tvResult.setText("تم فتح البحث عن الفتوى في مصادر موثوقة. راجع النتيجة وتحقق من اسم العالم/المصدر/الكتاب أو رقم الفتوى داخل الصفحة.");
        });
    }

    private void openSearch(String query) {
        try {
            String url = "https://www.google.com/search?q=" + URLEncoder.encode(query, "UTF-8");
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(i);
        } catch (UnsupportedEncodingException e) {
            Toast.makeText(this, "تعذر فتح البحث", Toast.LENGTH_SHORT).show();
        }
    }
}
