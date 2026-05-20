package com.example.studentpal.presenter.activity;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ContextThemeWrapper;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.studentpal.BuildConfig;
import com.example.studentpal.R;
import com.example.studentpal.data.api.GeminiApiClient;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class InterestSelectionActivity extends AppCompatActivity {

    public static final String EXTRA_EDIT_MODE = "edit_mode";
    public static final String EXTRA_PRESELECTED_JSON = "preselected_interests_json";

    private ChipGroup chipsContainer;
    private EditText searchInterest;
    private Button continueButton;
    private TextView selectionCounter;
    private ProgressBar loadingProgress;
    private SharedPreferences sharedPreferences;
    private GeminiApiClient geminiClient;
    private Set<String> selectedInterests;
    private List<String> allSubjects;

    private boolean editMode;
    private final Set<String> preselectedFromIntent = new HashSet<>();
    private final Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_StudentPal);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_interest_selection);

        editMode = getIntent().getBooleanExtra(EXTRA_EDIT_MODE, false);
        String preJson = getIntent().getStringExtra(EXTRA_PRESELECTED_JSON);
        if (preJson != null && !preJson.isEmpty()) {
            try {
                Type t = new TypeToken<List<String>>() {}.getType();
                List<String> pre = gson.fromJson(preJson, t);
                if (pre != null) {
                    for (String s : pre) {
                        if (s != null && !s.trim().isEmpty()) preselectedFromIntent.add(s.trim());
                    }
                }
            } catch (Exception ignored) {
            }
        }

        chipsContainer = findViewById(R.id.chipsContainer);
        searchInterest = findViewById(R.id.searchInterest);
        continueButton = findViewById(R.id.continueButton);
        selectionCounter = findViewById(R.id.selectionCounter);
        loadingProgress = findViewById(R.id.loadingProgress);

        sharedPreferences = getSharedPreferences("StudentPalPrefs", MODE_PRIVATE);
        selectedInterests = new HashSet<>();

        String apiKey = BuildConfig.GEMINI_API_KEY;
        if (apiKey == null || apiKey.isEmpty() || apiKey.equals("")) {
            Toast.makeText(this, "API key not configured. Using fallback subjects.", Toast.LENGTH_SHORT).show();
            displaySubjects(GeminiApiClient.getFallbackSubjects());
        } else {
            geminiClient = new GeminiApiClient(apiKey);
            loadingProgress.setVisibility(android.view.View.VISIBLE);
            fetchSubjectsFromGemini();
        }

        setupSearchListener();

        continueButton.setOnClickListener(v -> {
            if (selectedInterests.size() >= 3) {
                if (editMode) {
                    saveInterestsToFirestoreAndPrefs();
                    setResult(Activity.RESULT_OK);
                    finish();
                } else {
                    saveInterestsAndNavigate();
                }
            } else {
                Toast.makeText(this, "Please select at least 3 interests", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void fetchSubjectsFromGemini() {
        new Thread(() -> {
            try {
                String university = sharedPreferences.getString("user_university", "");
                String city = sharedPreferences.getString("user_city", "");

                if (university.isEmpty() || city.isEmpty()) {
                    university = "your university";
                    city = "your city";
                }

                List<String> subjects = geminiClient.fetchSubjectSuggestions(university, city);

                runOnUiThread(() -> {
                    loadingProgress.setVisibility(android.view.View.GONE);
                    if (subjects != null && !subjects.isEmpty()) {
                        displaySubjects(subjects);
                    } else {
                        Toast.makeText(this, "Failed to fetch suggestions. Using fallback subjects.", Toast.LENGTH_SHORT).show();
                        displaySubjects(GeminiApiClient.getFallbackSubjects());
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    loadingProgress.setVisibility(android.view.View.GONE);
                    Toast.makeText(this, "Error fetching subjects: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    displaySubjects(GeminiApiClient.getFallbackSubjects());
                });
            }
        }).start();
    }

    private void displaySubjects(List<String> subjects) {
        allSubjects = new ArrayList<>(subjects);
        chipsContainer.removeAllViews();
        selectedInterests.clear();

        for (String subject : subjects) {
            final String subjectFinal = subject;
            Chip chip = new Chip(chipsContainer.getContext());
            chip.setText(subjectFinal);
            chip.setCheckable(true);
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedInterests.add(subjectFinal);
                } else {
                    selectedInterests.remove(subjectFinal);
                }
                updateSelectionCounter();
            });
            chipsContainer.addView(chip);
            if (matchesPreselected(subjectFinal)) {
                chip.setChecked(true);
            }
        }

        for (String pre : preselectedFromIntent) {
            if (!listContainsIgnoreCase(allSubjects, pre)) {
                addChipForSubject(pre, false);
            }
        }

        updateSelectionCounter();
    }

    private boolean matchesPreselected(String subject) {
        for (String p : preselectedFromIntent) {
            if (p != null && p.equalsIgnoreCase(subject)) return true;
        }
        return false;
    }

    private static boolean listContainsIgnoreCase(List<String> list, String value) {
        for (String s : list) {
            if (s != null && s.equalsIgnoreCase(value)) return true;
        }
        return false;
    }

    private void setupSearchListener() {
        searchInterest.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        searchInterest.setOnEditorActionListener((v, actionId, event) -> {
            String customSubject = searchInterest.getText().toString().trim();
            if (!customSubject.isEmpty() && !containsIgnoreCaseSelected(customSubject)) {
                addChipForSubject(customSubject, true);
                searchInterest.setText("");
            }
            return true;
        });
    }

    private boolean containsIgnoreCaseSelected(String value) {
        for (String s : selectedInterests) {
            if (s != null && s.equalsIgnoreCase(value)) return true;
        }
        return false;
    }

    private void addChipForSubject(String subject, boolean showToast) {
        if (allSubjects != null && !listContainsIgnoreCase(allSubjects, subject)) {
            allSubjects.add(subject);
        }

        Chip chip = new Chip(chipsContainer.getContext());
        chip.setText(subject);
        chip.setCheckable(true);
        chip.setChecked(true);
        chip.setTag(subject);
        chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                selectedInterests.add(subject);
            } else {
                selectedInterests.remove(subject);
            }
            updateSelectionCounter();
        });

        chipsContainer.addView(chip);
        selectedInterests.add(subject);
        updateSelectionCounter();
        if (showToast) {
            Toast.makeText(this, "Subject added: " + subject, Toast.LENGTH_SHORT).show();
        }
    }

    private void updateSelectionCounter() {
        selectionCounter.setText(selectedInterests.size() + " selected");
        continueButton.setEnabled(selectedInterests.size() >= 3);
    }

    private void saveInterestsToFirestoreAndPrefs() {
        List<String> interestList = new ArrayList<>(selectedInterests);
        String json = gson.toJson(interestList);
        sharedPreferences.edit().putString("user_interests", json).apply();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            Map<String, Object> data = new HashMap<>();
            data.put("interests", interestList);
            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(user.getUid())
                    .set(data, SetOptions.merge());
        }
    }

    private void saveInterestsAndNavigate() {
        List<String> interestList = new ArrayList<>(selectedInterests);
        String json = gson.toJson(interestList);
        sharedPreferences.edit().putString("user_interests", json).apply();

        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
