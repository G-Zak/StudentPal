package com.example.studentpal.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.studentpal.MyApplication;
import com.example.studentpal.workers.ModelDownloadWorker;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.text.textembedder.TextEmbedder;
import com.google.mediapipe.tasks.text.textembedder.TextEmbedderResult;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LocalEmbedder {

    private static final int EMBEDDING_DIMENSION = 512;

    private static LocalEmbedder instance;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private volatile boolean ready = false;
    private Context context;
    private TextEmbedder textEmbedder;

    private LocalEmbedder(Context context) {
        this.context = context.getApplicationContext();
    }

    public static synchronized LocalEmbedder getInstance(Context context) {
        if (instance == null) {
            instance = new LocalEmbedder(context);
            instance.initialize(instance.context);
        }
        return instance;
    }

    public static synchronized LocalEmbedder getInstance() {
        if (instance == null && MyApplication.applicationContext != null) {
            instance = new LocalEmbedder(MyApplication.applicationContext);
            instance.initialize(instance.context);
        }
        return instance;
    }

    public void initialize(Context context) {
        executor.execute(() -> {
            SharedPreferences prefs = context.getSharedPreferences(ModelDownloadWorker.PREFS_NAME, Context.MODE_PRIVATE);
            String modelPath = prefs.getString(ModelDownloadWorker.KEY_EMBEDDER_PATH, "");
            if (modelPath == null || modelPath.isEmpty()) {
                ready = false;
                return;
            }

            File modelFile = new File(modelPath);
            if (!modelFile.exists()) {
                ready = false;
                return;
            }

            try {
                TextEmbedder.TextEmbedderOptions options = TextEmbedder.TextEmbedderOptions.builder()
                        .setBaseOptions(BaseOptions.builder().setModelAssetPath(modelPath).build())
                        .setL2Normalize(true)
                        .build();
                textEmbedder = TextEmbedder.createFromOptions(context, options);
                ready = true;
            } catch (Throwable t) {
                ready = false;
            }
        });
    }

    public float[] embed(String text) {
        if (!ready || textEmbedder == null || text == null) {
            return new float[EMBEDDING_DIMENSION];
        }

        try {
            TextEmbedderResult result = textEmbedder.embed(text);
            if (result != null && result.embeddingResult() != null && 
                result.embeddingResult().embeddings() != null && 
                !result.embeddingResult().embeddings().isEmpty()) {
                return result.embeddingResult().embeddings().get(0).floatEmbedding();
            }
        } catch (Throwable t) {
            // fall through to return zeros
        }

        return new float[EMBEDDING_DIMENSION];
    }

    public boolean isReady() {
        return ready;
    }

    public void close() {
        if (textEmbedder != null) {
            textEmbedder.close();
            textEmbedder = null;
        }
    }
}
