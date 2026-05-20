package com.example.studentpal.data.localai;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.example.studentpal.workers.ModelDownloadWorker;
import com.google.mediapipe.tasks.genai.llminference.LlmInference;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class LocalLLM {

    public interface StreamingCallback {
        void onToken(String token);

        void onDone();

        void onModelNotReady();
    }

    private static final LocalLLM INSTANCE = new LocalLLM();

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object lock = new Object();

    private volatile boolean ready = false;
    private LlmInference llmInference;
    private String currentModelPath;

    private LocalLLM() {
    }

    public static LocalLLM getInstance() {
        return INSTANCE;
    }

    public void initialize(Context context) {
        executor.execute(() -> {
            SharedPreferences prefs = context.getSharedPreferences(ModelDownloadWorker.PREFS_NAME, Context.MODE_PRIVATE);
            String modelPath = prefs.getString(ModelDownloadWorker.KEY_LLM_PATH, "");
            if (modelPath == null || modelPath.isEmpty()) {
                ready = false;
                return;
            }

            File file = new File(modelPath);
            if (!file.exists()) {
                ready = false;
                return;
            }

            try {
                synchronized (lock) {
                    if (llmInference != null && modelPath.equals(currentModelPath)) {
                        ready = true;
                        return;
                    }
                    if (llmInference != null) {
                        llmInference.close();
                        llmInference = null;
                    }

                    LlmInference.LlmInferenceOptions options = LlmInference.LlmInferenceOptions.builder()
                            .setModelPath(modelPath)
                            .setMaxTokens(1024)
                            .build();
                    llmInference = LlmInference.createFromOptions(context.getApplicationContext(), options);
                    currentModelPath = modelPath;
                    ready = true;
                }
            } catch (Throwable t) {
                ready = false;
            }
        });
    }

    public boolean isReady() {
        return ready;
    }

    public void generateStreaming(String prompt, StreamingCallback cb) {
        if (!ready || llmInference == null) {
            mainHandler.post(cb::onModelNotReady);
            return;
        }

        executor.execute(() -> {
            try {
                llmInference.generateResponseAsync(prompt, (partial, done) -> {
                    mainHandler.post(() -> {
                        if (done) {
                            cb.onDone();
                        } else {
                            cb.onToken(partial != null ? partial : "");
                        }
                    });
                });
            } catch (Throwable t) {
                mainHandler.post(cb::onModelNotReady);
            }
        });
    }

    public void close() {
        synchronized (lock) {
            if (llmInference != null) {
                llmInference.close();
                llmInference = null;
            }
            currentModelPath = null;
            ready = false;
        }
    }
}
