package com.example.studentpal.workers;

import android.app.NotificationChannel;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Data;
import androidx.work.ForegroundInfo;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class ModelDownloadWorker extends Worker {

    private static final String TAG = "ModelDownloadWorker";

    public static final String PREFS_NAME = "local_ai_models";
    public static final String KEY_MODELS_DOWNLOADED = "models_downloaded";
    public static final String KEY_EMBEDDER_PATH = "embedder_path";
    public static final String KEY_LLM_PATH = "llm_path";
    public static final String KEY_PROGRESS = "progress";
    public static final String KEY_PHASE = "phase";
    public static final String KEY_DOWNLOAD_ERROR = "download_error";

    public static final String UNIQUE_WORK_NAME = "local_ai_model_download";
    public static final String CHANNEL_ID = "model_download";
    public static final int NOTIFICATION_ID = 7001;

    private static final String EMBEDDER_URL = "https://storage.googleapis.com/mediapipe-models/text_embedder/universal_sentence_encoder/float32/latest/universal_sentence_encoder.tflite";
    private static final String LLM_URL = "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv1280.task";

    private static final String USER_AGENT = "StudentPal/1.0 (Android; local-ai-download)";

    private static final int FILE1_STAGE_START = 0;
    private static final int FILE1_STAGE_END = 5; // Embedder is small
    private static final int FILE2_STAGE_START = 5;
    private static final int FILE2_STAGE_END = 100;
    private static final int BUFFER_SIZE = 128 * 1024;
    private static final long EMBEDDER_MIN_BYTES = 1_000_000L;
    private static final long LLM_MIN_BYTES = 1_400_000_000L;

    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build();

    private final NotificationManagerCompat notificationManagerCompat;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ModelDownloadWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        notificationManagerCompat = NotificationManagerCompat.from(context);
        ensureChannel();
    }

    @NonNull
    @Override
    public Result doWork() {
        SharedPreferences prefs = getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (prefs.getBoolean(KEY_MODELS_DOWNLOADED, false)) {
            return Result.success();
        }

        try {
            Log.i(TAG, "Starting download (attempt " + getRunAttemptCount() + ")");
            reportProgress(0, "Preparing local AI…");
            promoteToForeground("Preparing local AI…");
            
            File modelsDir = new File(getApplicationContext().getFilesDir(), "models");
            if (!modelsDir.exists() && !modelsDir.mkdirs()) {
                return fail(prefs, "Could not create models directory");
            }

            File embedderFile = new File(modelsDir, "use_embedder.tflite");
            File qwenFile = new File(modelsDir, "qwen2.5-1.5b-instruct_q8.task");

            // 1. Embedder Download (Small, no resume needed)
            if (!(embedderFile.exists() && embedderFile.length() >= EMBEDDER_MIN_BYTES)) {
                downloadFileSimple("Downloading embedder…", EMBEDDER_URL, embedderFile, FILE1_STAGE_START, FILE1_STAGE_END);
            }
            prefs.edit().putString(KEY_EMBEDDER_PATH, embedderFile.getAbsolutePath()).apply();

            // 2. Qwen Download (Large, uses Resume logic)
            downloadFileWithResume("Downloading Qwen…", LLM_URL, qwenFile, FILE2_STAGE_START, FILE2_STAGE_END);

            if (qwenFile.length() < LLM_MIN_BYTES) {
                return fail(prefs, "Qwen download incomplete (" + qwenFile.length() + " bytes)");
            }

            prefs.edit()
                    .putBoolean(KEY_MODELS_DOWNLOADED, true)
                    .remove(KEY_DOWNLOAD_ERROR)
                    .putString(KEY_LLM_PATH, qwenFile.getAbsolutePath())
                    .apply();

            updateNotification("Local AI ready ✓", 100, false);
            mainHandler.postDelayed(() -> notificationManagerCompat.cancel(NOTIFICATION_ID), 3000);
            return Result.success();

        } catch (Exception error) {
            Log.e(TAG, "Download failed: " + error.getMessage());
            return fail(prefs, error.getMessage());
        }
    }

    private void downloadFileWithResume(String phase, String url, File file, int startRange, int endRange) throws IOException {
        long existingLength = file.exists() ? file.length() : 0;
        
        // Safety: If file is somehow "finished" but worker was retried, don't download again
        if (existingLength >= LLM_MIN_BYTES) {
            reportProgress(endRange, phase);
            return;
        }

        Request.Builder builder = new Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT);
        
        if (existingLength > 0) {
            builder.header("Range", "bytes=" + existingLength + "-");
            Log.i(TAG, "Resuming " + phase + " from " + existingLength + " bytes");
        }

        try (Response response = HTTP.newCall(builder.build()).execute()) {
            int code = response.code();
            if (code != 200 && code != 206) {
                if (code == 416) { // Range not satisfiable - usually means file is already full
                    return;
                }
                throw new IOException("HTTP " + code);
            }

            ResponseBody body = response.body();
            if (body == null) throw new IOException("No body");

            long contentLength = body.contentLength();
            long totalExpected = (code == 206) ? (contentLength + existingLength) : contentLength;

            try (InputStream is = body.byteStream(); 
                 RandomAccessFile raf = new RandomAccessFile(file, "rw")) {
                
                if (code == 206) raf.seek(existingLength);
                else raf.setLength(0); // Restart if server doesn't support range

                byte[] buffer = new byte[BUFFER_SIZE];
                int read;
                long totalWritten = (code == 206) ? existingLength : 0;

                while ((read = is.read(buffer)) != -1) {
                    if (isStopped()) throw new IOException("Worker stopped");
                    raf.write(buffer, 0, read);
                    totalWritten += read;
                    
                    int progress = startRange + (int) ((endRange - startRange) * ((double) totalWritten / totalExpected));
                    reportProgress(progress, phase);
                }
            }
        }
    }

    private void downloadFileSimple(String phase, String url, File file, int start, int end) throws IOException {
        Request request = new Request.Builder().url(url).header("User-Agent", USER_AGENT).build();
        try (Response response = HTTP.newCall(request).execute()) {
            if (!response.isSuccessful()) throw new IOException("HTTP " + response.code());
            ResponseBody body = response.body();
            if (body == null) throw new IOException("No body");
            long total = body.contentLength();
            try (InputStream is = body.byteStream(); FileOutputStream os = new FileOutputStream(file)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int read;
                long written = 0;
                while ((read = is.read(buffer)) != -1) {
                    os.write(buffer, 0, read);
                    written += read;
                    reportProgress(start + (int)((end-start)*((double)written/total)), phase);
                }
            }
        }
    }

    private Result fail(SharedPreferences prefs, String message) {
        prefs.edit().putString(KEY_DOWNLOAD_ERROR, message).apply();
        updateNotification("Download error. Retrying…", 0, false);
        return Result.retry();
    }

    private void reportProgress(int progress, String phase) {
        updateNotification(phase, progress, false);
        setProgressAsync(new Data.Builder().putInt(KEY_PROGRESS, progress).putString(KEY_PHASE, phase).build());
    }

    private void promoteToForeground(String title) {
        try { setForegroundAsync(createForegroundInfo(title, 0, true)).get(); } catch (Exception e) { Log.w(TAG, "FGS failed", e); }
    }

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Local AI download", android.app.NotificationManager.IMPORTANCE_LOW);
            android.app.NotificationManager nm = (android.app.NotificationManager) getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }

    private void updateNotification(String title, int progress, boolean indeterminate) {
        notificationManagerCompat.notify(NOTIFICATION_ID, buildNotification(title, progress, indeterminate));
    }

    private ForegroundInfo createForegroundInfo(String title, int progress, boolean indeterminate) {
        android.app.Notification notification = buildNotification(title, progress, indeterminate);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return new ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        }
        return new ForegroundInfo(NOTIFICATION_ID, notification);
    }

    private android.app.Notification buildNotification(String title, int progress, boolean indeterminate) {
        return new NotificationCompat.Builder(getApplicationContext(), CHANNEL_ID)
                .setContentTitle(title)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setProgress(100, progress, indeterminate)
                .setOngoing(true)
                .build();
    }
}
