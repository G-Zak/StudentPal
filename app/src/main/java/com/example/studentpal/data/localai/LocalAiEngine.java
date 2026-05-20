package com.example.studentpal.data.localai;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.example.studentpal.workers.ModelDownloadWorker;
import com.google.mediapipe.tasks.genai.llminference.LlmInference;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class LocalAiEngine implements AutoCloseable {

    public interface ReplyCallback {
        void onReply(@NonNull String reply);

        void onError(@NonNull String message);
    }

    private static final int MAX_TOKENS = 256;
    private static final int MAX_TOP_K = 40;
    /** litert-community Qwen2.5-1.5B q8 .task is ~1.52 GB. */
    private static final long LLM_MIN_BYTES = 1_400_000_000L;

    private static final LocalAiEngine INSTANCE = new LocalAiEngine();

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object lock = new Object();

    private LlmInference inference;
    private String currentModelPath;

    private LocalAiEngine() {
    }

    public static LocalAiEngine getInstance() {
        return INSTANCE;
    }

    public void generate(@NonNull Context context, @NonNull String prompt, @NonNull ReplyCallback callback) {
        String safePrompt = prompt.trim();
        if (safePrompt.isEmpty()) {
            mainHandler.post(() -> callback.onError("Message is empty"));
            return;
        }

        executor.execute(() -> {
            try {
                LlmInference llmInference = ensureInference(context.getApplicationContext());
                String response = llmInference.generateResponse(safePrompt);
                if (response == null || response.trim().isEmpty()) {
                    mainHandler.post(() -> callback.onError("Empty model response"));
                    return;
                }
                String finalResponse = response.trim();
                mainHandler.post(() -> callback.onReply(finalResponse));
            } catch (Exception error) {
                String errorMsg = error.getMessage() != null ? error.getMessage() : error.toString();
                mainHandler.post(() -> callback.onError(errorMsg));
            }
        });
    }

    public boolean isModelReady(@NonNull Context context) {
        String modelPath = resolveModelPath(context.getApplicationContext());
        return modelPath != null;
    }

    @NonNull
    public String getModelStatus(@NonNull Context context) {
        String modelPath = resolveModelPath(context.getApplicationContext());
        if (modelPath == null) {
            return "Local model not downloaded yet";
        }
        File modelFile = new File(modelPath);
        if (!modelFile.exists()) {
            return "Local model file is missing";
        }
        long sizeMb = Math.max(1L, modelFile.length() / (1024L * 1024L));
        return "Local Qwen loaded from device storage · " + sizeMb + " MB";
    }

    private LlmInference ensureInference(@NonNull Context context) throws Exception {
        String modelPath = resolveModelPath(context);
        if (modelPath == null) {
            throw new IllegalStateException("Local model not downloaded yet");
        }

        synchronized (lock) {
            if (inference != null && modelPath.equals(currentModelPath)) {
                return inference;
            }
            if (inference != null) {
                inference.close();
                inference = null;
            }

            LlmInference.LlmInferenceOptions options = LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(modelPath)
                    .setMaxTokens(MAX_TOKENS)
                    .setMaxTopK(MAX_TOP_K)
                    .build();

            inference = LlmInference.createFromOptions(context, options);
            currentModelPath = modelPath;
            return inference;
        }
    }

    private String resolveModelPath(@NonNull Context context) {
        SharedPreferences prefs = context.getSharedPreferences(ModelDownloadWorker.PREFS_NAME, Context.MODE_PRIVATE);
        String path = prefs.getString(ModelDownloadWorker.KEY_LLM_PATH, null);
        if (path == null || path.trim().isEmpty()) {
            return null;
        }
        File modelFile = new File(path);
        if (!modelFile.exists()) {
            return null;
        }
        if (!path.endsWith(".task")) {
            return null;
        }
        if (modelFile.length() < LLM_MIN_BYTES) {
            prefs.edit()
                    .putBoolean(ModelDownloadWorker.KEY_MODELS_DOWNLOADED, false)
                    .putString(ModelDownloadWorker.KEY_DOWNLOAD_ERROR,
                            "Local model file is incomplete (" + (modelFile.length() / (1024 * 1024)) + " MB). Re-download from Profile or Home.")
                    .apply();
            return null;
        }
        return modelFile.getAbsolutePath();
    }

    @Override
    public void close() {
        synchronized (lock) {
            if (inference != null) {
                inference.close();
                inference = null;
            }
            currentModelPath = null;
        }
    }
}
