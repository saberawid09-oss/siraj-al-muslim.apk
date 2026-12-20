package com.saber.muslimgift;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class ScreenReaderSettingsActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_screen_reader_settings);
        final Prefs p = new Prefs(this);
        final Switch sw = findViewById(R.id.swSaberSrEnabled);
        final Switch swWin = findViewById(R.id.swSaberSrWindow);
        final Switch swHints = findViewById(R.id.swSaberSrHints);
        final Switch swFocus = findViewById(R.id.swSaberSrAutoFocus);
        final Switch swScroll = findViewById(R.id.swSaberSrScroll);
        final Switch swKeys = findViewById(R.id.swSaberSrKeys);
        final SeekBar sbRate = findViewById(R.id.sbSrRate);
        final SeekBar sbPitch = findViewById(R.id.sbSrPitch);
        final TextView tvRate = findViewById(R.id.tvSrRate);
        final TextView tvPitch = findViewById(R.id.tvSrPitch);
        sw.setChecked(p.getBoolean("saber_sr_enabled", true));
        swWin.setChecked(p.getBoolean("saber_sr_window", true));
        swHints.setChecked(p.getBoolean("saber_sr_hints", true));
        swFocus.setChecked(p.getBoolean("saber_sr_focus", true));
        swScroll.setChecked(p.getBoolean("saber_sr_scroll", true));
        swKeys.setChecked(p.getBoolean("saber_sr_keys", false));
        int rate = p.getInt("saber_sr_rate", 100); if (rate < 50) rate = 50;
        int pitch = p.getInt("saber_sr_pitch", 100); if (pitch < 50) pitch = 50;
        sbRate.setProgress(rate - 50); sbPitch.setProgress(pitch - 50);
        tvRate.setText(rate + "%"); tvPitch.setText(pitch + "%");

        sw.setOnCheckedChangeListener((b,on)-> p.putBoolean("saber_sr_enabled", on));
        swWin.setOnCheckedChangeListener((b,on)-> p.putBoolean("saber_sr_window", on));
        swHints.setOnCheckedChangeListener((b,on)-> p.putBoolean("saber_sr_hints", on));
        swFocus.setOnCheckedChangeListener((b,on)-> p.putBoolean("saber_sr_focus", on));
        swScroll.setOnCheckedChangeListener((b,on)-> p.putBoolean("saber_sr_scroll", on));
        swKeys.setOnCheckedChangeListener((b,on)-> p.putBoolean("saber_sr_keys", on));

        SeekBar.OnSeekBarChangeListener l = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int r = sbRate.getProgress() + 50;
                int pi = sbPitch.getProgress() + 50;
                p.putInt("saber_sr_rate", r);
                p.putInt("saber_sr_pitch", pi);
                tvRate.setText(r + "%"); tvPitch.setText(pi + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        };
        sbRate.setOnSeekBarChangeListener(l);
        sbPitch.setOnSeekBarChangeListener(l);

        SaberScreenReaderService sr = SaberScreenReaderService.activeInstance();
        ((Button)findViewById(R.id.btnSrNavNext)).setOnClickListener(v -> {
            if (sr == null) toast("فعّل الخدمة من إعدادات إمكانية الوصول أولاً"); else sr.moveToNextPublic();
        });
        ((Button)findViewById(R.id.btnSrReadAll)).setOnClickListener(v -> {
            if (sr == null) toast("فعّل الخدمة من إعدادات إمكانية الوصول أولاً"); else sr.readAllPublic();
        });
        ((Button)findViewById(R.id.btnSrStop)).setOnClickListener(v -> { try { ScreenReaderTts.stop(); } catch (Exception ignored) {} });
        ((Button)findViewById(R.id.btnSrTest)).setOnClickListener(v -> ScreenReaderTts.speak(this, "هذا اختبار لصوت صابر سكرين ليدر"));
        ((Button)findViewById(R.id.btnSrOpenA11y)).setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); } catch (Exception ignored) {}
        });

        TextView tv = findViewById(R.id.tvSaberSrInfo);
        tv.setText("مميزات النسخة الحالية:\n- قراءة العناصر المركّزة والنقرات وعناوين النوافذ.\n- تنقل بين العناصر بمفاتيح الصوت أو الوسائط (عند تفعيل الخيار).\n- قراءة كل الشاشة وإيقاف النطق.\n- التحكم بالسرعة والحدة.\n\nلتفعيل الخدمة: إعدادات إمكانية الوصول في النظام ← صابر سكرين ليدر ← تشغيل.\nهذه شاشة إعدادات الخدمة، ولا تظهر داخل إعدادات سراج المسلم.");
    }
    private void toast(String msg) { android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show(); }
}
