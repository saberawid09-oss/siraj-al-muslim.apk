package com.saber.muslimgift;

import android.appwidget.AppWidgetManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class MiniStatusUtil {
    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("hh:mm:ss a", new Locale("ar"));

    public static String[] buildLines(Context context) {
        Prefs prefs = new Prefs(context);
        Calendar now = Calendar.getInstance();
        int offset = prefs.getInt("hijri_offset_days", 0);
        String hijri = "التاريخ الهجري: " + HijriUtils.fullHijriDate(now, offset);
        String gregorian = "التاريخ الميلادي: " + HijriUtils.fullGregorianDate(now);
        String time = "الوقت: " + TIME_FORMAT.format(now.getTime());
        String next = "المتبقي على الصلاة القادمة: --:--:--";
        String seasons = "عداد المواسم: --";
        String location = "الموقع الحالي: " + locationName(prefs);

        try {
            double lat = Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(21.4225)));
            double lon = Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(39.8262)));
            int method = prefs.getInt("calc_method", PrayerCalc.METHOD_UMM_AL_QURA);
            PrayerCalc.Times times = PrayerTimesRepository.getTimes(context, now);
            String[] names = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
            String[] keys = PrayerUtil.prayerKeys();
            double[] values = {times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha};
            Calendar at = null;
            String name = "";
            for (int i = 0; i < names.length; i++) {
                double v = values[i] + PrayerUtil.offsetFor(context, keys[i]) / 60.0;
                Calendar candidate = PrayerCalc.timeToCalendar(now, v);
                if (now.getTimeInMillis() < candidate.getTimeInMillis()) {
                    at = candidate;
                    name = names[i];
                    break;
                }
            }
            if (at == null) {
                Calendar tomorrow = (Calendar) now.clone();
                tomorrow.add(Calendar.DAY_OF_MONTH, 1);
                PrayerCalc.Times nextDay = PrayerTimesRepository.getTimes(context, tomorrow);
                double v = nextDay.fajr + PrayerUtil.offsetFor(context, keys[0]) / 60.0;
                at = PrayerCalc.timeToCalendar(tomorrow, v);
                name = "الفجر (غداً)";
            }
            long remaining = Math.max(0, at.getTimeInMillis() - now.getTimeInMillis()) / 1000;
            String count = String.format(Locale.US, "%02d:%02d:%02d",
                    remaining / 3600, (remaining % 3600) / 60, remaining % 60);
            next = "المتبقي على " + name + ": " + count;
        } catch (Exception ignored) {
        }

        try {
            String[] parts = SeasonsUtil.buildMainCountdown(prefs).split("\n");
            StringBuilder sb = new StringBuilder("عداد المواسم: ");
            if (parts.length > 0) sb.append(parts[0]);
            if (parts.length > 1) sb.append(" | ").append(parts[1]);
            seasons = sb.toString();
        } catch (Exception ignored) {
        }

        return new String[]{hijri, gregorian, time, next, seasons, location};
    }

    private static String locationName(Prefs prefs) {
        String detail = prefs.getString("location_detail", "");
        if (detail == null || detail.trim().isEmpty()) detail = prefs.getString("city_name", "");
        if (detail == null || detail.trim().isEmpty()) detail = "جارٍ تحديد الموقع...";
        return detail;
    }

    public static void refresh(Context context) {
        if (!new Prefs(context).getBoolean("mini_status_enabled", true)) {
            MiniStatusNotification.cancel(context);
            return;
        }
        try {
            refreshWidget(context);
        } catch (Exception ignored) {
        }
        try {
            MiniStatusNotification.start(context);
        } catch (Exception ignored) {
        }
    }

    public static void refreshWidget(Context context) {
        try {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, MiniWidgetProvider.class));
            if (ids == null || ids.length == 0) return;
            String[] lines = buildLines(context);
            for (int id : ids) {
                RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_mini_status);
                views.setTextViewText(R.id.mini_hijri, lines[0]);
                views.setTextViewText(R.id.mini_gregorian, lines[1]);
                views.setTextViewText(R.id.mini_time, lines[2]);
                views.setTextViewText(R.id.mini_next, lines[3]);
                views.setTextViewText(R.id.mini_season, lines[4]);
                views.setTextViewText(R.id.mini_location, lines[5]);
                Intent open = new Intent(context, MainActivity.class);
                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
                PendingIntent pending = PendingIntent.getActivity(context, 1003, open, flags);
                views.setOnClickPendingIntent(R.id.mini_root, pending);
                manager.updateAppWidget(id, views);
            }
        } catch (Exception ignored) {
        }
    }
}
