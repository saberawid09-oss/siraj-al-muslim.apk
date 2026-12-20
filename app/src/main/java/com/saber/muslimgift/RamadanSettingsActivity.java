package com.saber.muslimgift;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class RamadanSettingsActivity extends Activity {
    private Switch swAthan, swSuhoor, swIftar, swQuran, swRandomQuran, swTaraweeh, swLastTen;
    private Prefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ramadan_settings);
        prefs = new Prefs(this);
        swAthan = findViewById(R.id.swAthan);
        swSuhoor = findViewById(R.id.swSuhoor);
        swIftar = findViewById(R.id.swIftar);
        swQuran = findViewById(R.id.swQuran);
        swRandomQuran = findViewById(R.id.swRandomQuran);
        swTaraweeh = findViewById(R.id.swTaraweeh);
        swLastTen = findViewById(R.id.swLastTen);
        Button btnPlayRandom = findViewById(R.id.btnPlayRandomQuran);
        Button btnStopRandom = findViewById(R.id.btnStopRandomQuran);
        if (btnPlayRandom != null) btnPlayRandom.setOnClickListener(v -> RamadanQuranPlayer.playRandom(this));
        if (btnStopRandom != null) btnStopRandom.setOnClickListener(v -> { RamadanQuranPlayer.stop(this); Toast.makeText(this, "تم الإيقاف", Toast.LENGTH_SHORT).show(); });

        TextView status = findViewById(R.id.tvRamadanStatus);
        TextView tvIftar = findViewById(R.id.tvIftarSoundName);
        TextView tvSuhoor = findViewById(R.id.tvSuhoorSoundName);
        Button btnPickIftar = findViewById(R.id.btnPickIftarSound);
        Button btnPickSuhoor = findViewById(R.id.btnPickSuhoorSound);

        load();
        refreshSoundLabels(tvIftar, tvSuhoor);
        int last = prefs.getInt("ramadan_applied_year", -1);
        status.setText(last == -1 ? "لم يتم تفعيل إعدادات رمضان تلقائياً بعد (ستُفعّل عند دخول رمضان)." : "آخر تفعيل تلقائي كان لسنة رمضان: " + last + " هـ. يمكنك تعديل الخيارات الآن.");

        android.widget.CompoundButton.OnCheckedChangeListener auto = (b, on) -> {
            prefs.putBoolean("ramadan_athan_enabled", swAthan.isChecked());
            prefs.putBoolean("ramadan_suhoor_alert", swSuhoor.isChecked());
            prefs.putBoolean("ramadan_iftar_alert", swIftar.isChecked());
            prefs.putBoolean("ramadan_quran_wird", swQuran.isChecked());
            prefs.putBoolean("ramadan_random_quran_enabled", swRandomQuran.isChecked());
            prefs.putBoolean("ramadan_taraweeh", swTaraweeh.isChecked());
            prefs.putBoolean("ramadan_last_ten", swLastTen.isChecked());
            try { PrayerScheduler.scheduleAll(RamadanSettingsActivity.this); } catch (Exception ignored) {}
        };
        swAthan.setOnCheckedChangeListener(auto);
        swSuhoor.setOnCheckedChangeListener(auto);
        swIftar.setOnCheckedChangeListener(auto);
        swQuran.setOnCheckedChangeListener(auto);
        swRandomQuran.setOnCheckedChangeListener(auto);
        swTaraweeh.setOnCheckedChangeListener(auto);
        swLastTen.setOnCheckedChangeListener(auto);

        btnPickIftar.setOnClickListener(v -> SoundPickerDialog.show(this, "الأصوات", SoundCatalog.CATEGORY_RAMADAN, (name, url) -> {
            prefs.putString("iftar_alert_sound", url);
            prefs.putString("ramadan_iftar_sound", url);
            prefs.putString("iftar_alert_name", name);
            prefs.putString("ramadan_iftar_name", name);
            refreshSoundLabels(tvIftar, tvSuhoor);
            try { PrayerScheduler.scheduleAll(this); } catch (Exception ignored) {}
            Toast.makeText(this, "تم تعيين: " + name, Toast.LENGTH_SHORT).show();
        }));
        btnPickSuhoor.setOnClickListener(v -> SoundPickerDialog.show(this, "الأصوات", SoundCatalog.CATEGORY_RAMADAN, (name, url) -> {
            prefs.putString("suhoor_alert_sound", url);
            prefs.putString("ramadan_suhoor_sound", url);
            prefs.putString("suhoor_alert_name", name);
            prefs.putString("ramadan_suhoor_name", name);
            refreshSoundLabels(tvIftar, tvSuhoor);
            try { PrayerScheduler.scheduleAll(this); } catch (Exception ignored) {}
            Toast.makeText(this, "تم تعيين: " + name, Toast.LENGTH_SHORT).show();
        }));
    }

    private void load() {
        swAthan.setChecked(prefs.getBoolean("ramadan_athan_enabled", true));
        swSuhoor.setChecked(prefs.getBoolean("ramadan_suhoor_alert", true));
        swIftar.setChecked(prefs.getBoolean("ramadan_iftar_alert", true));
        swQuran.setChecked(prefs.getBoolean("ramadan_quran_wird", true));
        swRandomQuran.setChecked(prefs.getBoolean("ramadan_random_quran_enabled", false));
        swTaraweeh.setChecked(prefs.getBoolean("ramadan_taraweeh", true));
        swLastTen.setChecked(prefs.getBoolean("ramadan_last_ten", true));
    }

    private void refreshSoundLabels(TextView tvIftar, TextView tvSuhoor) {
        String in = prefs.getString("iftar_alert_name", "");
        String sn = prefs.getString("suhoor_alert_name", "");
        tvIftar.setText((in == null || in.trim().isEmpty()) ? "مدفع الإفطار" : in);
        tvSuhoor.setText((sn == null || sn.trim().isEmpty()) ? "المسحراتي" : sn);
    }
}
