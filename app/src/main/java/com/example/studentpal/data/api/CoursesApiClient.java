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

public final class CoursesApiClient {
    private static final Retrofit RETROFIT = new Retrofit.Builder()
            .baseUrl(baseUrl())
            .client(client())
            .addConverterFactory(GsonConverterFactory.create())
            .build();

    private CoursesApiClient() {}

    public static CoursesApiService service() {
        return RETROFIT.create(CoursesApiService.class);
    }

    private static String baseUrl() {
        String base = BuildConfig.BACKEND_URL != null && !BuildConfig.BACKEND_URL.isEmpty()
                ? BuildConfig.BACKEND_URL
                : "http://10.0.2.2:3000";
        return base.endsWith("/") ? base : base + "/";
    }

    private static OkHttpClient client() {
        return new OkHttpClient.Builder()
                .addInterceptor(new Interceptor() {
                    @Override
                    public Response intercept(Chain chain) throws IOException {
                        Request request = chain.request();
                        try {
                            if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                                String token = Tasks.await(FirebaseAuth.getInstance().getCurrentUser().getIdToken(false)).getToken();
                                if (token != null && !token.isEmpty()) {
                                    request = request.newBuilder()
                                            .addHeader("Authorization", "Bearer " + token)
                                            .build();
                                }
                            }
                        } catch (Exception ignored) {
                        }
                        return chain.proceed(request);
                    }
                })
                .build();
    }
}
