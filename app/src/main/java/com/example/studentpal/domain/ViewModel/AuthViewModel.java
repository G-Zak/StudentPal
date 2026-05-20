package com.example.studentpal.domain.ViewModel;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;

import com.example.studentpal.data.repository.AuthRepository;

public class AuthViewModel extends ViewModel {

    private final AuthRepository authRepository = AuthRepository.getInstance();

    public Intent createGoogleSignInIntent(@NonNull Context context) {
        return authRepository.createGoogleSignInIntent(context);
    }

    public void loginWithEmail(@NonNull String email, @NonNull String password, @NonNull AuthRepository.AuthCallback callback) {
        authRepository.signInWithEmail(email, password, callback);
    }

    public void signUpWithEmail(@NonNull String email, @NonNull String password, @NonNull AuthRepository.AuthCallback callback) {
        authRepository.signUpWithEmail(email, password, callback);
    }

    public void authenticateGoogleIntent(@NonNull Intent data, @NonNull AuthRepository.AuthCallback callback) {
        authRepository.authenticateGoogleIntent(data, callback);
    }

    public void signInWithGithub(@NonNull Activity activity, @NonNull AuthRepository.AuthCallback callback) {
        authRepository.signInWithGithub(activity, callback);
    }
}