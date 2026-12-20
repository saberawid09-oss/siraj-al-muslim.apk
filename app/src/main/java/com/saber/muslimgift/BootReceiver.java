package com.saber.muslimgift;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            // Re-apply Ramadan auto settings on boot
            Prefs p2 = new Prefs(context); int[] h = HijriUtils.getHijriToday(p2.getInt("hijri_offset_days", 0));
            Prefs prefs = p2;
            int hYear = h[0]; int hMonth = h[1];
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
            PrayerScheduler.scheduleAll(context);
            TakbeerScheduler.scheduleNext(context);
            try { DhikrNotifier.scheduleNext(context); } catch (Exception ignored) {}
            try { CharityNotifier.scheduleNext(context); } catch (Exception ignored) {}
            try { if (prefs.getBoolean(OverlayService.PREF_ENABLED, false) && OverlayService.canDraw(context)) OverlayService.start(context); } catch (Exception ignored) {}
            AutoLocationReceiver.scheduleAndUpdate(context.getApplicationContext(), null);
            try {
                MiniStatusScheduler.schedule(context.getApplicationContext());
                MiniStatusUtil.refresh(context.getApplicationContext());
            } catch (Exception ignored) {}
        }
    }
}
