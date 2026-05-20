package com.example.studentpal.data.api;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.studentpal.BuildConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Gemini-backed study chat. Tries the newest available model first,
 * automatically falls back to older stable models on 404/429.
 */
public final class GeminiStudyChatHelper {

    private static final String TAG = "GeminiChat";
    private static final String BASE = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    // Model cascade — tries each until one succeeds
    private static final String[] MODELS = {
            "gemini-2.0-flash",
            "gemini-1.5-flash",
            "gemini-1.5-flash-001",
            "gemini-pro"
    };

    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build();

    private static final Executor IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Callback {
        void onSuccess(String reply);
        void onError(String message);
    }

    private GeminiStudyChatHelper() {}

    public static void reply(String studentMessage, Callback callback) {
        if (callback == null) return;
        String key = BuildConfig.GEMINI_API_KEY;
        if (key == null || key.trim().isEmpty()) {
            MAIN.post(() -> callback.onError("API key missing. Add GEMINI_API_KEY to local.properties."));
            return;
        }
        String msg = studentMessage == null ? "" : studentMessage.trim();
        if (msg.isEmpty()) {
            MAIN.post(() -> callback.onError("Message is empty"));
            return;
        }

        IO.execute(() -> tryModels(key.trim(), msg, callback, 0));
    }

    private static void tryModels(String key, String msg, Callback callback, int modelIdx) {
        if (modelIdx >= MODELS.length) {
            MAIN.post(() -> callback.onError("All Gemini models unavailable. Check your API key and network."));
            return;
        }

        String model = MODELS[modelIdx];
        String url = BASE + model + ":generateContent?key=" + key;

        // Build request body
        JsonObject part = new JsonObject();
        part.addProperty("text",
                "You are StudentPal, a friendly and helpful study assistant for university students. "
                + "Answer clearly and concisely (under 300 words). Plain text only, no markdown.\n\n"
                + "Student: " + msg);
        JsonArray parts = new JsonArray(); parts.add(part);
        JsonObject content = new JsonObject(); content.add("parts", parts);
        JsonArray contents = new JsonArray(); contents.add(content);

        JsonObject genConfig = new JsonObject();
        genConfig.addProperty("temperature", 0.7);
        genConfig.addProperty("maxOutputTokens", 800);

        JsonObject body = new JsonObject();
        body.add("contents", contents);
        body.add("generationConfig", genConfig);

        Request request = new Request.Builder()
                .url(url)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(body.toString(), JSON))
                .build();

        try (Response resp = HTTP.newCall(request).execute()) {
            ResponseBody respBody = resp.body();
            String rawBody = respBody != null ? respBody.string() : "";

            Log.d(TAG, "Model=" + model + " HTTP=" + resp.code());

            if (resp.code() == 404 || resp.code() == 400) {
                // Model not found or bad request — try next
                Log.w(TAG, "Trying next model. Response: " + rawBody.substring(0, Math.min(200, rawBody.length())));
                tryModels(key, msg, callback, modelIdx + 1);
                return;
            }

            if (!resp.isSuccessful()) {
                // Non-retryable error
                String detail = extractErrorMessage(rawBody);
                MAIN.post(() -> callback.onError("Gemini error (" + resp.code() + "): " + detail));
                return;
            }

            String text = extractText(rawBody);
            if (text == null || text.isEmpty()) {
                MAIN.post(() -> callback.onError("Empty response from " + model));
                return;
            }

            Log.d(TAG, "Success with model=" + model);
            MAIN.post(() -> callback.onSuccess(text.trim()));

        } catch (IOException e) {
            String errMsg = e.getMessage() != null ? e.getMessage() : "Network error";
            Log.e(TAG, "IOException: " + errMsg);
            MAIN.post(() -> callback.onError("Connection failed: " + errMsg));
        }
    }

    private static String extractText(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonArray candidates = root.getAsJsonArray("candidates");
            if (candidates == null || candidates.size() == 0) return null;
            JsonObject cand = candidates.get(0).getAsJsonObject();
            if (!cand.has("content")) return null;
            JsonObject content = cand.getAsJsonObject("content");
            JsonArray parts = content.getAsJsonArray("parts");
            if (parts == null || parts.size() == 0) return null;
            return parts.get(0).getAsJsonObject().get("text").getAsString();
        } catch (Exception e) {
            Log.e(TAG, "Parse error: " + e.getMessage());
            return null;
        }
    }

    private static String extractErrorMessage(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (root.has("error")) {
                JsonObject err = root.getAsJsonObject("error");
                return err.has("message") ? err.get("message").getAsString() : json;
            }
        } catch (Exception ignored) {}
        return json.length() > 200 ? json.substring(0, 200) : json;
    }
}
