package com.example.studentpal.presenter.activity;

import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.airbnb.lottie.LottieAnimationView;
import com.example.studentpal.R;
import com.example.studentpal.databinding.ActivityCourseDetailBinding;
import com.example.studentpal.domain.CourseModel;
import com.example.studentpal.domain.CourseStepViewItem;
import com.example.studentpal.domain.adapter.CourseStepAdapter;
import com.example.studentpal.domain.adapter.TimelineDecoration;
import com.example.studentpal.domain.model.LearningStep;
import com.example.studentpal.presenter.activity.AvatarManager;
import com.example.studentpal.util.ProgressLogHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CourseDetailActivity extends AppCompatActivity {

    private ActivityCourseDetailBinding binding;
    private CourseModel  courseModel;
    private List<CourseStepViewItem> stepItems = new ArrayList<>();
    private int          pendingStepIndex = -1;
    private List<String> completedStepIds = new ArrayList<>();   // Firestore-backed

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<Intent> quizLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && pendingStepIndex >= 0) {
                    markStepCompleteInFirestore(pendingStepIndex);
                }
            }
    );

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCourseDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        courseModel = getIntent().getParcelableExtra("course_model");
        if (courseModel == null) {
            Toast.makeText(this, "Missing course data", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setupToolbar();
        bindHeader();
        setupStepList();
        loadProgressFromFirestore();
    }

    // ── Toolbar ───────────────────────────────────────────────────────────

    private void setupToolbar() {
        setSupportActionBar(binding.detailToolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        binding.detailToolbar.setNavigationOnClickListener(v -> finish());
    }

    // ── Header ────────────────────────────────────────────────────────────

    private void bindHeader() {
        binding.detailEmoji.setText(courseModel.getEmoji() != null ? courseModel.getEmoji() : "📘");
        binding.detailTitle.setText(courseModel.getTitle());

        String diff = courseModel.getDifficultyLevel() != null
                ? courseModel.getDifficultyLevel() : "BEGINNER";
        binding.detailDifficulty.setText(diff.toUpperCase());

        int color = diffColor(diff);
        binding.headerBg.setBackgroundColor(color);
        binding.collapsingToolbar.setContentScrimColor(color);
        binding.detailDifficulty.setChipBackgroundColor(
                android.content.res.ColorStateList.valueOf(
                        adjustAlpha(color, 0.25f)));

        // Stats
        int weeks = courseModel.getTotalWeeks();
        int total = courseModel.getEffectiveTotalSteps();
        int avgMins = avgMins();
        int totalHrs = Math.round(total * avgMins / 60f);
        binding.detailDuration.setText("📅  " + (weeks > 0 ? weeks + " weeks" : "Self-paced"));
        binding.detailStepsCount.setText("📋  " + total + " steps");
        binding.detailHoursTotal.setText("⏱  ~" + (totalHrs > 0 ? totalHrs + " hrs" : avgMins * total + " min"));

        binding.detailDescription.setText(courseModel.getDescription());

        // RecyclerView
        binding.detailStepRecycler.setLayoutManager(new LinearLayoutManager(this));
        binding.detailStepRecycler.addItemDecoration(new TimelineDecoration());
        binding.detailStepRecycler.setNestedScrollingEnabled(false);
    }

    private int avgMins() {
        List<LearningStep> steps = courseModel.getLearningSteps();
        if (steps == null || steps.isEmpty()) return 20;
        int sum = 0;
        for (LearningStep s : steps) sum += s.getEstimatedMinutes();
        return Math.max(1, sum / steps.size());
    }

    // ── Step list ─────────────────────────────────────────────────────────

    private void setupStepList() {
        reloadSteps(false);
    }

    private void reloadSteps(boolean animateNewUnlock) {
        int prevCurrentIndex = currentStepIndex();
        stepItems = buildStepItems();
        binding.detailStepRecycler.setAdapter(
                new CourseStepAdapter(stepItems, new CourseStepAdapter.OnStepActionListener() {
                    @Override
                    public void onTakeQuiz(com.example.studentpal.domain.CourseStepViewItem item) {
                        openQuiz(item);
                    }

                    @Override
                    public void onMarkKnown(com.example.studentpal.domain.CourseStepViewItem item) {
                        markStepCompleteInFirestore(item.getIndex());
                    }
                }));

        // Progress bar
        int completed = 0;
        for (CourseStepViewItem item : stepItems) { if (item.isCompleted()) completed++; }
        int total = stepItems.size();
        int pct   = total == 0 ? 0 : Math.round((completed * 100f) / total);

        // Animate progress bar
        ObjectAnimator.ofInt(binding.detailProgressBar, "progress", 0, pct)
                .setDuration(500).start();
        binding.detailProgressLabel.setText(pct + "%");

        // All complete?
        if (total > 0 && completed == total) {
            mainHandler.postDelayed(this::showCompletionFlow, 400);
        }
    }

    private List<CourseStepViewItem> buildStepItems() {
        List<CourseStepViewItem> items = new ArrayList<>();
        List<LearningStep> steps = courseModel.getLearningSteps();
        if (steps == null || steps.isEmpty()) {
            // Fallback: build from string list
            List<String> titles = courseModel.getLearningPath();
            steps = CourseModel.buildStepsFromStrings(titles, courseModel.getDifficultyLevel());
        }

        for (int i = 0; i < steps.size(); i++) {
            LearningStep s = steps.get(i);
            String id      = stepId(i);
            boolean done   = completedStepIds.contains(id);
            // All incomplete steps are accessible — no locking
            items.add(new CourseStepViewItem(
                    i, s.getTitle(), s.getDescription(),
                    s.getDifficulty(), s.getEstimatedMinutes(),
                    done, !done, false));
        }
        return items;
    }

    private int currentStepIndex() {
        for (CourseStepViewItem item : stepItems) {
            if (item.isCurrent()) return item.getIndex();
        }
        return -1;
    }

    private String stepId(int index) {
        return String.valueOf(index);
    }

    // ── Quiz ──────────────────────────────────────────────────────────────

    private void openQuiz(CourseStepViewItem item) {
        pendingStepIndex = item.getIndex();
        Intent intent = new Intent(this, QuizActivity.class);
        intent.putExtra("courseTitle", courseModel.getTitle());
        intent.putExtra("stepIndex",   item.getIndex());
        intent.putExtra("stepTitle",   item.getTitle());
        intent.putExtra("stepDifficulty", item.getDifficulty());
        intent.putExtra("courseId", courseDocId());
        quizLauncher.launch(intent);
    }

    // ── Firestore progress ────────────────────────────────────────────────

    private String courseDocId() {
        if (courseModel.getId() != null && !courseModel.getId().isEmpty()) return courseModel.getId();
        return courseModel.getTitle().replaceAll("\\s+", "_").toLowerCase();
    }

    private void loadProgressFromFirestore() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { reloadSteps(false); return; }

        FirebaseFirestore.getInstance()
                .collection("users").document(user.getUid())
                .collection("progress").document(courseDocId())
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Object raw = doc.get("completedSteps");
                        if (raw instanceof List) {
                            completedStepIds.clear();
                            for (Object o : (List<?>) raw) {
                                if (o != null) completedStepIds.add(o.toString());
                            }
                        }
                    }
                    reloadSteps(false);
                })
                .addOnFailureListener(e -> reloadSteps(false));
    }

    private void markStepCompleteInFirestore(int stepIndex) {
        String id = stepId(stepIndex);
        if (completedStepIds.contains(id)) { pendingStepIndex = -1; return; }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            Map<String, Object> data = new HashMap<>();
            data.put("completedSteps", FieldValue.arrayUnion(id));
            FirebaseFirestore.getInstance()
                    .collection("users").document(user.getUid())
                    .collection("progress").document(courseDocId())
                    .set(data, SetOptions.merge())
                    .addOnSuccessListener(v -> {
                        ProgressLogHelper.markActiveToday();
                        completedStepIds.add(id);
                        pendingStepIndex = -1;
                        reloadSteps(true);
                        // Announce step completion
                        int nextStep = stepIndex + 2; // human-readable (1-based)
                        AvatarManager.getInstance().setMood(AvatarManager.Mood.HAPPY);
                        com.example.studentpal.AvatarSpeechManager.speak(CourseDetailActivity.this,
                                "Step " + (stepIndex + 1) + " complete! Keep going.");
                    })
                    .addOnFailureListener(e -> {
                        ProgressLogHelper.markActiveToday();
                        // Still update locally
                        completedStepIds.add(id);
                        pendingStepIndex = -1;
                        reloadSteps(true);
                    });
        } else {
            completedStepIds.add(id);
            pendingStepIndex = -1;
            reloadSteps(true);
        }
    }

    // ── Completion ────────────────────────────────────────────────────────

    private void showCompletionFlow() {
        // Lottie confetti
        binding.confettiView.setVisibility(View.VISIBLE);
        binding.confettiView.playAnimation();

        // Mark course complete in Firestore
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            Map<String, Object> data = new HashMap<>();
            data.put("completedCourses", FieldValue.arrayUnion(courseDocId()));
            FirebaseFirestore.getInstance()
                    .collection("users").document(user.getUid())
                    .set(data, SetOptions.merge());
        }

        // Dialog
        mainHandler.postDelayed(() -> {
            View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_course_completed, null, false);
            LottieAnimationView anim = dialogView.findViewById(R.id.congratsAnimationView);
            if (anim != null) { anim.setAnimation(R.raw.student_animation); anim.playAnimation(); }

            new AlertDialog.Builder(this)
                    .setView(dialogView)
                    .setCancelable(true)
                    .setPositiveButton("Awesome 🎉", (d, w) -> d.dismiss())
                    .show();
        }, 1200);
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private int diffColor(String diff) {
        String d = diff != null ? diff.toUpperCase() : "";
        switch (d) {
            case "INTERMEDIATE": return Color.parseColor("#1A63C2");
            case "ADVANCED":     return Color.parseColor("#FF8F00");
            case "EXPERT":       return Color.parseColor("#E53935");
            default:             return Color.parseColor("#009688");
        }
    }

    private int adjustAlpha(int color, float factor) {
        int alpha = Math.round(Color.alpha(color) * factor);
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }
}
