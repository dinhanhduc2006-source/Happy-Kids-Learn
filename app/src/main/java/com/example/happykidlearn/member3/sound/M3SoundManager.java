package com.example.happykidlearn.member3.sound;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;

import com.example.happykidlearn.utils.SoundManager;

import java.util.Locale;

public class M3SoundManager {

    private TextToSpeech tts;
    private boolean isTtsReady = false;
    private final SoundManager baseSoundManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public M3SoundManager(Context context) {
        baseSoundManager = SoundManager.getInstance(context);
        initTts(context.getApplicationContext());
    }

    private void initTts(Context appContext) {
        try {
            tts = new TextToSpeech(appContext, status -> {
                if (status == TextToSpeech.SUCCESS && tts != null) {
                    int result = tts.setLanguage(new Locale("vi", "VN"));
                    if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                        isTtsReady = true;
                    }
                }
            });
        } catch (Exception ignored) {
            isTtsReady = false;
        }
    }

    public void speak(String text) {
        if (baseSoundManager != null && baseSoundManager.isSfxMuted()) {
            return;
        }
        mainHandler.post(() -> {
            if (tts != null && isTtsReady) {
                try {
                    tts.stop();
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "M3TTS");
                } catch (Exception ignored) {
                }
            }
        });
    }

    public void stopSpeaking() {
        if (tts != null && isTtsReady) {
            try {
                tts.stop();
            } catch (Exception ignored) {
            }
        }
    }

    public void playSfx(int rawResId) {
        if (baseSoundManager != null) {
            baseSoundManager.playSfx(rawResId);
        }
    }

    public boolean isMuted() {
        return baseSoundManager != null && baseSoundManager.isSfxMuted();
    }

    public void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        stopSpeaking();
        if (tts != null) {
            try {
                tts.shutdown();
            } catch (Exception ignored) {
            }
            tts = null;
        }
    }
}
