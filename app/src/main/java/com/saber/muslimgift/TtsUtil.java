package com.saber.muslimgift;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

public final class TtsUtil {
    public static final String EID_TAKBEER = "الله أكبر الله أكبر، لا إله إلا الله، الله أكبر الله أكبر ولله الحمد";
    public static final String DHH_TAKBEER = "الله أكبر كبيراً، والحمد لله كثيراً، وسبحان الله بكرةً وأصيلاً";
    public static final String INTRO_CREDIT = "تمت برمجة تطبيق سراج المسلم بواسطة المبرمج الكفيف صابر عوض حسين أحمد الزبيري";
    public static final String MORNING_DHIKR = "أذكار الصباح، أصبحنا وأصبح الملك لله";
    public static final String EVENING_DHIKR = "أذكار المساء، أمسينا وأمسى الملك لله";
    public static final String ISTIGHFAR = "أستغفر الله العظيم الذي لا إله إلا هو الحي القيوم وأتوب إليه";
    public static final String AFTER_ADHAN_1 = "اللهم رب هذه الدعوة التامة والصلاة القائمة، آت محمداً الوسيلة والفضيلة، وابعثه مقاماً محموداً الذي وعدته";
    public static final String AFTER_ADHAN_2 = "رضيت بالله رباً، وبالإسلام ديناً، وبمحمد صلى الله عليه وسلم نبياً";
    public static final String AFTER_ADHAN_3 = "اللهم صل على محمد وعلى آل محمد كما صليت على إبراهيم وعلى آل إبراهيم إنك حميد مجيد";

    private static TextToSpeech tts;
    private static Runnable pendingDone;
    private static Runnable pendingInterrupted;

    private TtsUtil() {}

    public static void speak(Context ctx, String text) {
        speak(ctx, text, null);
    }

    public static synchronized void speak(Context ctx, String text, Runnable onDone) {
        speak(ctx, text, onDone, onDone);
    }

    public static synchronized void speak(Context ctx, String text, Runnable onDone, Runnable onInterrupted) {
        if (ctx == null || text == null || text.trim().isEmpty()) {
            finish(onDone);
            return;
        }
        pendingInterrupted = onInterrupted;
        final java.util.concurrent.atomic.AtomicBoolean finished = new java.util.concurrent.atomic.AtomicBoolean(false);
        final Runnable[] onceRef = new Runnable[1];
        onceRef[0] = () -> {
            if (finished.compareAndSet(false, true)) {
                if (pendingDone == onceRef[0]) pendingDone = null;
                pendingInterrupted = null;
                finish(onDone);
            }
        };
        final Runnable once = onceRef[0];
        pendingDone = once;
        final Context app = ctx.getApplicationContext();
        final String phrase = text;
        if (tts == null) {
            tts = new TextToSpeech(app, status -> {
                if (status != TextToSpeech.SUCCESS) {
                    once.run();
                    return;
                }
                try {
                    tts.setLanguage(new Locale("ar"));
                } catch (Exception ignored) {
                }
                applyVoice(app);
                try {
                    if (Build.VERSION.SDK_INT >= 21) {
                        tts.setAudioAttributes(new AudioAttributes.Builder()
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .build());
                    }
                } catch (Exception ignored) {
                }
                say(phrase, once);
            });
            return;
        }
        applyVoice(app);
        say(phrase, once);
    }

    private static void applyVoice(Context ctx) {
        if (tts == null) return;
        try {
            Prefs p = new Prefs(ctx);
            float rate = p.getInt("saber_sr_rate", 100) / 100f;
            float pitch = p.getInt("saber_sr_pitch", 100) / 100f;
            if (rate < 0.5f) rate = 0.5f; if (rate > 2.0f) rate = 2.0f;
            if (pitch < 0.5f) pitch = 0.5f; if (pitch > 2.0f) pitch = 2.0f;
            tts.setSpeechRate(rate);
            tts.setPitch(pitch);
        } catch (Exception ignored) {}
        if (Build.VERSION.SDK_INT >= 21) {
            try {
                for (android.speech.tts.Voice voice : tts.getVoices()) {
                    if (voice == null || voice.getLocale() == null) continue;
                    if (!"ar".equals(voice.getLocale().getLanguage())) continue;
                    String name = voice.getName() == null ? "" : voice.getName().toLowerCase(Locale.US);
                    if (name.contains("male") || name.contains("hamed") || name.contains("shakir") || name.contains("taim")) {
                        tts.setVoice(voice);
                        break;
                    }
                }
            } catch (Exception ignored) {}
        }
    }

    private static void say(String text, Runnable onDone) {
        try {
            final String id = "siraj_tts_" + System.currentTimeMillis();
            if (Build.VERSION.SDK_INT >= 15) {
                try {
                    tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
                        @Override public void onStart(String utteranceId) {}
                        @Override public void onDone(String utteranceId) { onDone.run(); }
                        @Override public void onError(String utteranceId) { onDone.run(); }
                    });
                } catch (Exception ignored) {}
            }
            int result;
            if (Build.VERSION.SDK_INT >= 21) {
                Bundle params = new Bundle();
                params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id);
                result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, id);
            } else {
                java.util.HashMap<String, String> params = new java.util.HashMap<>();
                params.put(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id);
                try {
                    params.put(TextToSpeech.Engine.KEY_PARAM_STREAM, String.valueOf(AudioManager.STREAM_MUSIC));
                } catch (Exception ignored) {}
                result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params);
            }
            if (result != TextToSpeech.SUCCESS) onDone.run();
        } catch (Exception ignored) {
            onDone.run();
        }
    }

    private static void finish(Runnable onDone) {
        if (onDone != null) onDone.run();
    }

    public static String phraseFor(String key) {
        if ("tts:eid".equals(key)) return EID_TAKBEER;
        if ("tts:dhh".equals(key)) return DHH_TAKBEER;
        if ("tts:morning".equals(key)) return MORNING_DHIKR;
        if ("tts:evening".equals(key)) return EVENING_DHIKR;
        if ("tts:istighfar".equals(key)) return ISTIGHFAR;
        if ("tts:after_adhan_1".equals(key)) return AFTER_ADHAN_1;
        if ("tts:after_adhan_2".equals(key)) return AFTER_ADHAN_2;
        if ("tts:after_adhan_3".equals(key)) return AFTER_ADHAN_3;
        if (key != null && key.startsWith("tts:pre:")) return "اقتربت صلاة " + key.substring("tts:pre:".length()) + "، تأهبوا للصلاة";
        return "";
    }

    public static synchronized void stop() {
        pendingDone = null;
        Runnable interrupted = pendingInterrupted;
        pendingInterrupted = null;
        try {
            if (tts != null) tts.stop();
        } catch (Exception ignored) {}
        finish(interrupted);
    }
}
