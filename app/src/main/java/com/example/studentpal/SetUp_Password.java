package com.example.studentpal;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentpal.data.repository.AuthRepository;
import com.example.studentpal.domain.ViewModel.AuthViewModel;
import com.example.studentpal.presenter.City_Uni_selection;
import com.google.android.material.snackbar.Snackbar;

public class SetUp_Password extends AppCompatActivity {

    private EditText passwordField;
    private EditText confirmPasswordField;
    private Button continueButton;
    private ProgressBar loadingIndicator;
    private AuthViewModel authViewModel;
    private String email;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_set_up_password);

        passwordField = findViewById(R.id.password_edit_text);
        confirmPasswordField = findViewById(R.id.confirm_password_edit_text);
        continueButton = findViewById(R.id.btn_next_inArea);
        authViewModel = new AuthViewModel();
        email = getIntent().getStringExtra(AuthRepository.EXTRA_EMAIL);

        setupLoadingIndicator();

        if (TextUtils.isEmpty(email)) {
            continueButton.setEnabled(false);
            showError("Email is missing. Please restart sign up.");
        }

        continueButton.setOnClickListener(v -> createAccount());

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void createAccount() {
        String password = passwordField.getText() != null ? passwordField.getText().toString().trim() : "";
        String confirmPassword = confirmPasswordField.getText() != null ? confirmPasswordField.getText().toString().trim() : "";

        if (TextUtils.isEmpty(password)) {
            passwordField.setError("Password is required");
            passwordField.requestFocus();
            showError("Please enter a password.");
            return;
        }

        if (password.length() < 8) {
            passwordField.setError("Password must be at least 8 characters");
            passwordField.requestFocus();
            showError("Password must contain at least 8 characters.");
            return;
        }

        if (!password.equals(confirmPassword)) {
            confirmPasswordField.setError("Passwords do not match");
            confirmPasswordField.requestFocus();
            showError("Passwords do not match.");
            return;
        }

        setLoading(true);
        authViewModel.signUpWithEmail(email, password, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(@androidx.annotation.NonNull com.google.firebase.auth.FirebaseUser user) {
                navigateToCityUniSelection();
            }

            @Override
            public void onError(@androidx.annotation.NonNull String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void setupLoadingIndicator() {
        loadingIndicator = new ProgressBar(this);
        loadingIndicator.setIndeterminate(true);
        loadingIndicator.setVisibility(View.GONE);

        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        layoutParams.gravity = Gravity.CENTER;

        ((ViewGroup) findViewById(android.R.id.content)).addView(loadingIndicator, layoutParams);
    }

    private void setLoading(boolean loading) {
        loadingIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
        continueButton.setEnabled(!loading);
        passwordField.setEnabled(!loading);
        confirmPasswordField.setEnabled(!loading);
    }

    private void showError(String message) {
        Snackbar.make(findViewById(R.id.main), message, Snackbar.LENGTH_LONG).show();
    }

    private void navigateToCityUniSelection() {
        setLoading(false);
        Intent intent = new Intent(this, City_Uni_selection.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}