package com.saber.muslimgift;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.app.Activity;

public class ZakatActivity extends Activity {
    private TextView tvResult, tvSource;
    private EditText etValue, etFamily;
    private Spinner spType;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_zakat);

        spType = findViewById(R.id.spZakatType);
        etValue = findViewById(R.id.etValue);
        etFamily = findViewById(R.id.etFamily);
        tvResult = findViewById(R.id.tvZakatResult);
        tvSource = findViewById(R.id.tvZakatSource);
        Button btn = findViewById(R.id.btnCalcZakat);

        String[] types = {"زكاة الفطر (عدد أفراد الأسرة)", "زكاة المال (بالعملة المحلية)", "زكاة الذهب (بالجرام)", "زكاة الفضة (بالجرام)", "زكاة عروض التجارة (قيمة البضاعة)"};
        spType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, types));

        btn.setOnClickListener(v -> calculate());
        showSource(0);
        spType.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) { showSource(position); updateHints(position); }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
    }

    private void updateHints(int pos) {
        if (pos == 0) { etValue.setHint("عدد أفراد الأسرة (مثال: 5)"); etFamily.setHint("سعر صاع الطعام محلياً (اختياري)"); }
        else if (pos == 1) { etValue.setHint("مبلغ المال الذي بلغ حولاً"); etFamily.setHint("قيمة نصاب الذهب اليوم (اختياري)"); }
        else if (pos == 2) { etValue.setHint("وزن الذهب بالجرام"); etFamily.setHint("سعر جرام الذهب (اختياري)"); }
        else if (pos == 3) { etValue.setHint("وزن الفضة بالجرام"); etFamily.setHint("سعر جرام الفضة (اختياري)"); }
        else { etValue.setHint("قيمة عروض التجارة"); etFamily.setHint("الديون المستحقة (اختياري)"); }
    }

    private void showSource(int pos) {
        String[] sources = {
                "المصدر: فرض رسول الله ﷺ زكاة الفطر صاعاً من تمر أو صاعاً من شعير. متفق عليه (البخاري 1503، مسلم 984). المقدار: صاع واحد (≈ 2.5 إلى 3 كغ تقريباً حسب نوع الطعام) عن كل مسلم صغير وكبير.\nالمرجع: ابن باز، مجموع فتاوى ابن باز (14/208). اللجنة الدائمة (9/364-371) فتوى رقم 5767.",
                "المصدر: زكاة المال 2.5% (ربع العشر) إذا بلغ النصاب وحال عليه الحول. نصاب الذهب 85 جراماً من الذهب الخالص أو ما يعادله. حديث: «ليس فيما دون خمس أواق صدقة» متفق عليه، وفي الرقة ربع العشر.\nالمرجع: اللجنة الدائمة للبحوث العلمية، فتاوى رقم 6342، 9566. موقع الإسلام سؤال وجواب فتوى 2795.",
                "المصدر: نصاب الذهب 20 مثقالاً (85 جراماً ذهب خالص) وفيه ربع العشر 2.5% إذا حال عليه الحول. حديث عمرو بن شعيب عن أبيه عن جده عند أبي داود (1572) والترمذي (637).\nالمرجع: ابن عثيمين، فتاوى نور على الدرب. اللجنة الدائمة فتوى 10378.",
                "المصدر: نصاب الفضة 200 درهم (595 جراماً من الفضة) وفيه ربع العشر 2.5%. حديث: «في الرقة ربع العشر» رواه البخاري (1454).\nالمرجع: ابن باز، مجموع الفتاوى (14/125). موقع الإسلام سؤال وجواب فتوى 64.",
                "المصدر: عروض التجارة تُقوَّم عند تمام الحول ويُخرج ربع العشر (2.5%). قول ابن عمر رضي الله عنهما: «ليس في العروض زكاة إلا أن تُعد للتجارة» أثر مشهور، وفتوى الصحابة على تقويمها.\nالمرجع: اللجنة الدائمة فتوى 3010، 3254. ابن عثيمين، الشرح الممتع (6/85)."
        };
        tvSource.setText(sources[pos]);
    }

    private void calculate() {
        int pos = spType.getSelectedItemPosition();
        String v = etValue.getText().toString().trim();
        if (v.isEmpty()) { tvResult.setText("الرجاء إدخال القيمة"); return; }
        try {
            double val = Double.parseDouble(v);
            String res;
            switch (pos) {
                case 0:
                    int n = (int) val;
                    double kg = n * 3.0; // average 3kg
                    res = "زكاة الفطر لـ " + n + " فرد = " + n + " صاع من طعام أهل البلد (أرز/قمح/تمر...).\nالتقدير الوزني التقريبي: " + String.format("%.1f", kg) + " كغ إجمالاً (بمعدل 3 كغ للفرد تقريباً، والأولى إخراج صاع مكيل).\nالأفضل إخراجها قبل صلاة العيد بيوم أو يومين.";
                    break;
                case 1:
                    double zakat = val * 0.025;
                    String extra = etFamily.getText().toString().trim();
                    String nisabNote = "";
                    if (!extra.isEmpty()) {
                        double nisab = Double.parseDouble(extra);
                        nisabNote = val >= nisab ? "\nبلغ النصاب (✓) فتجب الزكاة." : "\nلم يبلغ النصاب المدخل، تحقق من نصاب بلدك.";
                    } else {
                        nisabNote = "\nتنبيه: تأكد أن المبلغ بلغ نصاب الذهب (85غ) وحال عليه حول قمري.";
                    }
                    res = "مقدار الزكاة الواجب: " + String.format("%.2f", zakat) + " (2.5%)" + nisabNote;
                    break;
                case 2:
                    double goldZ = val * 0.025;
                    if (val < 85) res = "الوزن " + val + "غ أقل من النصاب (85 غ). لا زكاة إلا إذا كان لديك مال آخر يكمل النصاب.";
                    else res = "مقدار الزكاة: " + String.format("%.2f", goldZ) + " جرام ذهب (2.5%).\nوزنك بلغ النصاب (85غ فأكثر).";
                    break;
                case 3:
                    double silverZ = val * 0.025;
                    if (val < 595) res = "الوزن " + val + "غ أقل من نصاب الفضة (595 غ).";
                    else res = "مقدار الزكاة: " + String.format("%.2f", silverZ) + " جرام فضة (2.5%).";
                    break;
                default:
                    String debtStr = etFamily.getText().toString().trim();
                    double debt = debtStr.isEmpty() ? 0 : Double.parseDouble(debtStr);
                    double net = Math.max(0, val - debt);
                    res = "القيمة بعد خصم الديون: " + String.format("%.2f", net) + "\nالزكاة الواجبة (2.5%): " + String.format("%.2f", net * 0.025);
                    break;
            }
            tvResult.setText(res);
        } catch (NumberFormatException e) {
            tvResult.setText("الرجاء إدخال رقم صحيح");
        }
    }
}
