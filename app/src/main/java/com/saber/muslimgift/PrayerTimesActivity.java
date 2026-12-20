package com.saber.muslimgift;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;

public class PrayerTimesActivity extends Activity {
    private TextView tvFajr, tvFajrSecond, tvSunrise, tvDhuhr, tvAsr, tvMaghrib, tvIsha, tvCity;
    private TextView tvHijriDatePrayer, tvGregDatePrayer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prayer_times);

        tvFajr = findViewById(R.id.tvFajr);
        tvFajrSecond = findViewById(R.id.tvFajrSecond);
        tvSunrise = findViewById(R.id.tvSunrise);
        tvDhuhr = findViewById(R.id.tvDhuhr);
        tvAsr = findViewById(R.id.tvAsr);
        tvMaghrib = findViewById(R.id.tvMaghrib);
        tvIsha = findViewById(R.id.tvIsha);
        tvCity = findViewById(R.id.tvCity);
        tvHijriDatePrayer = findViewById(R.id.tvHijriDatePrayer);
        tvGregDatePrayer = findViewById(R.id.tvGregDatePrayer);

        Button refresh = findViewById(R.id.btnRefreshLocation);
        refresh.setOnClickListener(v -> { applyLocationFromMode(); showTimes(); });
        Button muezzin = findViewById(R.id.btnChooseMuezzin);
        muezzin.setOnClickListener(v -> startActivity(new Intent(this, MuezzinActivity.class)));
        android.view.View stop = findViewById(R.id.btnStopAdhan);
        if (stop != null) stop.setOnClickListener(v -> { AdhanPlayer.stop(); android.widget.Toast.makeText(this, "تم إيقاف الصوت", android.widget.Toast.LENGTH_SHORT).show(); });
        Button settings = findViewById(R.id.btnOpenSettingsFromPrayer);
        settings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));

        showTimes();
    }

    @Override
    protected void onResume() {
        super.onResume();
        showTimes();
    }

    private void showTimes() {
        Prefs prefs = new Prefs(this);
        double lat = Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(21.4225)));
        double lon = Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(39.8262)));
        if (!prefs.getBoolean("location_resolved", false) && !prefs.getBoolean("override_location", false)) {
            AutoLocationUpdater.updateAsync(this, true, this::showTimes);
        }
        int method = prefs.getInt("calc_method", PrayerCalc.METHOD_UMM_AL_QURA);
        Calendar now = Calendar.getInstance();
        int dateOffset = prefs.getInt("hijri_offset_days", 0);
        String hijri = HijriUtils.fullHijriDate(now, dateOffset);
        String gregorian = HijriUtils.fullGregorianDate(now);
        tvHijriDatePrayer.setText("التاريخ الهجري: " + hijri);
        tvGregDatePrayer.setText("التاريخ الميلادي: " + gregorian);
        tvHijriDatePrayer.setContentDescription("التاريخ الهجري " + hijri);
        tvGregDatePrayer.setContentDescription("التاريخ الميلادي " + gregorian);
        PrayerCalc.Times t = PrayerTimesRepository.getTimes(this, now);
        tvFajr.setText("الفجر: " + formatWithOffset(t.fajr, "fajr", prefs));
        if (prefs.getBoolean("fajr_second_enabled", false)) {
            tvFajrSecond.setVisibility(TextView.VISIBLE);
            double fajr = t.fajr + PrayerUtil.offsetFor(this, "fajr") / 60.0;
            int gap = PrayerUtil.fajrSecondGap(this);
            tvFajrSecond.setText("الفجر (الأذان الثاني): " + PrayerCalc.formatTime(fajr)
                    + " — الأذان الأول: " + PrayerCalc.formatTime(fajr - gap / 60.0));
        } else {
            tvFajrSecond.setVisibility(TextView.GONE);
        }
        tvSunrise.setText("الشروق: " + PrayerCalc.formatTime(t.sunrise));
        tvDhuhr.setText("الظهر: " + formatWithOffset(t.dhuhr, "dhuhr", prefs));
        tvAsr.setText("العصر: " + formatWithOffset(t.asr, "asr", prefs));
        tvMaghrib.setText("المغرب: " + formatWithOffset(t.maghrib, "maghrib", prefs));
        tvIsha.setText("العشاء: " + formatWithOffset(t.isha, "isha", prefs));
        String detail = prefs.getString("location_detail", "");
        String city = prefs.getString("city_name", "");
        String loc = (detail != null && !detail.trim().isEmpty()) ? detail : city;
        String locLine = (loc != null && !loc.trim().isEmpty()) ? ("الموقع: " + loc + "\n") : "";
        tvCity.setText(locLine + String.format(java.util.Locale.US, "الإحداثيات: %.5f , %.5f\nطريقة الحساب: %s", lat, lon, PrayerCalc.methodName(method)));
        tvCity.setContentDescription(tvCity.getText().toString());
    }

    private String formatWithOffset(double time, String key, Prefs prefs) {
        return PrayerCalc.formatTime(time + prefs.getInt("prayer_offset_" + key, 0) / 60.0);
    }

    private void applyLocationFromMode() {
        Prefs prefs = new Prefs(this);
        String mode = prefs.getString("location_mode", "internet_auto");
        if ("gps".equals(mode)) {
            captureGps();
        } else if ("internet".equals(mode) || "internet_auto".equals(mode)) {
            Toast.makeText(this, "جارٍ تحديث الموقع والإعدادات عبر الإنترنت...", Toast.LENGTH_SHORT).show();
            AutoLocationUpdater.updateAsync(this, true, () -> {
                showTimes();
                Toast.makeText(this, "تم التحديث التلقائي حسب موقعك الحالي", Toast.LENGTH_SHORT).show();
            });
        } else {
            Toast.makeText(this, "الموقع اليدوي مستخدم. يمكنك تغييره من الإعدادات.", Toast.LENGTH_SHORT).show();
        }
    }

    private void captureGps() {
        try {
            LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (lm == null) return;
            if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "امنح إذن الموقع أولاً", Toast.LENGTH_LONG).show();
                requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 101);
                return;
            }
            Location loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (loc == null) loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (loc == null) loc = lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);
            if (loc != null) {
                Prefs prefs = new Prefs(this);
                prefs.putLong("lat", Double.doubleToLongBits(loc.getLatitude()));
                prefs.putLong("lon", Double.doubleToLongBits(loc.getLongitude()));
                PrayerScheduler.scheduleAll(this);
                showTimes();
                new AlertDialog.Builder(this)
                        .setTitle("تم تحديد الموقع")
                        .setMessage("الإحداثيات: " + loc.getLatitude() + " , " + loc.getLongitude() + "\nتم تحديث مواقيت الصلاة والتنبيهات.")
                        .setPositiveButton("حسناً", null)
                        .show();
            } else {
                Toast.makeText(this, "تعذر الحصول على الموقع. فعّل GPS أو استخدم يدوي/إنترنت من الإعدادات", Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "تعذر قراءة الموقع", Toast.LENGTH_SHORT).show();
        }
    }
}
