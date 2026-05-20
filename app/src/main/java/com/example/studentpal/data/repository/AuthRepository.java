package com.example.studentpal.data.repository;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import com.example.studentpal.R;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.OAuthProvider;

public final class AuthRepository {

    public static final String EXTRA_EMAIL = "com.example.studentpal.extra.EMAIL";

    public interface AuthCallback {
        void onSuccess(@NonNull FirebaseUser user);

        void onError(@NonNull String message);
    }

    private static AuthRepository instance;
    private final FirebaseAuth firebaseAuth;

    private AuthRepository() {
        firebaseAuth = FirebaseAuth.getInstance();
    }

    public static synchronized AuthRepository getInstance() {
        if (instance == null) {
            instance = new AuthRepository();
        }
        return instance;
    }

    public FirebaseUser getCurrentUser() {
        return firebaseAuth.getCurrentUser();
    }

    public Intent createGoogleSignInIntent(@NonNull Context context) {
        int webClientIdResId = context.getResources().getIdentifier("default_web_client_id", "string", context.getPackageName());
        if (webClientIdResId == 0) {
            return null;
        }

        String webClientId = context.getString(webClientIdResId);
        if (TextUtils.isEmpty(webClientId)) {
            return null;
        }

        GoogleSignInOptions googleSignInOptions = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .build();

        GoogleSignInClient googleSignInClient = GoogleSignIn.getClient(context, googleSignInOptions);
        return googleSignInClient.getSignInIntent();
    }

    public void signInWithEmail(@NonNull String email, @NonNull String password, @NonNull AuthCallback callback) {
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> handleAuthResult(task, callback, "Unable to sign in."));
    }

    public void signUpWithEmail(@NonNull String email, @NonNull String password, @NonNull AuthCallback callback) {
        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> handleAuthResult(task, callback, "Unable to create account."));
    }

    public void authenticateGoogleIntent(@NonNull Intent data, @NonNull AuthCallback callback) {
        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);

        try {
            GoogleSignInAccount account = task.getResult(ApiException.class);
            if (account == null || TextUtils.isEmpty(account.getIdToken())) {
                callback.onError("Google sign-in did not return an ID token.");
                return;
            }

            AuthCredential credential = GoogleAuthProvider.getCredential(account.getIdToken(), null);
            firebaseAuth.signInWithCredential(credential)
                    .addOnCompleteListener(authTask -> handleAuthResult(authTask, callback, "Google sign-in failed."));
        } catch (ApiException exception) {
            callback.onError("Google sign-in failed: " + exception.getStatusCode());
        }
    }

    public void signInWithGithub(@NonNull Activity activity, @NonNull AuthCallback callback) {
        OAuthProvider.Builder provider = OAuthProvider.newBuilder("github.com");
        provider.addCustomParameter("allow_signup", "true");

        Task<AuthResult> pendingResultTask = firebaseAuth.getPendingAuthResult();
        if (pendingResultTask != null) {
            pendingResultTask.addOnCompleteListener(activity, task -> handleAuthResult(task, callback, "GitHub sign-in failed."));
            return;
        }

        firebaseAuth.startActivityForSignInWithProvider(activity, provider.build())
                .addOnCompleteListener(activity, task -> handleAuthResult(task, callback, "GitHub sign-in failed."));
    }

    private void handleAuthResult(@NonNull Task<AuthResult> task, @NonNull AuthCallback callback, @NonNull String fallbackMessage) {
        if (task.isSuccessful()) {
            AuthResult authResult = task.getResult();
            FirebaseUser user = authResult != null ? authResult.getUser() : firebaseAuth.getCurrentUser();
            if (user != null) {
                callback.onSuccess(user);
            } else {
                callback.onError(fallbackMessage);
            }
            return;
        }

        callback.onError(mapException(task.getException(), fallbackMessage));
    }

    @NonNull
    private String mapException(Exception exception, @NonNull String fallbackMessage) {
        if (exception == null || TextUtils.isEmpty(exception.getMessage())) {
            return fallbackMessage;
        }

        if (exception instanceof FirebaseAuthInvalidUserException) {
            return "No account found for that email.";
        }

        if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            return "Invalid email or password.";
        }

        if (exception instanceof FirebaseAuthUserCollisionException) {
            return "An account already exists with that email.";
        }

        if (exception instanceof FirebaseAuthWeakPasswordException) {
            return "Password must contain at least 8 characters.";
        }

        if (exception instanceof FirebaseAuthException) {
            return exception.getMessage();
        }

        return exception.getMessage();
    }
}