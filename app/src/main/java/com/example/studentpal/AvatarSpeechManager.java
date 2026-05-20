package com.example.studentpal;

import android.content.Context;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;

import java.util.HashMap;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Singleton TTS engine shared across the whole app.
 * Call AvatarSpeechManager.speak(context, text) from anywhere.
 * The avatar's lip sync is driven externally via the callback interface.
 */
public class AvatarSpeechManager {

    private static final String TAG = "AvatarSpeechManager";
    private static volatile AvatarSpeechManager INSTANCE;

    private TextToSpeech tts;
    private final AtomicBoolean ready = new AtomicBoolean(false);
    private boolean muted = false;

    /** Callback so AvatarActivity can sync the mouth. */
    public interface LipSyncCallback {
        void onSpeechStart(String utteranceId);
        void onSpeechDone(String utteranceId);
    }

    private LipSyncCallback lipSyncCallback;

    private AvatarSpeechManager() {}

    public static AvatarSpeechManager getInstance() {
        if (INSTANCE == null) {
            synchronized (AvatarSpeechManager.class) {
                if (INSTANCE == null) INSTANCE = new AvatarSpeechManager();
            }
        }
        return INSTANCE;
    }

    /** Call once (e.g. from Application or first Activity). Idempotent. */
    public void init(Context context) {
        if (tts != null) return;
        tts = new TextToSpeech(context.getApplicationContext(), status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(Locale.US);
                if (result == TextToSpeech.LANG_MISSING_DATA
                        || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.w(TAG, "TTS language not supported, using default");
                }
                tts.setSpeechRate(0.90f);
                tts.setPitch(1.10f);
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override
                    public void onStart(String utteranceId) {
                        if (lipSyncCallback != null) lipSyncCallback.onSpeechStart(utteranceId);
                    }
                    @Override
                    public void onDone(String utteranceId) {
                        if (lipSyncCallback != null) lipSyncCallback.onSpeechDone(utteranceId);
                    }
                    @Override
                    @Deprecated
                    public void onError(String utteranceId) {}
                });
                ready.set(true);
                Log.d(TAG, "TTS ready");
            } else {
                Log.e(TAG, "TTS init failed: " + status);
            }
        });
    }

    /** Speak a phrase. Safe to call from any thread. */
    public static void speak(Context context, String text) {
        if (context == null || text == null || text.isEmpty()) return;
        AvatarSpeechManager mgr = getInstance();
        mgr.init(context);
        if (mgr.muted) return;
        if (!mgr.ready.get()) {
            // TTS still initializing — retry up to 3 times with increasing delays
            scheduleRetry(mgr, context, text, 1);
            return;
        }
        speakNow(mgr, text);
    }

    private static void scheduleRetry(AvatarSpeechManager mgr, Context ctx, String text, int attempt) {
        if (attempt > 3) return;  // give up after 3 tries
        long delayMs = attempt * 800L;
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (mgr.ready.get()) {
                speakNow(mgr, text);
            } else {
                scheduleRetry(mgr, ctx, text, attempt + 1);
            }
        }, delayMs);
    }

    private static void speakNow(AvatarSpeechManager mgr, String text) {
        if (mgr.tts == null || !mgr.ready.get() || mgr.muted) return;
        Bundle params = new Bundle();
        String uid = UUID.randomUUID().toString();
        params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, uid);
        mgr.tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, uid);
    }

    public void setLipSyncCallback(LipSyncCallback cb) { lipSyncCallback = cb; }
    public void clearLipSyncCallback()                  { lipSyncCallback = null; }

    public void setMuted(boolean muted) { this.muted = muted; }
    public boolean isMuted()            { return muted; }

    public void shutdown() {
        ready.set(false);
        if (tts != null) { tts.stop(); tts.shutdown(); tts = null; }
    }
}
