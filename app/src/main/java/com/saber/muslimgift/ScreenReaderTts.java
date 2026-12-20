package com.saber.muslimgift;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

public final class ScreenReaderTts {
    private static TextToSpeech tts;

    private ScreenReaderTts() {}

    public static synchronized void speak(Context ctx, String text) {
        if (ctx == null || text == null || text.trim().isEmpty()) return;
        final Context app = ctx.getApplicationContext();
        final String phrase = text;
        if (tts == null) {
            tts = new TextToSpeech(app, status -> {
                if (status == TextToSpeech.SUCCESS) {
                    configure(app);
                    say(phrase);
                }
            });
            return;
        }
        configure(app);
        say(phrase);
    }

    private static void configure(Context ctx) {
        if (tts == null) return;
        try {
            int result = tts.setLanguage(new Locale("ar"));
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale.getDefault());
            }
        } catch (Exception ignored) {
        }
        try {
            Prefs p = new Prefs(ctx);
            float rate = p.getInt("saber_sr_rate", 100) / 100f;
            float pitch = p.getInt("saber_sr_pitch", 100) / 100f;
            if (rate < 0.5f) rate = 0.5f;
            if (rate > 2.0f) rate = 2.0f;
            if (pitch < 0.5f) pitch = 0.5f;
            if (pitch > 2.0f) pitch = 2.0f;
            tts.setSpeechRate(rate);
            tts.setPitch(pitch);
        } catch (Exception ignored) {
        }
        if (Build.VERSION.SDK_INT >= 21) {
            try {
                tts.setAudioAttributes(new AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                        .build());
            } catch (Exception ignored) {
            }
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
            } catch (Exception ignored) {
            }
        }
    }

    private static void say(String text) {
        if (tts == null) return;
        String id = "saber_sr_" + System.currentTimeMillis();
        try {
            int result;
            if (Build.VERSION.SDK_INT >= 21) {
                Bundle params = new Bundle();
                params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id);
                result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, id);
            } else {
                java.util.HashMap<String, String> params = new java.util.HashMap<>();
                params.put(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id);
                result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params);
            }
            if (result != TextToSpeech.SUCCESS) {
                try { tts.stop(); } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {
        }
    }

    public static synchronized void stop() {
        try {
            if (tts != null) tts.stop();
        } catch (Exception ignored) {
        }
    }
}
