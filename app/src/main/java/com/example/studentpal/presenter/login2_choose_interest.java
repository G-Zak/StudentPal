package com.example.studentpal.presenter;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentpal.BuildConfig;
import com.example.studentpal.R;
import com.example.studentpal.data.api.GeminiApiClient;
import com.example.studentpal.presenter.activity.MainActivity;
import com.google.android.flexbox.FlexboxLayout;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class login2_choose_interest extends AppCompatActivity {

    private static final String PREFS        = "StudentPalPrefs";
    private static final int    MIN_SELECTED = 3;
    private static final int    MAX_SELECTED = 8;

    // ─── Views ───────────────────────────────────────────────────────────
    private TextView      tvSubtitle, tvCounter;
    private FlexboxLayout flexboxChips;
    private MaterialButton btnGetStarted;
    private TextInputEditText etSearch;
    private LinearLayout  aiLoadingBar;

    // ─── State ───────────────────────────────────────────────────────────
    private final Set<String>  selected     = new HashSet<>();
    private final List<String> allChips     = new ArrayList<>();   // full deduplicated list
    private final List<String> visibleChips = new ArrayList<>();   // after search filter

    // ─── Context data ─────────────────────────────────────────────────────
    private String fieldOfStudy = "";
    private String university   = "";
    private String city         = "";

    // ─── 20 hardcoded fallback topics shown immediately ───────────────────
    private static final List<String> FALLBACKS = Arrays.asList(
            "Java", "Python", "Data Science", "UX Design", "Mathematics",
            "English", "Marketing", "Physics", "Machine Learning", "Statistics",
            "Public Speaking", "Critical Thinking", "Project Management",
            "Digital Marketing", "Financial Literacy", "Entrepreneurship",
            "Research Methods", "Leadership", "Communication Skills", "SQL"
    );

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler         mainHandler = new Handler(Looper.getMainLooper());
    private final Gson            gson = new Gson();

    // ─────────────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login2_choose_interest);

        bindViews();
        setupWindowInsets();
        readContext();
        setupSubtitle();
        populateFallbacks();
        setupSearch();
        setupGetStarted();
        fetchAiChips();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    // ─── Setup ────────────────────────────────────────────────────────────

    private void bindViews() {
        tvSubtitle    = findViewById(R.id.sub_title);
        tvCounter     = findViewById(R.id.tv_counter);
        flexboxChips  = findViewById(R.id.flexbox_chips);
        btnGetStarted = findViewById(R.id.btn_next_inArea);
        etSearch      = findViewById(R.id.et_search);
        aiLoadingBar  = findViewById(R.id.ai_loading_bar);
    }

    private void setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    private void readContext() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        fieldOfStudy = prefs.getString("user_field",      "");
        university   = prefs.getString("user_university", "");
        city         = prefs.getString("user_city",       "");
    }

    private void setupSubtitle() {
        String sub;
        if (!fieldOfStudy.isEmpty() && !university.isEmpty()) {
            sub = "Courses for " + fieldOfStudy + " students at " + university;
        } else if (!fieldOfStudy.isEmpty()) {
            sub = "Courses for " + fieldOfStudy + " students";
        } else {
            sub = "Select topics you want to master";
        }
        tvSubtitle.setText(sub);
    }

    // ─── Fallback chips ───────────────────────────────────────────────────

    private void populateFallbacks() {
        allChips.clear();
        allChips.addAll(FALLBACKS);
        rebuildChipViews(allChips);
    }

    // ─── AI fetch ─────────────────────────────────────────────────────────

    private void fetchAiChips() {
        if (university.isEmpty() && city.isEmpty() && fieldOfStudy.isEmpty()) {
            aiLoadingBar.setVisibility(View.GONE);
            return;
        }
        aiLoadingBar.setVisibility(View.VISIBLE);

        executor.execute(() -> {
            try {
                GeminiApiClient client = new GeminiApiClient(BuildConfig.GEMINI_API_KEY);
                List<String> aiResults = client.fetchSubjectSuggestionsForStudent(
                        fieldOfStudy, university, city);

                mainHandler.post(() -> {
                    aiLoadingBar.setVisibility(View.GONE);
                    mergeAndRebuild(aiResults);
                });
            } catch (Exception e) {
                mainHandler.post(() -> aiLoadingBar.setVisibility(View.GONE));
            }
        });
    }

    /**
     * Merge AI results with fallbacks:
     * – Add all AI results first (up to 24)
     * – Keep 5 most relevant fallbacks
     * – Deduplicate (case-insensitive)
     */
    private void mergeAndRebuild(List<String> aiResults) {
        Set<String> seen = new HashSet<>();
        List<String> merged = new ArrayList<>();

        // AI results first
        for (String s : aiResults) {
            String trimmed = s.trim();
            if (!trimmed.isEmpty() && seen.add(trimmed.toLowerCase())) {
                merged.add(trimmed);
            }
        }

        // Keep 5 fallbacks not already covered
        int kept = 0;
        for (String f : FALLBACKS) {
            if (kept >= 5) break;
            if (seen.add(f.toLowerCase())) {
                merged.add(f);
                kept++;
            }
        }

        // Preserve already-selected items
        allChips.clear();
        allChips.addAll(merged);

        // Re-add any selected chips that might be missing from the new list
        for (String s : selected) {
            if (!seen.contains(s.toLowerCase())) {
                allChips.add(0, s);
            }
        }

        rebuildChipViews(allChips);
    }

    // ─── Chip rendering ───────────────────────────────────────────────────

    private void rebuildChipViews(List<String> topics) {
        applyFilter(etSearch.getText() != null ? etSearch.getText().toString().trim() : "");
    }

    private void applyFilter(String query) {
        visibleChips.clear();
        for (String topic : allChips) {
            if (query.isEmpty() || topic.toLowerCase().contains(query.toLowerCase())) {
                visibleChips.add(topic);
            }
        }
        renderChips();
    }

    private void renderChips() {
        flexboxChips.removeAllViews();
        for (String topic : visibleChips) {
            flexboxChips.addView(createChip(topic));
        }
    }

    private Chip createChip(String label) {
        Chip chip = new Chip(this);
        chip.setText(label);
        chip.setCheckable(true);
        chip.setChecked(selected.contains(label));
        chip.setChipBackgroundColorResource(selected.contains(label)
                ? R.color.colorPrimaryNew : R.color.auth_surface);
        chip.setTextColor(ContextCompat.getColor(this,
                selected.contains(label) ? R.color.white : R.color.auth_body));
        chip.setChipStrokeColorResource(R.color.auth_input_stroke);
        chip.setChipStrokeWidth(1.5f);
        chip.setCheckedIconVisible(true);
        chip.setCheckedIconTintResource(R.color.white);

        FlexboxLayout.LayoutParams lp = new FlexboxLayout.LayoutParams(
                FlexboxLayout.LayoutParams.WRAP_CONTENT,
                FlexboxLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 12, 12);
        chip.setLayoutParams(lp);

        chip.setOnClickListener(v -> toggleChip(chip, label));
        return chip;
    }

    private void toggleChip(Chip chip, String label) {
        if (selected.contains(label)) {
            selected.remove(label);
            chip.setChipBackgroundColorResource(R.color.auth_surface);
            chip.setTextColor(ContextCompat.getColor(this, R.color.auth_body));
            chip.setChecked(false);
        } else {
            if (selected.size() >= MAX_SELECTED) {
                Snackbar.make(findViewById(R.id.main),
                        "You can select up to " + MAX_SELECTED + " topics.",
                        Snackbar.LENGTH_SHORT).show();
                chip.setChecked(false);
                return;
            }
            selected.add(label);
            chip.setChipBackgroundColorResource(R.color.colorPrimaryNew);
            chip.setTextColor(ContextCompat.getColor(this, R.color.white));
            chip.setChecked(true);
        }
        updateCounter();
    }

    // ─── Counter + button ─────────────────────────────────────────────────

    private void updateCounter() {
        int count = selected.size();
        tvCounter.setText(count + " / " + MAX_SELECTED + " selected  (min " + MIN_SELECTED + ")");
        boolean canProceed = count >= MIN_SELECTED;
        btnGetStarted.setEnabled(canProceed);
        btnGetStarted.setAlpha(canProceed ? 1f : 0.55f);
        tvCounter.setTextColor(ContextCompat.getColor(this,
                count >= MIN_SELECTED ? R.color.strength_green : R.color.auth_hint));
    }

    // ─── Search ───────────────────────────────────────────────────────────

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                applyFilter(s.toString().trim());
            }
        });
    }

    // ─── Get Started ──────────────────────────────────────────────────────

    private void setupGetStarted() {
        btnGetStarted.setEnabled(false);
        btnGetStarted.setAlpha(0.55f);
        btnGetStarted.setOnClickListener(v -> handleGetStarted());
    }

    private void handleGetStarted() {
        if (selected.size() < MIN_SELECTED) {
            Snackbar.make(findViewById(R.id.main),
                    "Please select at least " + MIN_SELECTED + " topics.",
                    Snackbar.LENGTH_SHORT).show();
            return;
        }

        List<String> interestList = new ArrayList<>(selected);
        String json = gson.toJson(interestList);

        // SharedPreferences
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString("user_interests", json)
                .apply();

        // Firestore
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            Map<String, Object> data = new HashMap<>();
            data.put("interests", interestList);
            data.put("onboarding_complete", true);
            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(user.getUid())
                    .set(data, SetOptions.merge())
                    .addOnSuccessListener(u -> navigateToMain())
                    .addOnFailureListener(e -> navigateToMain());
        } else {
            navigateToMain();
        }
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}