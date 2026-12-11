package com.example.studentpal;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.UnderlineSpan;
import android.util.Patterns;
import android.view.View;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentpal.data.repository.AuthRepository;
import com.example.studentpal.domain.ViewModel.AuthViewModel;
import com.example.studentpal.presenter.Add_Info;
import com.example.studentpal.presenter.City_Uni_selection;
import com.example.studentpal.presenter.SignUpActivity;
import com.example.studentpal.presenter.activity.MainActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class Login extends AppCompatActivity {

    private static final String PREFS_NAME = "StudentPalPrefs";
    private static final String KEY_REMEMBER_ME = "remember_me";

    // ------- Views -------
    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private CheckBox cbRememberMe;
    private TextView tvForgotPassword, tvRegisterLink;
    private MaterialButton btnSignIn, btnGoogle, btnGitHub, btnDemo;

    // ------- Auth -------
    private AuthViewModel authViewModel;
    private ActivityResultLauncher<Intent> googleLauncher;

    // =====================================================================
    // Lifecycle
    // =====================================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        bindViews();
        setupWindowInsets();
        setupAuthViewModel();
        setupGoogleLauncher();
        setupWatchers();
        setupClickListeners();
        checkAutoLogin();
    }

    // =====================================================================
    // Setup
    // =====================================================================

    private void bindViews() {
        tilEmail      = findViewById(R.id.til_login_email);
        tilPassword   = findViewById(R.id.til_login_password);
        etEmail       = findViewById(R.id.edit_text_name_field);
        etPassword    = findViewById(R.id.password_edit_text);
        cbRememberMe  = findViewById(R.id.cb_remember_me);
        tvForgotPassword = findViewById(R.id.recover_psw);
        tvRegisterLink   = findViewById(R.id.register_here);
        btnSignIn     = findViewById(R.id.btn_continue);
        btnGoogle     = findViewById(R.id.google_login);
        btnGitHub     = findViewById(R.id.gitHub_login);
        btnDemo       = findViewById(R.id.btn_demo);
    }

    private void setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    private void setupAuthViewModel() {
        authViewModel = new AuthViewModel();
    }

    private void setupGoogleLauncher() {
        googleLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                    setLoading(true);
                    authViewModel.authenticateGoogleIntent(result.getData(), new AuthRepository.AuthCallback() {
                        @Override
                        public void onSuccess(@NonNull FirebaseUser user) {
                            // OAuth → skip email verification, check Firestore
                            checkFirestoreAndNavigate(user);
                        }
                        @Override
                        public void onError(@NonNull String message) {
                            setLoading(false);
                            showError(message);
                        }
                    });
                });
    }

    // =====================================================================
    // Auto-login
    // =====================================================================

    private void checkAutoLogin() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean rememberMe = prefs.getBoolean(KEY_REMEMBER_ME, false);
        FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
        if (current != null && rememberMe) {
            checkFirestoreAndNavigate(current);
        }
    }

    // =====================================================================
    // Real-time watchers
    // =====================================================================

    private void setupWatchers() {
        etEmail.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                String email = s.toString().trim();
                if (!TextUtils.isEmpty(email) && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    tilEmail.setError("Enter a valid email address");
                } else {
                    tilEmail.setError(null);
                }
            }
        });

        etPassword.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                if (!TextUtils.isEmpty(s) && s.length() < 6) {
                    tilPassword.setError("Password is too short");
                } else {
                    tilPassword.setError(null);
                }
            }
        });
    }

    // =====================================================================
    // Click listeners
    // =====================================================================

    private void setupClickListeners() {
        btnSignIn.setOnClickListener(v -> loginUser());

        btnDemo.setOnClickListener(v -> startDemoSession());

        tvForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());

        tvRegisterLink.setOnClickListener(v ->
                startActivity(new Intent(Login.this, SignUpActivity.class)));

        btnGoogle.setOnClickListener(v -> {
            Intent intent = authViewModel.createGoogleSignInIntent(this);
            if (intent == null) {
                showError("Google Sign-In is not configured. Add the web client ID and sync Gradle.");
                return;
            }
            googleLauncher.launch(intent);
        });

        btnGitHub.setOnClickListener(v -> {
            setLoading(true);
            authViewModel.signInWithGithub(this, new AuthRepository.AuthCallback() {
                @Override
                public void onSuccess(@NonNull FirebaseUser user) {
                    checkFirestoreAndNavigate(user);
                }
                @Override
                public void onError(@NonNull String message) {
                    setLoading(false);
                    showError(message);
                }
            });
        });
    }

    // =====================================================================
    // Login flow
    // =====================================================================

    private void loginUser() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String pw    = etPassword.getText() != null ? etPassword.getText().toString() : "";

        if (TextUtils.isEmpty(email)) {
            tilEmail.setError("Email is required");
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email address");
            etEmail.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(pw)) {
            tilPassword.setError("Password is required");
            etPassword.requestFocus();
            return;
        }

        setLoading(true);
        authViewModel.loginWithEmail(email, pw, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(@NonNull FirebaseUser user) {
                if (cbRememberMe.isChecked()) {
                    getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                            .edit().putBoolean(KEY_REMEMBER_ME, true).apply();
                }
                // Check email verification
                if (!user.isEmailVerified()) {
                    setLoading(false);
                    showEmailNotVerifiedDialog(user);
                } else {
                    checkFirestoreAndNavigate(user);
                }
            }
            @Override
            public void onError(@NonNull String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    // =====================================================================
    // Demo session
    // =====================================================================

    /**
     * A Firebase anonymous session: a real, temporary user with no account and
     * no stored data, so every screen works without anyone registering first.
     * Needs the Anonymous provider enabled in Firebase Authentication.
     */
    private void startDemoSession() {
        setLoading(true);
        FirebaseAuth.getInstance().signInAnonymously()
                .addOnSuccessListener(result -> {
                    setLoading(false);
                    Intent intent = new Intent(Login.this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    showError("Demo sign-in is unavailable: enable Anonymous sign-in in Firebase Authentication.");
                });
    }

    // =====================================================================
    // Forgot password dialog
    // =====================================================================

    private void showForgotPasswordDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_forgot_password, null);
        TextInputEditText etResetEmail = dialogView.findViewById(R.id.et_reset_email);
        TextInputLayout tilResetEmail  = dialogView.findViewById(R.id.til_reset_email);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        dialogView.findViewById(R.id.btn_reset_cancel).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btn_reset_send).setOnClickListener(v -> {
            String resetEmail = etResetEmail.getText() != null
                    ? etResetEmail.getText().toString().trim() : "";
            if (TextUtils.isEmpty(resetEmail) || !Patterns.EMAIL_ADDRESS.matcher(resetEmail).matches()) {
                tilResetEmail.setError("Enter a valid email address");
                return;
            }
            FirebaseAuth.getInstance().sendPasswordResetEmail(resetEmail)
                    .addOnSuccessListener(unused -> {
                        dialog.dismiss();
                        showError("Reset link sent! Check your inbox.");
                    })
                    .addOnFailureListener(e -> showError("Failed to send reset email: " + e.getMessage()));
        });

        dialog.show();
    }

    // =====================================================================
    // Email not verified dialog
    // =====================================================================

    private void showEmailNotVerifiedDialog(FirebaseUser user) {
        new AlertDialog.Builder(this)
                .setTitle("Email not verified")
                .setMessage("Please verify your email before signing in.")
                .setPositiveButton("Resend email", (d, which) ->
                        user.sendEmailVerification()
                                .addOnSuccessListener(u -> showError("Verification email sent!"))
                                .addOnFailureListener(e -> showError(e.getMessage())))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // =====================================================================
    // Firestore check → navigate
    // =====================================================================

    private void checkFirestoreAndNavigate(FirebaseUser user) {
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    setLoading(false);
                    Intent intent;
                    if (doc.exists() && Boolean.TRUE.equals(doc.getBoolean("onboarding_complete"))) {
                        intent = new Intent(Login.this, MainActivity.class);
                    } else {
                        intent = new Intent(Login.this, Add_Info.class);
                    }
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    // Fallback: check local SharedPreferences
                    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                    String interests = prefs.getString("user_interests", null);
                    Intent intent;
                    if (interests != null && !interests.isEmpty()) {
                        intent = new Intent(Login.this, MainActivity.class);
                    } else {
                        intent = new Intent(Login.this, City_Uni_selection.class);
                    }
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                });
    }

    // =====================================================================
    // Loading state
    // =====================================================================

    private void setLoading(boolean loading) {
        btnSignIn.setEnabled(!loading);
        btnSignIn.setText(loading ? "Signing in…" : "Sign in");
        btnGoogle.setEnabled(!loading);
        btnGitHub.setEnabled(!loading);
        btnDemo.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);
    }

    // =====================================================================
    // Utilities
    // =====================================================================

    private void showError(@NonNull String msg) {
        Snackbar.make(findViewById(R.id.main), msg, Snackbar.LENGTH_LONG).show();
    }

    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
    }
}
