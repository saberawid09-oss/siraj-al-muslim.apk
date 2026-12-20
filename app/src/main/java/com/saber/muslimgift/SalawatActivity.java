package com.saber.muslimgift;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

public class SalawatActivity extends Activity {
    private TextView tvText;
    private Button btnPlay;
    private boolean playing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_salawat);
        tvText = findViewById(R.id.tvSalawatText);
        btnPlay = findViewById(R.id.btnSalawatPlay);
        String text = "اللهم صلّ على محمد وعلى آل محمد، كما صليت على إبراهيم وعلى آل إبراهيم، إنك حميد مجيد.\n\n"
                + "اللهم بارك على محمد وعلى آل محمد، كما باركت على إبراهيم وعلى آل إبراهيم، إنك حميد مجيد.\n\n"
                + "اللهم صلّ على محمد النبي الأمي وعلى آله وسلّم تسليماً كثيراً.\n\n"
                + "اللهم صلّ على سيدنا محمد عدد ما ذكره الذاكرون، وعدد ما غفل عن ذكره الغافلون، صلاةً تقربنا بها إليك، وتوجب لنا بها رحمتك.";
        tvText.setText(text);
        tvText.setTextIsSelectable(true);
        tvText.setContentDescription("نصوص الصلاة على النبي صلى الله عليه وسلم: " + text.replace("\n", " "));
        updateButton();
        btnPlay.setOnClickListener(v -> {
            Prefs prefs = new Prefs(this);
            if (playing) {
                AdhanPlayer.stop();
                playing = false;
                prefs.putBoolean("salawat_enabled", false);
                Toast.makeText(this, "تم إيقاف الصلاة على النبي", Toast.LENGTH_SHORT).show();
            } else {
                AdhanPlayer.play(getApplicationContext(), "asset:salawat_nabi.mp3", "الصلاة على النبي ﷺ", "اضغط لإيقاف الصوت", "preview", null);
                playing = true;
                prefs.putBoolean("salawat_enabled", true);
                Toast.makeText(this, "جارٍ تشغيل الصلاة على النبي", Toast.LENGTH_SHORT).show();
            }
            updateButton();
        });
    }

    private void updateButton() {
        btnPlay.setText(playing ? "إيقاف الصلاة على النبي" : "تشغيل الصلاة على النبي (mp3)");
        btnPlay.setContentDescription(playing ? "إيقاف تشغيل الصلاة على النبي" : "تشغيل صوت الصلاة على النبي");
    }

    @Override
    protected void onDestroy() {
        if (playing) AdhanPlayer.stop();
        super.onDestroy();
    }
}
