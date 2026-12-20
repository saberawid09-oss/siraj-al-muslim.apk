package com.saber.muslimgift;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

public class LibraryActivity extends Activity {
    private final String[] names = {
            "بث مباشر من الحرم المكي (قناة الصلاة)",
            "بث مباشر من المسجد النبوي",
            "إذاعة القرآن الكريم من مكة المكرمة",
            "إذاعة السنة النبوية",
            "إذاعة التلاوات والترتيل",
            "الموقع الرسمي للشيخ ابن باز",
            "اللجنة الدائمة للبحوث العلمية والإفتاء (السعودية)",
            "موقع الإسلام سؤال وجواب",
            "الألوكة (المكتبة العلمية)",
            "دار الإفتاء المصرية",
            "الهيئة العامة للشؤون الإسلامية والأوقاف (الإمارات)",
            "مجمع الملك فهد لطباعة المصحف الشريف",
            "المكتبة الوقفية (كتب إسلامية)",
            "موقع السنة النبوية (الموسوعة الحديثية)",
            "الأربعون النووية وتتمتها -ابن رجب",
            "شرح الأربعين النووية -الشيخ ابن باز",
            "صحيح البخاري -طبعة السلطانية",
            "صحيح مسلم -طبعة الأوقاف السعودية",
            "حصن المسلم -سعيد القحطاني",
            "الجامع لأحكام الصلاة وصفة صلاة النبي ﷺ",
            "أصل صفة صلاة النبي ﷺ -الألباني",
            "أحكام الأضحية والزكاة -ابن عثيمين",
            "أحاديث الصيام أحكام وآداب -الفوزان",
            "الصيام ورمضان في السنة والقرآن",
            "تربية الأولاد في الإسلام -عبد الله علوان",
            "القواعد العشر في تربية الأبناء",
            "الأصول الثلاثة وشروط الصلاة والقواعد الأربع"
    };

    private final String[] urls = {
            "https://www.youtube.com/@MakkahLive",
            "https://www.youtube.com/@MadinahLive",
            "https://qurango.net/radio/tarateel",
            "https://qurango.net/radio/sahabah",
            "https://qurango.net/radio/mishary_alafasi",
            "https://binbaz.org.sa",
            "https://www.alifta.gov.sa",
            "https://islamqa.info/ar",
            "https://www.alukah.net",
            "https://dar-alifta.org",
            "https://www.awqaf.gov.ae",
            "https://qurancomplex.gov.sa",
            "https://waqfeya.net",
            "https://sunnah.com",
            "https://waqfeya.net/books/%D8%A7%D9%84%D8%A3%D8%B1%D8%A8%D8%B9%D9%88%D9%86-%D8%A7%D9%84%D9%86%D9%88%D9%88%D9%8A%D8%A9-%D9%88%D8%AA%D8%AA%D9%85%D8%AA%D9%87%D8%A7-0a96a40e624b4e2ea937e703e9d30c36",
            "https://binbaz.org.sa/books/418/%D8%B4%D8%B1%D8%AD-%D8%A7%D9%84%D8%A7%D8%B1%D8%A8%D8%B9%D9%8A%D9%86-%D8%A7%D9%84%D9%86%D9%88%D9%88%D9%8A%D8%A9",
            "https://turath.io/book/1681",
            "https://waqfeya.net/books/%D8%B5%D8%AD%D9%8A%D8%AD-%D9%85%D8%B3%D9%84%D9%85-%D8%B7-%D8%A7%D9%84%D8%A3%D9%88%D9%82%D8%A7%D9%81-%D8%A7%D9%84%D8%B3%D8%B9%D9%88%D8%AF%D9%8A%D8%A9-4d266cfa59bd4d45a999a65184679a5b",
            "https://ar.islamway.net/book/38/%D8%AD%D8%B5%D9%86-%D8%A7%D9%84%D9%85%D8%B3%D9%84%D9%85",
            "https://waqfeya.net/books/%D8%A7%D9%84%D8%AC%D8%A7%D9%85%D8%B9-%D9%84%D8%A3%D8%AD%D9%83%D8%A7%D9%85-%D8%A7%D9%84%D8%B5%D9%84%D8%A7%D8%A9-%D9%88%D8%B5%D9%81%D8%A9-%D8%B5%D9%84%D8%A7%D8%A9-%D8%A7%D9%84%D9%86%D8%A8%D9%8A-%D8%B5%D9%84%D9%89-%D8%A7%D9%84%D9%84%D9%87-%D8%B9%D9%84%D9%8A%D9%87-%D9%88%D8%B3%D9%84%D9%85-1197fff791c54e53b050f6111d8b9eec",
            "https://waqfeya.net/books/%D8%A3%D8%B5%D9%84-%D8%B5%D9%81%D8%A9-%D8%B5%D9%84%D8%A7%D8%A9-%D8%A7%D9%84%D9%86%D8%A8%D9%8A-%D8%B5%D9%84%D9%89-%D8%A7%D9%84%D9%84%D9%87-%D8%B9%D9%84%D9%8A%D9%87-%D9%88%D8%B3%D9%84%D9%85-%D9%85%D9%86-%D8%A7%D9%84%D8%AA%D9%83%D8%A8%D9%8A%D8%B1-%D8%A5%D9%84%D9%89-%D8%A7%D9%84%D8%AA%D8%B3%D9%84%D9%8A%D9%85-%D9%83%D8%A3%D9%86%D9%83-%D8%AA%D8%B1%D8%A7%D9%87%D8%A7-fa1fb5f8b5244fdfa2ba6fe4fb08ccd1",
            "https://waqfeya.net/books/%D8%A3%D8%AD%D9%83%D8%A7%D9%85-%D8%A7%D9%84%D8%A3%D8%B6%D8%AD%D9%8A%D8%A9-%D9%88%D8%A7%D9%84%D8%B2%D9%83%D8%A7%D8%A9-1473727fe9b14535bda48a2bc6928e52",
            "https://waqfeya.net/books/%D8%A3%D8%AD%D8%A7%D8%AF%D9%8A%D8%AB-%D8%A7%D9%84%D8%B5%D9%8A%D8%A7%D9%85-%D8%A3%D8%AD%D9%83%D8%A7%D9%85-%D9%88%D8%A2%D8%AF%D8%A7%D8%A8-fe9bdd0e48154d7ba23f8e752f47da85",
            "https://waqfeya.net/books/%D8%A7%D9%84%D8%B5%D9%8A%D8%A7%D9%85-%D9%88%D8%B1%D9%85%D8%B6%D8%A7%D9%86-%D9%81%D9%8A-%D8%A7%D9%84%D8%B3%D9%86%D8%A9-%D9%88%D8%A7%D9%84%D9%82%D8%B1%D8%A2%D9%86-6dab4eb7792c4a5d969f43560ae55871",
            "https://waqfeya.net/books/%D8%AA%D8%B1%D8%A8%D9%8A%D8%A9-%D8%A7%D9%84%D8%A3%D9%88%D9%84%D8%A7%D8%AF-%D9%81%D9%8A-%D8%A7%D9%84%D8%A5%D8%B3%D9%84%D8%A7%D9%852-18110349fd514f77a5cdfab86b47a48a",
            "https://waqfeya.net/books/%D8%A7%D9%84%D9%82%D9%88%D8%A7%D8%B9%D8%AF-%D8%A7%D9%84%D8%B9%D8%B4%D8%B1-%D8%A3%D9%87%D9%85-%D8%A7%D9%84%D9%82%D9%88%D8%A7%D8%B9%D8%AF-%D9%81%D9%8A-%D8%AA%D8%B1%D8%A8%D9%8A%D8%A9-%D8%A7%D9%84%D8%A3%D8%A8%D9%86%D8%A7%D8%A1/fee46b9b359546e3abd13146d35eb3f3",
            "https://waqfeya.net/books/%D8%A7%D9%84%D8%A3%D8%B5%D9%88%D9%84-%D8%A7%D9%84%D8%AB%D9%84%D8%A7%D8%AB%D8%A9-%D9%88%D8%B4%D8%B1%D9%88%D8%B7-%D8%A7%D9%84%D8%B5%D9%84%D8%A7%D8%A9-%D9%88%D8%A7%D9%84%D9%82%D9%88%D8%A7%D8%B9%D8%AF-%D8%A7%D9%84%D8%A3%D8%B1%D8%A8%D8%B9-%D9%88%D9%83%D8%AA%D8%A7%D8%A8-%D8%A7%D9%84%D8%AA%D9%88%D8%AD%D9%8A%D8%AF-%D9%88%D9%83%D8%B4%D9%81-%D8%A7%D9%84%D8%B4%D8%A8%D9%87%D8%A7%D8%AA-%D9%88%D8%A7%D9%84%D9%88%D8%A7%D8%AC%D8%A8%D8%A7%D8%AA-%D8%A7%D9%84%D9%85%D8%AA%D8%AD%D8%AA%D9%85%D8%A7%D8%AA-%D9%88%D8%A7%D9%84%D8%A3%D8%B1%D8%A8%D8%B9%D9%88%D9%86-%D8%A7%D9%84%D9%86%D9%88%D9%88%D9%8A%D8%A9-0e314d284e4a4937adada247e6fe8ce1"
    };

    private final String[] downloadUrls = {
            "", "", "", "", "", "", "", "", "", "", "", "", "", "",
            "https://archive.org/download/FP52927/52927.pdf",
            "https://binbaz.org.sa/books/pdf/32534",
            "https://files.turath.io/pdf//sbkhbugha/151449.pdf",
            "https://archive.org/download/fp121852_202507/121852.pdf",
            "https://books.islamway.net/1/608/15_SAQhtani_HossnMoslimM.pdf",
            "https://archive.org/download/waq90389/90389.pdf",
            "https://archive.org/download/FP70398/70398.pdf",
            "https://archive.org/download/58647/58647.pdf",
            "https://archive.org/download/FP52072/52072.pdf",
            "https://archive.org/download/fp40091_202502/40091.pdf",
            "https://archive.org/download/FP32973/32973.pdf",
            "https://archive.org/download/WAQ125892/02_125892.pdf",
            "https://archive.org/download/WAQ142034/142034.pdf"
    };

    private final String[] categories = {
            "بث مباشر", "بث مباشر", "إذاعة", "إذاعة", "إذاعة",
            "موقع سعودي", "موقع سعودي", "موقع سعودي", "موقع سعودي",
            "موقع مصري", "موقع إماراتي", "موقع سعودي", "مكتبة كتب", "حديث",
            "كتاب - حديث", "كتاب - شرح حديث", "كتاب - حديث", "كتاب - حديث", "كتاب - أذكار",
            "كتاب - الصلاة", "كتاب - الصلاة", "كتاب - الزكاة والأضاحي", "كتاب - الصيام",
            "كتاب - رمضان", "كتاب - تربية الأبناء", "كتاب - تربية الأبناء", "كتاب - العقيدة والعبادات"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);
        ((TextView) findViewById(R.id.tvTitle)).setText("المكتبة الإسلامية");
        TextView sub = findViewById(R.id.tvSubtitle);
        sub.setVisibility(TextView.VISIBLE);
        sub.setText("مواقع وكتب موثوقة — افتح النص داخل التطبيق، ونزّل نسخة PDF عندما تكون متوفرة");
        String[] display = new String[names.length];
        for (int i = 0; i < names.length; i++) display[i] = names[i] + "\n" + categories[i];
        ListView lv = findViewById(R.id.listView);
        lv.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_2, android.R.id.text1, display));
        lv.setOnItemClickListener((p, v, pos, id) -> showOptions(pos));
    }

    private void showOptions(int pos) {
        String[] opts = {"فتح داخل التطبيق", "حفظ في (ما تم تنزيله)", "تنزيل الملف/الصوت إلى الجهاز", "نسخ الرابط", "مشاركة"};
        new AlertDialog.Builder(this).setTitle(names[pos]).setItems(opts, (d, which) -> {
            if (which == 0) open(pos);
            else if (which == 1) saveToDownloads(pos);
            else if (which == 2) DownloadUtil.download(this, downloadUrl(pos), downloadTitle(pos));
            else if (which == 3) copy(urls[pos]);
            else {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, names[pos] + "\n" + urls[pos]);
                startActivity(Intent.createChooser(i, "مشاركة"));
            }
        }).show();
    }

    private String downloadUrl(int pos) {
        if (pos >= 0 && pos < downloadUrls.length && !downloadUrls[pos].trim().isEmpty()) return downloadUrls[pos];
        return urls[pos];
    }

    private String downloadTitle(int pos) {
        String title = names[pos];
        if (pos >= 0 && pos < downloadUrls.length && !downloadUrls[pos].trim().isEmpty() && !title.toLowerCase().endsWith(".pdf")) {
            return title + ".pdf";
        }
        return title;
    }

    private void open(int pos) {
        try {
            Intent i = new Intent(this, WebViewActivity.class);
            i.putExtra("url", urls[pos]);
            i.putExtra("title", names[pos]);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "تعذر فتح المحتوى داخل التطبيق", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveToDownloads(int pos) {
        try {
            Prefs prefs = new Prefs(this);
            JSONArray arr = new JSONArray(prefs.getString("downloads", "[]"));
            JSONObject o = new JSONObject();
            o.put("title", names[pos]);
            o.put("url", urls[pos]);
            o.put("type", categories[pos]);
            o.put("date", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Calendar.getInstance().getTime()));
            arr.put(o);
            prefs.putString("downloads", arr.toString());
            Toast.makeText(this, "تم الحفظ في (ما تم تنزيله)", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "تعذر الحفظ", Toast.LENGTH_SHORT).show();
        }
    }

    private void copy(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("link", text));
        Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
    }
}
