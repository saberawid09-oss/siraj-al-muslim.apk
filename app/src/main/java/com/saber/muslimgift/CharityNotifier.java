package com.saber.muslimgift;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.util.Calendar;

public class CharityNotifier extends BroadcastReceiver {
    public static final String ACTION = "com.saber.muslimgift.CHARITY_NOTIFY";
    private static final int RC = 9201;

    @Override
    public void onReceive(Context context, Intent intent) {
        Prefs prefs = new Prefs(context);
        Calendar now = Calendar.getInstance();
        int[] hijri = HijriUtils.getHijriToday(prefs.getInt("hijri_offset_days", 0));
        int hDay = hijri[2], hMonth = hijri[1];

        if (prefs.getBoolean("friday_notifications_enabled", true) && now.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY) {
            show(context, "جمعة مباركة", "لا تنسَ قراءة سورة الكهف والإكثار من الصلاة على النبي ﷺ والصدقة في يوم الجمعة. قال ﷺ: «أفضل الصلاة بعد الفريضة صلاة الليل، وأفضل الصيام بعد رمضان شهر الله المحرم».", 9202);
        }

        if (prefs.getBoolean("charity_notifications_enabled", true)) {
            if (hMonth == 9) {
                show(context, "رمضان: فضل الصدقة", "الصدقة في رمضان مضاعفة الأجر. قال ﷺ: «من فطّر صائماً كان له مثل أجره». تصدق ولو بالقليل.", 9203);
                if (hDay >= 25) {
                    Intent open = new Intent(context, ZakatActivity.class);
                    showWithIntent(context, "زكاة الفطر", "اقترب وقت إخراج زكاة الفطر. ادخل للتطبيق ثم قسم زكاتي لتعرف وتحسب ما يتوجب عليك إخراجه قبل صلاة العيد.", 9204, open);
                }
            } else {
                // gentle reminder once a week outside Ramadan (Monday)
                if (now.get(Calendar.DAY_OF_WEEK) == Calendar.MONDAY) {
                    show(context, "تذكير بالصدقة", "الصدقة لا تنقص المال. قال ﷺ: «ما نقصت صدقة من مال». اجعل لك صدقة ولو يسيرة.", 9205);
                }
            }
        }
        scheduleNext(context);
    }

    private static void show(Context context, String title, String text, int id) {
        showWithIntent(context, title, text, id, new Intent(context, MainActivity.class));
    }

    private static void showWithIntent(Context context, String title, String text, int id, Intent open) {
        PendingIntent pi = PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(context, "dhikr_channel") : new Notification.Builder(context);
        b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(text).setContentIntent(pi).setAutoCancel(true);
        if (Build.VERSION.SDK_INT >= 16) b.setStyle(new Notification.BigTextStyle().bigText(text));
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(id, b.build());
    }

    public static void scheduleNext(Context ctx) {
        Prefs p = new Prefs(ctx);
        if (!p.getBoolean("charity_notifications_enabled", true) && !p.getBoolean("friday_notifications_enabled", true)) return;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, 9);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis()) next.add(Calendar.DAY_OF_MONTH, 1);
        Intent i = new Intent(ctx, CharityNotifier.class).setAction(ACTION);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, RC, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pi);
            else am.set(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pi);
        } catch (Exception ignored) {
            try { am.set(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pi); } catch (Exception ignored2) {}
        }
    }
}
