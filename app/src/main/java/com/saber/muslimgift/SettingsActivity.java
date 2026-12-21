package com.saber.muslimgift;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SettingsActivity extends Activity {
    private Prefs prefs;
    private RadioGroup rgMode;
    private RadioButton rbManual, rbGps, rbInternet;
    private Spinner spCity, spMethod, spAsrMethod;
    private EditText etLat, etLon;
    private TextView tvLocationStatus, tvHijriOffset, tvHijriPreview, tvAutoStatus;
    private android.widget.Switch swAutoLocation, swTravelAuto;
    private int hijriOffset = 0;
    private boolean loading = true;
    private String currentLocationName = "";
    private android.widget.Switch swAdhanEnabled, swIqamaEnabled, swEidTakbeer, swDhHijjahTakbeer;
    private android.widget.Switch swFastMonThu, swFastWhiteDays, swFastShawwal, swFastArafah, swFastAshura, swFastDhHijjah;
    private EditText etEidInterval, etDhInterval, etDhRestrictedInterval, etIqamaMinutes, etTakbeerUrl;
    private EditText etTimezoneOffset, etVolume, etFajrSecondOffset, etPreAlertMinutes;
    private android.widget.Switch swAfterAdhanDua;
    private Spinner spAfterAdhanDua;
    private android.widget.Switch swSummerTime, swRandomMuezzin, swFajrSecond, swPreAlert, swFridayFirstAdhan, swSunriseEnabled, swMiniStatusNotification, swDhikrNotifications, swCharityNotifications, swFridayNotifications, swStopFlip, swStopVolume, swStopButtons, swStopBiometric, swUiClickSound;
    private EditText etFridayFirstAdhanMinutes;
    private Spinner spUiClickMode;
    private final String[] prayerKeys = {"fajr", "dhuhr", "asr", "maghrib", "isha"};
    private final int[] prayerSwitchIds = {R.id.swPrayerFajr, R.id.swPrayerDhuhr, R.id.swPrayerAsr, R.id.swPrayerMaghrib, R.id.swPrayerIsha};
    private final int[] prayerOffsetIds = {R.id.etOffsetFajr, R.id.etOffsetDhuhr, R.id.etOffsetAsr, R.id.etOffsetMaghrib, R.id.etOffsetIsha};
    private Spinner spMuezzin, spTakbeerSound, spPreAlertSound;
    private String[] preAlertNames = new String[0];
    private String[] preAlertUrls = new String[0];
    private String[] muezzinNames = new String[0];
    private String[] muezzinUrls = new String[0];
    private String[] takbeerNames = new String[0];
    private String[] takbeerUrls = new String[0];
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final String[] cityNames = CityIndex.NAMES;
    private final double[][] cityCoords = CityIndex.COORDS;

    private final String[] methods = {
            "أم القرى (مكة المكرمة)",
            "رابطة العالم الإسلامي",
            "الهيئة المصرية العامة للمساحة",
            "جامعة العلوم الإسلامية بكراتشي",
            "الجمعية الإسلامية لأمريكا الشمالية (ISNA)",
            "لجنة رؤية الهلال"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        prefs = new Prefs(this);

        rgMode = findViewById(R.id.rgLocationMode);
        rbManual = findViewById(R.id.rbManual);
        rbGps = findViewById(R.id.rbGps);
        rbInternet = findViewById(R.id.rbInternet);
        spCity = findViewById(R.id.spCity);
        spMethod = findViewById(R.id.spCalcMethod);
        spAsrMethod = findViewById(R.id.spAsrMethod);
        swUiClickSound = findViewById(R.id.swUiClickSound);
        spUiClickMode = findViewById(R.id.spUiClickMode);
        spUiClickMode.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"أذكار (نغمة قصيرة)", "نوكيا 3310", "نقرة خفيفة", "إيقاف"}));
        etLat = findViewById(R.id.etLat);
        etLon = findViewById(R.id.etLon);
        tvLocationStatus = findViewById(R.id.tvLocationStatus);
        tvAutoStatus = findViewById(R.id.tvAutoStatus);
        swAutoLocation = findViewById(R.id.swAutoLocation);
        swTravelAuto = findViewById(R.id.swTravelAuto);
        tvHijriOffset = findViewById(R.id.tvHijriOffset);
        tvHijriPreview = findViewById(R.id.tvHijriPreview);
        swAdhanEnabled = findViewById(R.id.swAdhanEnabled);
        swIqamaEnabled = findViewById(R.id.swIqamaEnabled);
        swEidTakbeer = findViewById(R.id.swEidTakbeer);
        swDhHijjahTakbeer = findViewById(R.id.swDhHijjahTakbeer);
        swFastMonThu = findViewById(R.id.swFastMonThu);
        swFastWhiteDays = findViewById(R.id.swFastWhiteDays);
        swFastShawwal = findViewById(R.id.swFastShawwal);
        swFastArafah = findViewById(R.id.swFastArafah);
        swFastAshura = findViewById(R.id.swFastAshura);
        swFastDhHijjah = findViewById(R.id.swFastDhHijjah);
        etEidInterval = findViewById(R.id.etEidInterval);
        etDhInterval = findViewById(R.id.etDhInterval);
        etDhRestrictedInterval = findViewById(R.id.etDhRestrictedInterval);
        spMuezzin = findViewById(R.id.spMuezzin);
        etIqamaMinutes = findViewById(R.id.etIqamaMinutes);
        spTakbeerSound = findViewById(R.id.spTakbeerSound);
        etTakbeerUrl = findViewById(R.id.etTakbeerUrl);
        etTimezoneOffset = findViewById(R.id.etTimezoneOffset);
        etVolume = findViewById(R.id.etVolume);
        etFajrSecondOffset = findViewById(R.id.etFajrSecondOffset);
        etPreAlertMinutes = findViewById(R.id.etPreAlertMinutes);
        swAfterAdhanDua = findViewById(R.id.swAfterAdhanDua);
        spAfterAdhanDua = findViewById(R.id.spAfterAdhanDua);
        String[] duaLabels = {"دعاء 1: اللهم رب هذه الدعوة التامة", "دعاء 2: رضيت بالله رباً", "دعاء 3: اللهم صل على محمد"};
        spAfterAdhanDua.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, duaLabels));
        swSummerTime = findViewById(R.id.swSummerTime);
        swRandomMuezzin = findViewById(R.id.swRandomMuezzin);
        swFajrSecond = findViewById(R.id.swFajrSecond);
        swPreAlert = findViewById(R.id.swPreAlert);
        swFridayFirstAdhan = findViewById(R.id.swFridayFirstAdhan);
        etFridayFirstAdhanMinutes = findViewById(R.id.etFridayFirstAdhanMinutes);
        swSunriseEnabled = findViewById(R.id.swSunriseEnabled);
        swMiniStatusNotification = findViewById(R.id.swMiniStatusNotification);
        swDhikrNotifications = findViewById(R.id.swDhikrNotifications);
        swCharityNotifications = findViewById(R.id.swCharityNotifications);
        swFridayNotifications = findViewById(R.id.swFridayNotifications);
        swStopFlip = findViewById(R.id.swStopFlip);
        swStopVolume = findViewById(R.id.swStopVolume);
        swStopButtons = findViewById(R.id.swStopButtons);
        swStopBiometric = findViewById(R.id.swStopBiometric);

        spCity.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, cityNames));
        spMethod.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, methods));
        spCity.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (loading) return;
                int idx = position;
                if (idx < 0 || idx >= cityNames.length) idx = 0;
                etLat.setText(String.valueOf(cityCoords[idx][0]));
                etLon.setText(String.valueOf(cityCoords[idx][1]));
                currentLocationName = cityNames[idx];
                tvLocationStatus.setText("تم اختيار مدينة: " + currentLocationName);
                rbManual.setChecked(true);
                prefs.putBoolean("override_location", true);
                updateAutoStatus();
                save(false, true, false);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        spAsrMethod.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"شافعي + مالكي + حنبلي", "حنفي"}));
        String[] muezzins = buildMuezzinSpinnerNames();
        muezzinNames = muezzins;
        muezzinUrls = buildMuezzinSpinnerUrls();
        spMuezzin.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, muezzins));
        String[] takNames = SoundCatalog.namesFor(SoundCatalog.CATEGORY_TAKBEER);
        String[] takUrls = SoundCatalog.urlsFor(SoundCatalog.CATEGORY_TAKBEER);
        java.util.ArrayList<String> tn = new java.util.ArrayList<>();
        java.util.ArrayList<String> tu = new java.util.ArrayList<>();
        for (int i=0;i<takNames.length;i++) if (takUrls[i].startsWith("asset:") || takUrls[i].startsWith("file:") || takUrls[i].startsWith("content:")) { tn.add(takNames[i]); tu.add(takUrls[i]); }
        for (int i=0;i<takNames.length;i++) if (!takUrls[i].startsWith("asset:") && !takUrls[i].startsWith("file:") && !takUrls[i].startsWith("content:")) { tn.add(takNames[i] + ""); tu.add(takUrls[i]); }
        takbeerNames = tn.toArray(new String[0]);
        takbeerUrls = tu.toArray(new String[0]);
        spTakbeerSound.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, takbeerNames));

        mainHandler.post(() -> {
            load();
            attachAutoSaveListeners();
            loading = false;
        });

        findViewById(R.id.btnAutoUpdateNow).setOnClickListener(v -> updateAutoNow());
        findViewById(R.id.btnResetAuto).setOnClickListener(v -> resetAutoSettings());
        findViewById(R.id.btnDetectInternet).setOnClickListener(v -> detectByInternet());
        findViewById(R.id.btnDetectGps).setOnClickListener(v -> detectByGps());
        findViewById(R.id.btnPickLocation).setOnClickListener(v -> showLocationPicker());
        View btnMap = findViewById(R.id.btnOpenMap);
        if (btnMap != null) btnMap.setOnClickListener(v -> startActivityForResult(new Intent(this, MapPickerActivity.class), 9101));
        findViewById(R.id.btnHijriMinus).setOnClickListener(v -> { hijriOffset--; updateHijriPreview(); save(false, false, false); });
        findViewById(R.id.btnHijriPlus).setOnClickListener(v -> { hijriOffset++; updateHijriPreview(); save(false, false, false); });
        findViewById(R.id.btnStopAdhan).setOnClickListener(v -> { AdhanPlayer.stop(); Toast.makeText(this, "تم إيقاف الصوت", Toast.LENGTH_SHORT).show(); });
        // btnOpenMuezzins removed from layout; muezzin controls are inline.


        View btnBattery = findViewById(R.id.btnBatteryOptimization);
        btnBattery.setOnClickListener(v -> requestBatteryOptimization());
        View btnR = findViewById(R.id.btnOpenRamadan);
        btnR.setOnClickListener(v -> startActivity(new Intent(this, RamadanSettingsActivity.class)));
        View btnQuranSettings = findViewById(R.id.btnOpenQuranSettings);
        if (btnQuranSettings != null) btnQuranSettings.setOnClickListener(v -> startActivity(new Intent(this, QuranSettingsActivity.class)));
        View btnBackup = findViewById(R.id.btnBackup);
        if (btnBackup != null) btnBackup.setOnClickListener(v -> startActivity(new Intent(this, BackupActivity.class)));
        View btnAboutApp = findViewById(R.id.btnAboutApp);
        if (btnAboutApp != null) btnAboutApp.setOnClickListener(v -> startActivity(new Intent(this, AboutActivity.class)));
        View btnCopyApk = findViewById(R.id.btnCopyApk);
        if (btnCopyApk != null) btnCopyApk.setOnClickListener(v -> startActivity(new Intent(this, AboutActivity.class).putExtra("apk_action", "copy")));
        View btnShareApk = findViewById(R.id.btnShareApk);
        if (btnShareApk != null) btnShareApk.setOnClickListener(v -> startActivity(new Intent(this, AboutActivity.class).putExtra("apk_action", "share")));
        View btnCheckUpdate = findViewById(R.id.btnCheckUpdate);
        if (btnCheckUpdate != null) btnCheckUpdate.setOnClickListener(v -> UpdateManager.checkAsync(this, true, true));
        View btnUpdateSettings = findViewById(R.id.btnUpdateSettings);
        if (btnUpdateSettings != null) btnUpdateSettings.setOnClickListener(v -> showUpdateSettingsDialog());
        View btnTerms = findViewById(R.id.btnTerms);
        if (btnTerms != null) btnTerms.setOnClickListener(v -> showTermsDialog());

        findViewById(R.id.btnPickMuezzinSound).setOnClickListener(v -> openMuezzinPicker());
        findViewById(R.id.btnPickPreAlertSound).setOnClickListener(v -> openPreAlertPicker());
        findViewById(R.id.btnPickPreFajr).setOnClickListener(v -> openPreAlertForPrayer("fajr", "صوت اقتراب صلاة الفجر"));
        findViewById(R.id.btnPickPreDhuhr).setOnClickListener(v -> openPreAlertForPrayer("dhuhr", "صوت اقتراب صلاة الظهر"));
        findViewById(R.id.btnPickPreAsr).setOnClickListener(v -> openPreAlertForPrayer("asr", "صوت اقتراب صلاة العصر"));
        findViewById(R.id.btnPickPreMaghrib).setOnClickListener(v -> openPreAlertForPrayer("maghrib", "صوت اقتراب صلاة المغرب"));
        findViewById(R.id.btnPickPreIsha).setOnClickListener(v -> openPreAlertForPrayer("isha", "صوت اقتراب صلاة العشاء"));
        findViewById(R.id.btnPickIqamaSound).setOnClickListener(v -> openIqamaPicker());
        findViewById(R.id.btnPickSunriseSound).setOnClickListener(v -> openSunrisePicker());
        findViewById(R.id.btnPickAfterAdhanSound).setOnClickListener(v -> openAfterAdhanPicker());
        findViewById(R.id.btnPickTakbeerSound).setOnClickListener(v -> openTakbeerPicker());
    }

    private void load() {
        loading = true;
        String mode = prefs.getString("location_mode", "manual");
        if ("gps".equals(mode)) rbGps.setChecked(true);
        else if ("internet".equals(mode) || "internet_auto".equals(mode)) rbInternet.setChecked(true);
        else rbManual.setChecked(true);
        swAutoLocation.setChecked(prefs.getBoolean("auto_location_enabled", true));
        swTravelAuto.setChecked(prefs.getBoolean("auto_location_travel_enabled", true));

        double lat = Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(21.4225)));
        double lon = Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(39.8262)));
        etLat.setText(String.valueOf(lat));
        etLon.setText(String.valueOf(lon));
        spMethod.setSelection(prefs.getInt("calc_method", PrayerCalc.METHOD_UMM_AL_QURA));
        spAsrMethod.setSelection(prefs.getInt("asr_method", PrayerCalc.ASR_STANDARD) == PrayerCalc.ASR_HANAFI ? 1 : 0);

        int cityIdx = prefs.getInt("city_index", 0);
        if (cityIdx < 0 || cityIdx >= cityNames.length) cityIdx = 0;
        boolean autoMode = !prefs.getBoolean("override_location", false);
        if (autoMode) {
            cityIdx = CityIndex.nearest(lat, lon);
            prefs.putInt("city_index", cityIdx);
        } else {
            int nameIdx = CityIndex.indexOfName(prefs.getString("city_name", ""));
            if (nameIdx >= 0) cityIdx = nameIdx;
        }
        spCity.setSelection(cityIdx);
        currentLocationName = prefs.getString("city_name", "");
        if (currentLocationName == null || currentLocationName.trim().isEmpty() || autoMode) {
            currentLocationName = cityNames[cityIdx];
        }
        tvLocationStatus.setText("الموقع: " + currentLocationName);
        updateAutoStatus();

        hijriOffset = prefs.getInt("hijri_offset_days", 0);
        updateHijriPreview();
        bindSection(R.id.btnSecLocation, R.id.secLocation, "إعدادات موقعي والتقويم وطرق الحساب");
        bindSection(R.id.btnSecAdhan, R.id.secAdhan, "إعدادات الأصوات وطرق التنبيه");
        bindSection(R.id.btnSecAzkar, R.id.secAzkar, "إعدادات الأذكار");
        bindSection(R.id.btnSecTakbeer, R.id.secTakbeer, "إعدادات العيدين والتكبيرات");
        bindSection(R.id.btnSecFasting, R.id.secFasting, "إعدادات النوافل وصيام التطوع");
        bindSection(R.id.btnSecGeneral, R.id.secGeneral, "الإعدادات العامة");

        swAdhanEnabled.setChecked(prefs.getBoolean("adhan_enabled", true));
        swIqamaEnabled.setChecked(prefs.getBoolean("iqama_enabled", false));
        swEidTakbeer.setChecked(prefs.getBoolean("eid_takbeer_enabled", true));
        swDhHijjahTakbeer.setChecked(prefs.getBoolean("dhh_takbeer_enabled", true));
        swFastMonThu.setChecked(prefs.getBoolean("fast_mon_thu", true));
        swFastWhiteDays.setChecked(prefs.getBoolean("fast_white_days", true));
        swFastShawwal.setChecked(prefs.getBoolean("fast_shawwal", true));
        swFastArafah.setChecked(prefs.getBoolean("fast_arafah", true));
        swFastAshura.setChecked(prefs.getBoolean("fast_ashura", true));
        swFastDhHijjah.setChecked(prefs.getBoolean("fast_dhh", true));
        etEidInterval.setText(String.valueOf(prefs.getInt("eid_interval_min", 10)));
        etDhInterval.setText(String.valueOf(prefs.getInt("dhh_interval_min", 30)));
        etDhRestrictedInterval.setText(String.valueOf(prefs.getInt("dhh_restricted_interval_min", 15)));
        etIqamaMinutes.setText(String.valueOf(prefs.getInt("iqama_minutes", 20)));
        String savedMuezzin = prefs.getString("muezzin_url", "asset:adhan_makkah.m4a");
        int mIdx = -1;
        for (int i = 0; i < muezzinUrls.length; i++) if (muezzinUrls[i].equals(savedMuezzin)) { mIdx = i; break; }
        if (mIdx < 0) mIdx = 0;
        spMuezzin.setSelection(mIdx);
        String savedSound = prefs.getString("takbeer_sound", "asset:takbeer_eid_fitr.mp3");
        int tIdx = 0;
        for (int i = 0; i < takbeerUrls.length; i++) if (takbeerUrls[i].equals(savedSound)) { tIdx = i; break; }
        spTakbeerSound.setSelection(tIdx);
        if (etTakbeerUrl != null) { etTakbeerUrl.setText(prefs.getString("takbeer_custom_url", "")); etTakbeerUrl.setVisibility(View.GONE); }

        int tzMinutes = prefs.getInt("timezone_offset_minutes", -999);
        etTimezoneOffset.setText(tzMinutes == -999 ? "" : String.valueOf(tzMinutes / 60.0));
        swSummerTime.setChecked(prefs.getBoolean("summer_time_enabled", false));
        etVolume.setText(String.valueOf(prefs.getInt("sound_volume", 100)));
        swFajrSecond.setChecked(prefs.getBoolean("fajr_second_enabled", true));
        if (swFridayFirstAdhan != null) swFridayFirstAdhan.setChecked(prefs.getBoolean("friday_first_adhan_enabled", false));
        if (etFridayFirstAdhanMinutes != null) etFridayFirstAdhanMinutes.setText(String.valueOf(prefs.getInt("friday_first_adhan_minutes", 35)));
        etFajrSecondOffset.setText(String.valueOf(PrayerUtil.fajrSecondGap(this)));
        swPreAlert.setChecked(prefs.getBoolean("pre_alert_enabled", true));
        swSunriseEnabled.setChecked(prefs.getBoolean("sunrise_enabled", false));
        swMiniStatusNotification.setChecked(prefs.getBoolean("mini_status_enabled", true));
        swDhikrNotifications.setChecked(prefs.getBoolean("dhikr_notifications_enabled", true));
        swCharityNotifications.setChecked(prefs.getBoolean("charity_notifications_enabled", true));
        swFridayNotifications.setChecked(prefs.getBoolean("friday_notifications_enabled", true));
        swStopFlip.setChecked(prefs.getBoolean("stop_by_flip", true));
        swStopVolume.setChecked(prefs.getBoolean("stop_by_volume", true));
        swStopButtons.setChecked(prefs.getBoolean("stop_by_buttons", true));
        swStopBiometric.setChecked(prefs.getBoolean("stop_by_biometric", true));
        swUiClickSound.setChecked(prefs.getBoolean("ui_click_sound", true));
        String cm = prefs.getString("ui_click_mode", "dhikr");
        int cmi = cm.equals("nokia")?1:cm.equals("soft")?2:cm.equals("off")?3:0;
        spUiClickMode.setSelection(cmi);
        swAfterAdhanDua.setChecked(prefs.getBoolean("after_adhan_dua_enabled", true));
        String dua = prefs.getString("after_adhan_dua", "asset:imported/after_azan_short.mp3");
        int di = 0;
        spAfterAdhanDua.setSelection(di);
        etPreAlertMinutes.setText(String.valueOf(prefs.getInt("pre_alert_minutes", 5)));
        swRandomMuezzin.setChecked(prefs.getBoolean("muezzin_random", false));
        for (int i = 0; i < prayerKeys.length; i++) {
            ((android.widget.Switch) findViewById(prayerSwitchIds[i])).setChecked(prefs.getBoolean("prayer_enabled_" + prayerKeys[i], true));
            ((EditText) findViewById(prayerOffsetIds[i])).setText(String.valueOf(prefs.getInt("prayer_offset_" + prayerKeys[i], 0)));
        }
        loading = false;
    }

    private void attachAutoSaveListeners() {
        CompoundButton.OnCheckedChangeListener checked = (button, isChecked) -> save(false, true, false);
        rgMode.setOnCheckedChangeListener((group, id) -> { if (!loading) save(false, true, false); });
        android.widget.Switch[] switches = {
                swAdhanEnabled, swIqamaEnabled, swEidTakbeer, swDhHijjahTakbeer,
                swFastMonThu, swFastWhiteDays, swFastShawwal, swFastArafah, swFastAshura, swFastDhHijjah,
                swSummerTime, swRandomMuezzin, swFajrSecond, swPreAlert, swSunriseEnabled, swAfterAdhanDua,
                swAutoLocation, swTravelAuto, swDhikrNotifications, swCharityNotifications, swFridayNotifications
        };
        CompoundButton.OnCheckedChangeListener checkedSafe = (button, isChecked) -> { if (!loading) save(false, true, false); };
        for (android.widget.Switch sw : switches) sw.setOnCheckedChangeListener(checkedSafe);
        for (int id : prayerSwitchIds) {
            ((android.widget.Switch) findViewById(id)).setOnCheckedChangeListener(checkedSafe);
        }

        AdapterView.OnItemSelectedListener selected = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!loading) save(false, true, false);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };
        spMethod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!loading) {
                    prefs.putBoolean("override_calc_method", true);
                    updateAutoStatus();
                }
                save(false, true, false);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        spMuezzin.setOnItemSelectedListener(selected);
        spTakbeerSound.setOnItemSelectedListener(selected);
        spAfterAdhanDua.setOnItemSelectedListener(selected);
        spUiClickMode.setOnItemSelectedListener(selected);
        swUiClickSound.setOnCheckedChangeListener((b,on)->{ if(!loading) save(false,true,false); });
        swMiniStatusNotification.setOnCheckedChangeListener((b,on) -> {
            if (loading) return;
            prefs.putBoolean("mini_status_enabled", on);
            if (on) {
                MiniStatusScheduler.schedule(getApplicationContext());
                MiniStatusUtil.refresh(getApplicationContext());
            } else {
                MiniStatusScheduler.cancel(getApplicationContext());
                MiniStatusNotification.cancel(getApplicationContext());
            }
            save(false, true, false);
        });

        // pre-alert sound controls
        spPreAlertSound = findViewById(R.id.spPreAlertSound);
        String[] preNames = SoundCatalog.getNames(SoundCatalog.CATEGORY_RAMADAN);
        String[] preUrls = SoundCatalog.getUrls(SoundCatalog.CATEGORY_RAMADAN);
        java.util.ArrayList<String> preList = new java.util.ArrayList<>();
        java.util.ArrayList<String> preUrlList = new java.util.ArrayList<>();
        for (int i=0;i<preNames.length;i++){ preList.add(preNames[i]); preUrlList.add(preUrls[i]); }
        String[] dn = SoundCatalog.getNames(SoundCatalog.CATEGORY_ALL_DOWNLOADS);
        String[] du = SoundCatalog.getUrls(SoundCatalog.CATEGORY_ALL_DOWNLOADS);
        for (int i=0;i<dn.length;i++){ if(!preUrlList.contains(du[i])){ preList.add(dn[i]); preUrlList.add(du[i]); } }
        preAlertNames = preList.toArray(new String[0]);
        preAlertUrls = preUrlList.toArray(new String[0]);
        spPreAlertSound.setAdapter(new android.widget.ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, preAlertNames));
        String savedPre = prefs.getString("pre_alert_sound", "asset:adhan_alert_default.mp3");
        int preIdx = 0; for(int i=0;i<preAlertUrls.length;i++){ if(preAlertUrls[i].equals(savedPre)){ preIdx=i; break; } }
        spPreAlertSound.setSelection(preIdx);

        android.text.TextWatcher watcher = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (loading) return;
                queueSave(false, false);
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        };
        EditText[] texts = {
                etLat, etLon, etTimezoneOffset, etVolume, etIqamaMinutes, etEidInterval, etDhInterval,
                etDhRestrictedInterval, etFajrSecondOffset, etPreAlertMinutes, etTakbeerUrl
        };
        for (EditText et : texts) et.addTextChangedListener(watcher);
        for (int id : prayerOffsetIds) ((EditText) findViewById(id)).addTextChangedListener(watcher);

        android.text.TextWatcher overrideLocationWatcher = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!loading) {
                    prefs.putBoolean("override_location", true);
                    updateAutoStatus();
                }
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        };
        etLat.addTextChangedListener(overrideLocationWatcher);
        etLon.addTextChangedListener(overrideLocationWatcher);
        etTimezoneOffset.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!loading) {
                    prefs.putBoolean("override_timezone", true);
                    updateAutoStatus();
                }
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
    }

    private void showUpdateSettingsDialog() {
        Prefs p = new Prefs(this);
        final android.widget.EditText et = new android.widget.EditText(this);
        String cur = p.getString(UpdateManager.PREF_UPDATE_URL, UpdateManager.DEFAULT_UPDATE_URL);
        if (cur == null || cur.trim().isEmpty()) cur = UpdateManager.DEFAULT_UPDATE_URL;
        et.setText(cur);
        et.setHint(UpdateManager.DEFAULT_UPDATE_URL);
        new AlertDialog.Builder(this)
                .setTitle("إعدادات تحديث التطبيق")
                .setMessage("رابط التحديث (update.json). اتركه كما هو للتحديث التلقائي الرسمي.")
                .setView(et)
                .setPositiveButton("حفظ", (d,w) -> {
                    String v = et.getText().toString().trim();
                    if (v.isEmpty()) v = UpdateManager.DEFAULT_UPDATE_URL;
                    p.putString(UpdateManager.PREF_UPDATE_URL, v);
                    Toast.makeText(this, "تم الحفظ", Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("استعادة الافتراضي", (d,w) -> { p.putString(UpdateManager.PREF_UPDATE_URL, UpdateManager.DEFAULT_UPDATE_URL); Toast.makeText(this,"تم",Toast.LENGTH_SHORT).show(); })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showTermsDialog() {
        String msg = "شروط الخدمة:\n- تطبيق سراج المسلم مجاني للاستخدام الشخصي.\n- يُقدّم كما هو دون ضمانات، مع الحرص على صحة المحتوى.\n- يُمنع إساءة استخدام التطبيق أو إعادة نشره بشكل مضلل.\n\nسياسة الخصوصية:\n- لا يطلب التطبيق إنشاء حساب ولا يجمع بيانات شخصية على خوادمنا.\n- تُحفظ الإعدادات محلياً على جهازك فقط.\n- تحديد الموقع (GPS/الإنترنت) يُستخدم لحساب مواقيت الصلاة والقبلة فقط عند تفعيله.\n- تنزيل الأصوات/المحتوى يتم عبر الإنترنت عند طلبك.\n- يمكنك حذف بيانات التطبيق من إعدادات النظام في أي وقت.\n\nالمطور: صابر عوض حسين أحمد الزبيري (المبرمج الكفيف).";
        new AlertDialog.Builder(this).setTitle("شروط الخدمة وسياسة الخصوصية").setMessage(msg).setPositiveButton("موافق", null).show();
    }

    private void updateHijriPreview() {
        tvHijriOffset.setText(String.valueOf(hijriOffset));
        Calendar c = Calendar.getInstance();
        tvHijriPreview.setText("التاريخ الهجري بعد التصحيح: " + HijriUtils.hijriDateString(c, hijriOffset));
    }

    private final int[][] sectionPairs = {
            {R.id.btnSecLocation, R.id.secLocation},
            {R.id.btnSecAdhan, R.id.secAdhan},
            {R.id.btnSecAzkar, R.id.secAzkar},
            {R.id.btnSecTakbeer, R.id.secTakbeer},
            {R.id.btnSecFasting, R.id.secFasting},
            {R.id.btnSecGeneral, R.id.secGeneral}
    };
    private final String[] sectionTitles = {"إعدادات موقعي والتقويم وطرق الحساب","إعدادات الأصوات وطرق التنبيه","إعدادات الأذكار","إعدادات العيدين والتكبيرات","إعدادات النوافل وصيام التطوع","الإعدادات العامة"};
    private void bindSection(int btnId, int secId, String title) {
        Button btn = findViewById(btnId);
        btn.setOnClickListener(v -> {
            View sec = findViewById(secId);
            boolean show = sec.getVisibility() != View.VISIBLE;
            for (int i=0;i<sectionPairs.length;i++) {
                View s = findViewById(sectionPairs[i][1]);
                Button b = findViewById(sectionPairs[i][0]);
                boolean open = show && sectionPairs[i][1]==secId;
                if (s!=null) s.setVisibility(open ? View.VISIBLE : View.GONE);
                if (b!=null) b.setText((open?"▲ ":"▼ ") + sectionTitles[i]);
            }
        });
    }

    private boolean dirty=false;
    private boolean pendingReschedule=false;
    private boolean pendingToast=false;
    private final android.os.Handler saveHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable saveRunnable = () -> {
        if (loading) return;
        boolean needResched = pendingReschedule;
        boolean needToast = pendingToast;
        pendingReschedule = false;
        pendingToast = false;
        dirty = false;
        if (needResched) persistAndReschedule(needToast);
        else saveInternal(needToast, false, false);
    };


    private String[] buildMuezzinSpinnerNames() {
        String[] names = SoundCatalog.namesFor(SoundCatalog.CATEGORY_MUEZZINS);
        String[] urls = SoundCatalog.urlsFor(SoundCatalog.CATEGORY_MUEZZINS);
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (int i=0;i<names.length;i++) {
            String u = urls[i];
            if (u.startsWith("asset:") || u.startsWith("android.resource://") || u.startsWith("content:") || u.startsWith("file:")) out.add(names[i]);
        }
        for (int i=0;i<names.length;i++) {
            String u = urls[i];
            if (!(u.startsWith("asset:") || u.startsWith("android.resource://") || u.startsWith("content:") || u.startsWith("file:"))) out.add(names[i] + "");
        }
        out.add("ملف محلي من الجهاز (اختيار مخصص)");
        return out.toArray(new String[0]);
    }

    private String[] buildMuezzinSpinnerUrls() {
        String[] names = SoundCatalog.namesFor(SoundCatalog.CATEGORY_MUEZZINS);
        String[] urls = SoundCatalog.urlsFor(SoundCatalog.CATEGORY_MUEZZINS);
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (int i=0;i<names.length;i++) {
            String u = urls[i];
            if (u.startsWith("asset:") || u.startsWith("android.resource://") || u.startsWith("content:") || u.startsWith("file:")) out.add(u);
        }
        for (int i=0;i<names.length;i++) {
            String u = urls[i];
            if (!(u.startsWith("asset:") || u.startsWith("android.resource://") || u.startsWith("content:") || u.startsWith("file:"))) out.add(u);
        }
        out.add(prefs.getString("custom_muezzin_url", prefs.getString("muezzin_url", "asset:adhan_makkah.m4a")));
        return out.toArray(new String[0]);
    }

    private String getSelectedMuezzinUrl() {
        int idx = spMuezzin.getSelectedItemPosition();
        if (idx < 0 || idx >= muezzinUrls.length) idx = 0;
        return muezzinUrls[idx];
    }

    private void openMuezzinPicker() {
        if (loading) return;
        SoundPickerDialog.show(this, "الأصوات", SoundCatalog.CATEGORY_MUEZZINS, (name, url) -> {
            boolean found = false;
            for (int i = 0; i < muezzinUrls.length - 1; i++) {
                if (muezzinUrls[i].equals(url)) {
                    spMuezzin.setSelection(i);
                    found = true;
                    break;
                }
            }
            if (!found && muezzinNames.length > 0) {
                muezzinNames[muezzinNames.length - 1] = name;
                prefs.putString("custom_muezzin_url", url);
                spMuezzin.setSelection(muezzinUrls.length - 1);
            }
            save(false, true, false);
            Toast.makeText(this, "تم تعيين: " + name, Toast.LENGTH_SHORT).show();
        });
    }

    private void openPreAlertPicker() {
        if (loading) return;
        SoundPickerDialog.show(this, "الأصوات", preAlertNames, preAlertUrls, (name, url) -> {
            prefs.putString("pre_alert_sound", url);
            prefs.putString("pre_alert_sound_name", name);
            for (int i = 0; i < preAlertUrls.length; i++) {
                if (preAlertUrls[i].equals(url)) {
                    spPreAlertSound.setSelection(i);
                    break;
                }
            }
            save(false, true, false);
            Toast.makeText(this, "تم تعيين: " + name, Toast.LENGTH_SHORT).show();
        });
    }

    private void openTakbeerPicker() {
        if (loading) return;
        SoundPickerDialog.show(this, "الأصوات", SoundCatalog.CATEGORY_TAKBEER, (name, url) -> {
            for (int i = 0; i < takbeerUrls.length; i++) {
                if (takbeerUrls[i].equals(url)) {
                    spTakbeerSound.setSelection(i);
                    break;
                }
            }
            save(false, true, false);
            Toast.makeText(this, "تم تعيين: " + name, Toast.LENGTH_SHORT).show();
        });
    }

    private void queueSave(boolean reschedule, boolean showToast) {
        dirty = true;
        pendingReschedule |= reschedule;
        pendingToast |= showToast;
        saveHandler.removeCallbacks(saveRunnable);
        saveHandler.postDelayed(saveRunnable, 450);
    }

    @Override
    protected void onPause() {
        saveHandler.removeCallbacks(saveRunnable);
        if (dirty && !loading) saveRunnable.run();
        super.onPause();
    }

    private void save(boolean showToast, boolean reschedule, boolean finish) {
        if (loading) return;
        if (finish) {
            saveHandler.removeCallbacks(saveRunnable);
            dirty = false;
            pendingReschedule = false;
            pendingToast = false;
            saveInternal(showToast, false, true);
            return;
        }
        // TalkBack can toggle several switches quickly; coalesce writes into one debounced pass.
        queueSave(reschedule, showToast);
    }

    private void persistAndReschedule(boolean showToast) {
        saveInternal(showToast, false, false);
        final android.content.Context app = getApplicationContext();
        new Thread(() -> {
            try { PrayerScheduler.scheduleAll(app); } catch (Exception ignored) {}
            try { TakbeerScheduler.scheduleNext(app); } catch (Exception ignored) {}
            try { if (new Prefs(app).getBoolean("auto_location_enabled", true)) AutoLocationScheduler.ensureScheduled(app); } catch (Exception ignored) {}
        }, "siraj-reschedule").start();
    }

    private void saveInternal(boolean showToast, boolean reschedule, boolean finish) {
        String mode = rbGps.isChecked() ? "gps" : (rbInternet.isChecked() ? "internet" : "manual");
        if ("internet".equals(mode) && swAutoLocation.isChecked() && !prefs.getBoolean("override_location", false)) mode = "internet_auto";
        prefs.putString("location_mode", mode);
        prefs.putBoolean("auto_location_enabled", swAutoLocation.isChecked());
        prefs.putBoolean("auto_location_travel_enabled", swTravelAuto.isChecked());
        final android.content.Context appCtx = getApplicationContext();
        new Thread(() -> {
            try {
                if (new Prefs(appCtx).getBoolean("auto_location_enabled", true)) AutoLocationScheduler.ensureScheduled(appCtx);
                else AutoLocationScheduler.cancel(appCtx);
            } catch (Exception ignored) {}
        }, "siraj-autoloc").start();

        int cityIdx = spCity.getSelectedItemPosition();
        if (cityIdx < 0 || cityIdx >= cityNames.length) cityIdx = 0;
        prefs.putInt("city_index", cityIdx);
        String name = currentLocationName;
        if (name == null || name.trim().isEmpty()) name = cityNames[cityIdx];
        prefs.putString("city_name", name);

        double lat = cityCoords[cityIdx][0];
        double lon = cityCoords[cityIdx][1];
        try {
            lat = Double.parseDouble(etLat.getText().toString().trim());
            lon = Double.parseDouble(etLon.getText().toString().trim());
        } catch (Exception e) {
            lat = cityCoords[cityIdx][0];
            lon = cityCoords[cityIdx][1];
        }
        prefs.putLong("lat", Double.doubleToLongBits(lat));
        prefs.putLong("lon", Double.doubleToLongBits(lon));

        prefs.putInt("calc_method", spMethod.getSelectedItemPosition());
        prefs.putInt("asr_method", spAsrMethod.getSelectedItemPosition() == 1 ? PrayerCalc.ASR_HANAFI : PrayerCalc.ASR_STANDARD);
        prefs.putInt("hijri_offset_days", hijriOffset);

        prefs.putBoolean("adhan_enabled", swAdhanEnabled.isChecked());
        prefs.putBoolean("iqama_enabled", swIqamaEnabled.isChecked());
        prefs.putBoolean("eid_takbeer_enabled", swEidTakbeer.isChecked());
        prefs.putBoolean("dhh_takbeer_enabled", swDhHijjahTakbeer.isChecked());
        prefs.putBoolean("fast_mon_thu", swFastMonThu.isChecked());
        prefs.putBoolean("fast_white_days", swFastWhiteDays.isChecked());
        prefs.putBoolean("fast_shawwal", swFastShawwal.isChecked());
        prefs.putBoolean("fast_arafah", swFastArafah.isChecked());
        prefs.putBoolean("fast_ashura", swFastAshura.isChecked());
        prefs.putBoolean("fast_dhh", swFastDhHijjah.isChecked());
        prefs.putInt("eid_interval_min", parseIntSafe(etEidInterval.getText().toString(), 10));
        prefs.putInt("dhh_interval_min", parseIntSafe(etDhInterval.getText().toString(), 30));
        prefs.putInt("dhh_restricted_interval_min", parseIntSafe(etDhRestrictedInterval.getText().toString(), 15));
        prefs.putInt("iqama_minutes", parseIntSafe(etIqamaMinutes.getText().toString(), 20));
        int tIdx = spTakbeerSound.getSelectedItemPosition();
        if (tIdx < 0 || tIdx >= takbeerUrls.length) tIdx = 0;
        prefs.putInt("takbeer_sound_index", tIdx);
        prefs.putString("takbeer_sound", takbeerUrls[tIdx]);

        int mIdx = spMuezzin.getSelectedItemPosition();
        if (mIdx < 0 || mIdx >= muezzinUrls.length) mIdx = 0;
        prefs.putInt("muezzin_index", mIdx);
        String mName = muezzinNames[mIdx];
        if (mName.endsWith("")) mName = mName.substring(0, mName.length() - 3);
        prefs.putString("muezzin_name", mName);
        String mUrl = muezzinUrls[mIdx];
        if (mIdx == muezzinUrls.length - 1) {
            String customUrl = prefs.getString("custom_muezzin_url", "");
            if (!customUrl.trim().isEmpty()) mUrl = customUrl;
        }
        prefs.putString("muezzin_url", mUrl);

        String tzText = etTimezoneOffset.getText().toString().trim();
        if (tzText.isEmpty()) prefs.putInt("timezone_offset_minutes", -999);
        else {
            try { prefs.putInt("timezone_offset_minutes", (int) Math.round(Double.parseDouble(tzText) * 60)); }
            catch (Exception ignored) { prefs.putInt("timezone_offset_minutes", -999); }
        }
        prefs.putBoolean("summer_time_enabled", swSummerTime.isChecked());
        prefs.putInt("sound_volume", parseIntSafe(etVolume.getText().toString(), 100));
        prefs.putBoolean("fajr_second_enabled", swFajrSecond.isChecked());
        prefs.putBoolean("friday_first_adhan_enabled", swFridayFirstAdhan != null && swFridayFirstAdhan.isChecked());
        prefs.putInt("friday_first_adhan_minutes", parseIntSafe(etFridayFirstAdhanMinutes != null ? etFridayFirstAdhanMinutes.getText().toString() : "35", 35));
        prefs.putInt("fajr_second_offset", Math.max(PrayerUtil.FAJR_SECOND_MIN_GAP,
                parseIntSafe(etFajrSecondOffset.getText().toString(), PrayerUtil.FAJR_SECOND_DEFAULT_GAP)));
        prefs.putBoolean("pre_alert_enabled", swPreAlert.isChecked());
        prefs.putBoolean("sunrise_enabled", swSunriseEnabled.isChecked());
        prefs.putBoolean("mini_status_enabled", swMiniStatusNotification.isChecked());
        prefs.putBoolean("dhikr_notifications_enabled", swDhikrNotifications.isChecked());
        prefs.putBoolean("charity_notifications_enabled", swCharityNotifications.isChecked());
        prefs.putBoolean("friday_notifications_enabled", swFridayNotifications.isChecked());
        prefs.putBoolean("stop_by_flip", swStopFlip.isChecked());
        prefs.putBoolean("stop_by_volume", swStopVolume.isChecked());
        prefs.putBoolean("stop_by_buttons", swStopButtons.isChecked());
        prefs.putBoolean("stop_by_biometric", swStopBiometric.isChecked());
        prefs.putBoolean("ui_click_sound", swUiClickSound.isChecked());
        int cmi = spUiClickMode.getSelectedItemPosition();
        prefs.putString("ui_click_mode", cmi==1?"nokia":cmi==2?"soft":cmi==3?"off":"dhikr");
        prefs.putInt("pre_alert_minutes", parseIntSafe(etPreAlertMinutes.getText().toString(), 10));
        prefs.putBoolean("after_adhan_dua_enabled", swAfterAdhanDua.isChecked());
        int di = spAfterAdhanDua.getSelectedItemPosition();
        if (di < 0 || di > 2) di = 0;
        prefs.putBoolean("muezzin_random", swRandomMuezzin.isChecked());
        for (int i = 0; i < prayerKeys.length; i++) {
            prefs.putBoolean("prayer_enabled_" + prayerKeys[i], ((android.widget.Switch) findViewById(prayerSwitchIds[i])).isChecked());
            prefs.putInt("prayer_offset_" + prayerKeys[i], parseIntSignedSafe(((EditText) findViewById(prayerOffsetIds[i])).getText().toString(), 0));
        }

        updateAutoStatus();
        if (showToast) Toast.makeText(this, "تم حفظ الإعدادات", Toast.LENGTH_SHORT).show();
        if (finish) finish();
    }

    private int nearestCityIndex(double lat, double lon) {
        return CityIndex.nearest(lat, lon);
    }

    private void applyDetectedCoords(double lat, double lon, String source) {
        int idx = nearestCityIndex(lat, lon);
        spCity.setSelection(idx);
        etLat.setText(String.valueOf(lat));
        etLon.setText(String.valueOf(lon));
        currentLocationName = cityNames[idx];
        prefs.putBoolean("override_location", true);
        prefs.putString("city_name", currentLocationName);
        prefs.putInt("city_index", idx);
        prefs.putLong("lat", Double.doubleToLongBits(lat));
        prefs.putLong("lon", Double.doubleToLongBits(lon));
        tvLocationStatus.setText("الموقع: " + currentLocationName);
        updateAutoStatus();
        save(false, true, false);
        showLocationDialog("تم تحديد الموقع (" + source + "): " + currentLocationName);
    }

    private void detectByGps() {
        try {
            LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (lm == null) { Toast.makeText(this, "خدمة الموقع غير متاحة", Toast.LENGTH_SHORT).show(); return; }
            if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 200);
                Toast.makeText(this, "امنح إذن الموقع ثم اضغط مرة أخرى", Toast.LENGTH_LONG).show();
                return;
            }
            Location loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (loc == null) loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (loc == null) loc = lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);
            if (loc != null) {
                rbGps.setChecked(true);
                applyDetectedCoords(loc.getLatitude(), loc.getLongitude(), "GPS");
            } else {
                Toast.makeText(this, "تعذر الحصول على الموقع. فعّل GPS أو استخدم الإنترنت/اليدوي.", Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "تعذر تحديد الموقع", Toast.LENGTH_SHORT).show();
        }
    }

    private int parseIntSafe(String s, int def) {
        try { return Math.max(1, Integer.parseInt(s.trim())); } catch (Exception e) { return def; }
    }

    private int parseIntSignedSafe(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; }
    }

    private void requestBatteryOptimization() {
        if (Build.VERSION.SDK_INT < 23) {
            Toast.makeText(this, "لا يحتاج النظام إلى هذا الخيار", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent intent = new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "تعذر فتح إعدادات البطارية", Toast.LENGTH_SHORT).show();
        }
    }

    private void showLocationDialog(String message) {
        new AlertDialog.Builder(this)
                .setTitle("تم تحديد الموقع")
                .setMessage(message)
                .setPositiveButton("حسناً", null)
                .show();
    }

    private void openEidTakbeerLibrary() {
        Intent intent = new Intent(this, SoundLibraryActivity.class);
        intent.putExtra("category", SoundCatalog.CATEGORY_TAKBEER);
        intent.putExtra("search", "عيد");
        startActivity(intent);
    }

    private void alignCityToDetectedLocation() {
        double lat = Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(21.4225)));
        double lon = Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(39.8262)));
        int idx = nearestCityIndex(lat, lon);
        prefs.putInt("city_index", idx);
        if (prefs.getString("city_name", "").trim().isEmpty() || !prefs.getBoolean("override_location", false)) {
            prefs.putString("city_name", cityNames[idx]);
        }
        if (spCity != null && spCity.getSelectedItemPosition() != idx) spCity.setSelection(idx);
        currentLocationName = prefs.getString("city_name", cityNames[idx]);
    }

    private void detectByInternet() {
        prefs.putBoolean("auto_location_enabled", true);
        Toast.makeText(this, "جارٍ تحديد الموقع...", Toast.LENGTH_SHORT).show();
        AutoLocationUpdater.updateAsync(this, true, () -> {
            alignCityToDetectedLocation();
            load();
            updateAutoStatus();
            String detail = prefs.getString("location_detail", prefs.getString("city_name", ""));
            if (detail == null || detail.trim().isEmpty()) detail = prefs.getString("auto_location_status", "تم التحديث");
            showLocationDialog("تم تحديث الموقع والإعدادات:\n" + detail);
        });
    }

    private void updateAutoNow() {
        detectByInternet();
    }

    private void resetAutoSettings() {
        prefs.putBoolean("override_location", false);
        prefs.putBoolean("override_calc_method", false);
        prefs.putBoolean("override_timezone", false);
        prefs.putBoolean("auto_location_enabled", true);
        prefs.putBoolean("auto_location_travel_enabled", true);
        swAutoLocation.setChecked(true);
        swTravelAuto.setChecked(true);
        new Thread(() -> { try { AutoLocationScheduler.ensureScheduled(getApplicationContext()); } catch (Exception ignored) {} }, "siraj-autoloc").start();
        updateAutoStatus();
        Toast.makeText(this, "ستعود كل الإعدادات للتحديث التلقائي", Toast.LENGTH_SHORT).show();
        detectByInternet();
    }

    private void updateAutoStatus() {
        if (tvAutoStatus == null || prefs == null) return;
        String status = prefs.getString("auto_location_status", "");
        if (status.trim().isEmpty()) status = "لم يتم التحديث التلقائي بعد";
        List<String> manual = new ArrayList<>();
        if (prefs.getBoolean("override_location", false)) manual.add("الموقع");
        if (prefs.getBoolean("override_calc_method", false)) manual.add("طريقة الحساب");
        if (prefs.getBoolean("override_timezone", false)) manual.add("المنطقة الزمنية");
        String enabled = prefs.getBoolean("auto_location_enabled", true) ? "مفعّل" : "متوقف";
        tvAutoStatus.setText("التحديث التلقائي: " + enabled + " • " + status
                + (manual.isEmpty() ? "" : "\nضبط يدوي: " + android.text.TextUtils.join("، ", manual)));
    }

    private interface Picker {
        void pick(String value);
    }

    private void showLocationPicker() {
        showSearchList("اختر الدولة", LocationTree.countries(), country -> showRegionPicker(country), null);
    }

    private void openPreAlertForPrayer(final String key, String title) {
        SoundPickerDialog.show(this, title, SoundCatalog.CATEGORY_DHIKR, (name, url) -> {
            prefs.putString("pre_alert_" + key, url);
            prefs.putString("pre_alert_" + key + "_name", name);
            Toast.makeText(SettingsActivity.this, "تم اختيار " + name, Toast.LENGTH_SHORT).show();
        });
    }

    private void openIqamaPicker() {
        SoundPickerDialog.show(this, "صوت الإقامة", "إقامة", (name, url) -> {
            prefs.putString("iqama_sound", url);
            prefs.putString("iqama_sound_name", name);
            Toast.makeText(SettingsActivity.this, "تم اختيار " + name, Toast.LENGTH_SHORT).show();
        });
    }

    private void openSunrisePicker() {
        if (loading) return;
        SoundPickerDialog.show(this, "صوت الشروق", SoundCatalog.CATEGORY_RAMADAN, (name, url) -> {
            prefs.putString("sunrise_sound", url);
            prefs.putString("sunrise_sound_name", name);
            save(false, true, false);
            Toast.makeText(SettingsActivity.this, "تم اختيار " + name, Toast.LENGTH_SHORT).show();
        });
    }

    private void openAfterAdhanPicker() {
        SoundPickerDialog.show(this, "دعاء بعد الأذان", SoundCatalog.CATEGORY_DHIKR, (name, url) -> {
            prefs.putString("after_adhan_dua", url);
            prefs.putString("after_adhan_dua_name", name);
            Toast.makeText(SettingsActivity.this, "تم اختيار " + name, Toast.LENGTH_SHORT).show();
        });
    }

    private void showRegionPicker(final String country) {
        showSearchList("اختر المحافظة/المنطقة: " + country, LocationTree.regions(country),
                region -> showPlacePicker(country, region),
                this::showLocationPicker);
    }

    private void showPlacePicker(final String country, final String region) {
        showSearchList("اختر المدينة/القرية: " + region, LocationTree.places(country, region),
                place -> {
                    LocationTree.Place p = LocationTree.find(country, region, place);
                    if (p == null) return;
                    currentLocationName = p.displayName();
                    prefs.putBoolean("override_location", true);
                    etLat.setText(String.valueOf(p.lat));
                    etLon.setText(String.valueOf(p.lon));
                    rbManual.setChecked(true);
                    tvLocationStatus.setText("الموقع: " + currentLocationName + " (" + p.lat + ", " + p.lon + ")");
                    save(false, true, false);
                    Toast.makeText(SettingsActivity.this, "تم حفظ الموقع: " + currentLocationName, Toast.LENGTH_SHORT).show();
                },
                () -> showRegionPicker(country));
    }

    private void showSearchList(String title, final String[] values, final Picker picker, final Runnable back) {
        final EditText input = new EditText(this);
        input.setHint("ابحث بالاسم...");
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        wrap.setPadding(pad, pad / 2, pad, 0);
        wrap.addView(input);
        final List<String> all = new ArrayList<>();
        for (String value : values) all.add(value);
        final ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>(all));
        ListView lv = new ListView(this);
        lv.setAdapter(adapter);
        lv.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        wrap.addView(lv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int) (320 * getResources().getDisplayMetrics().density)));
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(wrap)
                .setNegativeButton("إلغاء", null);
        if (back != null) builder.setNeutralButton("السابق", (dialog, which) -> back.run());
        final AlertDialog dialog = builder.create();
        input.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String q = s.toString().trim().toLowerCase(Locale.getDefault());
                adapter.clear();
                for (String value : all) {
                    if (q.isEmpty() || value.toLowerCase(Locale.getDefault()).contains(q)) adapter.add(value);
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        lv.setOnItemClickListener((parent, view, position, id) -> {
            String picked = adapter.getItem(position);
            if (picked != null) {
                picker.pick(picked);
                dialog.dismiss();
            }
        });
        dialog.show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 9101 && resultCode == RESULT_OK) {
            alignCityToDetectedLocation();
            load();
            updateAutoStatus();
            String detail = prefs.getString("location_detail", prefs.getString("city_name", ""));
            if (tvLocationStatus != null) tvLocationStatus.setText("الموقع: " + detail);
            showLocationDialog("تم اعتماد الموقع من الخريطة:\n" + detail);
        }
    }
}
