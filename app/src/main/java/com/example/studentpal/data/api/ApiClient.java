package com.example.studentpal.data.api;

import com.example.studentpal.BuildConfig;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {
    private static OkHttpClient CLIENT;

    private static OkHttpClient buildClient() {
        return new OkHttpClient.Builder()
                .addInterceptor(new Interceptor() {
                    @Override
                    public Response intercept(Chain chain) throws IOException {
                        String token = null;
                        try {
                            token = Tasks.await(FirebaseAuth.getInstance().getCurrentUser().getIdToken(false)).getToken();
                        } catch (Exception ignored) {}

                        Request.Builder rb = chain.request().newBuilder();
                        if (token != null) rb.addHeader("Authorization", "Bearer " + token);
                        return chain.proceed(rb.build());
                    }
                })
                .build();
    }

    private static Retrofit buildRetrofit() {
        if (CLIENT == null) CLIENT = buildClient();
        String base = BuildConfig.BACKEND_URL != null && !BuildConfig.BACKEND_URL.isEmpty() ? BuildConfig.BACKEND_URL : "http://10.0.2.2:3000/";
        if (!base.endsWith("/")) base = base + "/";
        return new Retrofit.Builder()
                .baseUrl(base)
                .client(CLIENT)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }

    public static MapsApiService mapsService() {
        return buildRetrofit().create(MapsApiService.class);
    }
}
