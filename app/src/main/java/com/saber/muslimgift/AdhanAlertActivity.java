package com.saber.muslimgift;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

public class AdhanAlertActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        setContentView(R.layout.activity_adhan_alert);
        String title = getIntent().getStringExtra("title");
        String text = getIntent().getStringExtra("text");
        TextView tvTitle = findViewById(R.id.tvAlertTitle);
        TextView tvText = findViewById(R.id.tvAlertText);
        if (tvTitle != null) tvTitle.setText(title == null ? "تنبيه" : title);
        if (tvText != null) tvText.setText(text == null ? "" : text);
        Button stop = findViewById(R.id.btnStopAlert);
        Button close = findViewById(R.id.btnCloseAlert);
        if (stop != null) stop.setOnClickListener(v -> { AdhanPlayer.stop(); AdhanService.stopService(this); finish(); });
        if (close != null) close.setOnClickListener(v -> finish());
        tryStartBiometricStop();
    }

    private void tryStartBiometricStop() {
        try {
            Prefs prefs = new Prefs(this);
            if (!prefs.getBoolean("stop_by_biometric", true)) return;
            if (Build.VERSION.SDK_INT >= 23) {
                android.hardware.fingerprint.FingerprintManager fm = (android.hardware.fingerprint.FingerprintManager) getSystemService(FINGERPRINT_SERVICE);
                if (fm == null || !fm.isHardwareDetected() || !fm.hasEnrolledFingerprints()) return;
                android.os.CancellationSignal cs = new android.os.CancellationSignal();
                fm.authenticate(null, cs, 0, new android.hardware.fingerprint.FingerprintManager.AuthenticationCallback() {
                    @Override public void onAuthenticationSucceeded(android.hardware.fingerprint.FingerprintManager.AuthenticationResult result) {
                        AdhanPlayer.stop(); AdhanService.stopService(AdhanAlertActivity.this); finish();
                    }
                    @Override public void onAuthenticationError(int errorCode, CharSequence errString) { /* ignore */ }
                    @Override public void onAuthenticationFailed() { AdhanPlayer.stop(); AdhanService.stopService(AdhanAlertActivity.this); finish(); }
                }, null);
            }
        } catch (Exception ignored) {}
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        try {
            Prefs prefs = new Prefs(this);
            int code = event.getKeyCode();
            boolean isVol = code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN || code == KeyEvent.KEYCODE_VOLUME_MUTE;
            boolean isBtn = code == KeyEvent.KEYCODE_POWER || code == KeyEvent.KEYCODE_CAMERA || code == KeyEvent.KEYCODE_HEADSETHOOK || code == KeyEvent.KEYCODE_MEDIA_STOP;
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                if ((isVol && prefs.getBoolean("stop_by_volume", true)) || (isBtn && prefs.getBoolean("stop_by_buttons", true))) {
                    AdhanPlayer.stop(); AdhanService.stopService(this); finish();
                    return true;
                }
            }
        } catch (Exception ignored) {}
        return super.dispatchKeyEvent(event);
    }
}
