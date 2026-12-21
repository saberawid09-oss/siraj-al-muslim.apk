package com.saber.muslimgift;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.session.MediaSession;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AdhanPlayer {
    private static MediaPlayer player;
    private static Runnable currentCompletion;
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static final ExecutorService playbackExecutor = Executors.newSingleThreadExecutor();
    private static volatile long generation = 0L;
    private static volatile boolean paused = false;
    private static volatile boolean pausedByFocus = false;
    private static volatile boolean ducked = false;
    private static volatile String currentUrl = null;
    private static volatile String currentTitle = null;
    private static volatile String currentText = null;
    private static volatile String currentKind = null;
    private static volatile long serviceGeneration = -1L;
    private static SensorManager sensorManager;
    private static Sensor accelerometer;
    private static SensorEventListener flipListener;
    private static Context appContext;
    private static BroadcastReceiver controlReceiver;
    private static boolean receiverRegistered;
    private static MediaSession mediaSession;
    private static AudioManager audioManager;

    private static final AudioManager.OnAudioFocusChangeListener focusListener = focusChange -> {
        if (focusChange == AudioManager.AUDIOFOCUS_GAIN) {
            ducked = false;
            applyVolumeToPlayer();
            if (pausedByFocus) resume();
        } else if (focusChange == AudioManager.AUDIOFOCUS_LOSS) {
            stop();
        } else if (focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            pauseForFocus();
        } else if (focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
            ducked = true;
            applyVolumeToPlayer();
        }
    };

    public static void play(Context ctx, String url) {
        play(ctx, url, null);
    }

    public static void play(Context ctx, String url, Runnable onCompletion) {
        play(ctx, url, "سراج المسلم", "اضغط لإيقاف الصوت", "generic", onCompletion);
    }

    public static void play(final Context ctx, final String url, final String title,
                            final String text, final String kind, final Runnable onCompletion) {
        if (ctx == null) return;
        final Context app = ctx.getApplicationContext();
        final String safeUrl = (url == null || url.isEmpty()) ? "asset:adhan_makkah.m4a" : url;
        synchronized (AdhanPlayer.class) {
            appContext = app;
            currentUrl = safeUrl;
            currentTitle = title;
            currentText = text;
            currentKind = kind;
            currentCompletion = onCompletion;
        }
        if ("intro".equals(kind) || "preview".equals(kind)) {
            playSimple(ctx, safeUrl, onCompletion);
            return;
        }
        try {
            AdhanService.start(ctx, safeUrl, title, text, kind);
        } catch (Exception e) {
            playInternal(ctx, safeUrl, onCompletion);
        }
    }

    static void playSimple(Context ctx, String url, Runnable onCompletion) {
        stopInternal(true);
        startPlayback(ctx, url, onCompletion, false);
    }

    static void playInternal(Context ctx, String url, Runnable onCompletion) {
        try {
            AudioManager am = (AudioManager) ctx.getApplicationContext().getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                int mode = am.getMode();
                if (mode == AudioManager.MODE_IN_CALL
                        || mode == AudioManager.MODE_IN_COMMUNICATION
                        || mode == AudioManager.MODE_RINGTONE) {
                    post(onCompletion);
                    return;
                }
            }
        } catch (Exception ignored) {
        }
        String finalUrl = (url == null || url.isEmpty()) ? "asset:adhan_makkah.m4a" : url;
        startPlayback(ctx, finalUrl, onCompletion, true);
    }

    private static long startPlayback(Context ctx, String url, Runnable onCompletion, boolean fullControls) {
        final Context app = ctx.getApplicationContext();
        final long token;
        synchronized (AdhanPlayer.class) {
            generation++;
            token = generation;
            releasePlayerLocked();
            paused = false;
            pausedByFocus = false;
            ducked = false;
            currentUrl = url;
            currentCompletion = onCompletion;
            appContext = app;
            serviceGeneration = fullControls ? token : -1L;
        }
        if (fullControls) {
            requestAudioFocus(app);
            if (!receiverRegistered) registerControls(app);
        }
        playbackExecutor.execute(() -> prepareAndStart(app, url, token, onCompletion));
        return token;
    }

    private static void prepareAndStart(Context app, String url, long token, Runnable onCompletion) {
        MediaPlayer mp = null;
        try {
            mp = new MediaPlayer();
            configurePlayer(mp);
            setSource(mp, app, url);
            final MediaPlayer source = mp;
            mp.setOnPreparedListener(prepared -> {
                if (!isCurrent(token, prepared)) {
                    release(prepared);
                    return;
                }
                try {
                    synchronized (AdhanPlayer.class) {
                        paused = false;
                        pausedByFocus = false;
                        ducked = false;
                    }
                    applyVolumeToPlayer();
                    prepared.start();
                } catch (Exception e) {
                    onFinished(prepared, token, onCompletion);
                }
            });
            mp.setOnCompletionListener(completed -> onFinished(completed, token, onCompletion));
            mp.setOnErrorListener((errorPlayer, what, extra) -> {
                onFinished(errorPlayer, token, onCompletion);
                return true;
            });
            synchronized (AdhanPlayer.class) {
                if (token != generation) {
                    release(mp);
                    return;
                }
                player = mp;
            }
            applyVolumeToPlayer();
            mp.prepareAsync();
        } catch (Exception e) {
            release(mp);
            synchronized (AdhanPlayer.class) {
                if (player == mp) player = null;
            }
            if (token == generation) onFinished(null, token, onCompletion);
        }
    }

    private static void configurePlayer(MediaPlayer mp) {
        if (Build.VERSION.SDK_INT >= 21) {
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build());
        } else {
            if (Build.VERSION.SDK_INT >= 21) {
                mp.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build());
            } else {
                mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
            }
        }
    }

    private static void setSource(MediaPlayer mp, Context app, String url) throws Exception {
        if (url.startsWith("asset:")) {
            String assetName = url.substring("asset:".length());
            File out = new File(app.getCacheDir(), "siraj_" + assetName.replace('/', '_').replace(' ', '_'));
            if (!out.exists() || out.length() == 0) {
                InputStream in = app.getAssets().open(assetName);
                FileOutputStream fos = new FileOutputStream(out);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                fos.close();
                in.close();
            }
            mp.setDataSource(out.getAbsolutePath());
        } else if (url.startsWith("http://") || url.startsWith("https://")) {
            mp.setDataSource(url);
        } else if (url.startsWith("content://") || url.startsWith("file://")) {
            mp.setDataSource(app, Uri.parse(url));
        } else {
            mp.setDataSource(url);
        }
    }

    private static boolean isCurrent(long token, MediaPlayer mp) {
        synchronized (AdhanPlayer.class) {
            return token == generation && player == mp;
        }
    }

    private static void onFinished(MediaPlayer mp, long token, Runnable onCompletion) {
        boolean mine = false;
        synchronized (AdhanPlayer.class) {
            if (token != generation) {
                release(mp);
                return;
            }
            if (player != null && player != mp) {
                release(mp);
                return;
            }
            releasePlayerLocked();
            paused = false;
            pausedByFocus = false;
            ducked = false;
            currentUrl = null;
            currentCompletion = null;
            if (serviceGeneration == token) serviceGeneration = -1L;
            mine = true;
        }
        if (!mine) return;
        unregisterControls();
        post(onCompletion);
    }

    private static void release(MediaPlayer mp) {
        try {
            if (mp != null) {
                if (mp.isPlaying()) mp.stop();
                mp.release();
            }
        } catch (Exception ignored) {
        }
    }

    private static void releasePlayerLocked() {
        release(player);
        player = null;
    }

    private static void post(Runnable cb) {
        if (cb != null) handler.post(cb);
    }

    private static void requestAudioFocus(Context ctx) {
        try {
            audioManager = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            if (audioManager != null) {
                audioManager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC,
                        AudioManager.AUDIOFOCUS_GAIN);
            }
        } catch (Exception ignored) {
        }
    }

    private static void applyVolumeToPlayer() {
        MediaPlayer mp;
        Context app;
        boolean duckedNow;
        synchronized (AdhanPlayer.class) {
            mp = player;
            app = appContext;
            duckedNow = ducked;
        }
        if (mp == null || app == null) return;
        try {
            float volume = new Prefs(app).getInt("sound_volume", 100) / 100f;
            if (volume < 0f) volume = 0f;
            if (volume > 1f) volume = 1f;
            if (duckedNow) volume *= 0.3f;
            mp.setVolume(volume, volume);
        } catch (Exception ignored) {
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private static void registerControls(Context ctx) {
        try {
            appContext = ctx.getApplicationContext();
            final Prefs p = new Prefs(appContext);
            final boolean byVolume = p.getBoolean("stop_by_volume", true);
            final boolean byButtons = p.getBoolean("stop_by_buttons", true);
            controlReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent intent) {
                    if (intent == null) return;
                    String action = intent.getAction();
                    if (AdhanService.ACTION_STOP.equals(action)) {
                        if (byButtons) stop();
                        return;
                    }
                    if (Intent.ACTION_MEDIA_BUTTON.equals(action)) {
                        KeyEvent key = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                        if (key == null) return;
                        handleMediaKey(key, byVolume, byButtons);
                        return;
                    }
                    if (AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(action)) {
                        if (byButtons) stop();
                        return;
                    }
                    if (Intent.ACTION_HEADSET_PLUG.equals(action)) {
                        if (!byButtons) return;
                        if (intent.getIntExtra("state", -1) == 0) stop();
                    }
                }
            };
            IntentFilter filter = new IntentFilter(Intent.ACTION_MEDIA_BUTTON);
            filter.addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
            filter.addAction(Intent.ACTION_HEADSET_PLUG);
            filter.addAction(AdhanService.ACTION_STOP);
            if (Build.VERSION.SDK_INT >= 33) {
                appContext.registerReceiver(controlReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                appContext.registerReceiver(controlReceiver, filter);
            }
            receiverRegistered = true;
        } catch (Exception ignored) {
        }

        try {
            final Prefs p2 = new Prefs(appContext);
            final boolean byVol = p2.getBoolean("stop_by_volume", true);
            final boolean byBtn = p2.getBoolean("stop_by_buttons", true);
            final boolean byBio = p2.getBoolean("stop_by_biometric", true);
            if (Build.VERSION.SDK_INT >= 21 && (byVol || byBtn || byBio)) {
                mediaSession = new MediaSession(appContext, "siraj_adhan");
                mediaSession.setCallback(new MediaSession.Callback() {
                    @Override public void onStop() { if (byBtn) stop(); }
                    @Override public void onPause() { if (byBtn) pause(); }
                    @Override public void onPlay() { resume(); }
                    @Override public boolean onMediaButtonEvent(Intent mediaButtonIntent) {
                        if (mediaButtonIntent == null) return false;
                        KeyEvent key = mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                        if (key == null) return false;
                        if (key.getAction() == KeyEvent.ACTION_UP) return true;
                        return handleMediaKey(key, byVol, byBtn);
                    }
                });
                mediaSession.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS
                        | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
                mediaSession.setActive(true);
            }
        } catch (Exception ignored) {
        }
        registerFlipToMute(ctx);
    }

    private static boolean handleMediaKey(KeyEvent key, boolean byVolume, boolean byButtons) {
        if (key.getAction() != KeyEvent.ACTION_DOWN) return false;
        int code = key.getKeyCode();
        if (byVolume && (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            stop();
            return true;
        }
        if (!byButtons) return false;
        if (code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || code == KeyEvent.KEYCODE_HEADSETHOOK) {
            toggleCurrent();
            return true;
        }
        if (code == KeyEvent.KEYCODE_MEDIA_PLAY) {
            resume();
            return true;
        }
        if (code == KeyEvent.KEYCODE_MEDIA_PAUSE) {
            pause();
            return true;
        }
        if (code == KeyEvent.KEYCODE_MEDIA_STOP) {
            stop();
            return true;
        }
        return false;
    }

    private static void toggleCurrent() {
        if (isPlaying()) {
            pause();
        } else if (isPaused()) {
            resume();
        } else {
            String url = currentUrl();
            if (url != null && !url.isEmpty() && appContext != null) {
                play(appContext, url, currentTitle, currentText, currentKind, currentCompletion);
            }
        }
    }

    private static void registerFlipToMute(Context ctx) {
        try {
            unregisterFlip();
            Prefs prefs = new Prefs(ctx.getApplicationContext());
            if (!prefs.getBoolean("stop_by_flip", true)) return;
            sensorManager = (SensorManager) ctx.getApplicationContext().getSystemService(Context.SENSOR_SERVICE);
            if (sensorManager == null) return;
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (accelerometer == null) return;
            flipListener = new SensorEventListener() {
                private long lastStop = 0;
                @Override
                public void onSensorChanged(SensorEvent event) {
                    if (event == null || event.values == null || event.values.length < 3) return;
                    float z = event.values[2];
                    long now = System.currentTimeMillis();
                    if (z < -8.5f && (now - lastStop) > 2000) {
                        lastStop = now;
                        stop();
                    }
                }
                @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
            };
            sensorManager.registerListener(flipListener, accelerometer, SensorManager.SENSOR_DELAY_UI);
        } catch (Exception ignored) {
        }
    }

    private static void unregisterFlip() {
        try {
            if (sensorManager != null && flipListener != null) sensorManager.unregisterListener(flipListener);
        } catch (Exception ignored) {
        }
        flipListener = null;
        accelerometer = null;
        sensorManager = null;
    }

    private static void unregisterControls() {
        unregisterFlip();
        try {
            if (receiverRegistered && appContext != null && controlReceiver != null) {
                appContext.unregisterReceiver(controlReceiver);
            }
        } catch (Exception ignored) {
        }
        receiverRegistered = false;
        controlReceiver = null;
        try {
            if (mediaSession != null) {
                mediaSession.setActive(false);
                mediaSession.release();
            }
        } catch (Exception ignored) {
        }
        mediaSession = null;
        try {
            if (audioManager != null) audioManager.abandonAudioFocus(focusListener);
        } catch (Exception ignored) {
        }
        audioManager = null;
    }

    public static void stop() {
        stopInternal(true);
    }

    static void stopPlaybackOnly() {
        long current;
        long service;
        synchronized (AdhanPlayer.class) {
            current = generation;
            service = serviceGeneration;
        }
        if (service >= 0 && current == service) stopInternal(false);
    }

    private static void stopInternal(boolean stopService) {
        synchronized (AdhanPlayer.class) {
            generation++;
            releasePlayerLocked();
            paused = false;
            pausedByFocus = false;
            ducked = false;
            currentUrl = null;
            currentCompletion = null;
            serviceGeneration = -1L;
        }
        unregisterControls();
        if (stopService && appContext != null) {
            try { AdhanService.stopService(appContext); } catch (Exception ignored) {}
        }
    }

    public static synchronized void pause() {
        if (player == null) return;
        paused = true;
        pausedByFocus = false;
        try { if (player.isPlaying()) player.pause(); } catch (Exception ignored) {}
    }

    private static synchronized void pauseForFocus() {
        if (player == null) return;
        paused = true;
        pausedByFocus = true;
        try { if (player.isPlaying()) player.pause(); } catch (Exception ignored) {}
    }

    public static void resume() {
        synchronized (AdhanPlayer.class) {
            if (player != null) {
                try {
                    if (!player.isPlaying()) player.start();
                    paused = false;
                    pausedByFocus = false;
                    ducked = false;
                } catch (Exception e) {
                    paused = false;
                }
                applyVolumeToPlayer();
                return;
            }
        }
        String url = currentUrl();
        if (url != null && !url.isEmpty() && appContext != null) {
            play(appContext, url, currentTitle, currentText, currentKind, currentCompletion);
        }
    }

    public static void togglePlay(Context ctx, String url, String title, String text, String kind, Runnable cb) {
        if (isPlaying()) {
            pause();
            return;
        }
        if (isPaused() && url != null && url.equals(currentUrl())) {
            resume();
            return;
        }
        play(ctx, url, title, text, kind, cb);
    }

    public static synchronized boolean isPlaying() {
        try { return player != null && player.isPlaying(); } catch (Exception e) { return false; }
    }

    public static synchronized boolean isPaused() {
        return paused && player != null;
    }

    public static synchronized String currentUrl() {
        return currentUrl;
    }
}
