package com.example.studentpal.data.api;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.example.studentpal.BuildConfig;
import com.example.studentpal.domain.CourseModel;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class GeminiService {
    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent";
    private static final String PREFS_NAME = "StudentPalPrefs";
    private static final String CACHE_PREFIX = "gemini_courses_cache_";
    private static final long CACHE_TTL_MS = 24L * 60L * 60L * 1000L;
    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json");
    private static final Gson GSON = new Gson();

    private static GeminiService instance;

    private final Context appContext;
    private final OkHttpClient httpClient;
    private final Handler mainHandler;

    public interface Callback {
        void onSuccess(List<CourseModel> courses);

        void onError(String message);
    }

    private GeminiService(Context context) {
        this.appContext = context.getApplicationContext();
        this.httpClient = new OkHttpClient();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public static synchronized GeminiService getInstance(Context context) {
        if (instance == null) {
            instance = new GeminiService(context);
        }
        return instance;
    }

    public void generateCourses(List<String> interests, Callback callback) {
        if (callback == null) {
            return;
        }

        if (interests == null || interests.isEmpty()) {
            postSuccess(callback, getFallbackCourses());
            return;
        }

        String cacheKey = buildCacheKey(interests);
        List<CourseModel> cachedCourses = readCachedCourses(cacheKey);
        if (cachedCourses != null) {
            postSuccess(callback, cachedCourses);
            return;
        }

        String apiKey = BuildConfig.GEMINI_API_KEY;
        if (apiKey == null || apiKey.trim().isEmpty()) {
            postError(callback, "Gemini API key is missing");
            postSuccess(callback, getFallbackCourses());
            return;
        }

        String prompt = buildPrompt(interests);
        JsonObject requestPayload = new JsonObject();
        JsonArray contents = new JsonArray();
        JsonObject content = new JsonObject();
        JsonArray parts = new JsonArray();
        JsonObject part = new JsonObject();
        part.addProperty("text", prompt);
        parts.add(part);
        content.add("parts", parts);
        contents.add(content);
        requestPayload.add("contents", contents);

        RequestBody body = RequestBody.create(requestPayload.toString(), JSON_MEDIA_TYPE);
        Request request = new Request.Builder()
                .url(BASE_URL + "?key=" + apiKey)
                .post(body)
                .build();

        httpClient.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(@NonNull okhttp3.Call call, @NonNull IOException e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Network error while fetching courses");
                postSuccess(callback, getFallbackCourses());
            }

            @Override
            public void onResponse(@NonNull okhttp3.Call call, @NonNull Response response) throws IOException {
                try (Response closeableResponse = response) {
                    if (!closeableResponse.isSuccessful() || closeableResponse.body() == null) {
                        postError(callback, "Gemini request failed with code " + closeableResponse.code());
                        postSuccess(callback, getFallbackCourses());
                        return;
                    }

                    String responseBody = closeableResponse.body().string();
                    List<CourseModel> courses = parseCoursesFromResponse(responseBody);
                    if (courses == null || courses.isEmpty()) {
                        postError(callback, "Gemini returned no valid courses");
                        postSuccess(callback, getFallbackCourses());
                        return;
                    }

                    cacheCourses(cacheKey, courses);
                    postSuccess(callback, courses);
                }
            }
        });
    }

    public void clearCacheForInterests(List<String> interests) {
        if (interests == null || interests.isEmpty()) {
            return;
        }

        String cacheKey = buildCacheKey(interests);
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().remove(cacheKey).remove(cacheKey + "_timestamp").apply();
    }

    private String buildPrompt(List<String> interests) {
        String joinedInterests = String.join(", ", interests);
        return "I'm a student interested in: " + joinedInterests + ". Generate 8 course suggestions for me. Return ONLY a valid JSON array where each object has: title (string), description (string, max 20 words), durationWeeks (int), difficultyLevel (string: Beginner/Intermediate/Advanced), emoji (single relevant emoji), learningPath (array of 6-8 strings, each being a step title). No markdown, no explanation, just the JSON array.";
    }

    private List<CourseModel> parseCoursesFromResponse(String responseBody) {
        try {
            String text = extractModelText(responseBody);
            if (text == null || text.trim().isEmpty()) {
                return null;
            }

            text = stripMarkdownCodeFences(text).trim();
            JsonElement parsed = JsonParser.parseString(text);
            if (!parsed.isJsonArray()) {
                return null;
            }

            JsonArray array = parsed.getAsJsonArray();
            List<CourseModel> courses = new ArrayList<>();
            for (JsonElement element : array) {
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject object = element.getAsJsonObject();
                CourseModel course = new CourseModel();
                course.setTitle(getString(object, "title"));
                course.setDescription(getString(object, "description"));
                int weeks = object.has("totalWeeks")
                        ? getInt(object, "totalWeeks")
                        : getInt(object, "durationWeeks");
                course.setTotalWeeks(weeks);
                course.setDurationWeeks(weeks);
                course.setDifficultyLevel(normalizeDifficulty(getString(object, "difficultyLevel")));
                course.setEmoji(getString(object, "emoji"));
                String category = getString(object, "category");
                if (!category.isEmpty()) {
                    course.setFieldTag(category);
                }
                course.setLearningPath(getStringList(object, "learningPath"));
                courses.add(course);
            }

            return courses;
        } catch (Exception e) {
            return null;
        }
    }

    private String extractModelText(String responseBody) {
        JsonObject root = JsonParser.parseString(responseBody).getAsJsonObject();
        if (!root.has("candidates")) {
            return null;
        }

        JsonArray candidates = root.getAsJsonArray("candidates");
        if (candidates.size() == 0) {
            return null;
        }

        JsonObject candidate = candidates.get(0).getAsJsonObject();
        if (!candidate.has("content")) {
            return null;
        }

        JsonObject content = candidate.getAsJsonObject("content");
        if (!content.has("parts")) {
            return null;
        }

        JsonArray parts = content.getAsJsonArray("parts");
        if (parts.size() == 0) {
            return null;
        }

        JsonObject part = parts.get(0).getAsJsonObject();
        if (!part.has("text")) {
            return null;
        }

        return part.get("text").getAsString();
    }

    private String stripMarkdownCodeFences(String text) {
        String sanitized = text.trim();
        if (sanitized.startsWith("```")) {
            sanitized = sanitized.replaceFirst("^```(?:json)?\\s*", "");
            sanitized = sanitized.replaceFirst("\\s*```$", "");
        }
        return sanitized;
    }

    private List<String> getStringList(JsonObject object, String key) {
        List<String> values = new ArrayList<>();
        if (!object.has(key) || !object.get(key).isJsonArray()) {
            return values;
        }

        JsonArray array = object.getAsJsonArray(key);
        for (JsonElement element : array) {
            if (element.isJsonPrimitive()) {
                values.add(element.getAsString());
            }
        }
        return values;
    }

    private String getString(JsonObject object, String key) {
        return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsString() : "";
    }

    private int getInt(JsonObject object, String key) {
        try {
            return object.has(key) ? object.get(key).getAsInt() : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private void cacheCourses(String cacheKey, List<CourseModel> courses) {
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String json = GSON.toJson(courses);
        prefs.edit()
                .putString(cacheKey, json)
                .putLong(cacheKey + "_timestamp", System.currentTimeMillis())
                .apply();
    }

    private List<CourseModel> readCachedCourses(String cacheKey) {
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        long timestamp = prefs.getLong(cacheKey + "_timestamp", 0L);
        String json = prefs.getString(cacheKey, null);

        if (json == null || json.trim().isEmpty()) {
            return null;
        }

        if (System.currentTimeMillis() - timestamp > CACHE_TTL_MS) {
            prefs.edit().remove(cacheKey).remove(cacheKey + "_timestamp").apply();
            return null;
        }

        try {
            Type type = new TypeToken<List<CourseModel>>() {}.getType();
            return GSON.fromJson(json, type);
        } catch (Exception e) {
            prefs.edit().remove(cacheKey).remove(cacheKey + "_timestamp").apply();
            return null;
        }
    }

    private String buildCacheKey(List<String> interests) {
        List<String> normalized = new ArrayList<>();
        for (String interest : interests) {
            if (interest != null) {
                normalized.add(interest.trim().toLowerCase(Locale.US));
            }
        }
        Collections.sort(normalized);
        return CACHE_PREFIX + hash(normalized.toString());
    }

    private String hash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(input.getBytes());
            StringBuilder builder = new StringBuilder();
            for (byte b : bytes) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(input.hashCode());
        }
    }

    private List<CourseModel> getFallbackCourses() {
        List<CourseModel> fallback = new ArrayList<>();
        fallback.add(new CourseModel(
                "Study Skills Mastery",
                "Build stronger habits for effective learning.",
                4,
                "Beginner",
                "📚",
                createPath("Set goals", "Plan study time", "Take notes", "Review actively", "Practice recall", "Reflect weekly")
        ));
        fallback.add(new CourseModel(
                "Productivity Systems",
                "Organize tasks and focus on important work.",
                6,
                "Intermediate",
                "⚡",
                createPath("Set priorities", "Choose a system", "Time block", "Track tasks", "Reduce distractions", "Improve routines")
        ));
        fallback.add(new CourseModel(
                "Communication Fundamentals",
                "Strengthen speaking and collaboration skills.",
                5,
                "Beginner",
                "💬",
                createPath("Listen actively", "Write clearly", "Speak confidently", "Ask questions", "Give feedback", "Present ideas")
        ));
        return fallback;
    }

    private List<String> createPath(String... steps) {
        List<String> path = new ArrayList<>();
        Collections.addAll(path, steps);
        return path;
    }

    private void postSuccess(Callback callback, List<CourseModel> courses) {
        mainHandler.post(() -> callback.onSuccess(courses));
    }

    private void postError(Callback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }

    /**
     * Browse-tab prompt: 10 course ideas with category, totalWeeks, 7-step learningPath.
     */
    public void generateBrowseCourses(String fieldOfStudy, List<String> interests, Callback callback) {
        if (callback == null) return;
        String field = fieldOfStudy != null && !fieldOfStudy.trim().isEmpty()
                ? fieldOfStudy.trim() : "general";
        List<String> safe = interests != null ? interests : new ArrayList<>();
        String joined = safe.isEmpty() ? "broad academic growth" : String.join(", ", safe);
        String prompt = "Generate 10 course ideas for a " + field + " student interested in " + joined
                + ". For each return a JSON object: title, description(max 25 words), emoji, category, "
                + "difficultyLevel(BEGINNER/INTERMEDIATE/ADVANCED/EXPERT), totalWeeks(int), "
                + "learningPath(array of 7 step titles). Return only a JSON array, no markdown.";
        postGeminiJsonArray(prompt, callback);
    }

    /**
     * Search fallback: one course about the user's query.
     */
    public void generateSingleCourseAbout(String query, Callback callback) {
        if (callback == null) return;
        if (query == null || query.trim().isEmpty()) {
            postError(callback, "Empty query");
            return;
        }
        String prompt = "Generate 1 course about: " + query.trim()
                + ". Return a JSON array with one object: title, description(max 25 words), emoji, category, "
                + "difficultyLevel(BEGINNER/INTERMEDIATE/ADVANCED/EXPERT), totalWeeks(int), "
                + "learningPath(array of 7 step titles). Return only a JSON array, no markdown.";
        postGeminiJsonArray(prompt, callback);
    }

    private void postGeminiJsonArray(String prompt, Callback callback) {
        String apiKey = BuildConfig.GEMINI_API_KEY;
        if (apiKey == null || apiKey.trim().isEmpty()) {
            postError(callback, "Gemini API key is missing");
            return;
        }

        JsonObject requestPayload = new JsonObject();
        JsonArray contents = new JsonArray();
        JsonObject content = new JsonObject();
        JsonArray parts = new JsonArray();
        JsonObject part = new JsonObject();
        part.addProperty("text", prompt);
        parts.add(part);
        content.add("parts", parts);
        contents.add(content);
        requestPayload.add("contents", contents);

        RequestBody body = RequestBody.create(requestPayload.toString(), JSON_MEDIA_TYPE);
        Request request = new Request.Builder()
                .url(BASE_URL + "?key=" + apiKey)
                .post(body)
                .build();

        httpClient.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(@NonNull okhttp3.Call call, @NonNull IOException e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Network error");
            }

            @Override
            public void onResponse(@NonNull okhttp3.Call call, @NonNull Response response) throws IOException {
                try (Response closeableResponse = response) {
                    if (!closeableResponse.isSuccessful() || closeableResponse.body() == null) {
                        postError(callback, "Gemini request failed with code " + closeableResponse.code());
                        return;
                    }
                    String responseBody = closeableResponse.body().string();
                    List<CourseModel> courses = parseCoursesFromResponse(responseBody);
                    if (courses == null || courses.isEmpty()) {
                        postError(callback, "Gemini returned no valid courses");
                        return;
                    }
                    postSuccess(callback, courses);
                }
            }
        });
    }

    private static String normalizeDifficulty(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "BEGINNER";
        String u = raw.trim().toUpperCase(Locale.US);
        switch (u) {
            case "BEGINNER":
            case "INTERMEDIATE":
            case "ADVANCED":
            case "EXPERT":
                return u;
            default:
                if (u.contains("INTERMEDIATE")) return "INTERMEDIATE";
                if (u.contains("ADVANCED")) return "ADVANCED";
                if (u.contains("EXPERT")) return "EXPERT";
                return "BEGINNER";
        }
    }
}