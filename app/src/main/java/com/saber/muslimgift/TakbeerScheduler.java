package com.saber.muslimgift;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

public class TakbeerScheduler {

    public static void scheduleNext(Context ctx) {
        Prefs prefs = new Prefs(ctx);
        int offset = prefs.getInt("hijri_offset_days", 0);
        int[] h = HijriUtils.getHijriToday(offset);
        int hy = h[0], hm = h[1], hd = h[2];

        cancel(ctx);

        // Eid takbeer: last night of Ramadan? Common: from Maghrib last day of Ramadan to Eid prayer. Simplified as user asked:
        // "من اول ليلة في شوال الى اول يوم في شوال الساعة الثامنة صباحا"
        boolean eidEnabled = prefs.getBoolean("eid_takbeer_enabled", true);
        if (eidEnabled && ((hm == 9 && hd == 30) || (hm == 10 && hd == 1))) {
            int interval = Math.max(1, prefs.getInt("eid_interval_min", 10));
            scheduleRepeating(ctx, interval, "تكبيرات العيد", "eid_takbeer");
            return;
        }

        // Dhul Hijjah
        boolean dhEnabled = prefs.getBoolean("dhh_takbeer_enabled", true);
        if (dhEnabled && hm == 12) {
            if (hd >= 1 && hd <= 9) {
                int interval = Math.max(1, prefs.getInt("dhh_interval_min", 30));
                scheduleRepeating(ctx, interval, "تكبيرات عشر ذي الحجة", "dhh_takbeer");
                return;
            }
            // restricted from day 9 (Arafah) to 13 end (Ayyam tashreeq) - simplified daily reminders
            if (hd >= 9 && hd <= 13) {
                int interval = Math.max(1, prefs.getInt("dhh_restricted_interval_min", 15));
                scheduleRepeating(ctx, interval, "تكبيرات أيام التشريق", "dhh_takbeer_restricted");
                return;
            }
        }
    }

    private static void scheduleRepeating(Context ctx, int intervalMinutes, String title, String type) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, TakbeerReceiver.class);
        i.putExtra("title", title);
        i.putExtra("type", type);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 7001, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        long start = System.currentTimeMillis() + intervalMinutes * 60L * 1000L;
        long intervalMs = intervalMinutes * 60L * 1000L;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, start, pi);
            } else {
                am.set(AlarmManager.RTC_WAKEUP, start, pi);
            }
        } catch (Exception ignored) {
            am.set(AlarmManager.RTC_WAKEUP, start, pi);
        }
        // store for reschedule
        new Prefs(ctx).putInt("takbeer_interval_min", intervalMinutes);
        new Prefs(ctx).putString("takbeer_title", title);
        new Prefs(ctx).putString("takbeer_type", type);
    }

    public static void cancel(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, TakbeerReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 7001, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
    }
}
