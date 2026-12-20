package com.saber.muslimgift;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

public class OverlayService extends Service {
    public static final String ACTION_START = "com.saber.muslimgift.OVERLAY_START";
    public static final String ACTION_STOP = "com.saber.muslimgift.OVERLAY_STOP";
    public static final String PREF_ENABLED = "overlay_enabled";
    private WindowManager wm;
    private View view;
    private WindowManager.LayoutParams params;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!canDraw(this)) { stopSelf(); return START_NOT_STICKY; }
        if (view != null) return START_STICKY;
        try {
            wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
            view = LayoutInflater.from(this).inflate(R.layout.view_overlay, null);
            int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            params = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.TOP | Gravity.START;
            params.x = 40;
            params.y = 160;
            TextView tv = view.findViewById(R.id.tvOverlayInfo);
            String info = "سراج المسلم\n" + HijriUtils.hijriDateString(java.util.Calendar.getInstance(),
                    new Prefs(this).getInt("hijri_offset_days", 0));
            tv.setText(info);
            tv.setContentDescription(info);
            Button close = view.findViewById(R.id.btnOverlayClose);
            close.setOnClickListener(v -> stopSelf());
            view.findViewById(R.id.btnOverlayOpen).setOnClickListener(v -> {
                startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            });
            view.setOnTouchListener(new View.OnTouchListener() {
                private int initialX, initialY;
                private float initialTouchX, initialTouchY;
                @Override public boolean onTouch(View v, MotionEvent e) {
                    switch (e.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            initialX = params.x; initialY = params.y;
                            initialTouchX = e.getRawX(); initialTouchY = e.getRawY();
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            params.x = initialX + (int) (e.getRawX() - initialTouchX);
                            params.y = initialY + (int) (e.getRawY() - initialTouchY);
                            try { wm.updateViewLayout(view, params); } catch (Exception ignored) {}
                            return true;
                        default: return false;
                    }
                }
            });
            wm.addView(view, params);
        } catch (Exception ignored) {
            stopSelf();
        }
        return START_STICKY;
    }

    public static boolean canDraw(Context ctx) {
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(ctx);
    }

    public static void start(Context ctx) {
        new Prefs(ctx).putBoolean(PREF_ENABLED, true);
        try {
            Intent svc = new Intent(ctx, OverlayService.class).setAction(ACTION_START);
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(svc);
            else ctx.startService(svc);
        } catch (Exception ignored) {}
    }

    public static void stop(Context ctx) {
        new Prefs(ctx).putBoolean(PREF_ENABLED, false);
        try { ctx.stopService(new Intent(ctx, OverlayService.class)); } catch (Exception ignored) {}
    }

    @Override public void onDestroy() {
        if (view != null && wm != null) { try { wm.removeView(view); } catch (Exception ignored) {} }
        view = null;
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
