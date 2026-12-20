package com.saber.muslimgift;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_LOC = 100;
    private TextView tvHijriDate, tvGregDate, tvNextPrayer, tvSeasonCountdown, tvWaqfTop;
    private TextView tvCurrentTime, tvRemaining, tvLocation, tvVersionInfo;
    private boolean locationDialogShown;
    private final SimpleDateFormat clockFormat = new SimpleDateFormat("hh:mm:ss a", new Locale("ar"));
    private long cachedPrayerMinute = -1;
    private NextPrayer cachedNext;
    private final Handler tickHandler = new Handler(Looper.getMainLooper());
    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            updateClockAndCountdown();
            maybeAutoRefreshLocation();
            tickHandler.postDelayed(this, 1000);
        }
    };
    private long lastAutoLocCheck = 0L;
    private final BroadcastReceiver autoUpdateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshDates();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvHijriDate = findViewById(R.id.tvHijriDate);
        tvGregDate = findViewById(R.id.tvGregDate);
        tvNextPrayer = findViewById(R.id.tvNextPrayer);
        tvSeasonCountdown = findViewById(R.id.tvSeasonCountdown);
        tvWaqfTop = findViewById(R.id.tvWaqfTop);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvRemaining = findViewById(R.id.tvRemaining);
        tvLocation = findViewById(R.id.tvLocation);
        tvVersionInfo = findViewById(R.id.tvVersionInfo);
        String versionText = "سراج المسلم، الإصدار " + UpdateManager.currentVersionName(this) + "، رقم البناء " + UpdateManager.currentVersionCode(this);
        tvVersionInfo.setText(versionText);
        tvVersionInfo.setContentDescription(versionText);
        TextView tvCredit = findViewById(R.id.tvCredit);
        if (tvCredit != null) {
            tvCredit.setContentDescription(getString(R.string.app_credit));
        }
        String waqf = getString(R.string.waqf);
        tvWaqfTop.setText(waqf);
        tvWaqfTop.setContentDescription(waqf);
        tvWaqfTop.setTextIsSelectable(true);

        setupTabs();
        autoPinWidgetOnce();
        bind(R.id.btnPrayers, PrayerTimesActivity.class);
        bind(R.id.btnQibla, QiblaActivity.class);
        bind(R.id.btnSeasons, SeasonsActivity.class);
        bind(R.id.btnZakat, ZakatActivity.class);
        bind(R.id.btnNawafil, NawafilActivity.class);
        bind(R.id.btnWorshipGuide, WorshipGuideActivity.class);
        bind(R.id.btnLibrary, LibraryActivity.class);
        bind(R.id.btnQuran, QuranActivity.class);
        bind(R.id.btnDownloads, DownloadsActivity.class);
        findViewById(R.id.btnPinWidget).setOnClickListener(v -> {
            if (!MiniWidgetProvider.pin(this)) {
                ToastMsg("افتح قائمة اللوحات من الشاشة الرئيسية وأضفها");
            }
        });
        findViewById(R.id.btnMiniNotification).setOnClickListener(v -> {
            try {
                new Prefs(this).putBoolean("mini_status_enabled", true);
                MiniStatusScheduler.schedule(getApplicationContext());
                MiniStatusUtil.refresh(getApplicationContext());
                ToastMsg("تم تفعيل اللوحة في الإشعارات");
            } catch (Exception ignored) {
                ToastMsg("تعذر تفعيل اللوحة");
            }
        });
        bind(R.id.btnAge, AgeCalculatorActivity.class);
        bind(R.id.btnCongrats, CongratsActivity.class);
        bind(R.id.btnTasbih, TasbihActivity.class);
        bind(R.id.btnAzkar, AzkarActivity.class);
        bind(R.id.btnSalawat, SalawatActivity.class);
        bind(R.id.btnHajj, HajjGuideActivity.class);
        bind(R.id.btnNames, NamesActivity.class);
        bind(R.id.btnMuezzins, MuezzinActivity.class);
        bind(R.id.btnSoundLibrary, SoundLibraryActivity.class);
        bind(R.id.btnSettings, SettingsActivity.class);
        bind(R.id.btnAbout, AboutActivity.class);
        findViewById(R.id.btnCopyApk).setOnClickListener(v -> openApkAction(false));
        findViewById(R.id.btnShareApk).setOnClickListener(v -> openApkAction(true));
        findViewById(R.id.btnOverlay).setOnClickListener(v -> toggleOverlay());

        applyRamadanAutoSettings();
        ensureAutoLocationDefaults();
        ensurePermissions();
        refreshDates();
        // Heavy scheduling off UI thread to avoid startup hang.
        new Thread(() -> {
            try { PrayerScheduler.scheduleAll(getApplicationContext()); } catch (Exception ignored) {}
            try { TakbeerScheduler.scheduleNext(getApplicationContext()); } catch (Exception ignored) {}
            try { DhikrNotifier.scheduleNext(getApplicationContext()); } catch (Exception ignored) {}
            try { CharityNotifier.scheduleNext(getApplicationContext()); } catch (Exception ignored) {}
        }).start();
        promptBatteryOptimizationOnce();
        promptExactAlarmOnce();
        promptInstallPermissionOnce();
        promptNotificationSettingsOnce();
        try { MiniStatusScheduler.schedule(getApplicationContext()); MiniStatusUtil.refresh(getApplicationContext()); } catch (Exception ignored) {}
        UpdateManager.showPostUpdateIfNeeded(this);
        UpdateManager.checkAsync(this, false, false);
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this::playIntroIfNeeded, 1500);
    }

    @Override
    protected void onResume() {
        super.onResume();
        try { registerReceiver(autoUpdateReceiver, new IntentFilter(AutoLocationUpdater.ACTION_UPDATED)); } catch (Exception ignored) {}
        refreshDates();
        try { AutoLocationUpdater.updateAsync(this, false, () -> refreshDates()); } catch (Exception ignored) {}
        tickHandler.removeCallbacks(tickRunnable);
        tickHandler.post(tickRunnable);
    }

    @Override
    protected void onPause() {
        try { unregisterReceiver(autoUpdateReceiver); } catch (Exception ignored) {}
        tickHandler.removeCallbacks(tickRunnable);
        super.onPause();
    }

    private void bind(int id, Class<?> cls) {
        Button b = findViewById(id);
        b.setOnClickListener(v -> startActivity(new Intent(this, cls)));
    }

    private void autoPinWidgetOnce() {
        try {
            Prefs prefs = new Prefs(this);
            if (prefs.getBoolean("widget_pin_attempted", false)) return;
            prefs.putBoolean("widget_pin_attempted", true);
            MiniWidgetProvider.pin(this);
        } catch (Exception ignored) {
        }
    }

    private void refreshDates() {
        Prefs prefs = new Prefs(this);
        int offset = prefs.getInt("hijri_offset_days", 0);
        Calendar cal = Calendar.getInstance();
        String hijri = HijriUtils.fullHijriDate(cal, offset);
        String gregorian = HijriUtils.fullGregorianDate(cal);
        tvHijriDate.setText("التاريخ الهجري: " + hijri);
        tvGregDate.setText("التاريخ الميلادي: " + gregorian);
        tvHijriDate.setContentDescription("التاريخ الهجري " + hijri);
        tvGregDate.setContentDescription("التاريخ الميلادي " + gregorian);
        tvSeasonCountdown.setText(SeasonsUtil.buildMainCountdown(prefs));
        tvSeasonCountdown.setContentDescription(SeasonsUtil.buildMainCountdownSpoken(prefs));
        updateClockAndCountdown();
    }

    private void updateClockAndCountdown() {
        try {
            Calendar now = Calendar.getInstance();
            String timeText = "الوقت الآن: " + clockFormat.format(now.getTime());
            tvCurrentTime.setText(timeText);
            tvCurrentTime.setContentDescription(timeText.replace("AM", "صباحاً").replace("PM", "مساءً"));

            Prefs prefs = new Prefs(this);
            long minuteKey = now.getTimeInMillis() / 60000;
            if (cachedNext == null || cachedPrayerMinute != minuteKey) {
                PrayerCalc.Times t = PrayerTimesRepository.getTimes(this, now);
                cachedNext = findNextPrayer(now, t);
                cachedPrayerMinute = minuteKey;
            }
            NextPrayer next = cachedNext;
            String nextText = "الصلاة القادمة: " + next.name + " - " + PrayerCalc.formatTime(next.timeValue);
            tvNextPrayer.setText(nextText);
            tvNextPrayer.setContentDescription(nextText);

            long remainingMs = Math.max(0, next.at.getTimeInMillis() - now.getTimeInMillis());
            long totalSec = remainingMs / 1000;
            long h = totalSec / 3600;
            long m = (totalSec % 3600) / 60;
            long s = totalSec % 60;
            String rem = String.format(Locale.US, "%02d:%02d:%02d", h, m, s);
            String remText = "المتبقي على " + next.name + ": " + rem;
            tvRemaining.setText(remText);
            tvRemaining.setContentDescription("المتبقي على صلاة " + next.name + " " + h + " ساعة " + m + " دقيقة " + s + " ثانية");

            String detail = prefs.getString("location_detail", "");
            if (detail == null || detail.trim().isEmpty()) detail = prefs.getString("city_name", "");
            if (detail == null || detail.trim().isEmpty()) detail = "جارٍ تحديد الموقع...";
            String locText = "الموقع: " + detail;
            tvLocation.setText(locText);
            tvLocation.setContentDescription("موقعك الحالي " + detail);
        } catch (Exception ignored) {}
    }

    private NextPrayer findNextPrayer(Calendar now, PrayerCalc.Times t) {
        String[] names = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
        double[] vals = {t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha};
        for (int i = 0; i < names.length; i++) {
            Calendar c = PrayerCalc.timeToCalendar(now, vals[i]);
            if (now.getTimeInMillis() < c.getTimeInMillis()) {
                return new NextPrayer(names[i], c, vals[i]);
            }
        }
        Calendar tomorrow = (Calendar) now.clone();
        tomorrow.add(Calendar.DAY_OF_MONTH, 1);
        PrayerCalc.Times tt = PrayerTimesRepository.getTimes(this, tomorrow);
        Calendar c = PrayerCalc.timeToCalendar(tomorrow, tt.fajr);
        return new NextPrayer("الفجر (غداً)", c, tt.fajr);
    }

    private static class NextPrayer {
        final String name;
        final Calendar at;
        final double timeValue;
        NextPrayer(String name, Calendar at, double timeValue) {
            this.name = name;
            this.at = at;
            this.timeValue = timeValue;
        }
    }

    private static final int REQ_PERMS = 101;

    private void ensurePermissions() {
        if (Build.VERSION.SDK_INT >= 23) {
            java.util.ArrayList<String> perms = new java.util.ArrayList<>();
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) perms.add(Manifest.permission.ACCESS_FINE_LOCATION);
            if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) perms.add(Manifest.permission.ACCESS_COARSE_LOCATION);
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) perms.add(Manifest.permission.POST_NOTIFICATIONS);
            if (Build.VERSION.SDK_INT >= 29 && checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                // requested in a second step on Android 10+ if needed
            }
            if (!perms.isEmpty()) requestPermissions(perms.toArray(new String[0]), REQ_LOC);
            else requestBackgroundLocationIfNeeded();
        }
    }

    private void requestBackgroundLocationIfNeeded() {
        if (Build.VERSION.SDK_INT < 29) return;
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
        if (checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED) return;
        try {
            requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, REQ_LOC + 1);
        } catch (Exception ignored) {}
    }



    private void maybeCaptureGps() {
        Prefs prefs = new Prefs(this);
        String mode = prefs.getString("location_mode", "manual");
        if ("gps".equals(mode)) captureLocation();
    }

    private void captureLocation() {
        try {
            android.location.LocationManager lm = (android.location.LocationManager) getSystemService(LOCATION_SERVICE);
            if (lm == null) return;
            if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
            android.location.Location loc = null;
            try { loc = lm.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER); } catch (Exception ignored) {}
            if (loc == null) { try { loc = lm.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER); } catch (Exception ignored) {} }
            if (loc != null) {
                final android.location.Location found = loc;
                Prefs prefs = new Prefs(this);
                prefs.putLong("lat", Double.doubleToLongBits(found.getLatitude()));
                prefs.putLong("lon", Double.doubleToLongBits(found.getLongitude()));
                prefs.putBoolean("override_location", true);
                prefs.putString("city_name", "موقع GPS");
                new Thread(() -> { try { PrayerScheduler.scheduleAll(getApplicationContext()); } catch (Exception ignored) {} }).start();
                AutoLocationUpdater.updateAsync(this, true, this::refreshDates);
                if (!locationDialogShown) {
                    locationDialogShown = true;
                    new AlertDialog.Builder(this)
                            .setTitle("تم تحديد الموقع")
                            .setMessage("الإحداثيات: " + loc.getLatitude() + " , " + loc.getLongitude() + "\nتم تحديث مواقيت الصلاة حسب الموقع.")
                            .setPositiveButton("حسناً", null)
                            .show();
                }
            }
        } catch (Exception ignored) {}
    }

    private void setupTabs() {
        int[] tabs = {R.id.tabWorship, R.id.tabDhikr, R.id.tabLibrary, R.id.tabTools, R.id.tabSettings};
        int[] groups = {R.id.gridWorship, R.id.gridDhikr, R.id.gridLibrary, R.id.gridTools, R.id.gridSettings};
        final android.view.View homeBtn = findViewById(R.id.btnHomeMain);
        final android.view.View tabsRow = findViewById(R.id.tabsScroll);
        final android.view.View homeHeader = findViewById(R.id.homeHeader);
        final android.view.View homeWaqf = findViewById(R.id.homeWaqf);
        Runnable showHome = () -> {
            for (int g : groups) { android.view.View v = findViewById(g); if (v != null) v.setVisibility(android.view.View.GONE); }
            if (homeBtn != null) homeBtn.setVisibility(android.view.View.GONE);
            if (tabsRow != null) tabsRow.setVisibility(android.view.View.VISIBLE);
            if (homeHeader != null) homeHeader.setVisibility(android.view.View.VISIBLE);
            if (homeWaqf != null) homeWaqf.setVisibility(android.view.View.VISIBLE);
        };
        for (int i = 0; i < tabs.length; i++) {
            final int sel = i;
            findViewById(tabs[i]).setOnClickListener(v -> {
                for (int j = 0; j < groups.length; j++) {
                    android.view.View gv = findViewById(groups[j]);
                    if (gv != null) gv.setVisibility(j == sel ? android.view.View.VISIBLE : android.view.View.GONE);
                }
                if (tabsRow != null) tabsRow.setVisibility(android.view.View.GONE);
                if (homeBtn != null) homeBtn.setVisibility(android.view.View.VISIBLE);
                if (homeHeader != null) homeHeader.setVisibility(android.view.View.GONE);
                if (homeWaqf != null) homeWaqf.setVisibility(android.view.View.GONE);
            });
        }
        if (homeBtn != null) homeBtn.setOnClickListener(v -> showHome.run());
        showHome.run();
    }

    private void toggleOverlay() {
        Prefs prefs = new Prefs(this);
        boolean enabled = prefs.getBoolean(OverlayService.PREF_ENABLED, false);
        if (enabled) {
            OverlayService.stop(this);
            ToastMsg("تم إيقاف الإظهار فوق التطبيقات");
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !android.provider.Settings.canDrawOverlays(this)) {
            new AlertDialog.Builder(this)
                    .setTitle("السماح بالإظهار فوق التطبيقات")
                    .setMessage("فعّل خيار (العرض فوق التطبيقات الأخرى) لتطبيق سراج المسلم من إعدادات النظام، ثم ارجع واضغط الزر مرة أخرى.")
                    .setPositiveButton("فتح الإعدادات", (d, w) -> {
                        try {
                            Intent i = new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
                            i.setData(Uri.parse("package:" + getPackageName()));
                            startActivity(i);
                        } catch (Exception ignored) {}
                    })
                    .setNegativeButton("لاحقاً", null)
                    .show();
            return;
        }
        OverlayService.start(this);
        ToastMsg("تم تفعيل الإظهار فوق التطبيقات");
    }

    private boolean introPlayed = false;

    private void playIntroIfNeeded() {
        if (introPlayed) return;
        introPlayed = true;
        try {
            AdhanPlayer.stop();
            AdhanPlayer.play(getApplicationContext(), "asset:welcome_saber_voice.mp3", "سراج المسلم",
                    "ترحيب", "intro", null);
        } catch (Exception ignored) {}
    }

    private void maybeAutoRefreshLocation() {
        long now = System.currentTimeMillis();
        if (now - lastAutoLocCheck < 15000) return;
        lastAutoLocCheck = now;
        Prefs prefs = new Prefs(this);
        if (!prefs.getBoolean("auto_location_enabled", true) || prefs.getBoolean("override_location", false)) return;
        try { AutoLocationUpdater.updateAsync(this, false, () -> refreshDates()); } catch (Exception ignored) {}
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOC || requestCode == REQ_PERMS) {
            requestBackgroundLocationIfNeeded();
            boolean granted = false;
            if (grantResults != null) {
                for (int r : grantResults) { if (r == PackageManager.PERMISSION_GRANTED) { granted = true; break; } }
            }
            boolean locationGranted = false;
            if (permissions != null && grantResults != null) {
                for (int i = 0; i < permissions.length && i < grantResults.length; i++) {
                    if ((Manifest.permission.ACCESS_FINE_LOCATION.equals(permissions[i])
                            || Manifest.permission.ACCESS_COARSE_LOCATION.equals(permissions[i]))
                            && grantResults[i] == PackageManager.PERMISSION_GRANTED) {
                        locationGranted = true;
                        break;
                    }
                }
            }
            if (locationGranted) maybeCaptureGps();
            AutoLocationUpdater.updateAsync(this, true, this::refreshDates);
            try { MiniStatusScheduler.schedule(getApplicationContext()); MiniStatusUtil.refresh(getApplicationContext()); } catch (Exception ignored) {}
            if (Build.VERSION.SDK_INT >= 33) {
                try {
                    android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                    if (nm != null && !nm.areNotificationsEnabled()) {
                        ToastMsg("فعّل إشعارات سراج المسلم من إعدادات التطبيق لتصلك تنبيهات الصلاة");
                    }
                } catch (Exception ignored) {}
            }
        }
    }

    private void ToastMsg(String msg) {
        try { android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_LONG).show(); } catch (Exception ignored) {}
    }

    private void openApkAction(boolean share) {
        Intent i = new Intent(this, AboutActivity.class);
        i.putExtra("apk_action", share ? "share" : "copy");
        startActivity(i);
    }

    private void ensureAutoLocationDefaults() {
        Prefs prefs = new Prefs(this);
        prefs.putBoolean("auto_location_enabled", true);
        prefs.putBoolean("auto_location_travel_enabled", true);
        if (!prefs.contains("location_mode")) prefs.putString("location_mode", "internet_auto");
        new Thread(() -> { try { AutoLocationScheduler.ensureScheduled(getApplicationContext()); } catch (Exception ignored) {} }, "siraj-autoloc").start();
        try { AutoLocationUpdater.updateAsync(this, true, () -> refreshDates()); } catch (Exception ignored) {}
    }

    private void promptExactAlarmOnce() {
        if (Build.VERSION.SDK_INT < 31) return;
        Prefs prefs = new Prefs(this);
        if (prefs.getBoolean("exact_alarm_prompt_shown", false)) return;
        android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
        if (am != null && am.canScheduleExactAlarms()) return;
        prefs.putBoolean("exact_alarm_prompt_shown", true);
        new AlertDialog.Builder(this)
                .setTitle("السماح بتنبيهات الصلاة الدقيقة")
                .setMessage("لضمان عمل مواقيت الصلاة في وقتها الدقيق، فعّل السماح بجدولة التنبيهات الدقيقة لتطبيق سراج المسلم.")
                .setPositiveButton("فتح الإعدادات", (d, w) -> {
                    try { startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)); }
                    catch (Exception ignored) {}
                })
                .setNegativeButton("لاحقاً", null)
                .show();
    }

    private void promptInstallPermissionOnce() {
        if (Build.VERSION.SDK_INT < 26) return;
        Prefs prefs = new Prefs(this);
        if (prefs.getBoolean("install_prompt_shown", false)) return;
        if (getPackageManager().canRequestPackageInstalls()) return;
        prefs.putBoolean("install_prompt_shown", true);
        new AlertDialog.Builder(this)
                .setTitle("السماح بتثبيت التحديثات")
                .setMessage("لتتمكن من تثبيت نسخة سراج المسلم المحدثة من داخل التطبيق، فعّل السماح بتثبيت التطبيقات من هذا المصدر.")
                .setPositiveButton("فتح الإعدادات", (d, w) -> {
                    try {
                        Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                        i.setData(Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("لاحقاً", null)
                .show();
    }

    private void promptNotificationSettingsOnce() {
        if (Build.VERSION.SDK_INT < 33) return;
        Prefs prefs = new Prefs(this);
        if (prefs.getBoolean("notification_settings_prompt_shown", false)) return;
        android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null || nm.areNotificationsEnabled()) return;
        prefs.putBoolean("notification_settings_prompt_shown", true);
        new AlertDialog.Builder(this)
                .setTitle("تفعيل الإشعارات")
                .setMessage("إشعارات الصلاة موقوفة من إعدادات النظام. فعّلها لتصلك تنبيهات الأذان واقتربت الصلاة.")
                .setPositiveButton("فتح الإعدادات", (d, w) -> {
                    try {
                        Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                        i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                        startActivity(i);
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("لاحقاً", null)
                .show();
    }

    private void promptBatteryOptimizationOnce() {
        if (Build.VERSION.SDK_INT < 23) return;
        Prefs prefs = new Prefs(this);
        if (prefs.getBoolean("battery_prompt_shown", false)) return;
        prefs.putBoolean("battery_prompt_shown", true);
        new AlertDialog.Builder(this)
                .setTitle("تحسين عمل التطبيق")
                .setMessage("لضمان عمل الأذان والتحديث التلقائي للموقع أثناء السفر، استثناء التطبيق من تحسين البطارية.")
                .setPositiveButton("استثناء التطبيق", (d, w) -> {
                    try {
                        Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                        i.setData(Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("لاحقاً", null)
                .show();
    }

    private void applyRamadanAutoSettings() {
        Prefs prefs = new Prefs(this);
        int offset = prefs.getInt("hijri_offset_days", 0);
        int[] h = HijriUtils.getHijriToday(offset);
        int hYear = h[0];
        int hMonth = h[1];
        int lastApplied = prefs.getInt("ramadan_applied_year", -1);
        if (hMonth == 9 && lastApplied != hYear) {
            prefs.putBoolean("ramadan_athan_enabled", true);
            prefs.putBoolean("ramadan_suhoor_alert", true);
            prefs.putBoolean("ramadan_iftar_alert", true);
            prefs.putBoolean("ramadan_quran_wird", true);
            prefs.putBoolean("ramadan_taraweeh", true);
            prefs.putBoolean("ramadan_last_ten", true);
            prefs.putInt("ramadan_applied_year", hYear);
        }
    }


}
