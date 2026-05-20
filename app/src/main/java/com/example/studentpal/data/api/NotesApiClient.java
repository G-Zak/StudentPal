package com.example.studentpal.data.api;

import com.example.studentpal.BuildConfig;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class NotesApiClient {
    private static final String BASE_URL = ensureTrailingSlash(BuildConfig.BACKEND_URL);
    private static final Retrofit RETROFIT = new Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build();

    private NotesApiClient() {}

    public static NotesApiService service() {
        return RETROFIT.create(NotesApiService.class);
    }

    private static String ensureTrailingSlash(String baseUrl) {
        if (baseUrl == null || baseUrl.isEmpty()) {
            return "http://10.0.2.2:3000/";
        }
        return baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
    }
}