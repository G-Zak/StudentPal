package com.example.studentpal.presenter;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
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

import com.example.studentpal.R;
import com.example.studentpal.data.repository.AuthRepository;
import com.example.studentpal.domain.ViewModel.AuthViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class SignUpActivity extends AppCompatActivity {

    // ------- Views -------
    private TextInputLayout tilFullName, tilEmail, tilPassword, tilConfirmPassword;
    private TextInputEditText etFullName, etEmail, etPassword, etConfirmPassword;
    private View strengthSeg1, strengthSeg2, strengthSeg3, strengthSeg4;
    private View strengthBarContainer;
    private TextView tvStrengthLabel, tvTerms, tvSignInLink;
    private CheckBox cbTerms;
    private MaterialButton btnCreateAccount, btnGoogle, btnGitHub;

    // ------- State -------
    private boolean nameOk, emailOk, passwordOk, confirmOk;
    private int currentStrength = 0;

    // ------- Firebase / Auth -------
    private AuthViewModel authViewModel;
    private ActivityResultLauncher<Intent> googleLauncher;

    // ------- Color caches -------
    private int colorPrimary, colorError, colorInactive,
            colorRed, colorOrange, colorYellow, colorGreen;

    // =====================================================================
    // Lifecycle
    // =====================================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sign_up);

        cacheColors();
        bindViews();
        setupWindowInsets();
        setupAuthViewModel();
        setupGoogleLauncher();
        setupWatchers();
        setupTermsText();
        setupClickListeners();
        updateCreateButton();
    }

    // =====================================================================
    // Setup helpers
    // =====================================================================

    private void cacheColors() {
        colorPrimary  = ContextCompat.getColor(this, R.color.colorPrimaryNew);
        colorError    = ContextCompat.getColor(this, R.color.auth_error);
        colorInactive = ContextCompat.getColor(this, R.color.strength_inactive);
        colorRed      = ContextCompat.getColor(this, R.color.strength_red);
        colorOrange   = ContextCompat.getColor(this, R.color.strength_orange);
        colorYellow   = ContextCompat.getColor(this, R.color.strength_yellow);
        colorGreen    = ContextCompat.getColor(this, R.color.strength_green);
    }

    private void bindViews() {
        tilFullName        = findViewById(R.id.til_full_name);
        tilEmail           = findViewById(R.id.til_email);
        tilPassword        = findViewById(R.id.til_password);
        tilConfirmPassword = findViewById(R.id.til_confirm_password);

        etFullName        = findViewById(R.id.et_full_name);
        etEmail           = findViewById(R.id.et_email);
        etPassword        = findViewById(R.id.et_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);

        strengthBarContainer = findViewById(R.id.strength_bar_container);
        strengthSeg1 = findViewById(R.id.strength_seg_1);
        strengthSeg2 = findViewById(R.id.strength_seg_2);
        strengthSeg3 = findViewById(R.id.strength_seg_3);
        strengthSeg4 = findViewById(R.id.strength_seg_4);
        tvStrengthLabel = findViewById(R.id.tv_strength_label);

        cbTerms          = findViewById(R.id.cb_terms);
        tvTerms          = findViewById(R.id.tv_terms);
        tvSignInLink     = findViewById(R.id.tv_sign_in_link);
        btnCreateAccount = findViewById(R.id.btn_create_account);
        btnGoogle        = findViewById(R.id.btn_google);
        btnGitHub        = findViewById(R.id.btn_github);
    }

    private void setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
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
                            checkFirestoreAndNavigate(user, true);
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
    // TextWatchers for real-time validation
    // =====================================================================

    private void setupWatchers() {
        // Full name
        etFullName.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                validateFullName(s.toString().trim());
                updateCreateButton();
            }
        });

        // Email
        etEmail.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                validateEmail(s.toString().trim());
                updateCreateButton();
            }
        });

        // Password
        etPassword.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                String pw = s.toString();
                currentStrength = computeStrength(pw);
                updateStrengthBar(currentStrength, pw.isEmpty());
                validatePassword(pw);
                // Re-validate confirm too if user already typed it
                String confirm = etConfirmPassword.getText() != null
                        ? etConfirmPassword.getText().toString() : "";
                if (!confirm.isEmpty()) validateConfirmPassword(confirm, pw);
                updateCreateButton();
            }
        });

        // Confirm password
        etConfirmPassword.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                String pw = etPassword.getText() != null ? etPassword.getText().toString() : "";
                validateConfirmPassword(s.toString(), pw);
                updateCreateButton();
            }
        });

        // Terms checkbox
        cbTerms.setOnCheckedChangeListener((button, isChecked) -> updateCreateButton());
    }

    // =====================================================================
    // Individual validators
    // =====================================================================

    private void validateFullName(String name) {
        if (TextUtils.isEmpty(name)) {
            tilFullName.setError("Full name is required");
            nameOk = false;
        } else if (name.length() < 2) {
            tilFullName.setError("Name must be at least 2 characters");
            nameOk = false;
        } else {
            tilFullName.setError(null);
            nameOk = true;
        }
    }

    private void validateEmail(String email) {
        if (TextUtils.isEmpty(email)) {
            tilEmail.setError("Email is required");
            emailOk = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email address");
            emailOk = false;
        } else {
            tilEmail.setError(null);
            emailOk = true;
        }
    }

    private void validatePassword(String pw) {
        if (TextUtils.isEmpty(pw)) {
            tilPassword.setError("Password is required");
            passwordOk = false;
        } else if (currentStrength < 1) {
            tilPassword.setError("Password is too weak");
            passwordOk = false;
        } else {
            tilPassword.setError(null);
            passwordOk = true;
        }
    }

    private void validateConfirmPassword(String confirm, String pw) {
        if (TextUtils.isEmpty(confirm)) {
            tilConfirmPassword.setError(null);
            confirmOk = false;
        } else if (!confirm.equals(pw)) {
            tilConfirmPassword.setError("Passwords do not match");
            confirmOk = false;
        } else {
            tilConfirmPassword.setError(null);
            confirmOk = true;
        }
    }

    // =====================================================================
    // Password strength computation
    // =====================================================================

    /**
     * Returns 0–4 based on how many rules the password satisfies:
     * 1. length >= 8
     * 2. contains a digit
     * 3. contains an uppercase letter
     * 4. contains a special character
     */
    private int computeStrength(String pw) {
        if (pw.isEmpty()) return 0;
        int score = 0;
        if (pw.length() >= 8) score++;
        if (pw.matches(".*\\d.*")) score++;
        if (pw.matches(".*[A-Z].*")) score++;
        if (pw.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) score++;
        return score;
    }

    private void updateStrengthBar(int strength, boolean hidden) {
        if (hidden) {
            strengthBarContainer.setVisibility(View.INVISIBLE);
            tvStrengthLabel.setVisibility(View.GONE);
            return;
        }

        strengthBarContainer.setVisibility(View.VISIBLE);
        tvStrengthLabel.setVisibility(View.VISIBLE);

        // Determine the active color
        int activeColor;
        String label;
        switch (strength) {
            case 1: activeColor = colorRed;    label = "Weak";      break;
            case 2: activeColor = colorOrange; label = "Fair";      break;
            case 3: activeColor = colorYellow; label = "Good";      break;
            case 4: activeColor = colorGreen;  label = "Strong";    break;
            default: activeColor = colorInactive; label = "";       break;
        }

        View[] segs = {strengthSeg1, strengthSeg2, strengthSeg3, strengthSeg4};
        for (int i = 0; i < segs.length; i++) {
            segs[i].setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(i < strength ? activeColor : colorInactive));
        }
        tvStrengthLabel.setText(label);
        tvStrengthLabel.setTextColor(activeColor);
    }

    // =====================================================================
    // Terms spannable text (Terms + Privacy Policy clickable spans)
    // =====================================================================

    private void setupTermsText() {
        String full = "I agree to the Terms of Service and Privacy Policy";
        SpannableString ss = new SpannableString(full);

        // "Terms of Service" span
        int termsStart = full.indexOf("Terms of Service");
        int termsEnd   = termsStart + "Terms of Service".length();
        ss.setSpan(buildClickableSpan("terms"), termsStart, termsEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ss.setSpan(new ForegroundColorSpan(colorPrimary), termsStart, termsEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        // "Privacy Policy" span
        int privacyStart = full.indexOf("Privacy Policy");
        int privacyEnd   = privacyStart + "Privacy Policy".length();
        ss.setSpan(buildClickableSpan("privacy"), privacyStart, privacyEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ss.setSpan(new ForegroundColorSpan(colorPrimary), privacyStart, privacyEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        tvTerms.setText(ss);
        tvTerms.setMovementMethod(LinkMovementMethod.getInstance());
        tvTerms.setHighlightColor(Color.TRANSPARENT);
    }

    private ClickableSpan buildClickableSpan(String type) {
        return new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                showTermsBottomSheet(type);
            }
            @Override
            public void updateDrawState(@NonNull android.text.TextPaint ds) {
                ds.setUnderlineText(true);
            }
        };
    }

    private void showTermsBottomSheet(String type) {
        BottomSheetDialog dialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        View view = getLayoutInflater().inflate(R.layout.bottom_sheet_terms, null);
        TextView title = view.findViewById(R.id.bs_terms_title);
        title.setText("privacy".equals(type) ? "Privacy Policy" : "Terms of Service");
        view.findViewById(R.id.bs_terms_close).setOnClickListener(v -> dialog.dismiss());
        dialog.setContentView(view);
        dialog.show();
    }

    // =====================================================================
    // Button enable/disable logic
    // =====================================================================

    private void updateCreateButton() {
        boolean allValid = nameOk && emailOk && passwordOk && confirmOk && cbTerms.isChecked();
        btnCreateAccount.setEnabled(allValid);
        btnCreateAccount.setAlpha(allValid ? 1f : 0.55f);
    }

    // =====================================================================
    // Click listeners
    // =====================================================================

    private void setupClickListeners() {
        // Create account
        btnCreateAccount.setOnClickListener(v -> attemptSignUp());

        // Google
        btnGoogle.setOnClickListener(v -> {
            Intent intent = authViewModel.createGoogleSignInIntent(this);
            if (intent == null) {
                showError("Google Sign-In is not configured. Add the web client ID and sync Gradle.");
                return;
            }
            googleLauncher.launch(intent);
        });

        // GitHub (uses Firebase OAuthProvider under the hood via AuthRepository)
        btnGitHub.setOnClickListener(v -> {
            setLoading(true);
            authViewModel.signInWithGithub(this, new AuthRepository.AuthCallback() {
                @Override
                public void onSuccess(@NonNull FirebaseUser user) {
                    checkFirestoreAndNavigate(user, true);
                }
                @Override
                public void onError(@NonNull String message) {
                    setLoading(false);
                    showError(message);
                }
            });
        });

        // Sign in link
        tvSignInLink.setOnClickListener(v -> finish());
    }

    // =====================================================================
    // Sign-up flow
    // =====================================================================

    private void attemptSignUp() {
        String name    = text(etFullName);
        String email   = text(etEmail);
        String pw      = text(etPassword);
        String confirm = text(etConfirmPassword);

        // Final guard (button should already be disabled if invalid)
        validateFullName(name);
        validateEmail(email);
        validatePassword(pw);
        validateConfirmPassword(confirm, pw);
        if (!nameOk || !emailOk || !passwordOk || !confirmOk) return;

        setLoading(true);
        authViewModel.signUpWithEmail(email, pw, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(@NonNull FirebaseUser user) {
                // Send verification email
                user.sendEmailVerification()
                        .addOnCompleteListener(task -> {
                            setLoading(false);
                            showEmailVerificationSheet(user);
                        });
            }
            @Override
            public void onError(@NonNull String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void showEmailVerificationSheet(FirebaseUser user) {
        BottomSheetDialog dialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        View view = getLayoutInflater().inflate(R.layout.bottom_sheet_email_sent, null);
        dialog.setCancelable(false);

        view.findViewById(R.id.bs_btn_continue).setOnClickListener(v -> {
            dialog.dismiss();
            navigateToAddInfo();
        });
        view.findViewById(R.id.bs_btn_resend).setOnClickListener(v -> {
            user.sendEmailVerification();
            showError("Verification email resent.");
        });

        dialog.setContentView(view);
        dialog.show();
    }

    // =====================================================================
    // Firestore check + navigation
    // =====================================================================

    /**
     * Used after OAuth sign-in: checks if Firestore user doc exists.
     * If yes → MainActivity, if no → Add_Info.
     */
    private void checkFirestoreAndNavigate(FirebaseUser user, boolean fromOAuth) {
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    setLoading(false);
                    Intent intent;
                    if (doc.exists()) {
                        intent = new Intent(this, com.example.studentpal.presenter.activity.MainActivity.class);
                    } else {
                        intent = new Intent(this, Add_Info.class);
                    }
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    // Fall back to Add_Info on Firestore failure
                    navigateToAddInfo();
                });
    }

    private void navigateToAddInfo() {
        Intent intent = new Intent(this, Add_Info.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // =====================================================================
    // Loading state
    // =====================================================================

    private void setLoading(boolean loading) {
        btnCreateAccount.setEnabled(!loading && nameOk && emailOk && passwordOk && confirmOk && cbTerms.isChecked());
        btnCreateAccount.setText(loading ? "Creating account…" : "Create account");
        btnGoogle.setEnabled(!loading);
        btnGitHub.setEnabled(!loading);
        etFullName.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);
        etConfirmPassword.setEnabled(!loading);
        cbTerms.setEnabled(!loading);
    }

    // =====================================================================
    // Utilities
    // =====================================================================

    private void showError(String msg) {
        Snackbar.make(findViewById(R.id.main), msg, Snackbar.LENGTH_LONG).show();
    }

    private String text(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }

    // Simple no-op TextWatcher base class
    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
    }
}