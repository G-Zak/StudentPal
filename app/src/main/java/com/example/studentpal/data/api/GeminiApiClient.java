package com.example.studentpal.data.api;

import android.util.Log;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class GeminiApiClient {
    private static final String TAG = "GeminiApiClient";
    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent";
    private final String apiKey;
    private final OkHttpClient httpClient;

    public GeminiApiClient(String apiKey) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.httpClient = new OkHttpClient();
    }

    public List<String> fetchSubjectSuggestions(String universityName, String cityName) throws IOException {
        String prompt = String.format(
            "The user is a student at %s in %s. List 20 popular academic and self-improvement subjects a university student might want to study. " +
            "Return only a JSON array of strings with subject names, nothing else. Example: [\"Machine Learning\", \"Data Science\", \"Web Development\"]",
            universityName, cityName
        );
        return callGemini(prompt);
    }

    /**
     * Richer overload used by login2_choose_interest.
     * Asks Gemini for 24 subjects tailored to field + university + city.
     */
    public List<String> fetchSubjectSuggestionsForStudent(
            String fieldOfStudy, String university, String city) throws IOException {
        String prompt = String.format(
            "A student studies %s at %s in %s. " +
            "List 24 specific subjects and skills they would benefit from learning. " +
            "Mix their core curriculum topics with practical career skills. " +
            "Return ONLY a valid JSON array of strings. No explanation, no markdown.",
            fieldOfStudy.isEmpty() ? "a general field" : fieldOfStudy,
            university.isEmpty()   ? "a university" : university,
            city.isEmpty()         ? "a city" : city
        );
        return callGemini(prompt);
    }

    private List<String> callGemini(String prompt) throws IOException {
        JsonObject requestBody = new JsonObject();
        JsonArray contentsArray = new JsonArray();
        
        JsonObject content = new JsonObject();
        JsonArray partsArray = new JsonArray();
        JsonObject part = new JsonObject();
        part.addProperty("text", prompt);
        partsArray.add(part);
        content.add("parts", partsArray);
        contentsArray.add(content);
        
        requestBody.add("contents", contentsArray);

        MediaType mediaType = MediaType.parse("application/json");
        RequestBody body = RequestBody.create(requestBody.toString(), mediaType);

        HttpUrl url = HttpUrl.parse(BASE_URL).newBuilder()
                .addQueryParameter("key", apiKey)
                .build();

        Request request = new Request.Builder()
            .url(url)
            .post(body)
            .addHeader("Content-Type", "application/json")
            .build();

        try (Response response = httpClient.newCall(request).execute()) {
            String responseBodyString = response.body() != null ? response.body().string() : "";
            
            if (!response.isSuccessful()) {
                Log.e(TAG, "API request failed: " + response.code() + " - " + responseBodyString);
                throw new IOException("API request failed with code: " + response.code());
            }

            return parseGeminiResponse(responseBodyString);
        }
    }

    private List<String> parseGeminiResponse(String responseJson) {
        List<String> subjects = new ArrayList<>();
        try {
            JsonObject jsonObject = JsonParser.parseString(responseJson).getAsJsonObject();
            
            if (jsonObject.has("candidates") && jsonObject.get("candidates").isJsonArray()) {
                JsonArray candidates = jsonObject.getAsJsonArray("candidates");
                if (!candidates.isEmpty()) {
                    JsonObject candidate = candidates.get(0).getAsJsonObject();
                    
                    if (candidate.has("content") && candidate.get("content").isJsonObject()) {
                        JsonObject content = candidate.getAsJsonObject("content");
                        
                        if (content.has("parts") && content.get("parts").isJsonArray()) {
                            JsonArray parts = content.getAsJsonArray("parts");
                            if (!parts.isEmpty()) {
                                JsonObject partObject = parts.get(0).getAsJsonObject();
                                String text = partObject.get("text").getAsString();
                                
                                // Extract JSON array from the response text, handling potential markdown
                                String sanitizedJson = stripMarkdown(text);
                                JsonElement parsedElement = JsonParser.parseString(sanitizedJson);
                                
                                if (parsedElement.isJsonArray()) {
                                    JsonArray subjectsArray = parsedElement.getAsJsonArray();
                                    for (int i = 0; i < subjectsArray.size(); i++) {
                                        subjects.add(subjectsArray.get(i).getAsString());
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error parsing Gemini response", e);
        }
        return subjects;
    }

    private String stripMarkdown(String text) {
        String sanitized = text != null ? text.trim() : "";
        if (sanitized.startsWith("```")) {
            // Remove opening fence (including optional language identifier)
            sanitized = sanitized.replaceFirst("^```(?:json)?\\s*", "");
            // Remove closing fence
            sanitized = sanitized.replaceFirst("\\s*```$", "");
        }
        return sanitized.trim();
    }

    public static List<String> getFallbackSubjects() {
        List<String> fallback = new ArrayList<>();
        fallback.add("Machine Learning");
        fallback.add("Data Science");
        fallback.add("Web Development");
        fallback.add("Mobile App Development");
        fallback.add("Cloud Computing");
        fallback.add("Artificial Intelligence");
        fallback.add("Cybersecurity");
        fallback.add("DevOps");
        fallback.add("Blockchain");
        fallback.add("IoT");
        fallback.add("Business Analytics");
        fallback.add("Digital Marketing");
        fallback.add("UI/UX Design");
        fallback.add("Product Management");
        fallback.add("Leadership");
        fallback.add("Finance");
        fallback.add("Entrepreneurship");
        fallback.add("Psychology");
        fallback.add("Environmental Science");
        fallback.add("Public Speaking");
        return fallback;
    }
}
