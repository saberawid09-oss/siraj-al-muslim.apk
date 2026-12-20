package com.saber.muslimgift;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;

public final class UiSound {
    private UiSound() {}

    public static void attach(android.app.Activity a) {
        try {
            android.view.View root = a.findViewById(android.R.id.content);
            attachView(root, a.getApplicationContext());
        } catch (Exception ignored) {}
    }

    private static void attachView(android.view.View v, final Context app) {
        if (v == null) return;
        if (v instanceof android.widget.Button || v instanceof android.widget.ImageButton || v instanceof android.widget.Switch || v instanceof android.widget.Spinner) {
            v.setOnTouchListener((view, ev) -> {
                if (ev.getAction() == android.view.MotionEvent.ACTION_UP) click(app);
                return false;
            });
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i=0;i<g.getChildCount();i++) attachView(g.getChildAt(i), app);
        }
    }

    public static void click(Context ctx) {
        try {
            Prefs p = new Prefs(ctx.getApplicationContext());
            if (!p.getBoolean("ui_click_sound", true)) return;
            String mode = p.getString("ui_click_mode", "dhikr"); // dhikr | nokia | soft | off
            if ("off".equals(mode)) return;
            String asset = "click_dhikr.wav";
            if ("nokia".equals(mode)) asset = "click_nokia.wav";
            else if ("soft".equals(mode)) asset = "click_soft.wav";
            final Context app = ctx.getApplicationContext();
            final String a = asset;
            new Thread(() -> {
                MediaPlayer mp = null;
                try {
                    mp = new MediaPlayer();
                    if (Build.VERSION.SDK_INT >= 21) {
                        mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
                    }
                    AssetFileDescriptor afd = app.getAssets().openFd(a);
                    mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
                    afd.close();
                    mp.setOnCompletionListener(m -> { try { m.release(); } catch (Exception ignored) {} });
                    mp.prepare();
                    mp.start();
                } catch (Exception e) { try { if (mp != null) mp.release(); } catch (Exception ignored) {} }
            }).start();
        } catch (Exception ignored) {}
    }
}
