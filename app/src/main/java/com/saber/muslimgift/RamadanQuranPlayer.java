package com.saber.muslimgift;

import android.content.Context;
import android.widget.Toast;

import java.util.Random;

public final class RamadanQuranPlayer {
    private static final String[] RECITER_NAMES = {
            "مشاري العفاسي", "عبدالباسط عبدالصمد", "ماهر المعيقلي", "سعد الغامدي", "ياسر الدوسري", "أحمد العجمي"
    };
    private static final String[] RECITER_BASES = {
            "https://server8.mp3quran.net/afs/",
            "https://server7.mp3quran.net/basit/",
            "https://server12.mp3quran.net/maher/",
            "https://server7.mp3quran.net/s_gmd/",
            "https://server11.mp3quran.net/yasser/",
            "https://server10.mp3quran.net/ajm/"
    };

    private RamadanQuranPlayer() {}

    public static void playRandom(Context ctx) {
        try {
            Prefs prefs = new Prefs(ctx);
            if (!prefs.getBoolean("ramadan_random_quran_enabled", false)) {
                Toast.makeText(ctx, "فعّل الخيار أولاً", Toast.LENGTH_SHORT).show();
                return;
            }
            Random r = new Random();
            int reciter = r.nextInt(RECITER_BASES.length);
            int surah = 1 + r.nextInt(114);
            String url = RECITER_BASES[reciter] + String.format("%03d", surah) + ".mp3";
            String title = "سورة " + surah + " - " + RECITER_NAMES[reciter];
            AdhanPlayer.play(ctx, url, title, "اضغط لإيقاف التشغيل", "ramadan_quran", null);
            Toast.makeText(ctx, title, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(ctx, "تعذر تشغيل الصوت", Toast.LENGTH_SHORT).show();
        }
    }

    public static void stop(Context ctx) {
        try { AdhanPlayer.stop(); } catch (Exception ignored) {}
    }
}
