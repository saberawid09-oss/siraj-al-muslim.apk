package com.saber.muslimgift;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import android.app.AlertDialog;
import android.app.Activity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AgeCalculatorActivity extends Activity {
    private DatePicker datePicker;
    private EditText etName;
    private TextView tvAgeResult, tvAgeWisdom;
    private ListView listSavedAges;
    private final List<String> savedDisplay = new ArrayList<>();
    private final List<String> savedRaw = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private Prefs prefs;

    private final String[] wisdoms = {
            "قال ﷺ: «اغتنم خمساً قبل خمس: شبابك قبل هرمك، وصحتك قبل سقمك، وفراغك قبل شغلك، وغناك قبل فقرك، وحياتك قبل موتك» — رواه الحاكم (7846) وصححه الألباني في صحيح الترغيب (3355).\n\nوقال ﷺ: «نعمتان مغبون فيهما كثير من الناس: الصحة والفراغ» — رواه البخاري (6412).",
            "قال ابن مسعود رضي الله عنه: «ما ندمت على شيء ندمي على يوم غربت شمسه، نقص فيه أجلي، ولم يزد فيه عملي» — رواه ابن المبارك في الزهد، وقال الحسن البصري: «أدركت أقواماً لا يشغلهم شيء عن شيء».\n\nوقال ﷺ: «أعمار أمتي بين الستين والسبعين» — رواه الترمذي (2331) وحسّنه.",
            "قال ﷺ: «لا تزول قدما عبد يوم القيامة حتى يُسأل عن أربع: عن عمره فيم أفناه، وعن علمه ماذا عمل فيه، وعن ماله من أين اكتسبه وفيم أنفقه، وعن جسمه فيم أبلاه» — رواه الترمذي (2417) وحسّنه الألباني.",
            "قال ﷺ: «من كان آخر كلامه لا إله إلا الله دخل الجنة» — رواه أبو داود (3116) وصححه الألباني.\n\nوقال ﷺ لرجل: «أعِنّي على نفسك بكثرة السجود» — رواه مسلم (489).",
            "قال ﷺ: «المرء مع من أحب» — متفق عليه (البخاري 6168، مسلم 2640).\n\nوقال عمر رضي الله عنه: «حاسبوا أنفسكم قبل أن تحاسبوا» — أثر مشهور.",
            "قال ﷺ: «الدال على الخير كفاعله» — رواه مسلم (1893).\n\nوقال ﷺ: «إذا مات ابن آدم انقطع عمله إلا من ثلاث: صدقة جارية، أو علم ينتفع به، أو ولد صالح يدعو له» — رواه مسلم (1631).",
            "قال ﷺ: «الطهور شطر الإيمان، والحمد لله تملأ الميزان» — رواه مسلم (223).\n\nوقال تعالى: ﴿وَمَا تَقَدَّمُوا لِأَنفُسِكُم مِّنْ خَيْرٍ تَجِدُوهُ عِندَ اللَّهِ﴾ — البقرة 110."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_age);
        prefs = new Prefs(this);
        datePicker = findViewById(R.id.datePicker);
        etName = findViewById(R.id.etPersonName);
        tvAgeResult = findViewById(R.id.tvAgeResult);
        tvAgeWisdom = findViewById(R.id.tvAgeWisdom);
        listSavedAges = findViewById(R.id.listSavedAges);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, savedDisplay);
        listSavedAges.setAdapter(adapter);

        findViewById(R.id.btnCalcAge).setOnClickListener(v -> calcAge());
        findViewById(R.id.btnSaveAge).setOnClickListener(v -> saveAge());
        findViewById(R.id.btnShareAge).setOnClickListener(v -> shareAge());

        listSavedAges.setOnItemClickListener((p, v, pos, id) -> showSavedOptions(pos));
        loadSaved();
    }

    private String lastResult = "";

    private void calcAge() {
        int day = datePicker.getDayOfMonth();
        int month = datePicker.getMonth() + 1;
        int year = datePicker.getYear();
        Calendar birth = Calendar.getInstance();
        birth.set(year, month - 1, day, 0, 0, 0);
        birth.set(Calendar.MILLISECOND, 0);
        Calendar now = Calendar.getInstance();
        if (birth.after(now)) {
            tvAgeResult.setText("تاريخ الميلاد في المستقبل! اختر تاريخاً صحيحاً.");
            return;
        }
        long diffMs = now.getTimeInMillis() - birth.getTimeInMillis();
        long totalDays = diffMs / (1000L * 60 * 60 * 24);
        int years = now.get(Calendar.YEAR) - birth.get(Calendar.YEAR);
        int months = now.get(Calendar.MONTH) - birth.get(Calendar.MONTH);
        int days = now.get(Calendar.DAY_OF_MONTH) - birth.get(Calendar.DAY_OF_MONTH);
        if (days < 0) {
            months--;
            Calendar tmp = (Calendar) now.clone();
            tmp.add(Calendar.MONTH, -1);
            int prevMonthDays = tmp.getActualMaximum(Calendar.DAY_OF_MONTH);
            days += prevMonthDays;
        }
        if (months < 0) { years--; months += 12; }
        String hijriBirth = HijriUtils.hijriDateString(year, month, day);
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE d MMMM yyyy م", new Locale("ar"));
        String gregBirth = sdf.format(birth.getTime());

        String result = "العمر الكامل: " + years + " سنة، و" + months + " شهر، و" + days + " يوم\n"
                + "مجموع الأيام: " + totalDays + " يوم\n"
                + "تاريخ الميلاد الميلادي: " + gregBirth + "\n"
                + "تاريخ الميلاد الهجري: " + hijriBirth + "\n"
                + "عمرك بالهجري تقريباً: " + (years + 1) + " سنة هجرية تقريباً";
        lastResult = result;
        tvAgeResult.setText(result);
        Calendar hijriCalc = Calendar.getInstance();
        int wisdomIndex = (int) (days % wisdoms.length);
        tvAgeWisdom.setText(wisdoms[wisdomIndex]);
    }

    private void saveAge() {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) { etName.setError("أدخل الاسم أولاً"); etName.requestFocus(); return; }
        if (lastResult.isEmpty()) { Toast.makeText(this, "احسب العمر أولاً", Toast.LENGTH_SHORT).show(); return; }
        try {
            JSONArray arr = new JSONArray(prefs.getString("saved_ages", "[]"));
            JSONObject o = new JSONObject();
            o.put("name", name);
            o.put("result", lastResult);
            o.put("date", new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Calendar.getInstance().getTime()));
            arr.put(o);
            prefs.putString("saved_ages", arr.toString());
            loadSaved();
            Toast.makeText(this, "تم حفظ العمر باسم " + name, Toast.LENGTH_SHORT).show();
        } catch (Exception e) { Toast.makeText(this, "تعذر الحفظ", Toast.LENGTH_SHORT).show(); }
    }

    private void shareAge() {
        if (lastResult.isEmpty()) { Toast.makeText(this, "احسب العمر أولاً", Toast.LENGTH_SHORT).show(); return; }
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, lastResult + "\n\n— من تطبيق سراج المسلم");
        startActivity(Intent.createChooser(i, "مشاركة العمر"));
    }

    private void loadSaved() {
        savedDisplay.clear(); savedRaw.clear();
        try {
            JSONArray arr = new JSONArray(prefs.getString("saved_ages", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                savedRaw.add(o.toString());
                savedDisplay.add(o.getString("name") + "  —  " + o.getString("date"));
            }
        } catch (Exception ignored) {}
        adapter.notifyDataSetChanged();
    }

    private void showSavedOptions(int pos) {
        String[] opts = {"عرض", "نسخ", "مشاركة", "حذف"};
        new AlertDialog.Builder(this).setTitle(savedDisplay.get(pos)).setItems(opts, (d, which) -> {
            try {
                JSONObject o = new JSONObject(savedRaw.get(pos));
                String result = o.getString("result");
                if (which == 0) new AlertDialog.Builder(this).setTitle(o.getString("name")).setMessage(result).setPositiveButton("إغلاق", null).show();
                else if (which == 1) {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("age", result));
                    Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
                } else if (which == 2) {
                    Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_TEXT, result + "\n\n— من تطبيق سراج المسلم");
                    startActivity(Intent.createChooser(i, "مشاركة"));
                } else {
                    JSONArray arr = new JSONArray(prefs.getString("saved_ages", "[]"));
                    arr.remove(pos);
                    prefs.putString("saved_ages", arr.toString());
                    loadSaved();
                }
            } catch (Exception ignored) {}
        }).show();
    }
}
