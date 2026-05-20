package com.example.studentpal.data.api;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.example.studentpal.BuildConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * One-off Gemini calls for note summarization (not cached).
 */
public final class GeminiNotesHelper {

    private static final String BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent";
    private static final MediaType JSON = MediaType.parse("application/json");
    private static final OkHttpClient HTTP = new OkHttpClient();
    private static final Executor IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Callback {
        void onSuccess(String markdownPlainText);

        void onError(String message);
    }

    private GeminiNotesHelper() {}

    public static void summarizeStudentNotes(String notesBody, Callback callback) {
        if (callback == null) return;
        String key = BuildConfig.GEMINI_API_KEY;
        if (key == null || key.trim().isEmpty()) {
            callback.onError("Gemini API key is missing");
            return;
        }
        String safeNotes = notesBody == null ? "" : notesBody.trim();
        if (safeNotes.isEmpty()) {
            callback.onError("No text to analyze");
            return;
        }

        String prompt = "Here are a student's notes: " + safeNotes + "\n\n"
                + "Summarize the key points as a numbered list, then suggest 3 quiz questions "
                + "based on this content. Respond in plain text, no markdown code fences.";

        JsonObject part = new JsonObject();
        part.addProperty("text", prompt);
        JsonArray parts = new JsonArray();
        parts.add(part);
        JsonObject content = new JsonObject();
        content.add("parts", parts);
        JsonArray contents = new JsonArray();
        contents.add(content);
        JsonObject body = new JsonObject();
        body.add("contents", contents);

        Request request = new Request.Builder()
                .url(BASE_URL + "?key=" + key.trim())
                .post(RequestBody.create(body.toString(), JSON))
                .build();

        IO.execute(() -> {
            try (Response resp = HTTP.newCall(request).execute()) {
                if (!resp.isSuccessful() || resp.body() == null) {
                    postError(callback, "Request failed: " + resp.code());
                    return;
                }
                String text = extractText(resp.body().string());
                if (text == null || text.isEmpty()) {
                    postError(callback, "Empty model response");
                    return;
                }
                postSuccess(callback, text.trim());
            } catch (IOException e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Network error");
            }
        });
    }

    private static void postSuccess(Callback c, String t) {
        MAIN.post(() -> c.onSuccess(t));
    }

    private static void postError(Callback c, String m) {
        MAIN.post(() -> c.onError(m));
    }

    private static String extractText(String responseBody) {
        try {
            JsonObject root = JsonParser.parseString(responseBody).getAsJsonObject();
            JsonArray candidates = root.getAsJsonArray("candidates");
            if (candidates == null || candidates.size() == 0) return null;
            JsonObject cand = candidates.get(0).getAsJsonObject();
            JsonObject content = cand.getAsJsonObject("content");
            JsonArray parts = content.getAsJsonArray("parts");
            if (parts == null || parts.size() == 0) return null;
            return parts.get(0).getAsJsonObject().get("text").getAsString();
        } catch (Exception e) {
            return null;
        }
    }
}
