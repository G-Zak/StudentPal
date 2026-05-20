package com.example.studentpal.presenter.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.studentpal.R;
import com.example.studentpal.data.api.GeminiService;
import com.example.studentpal.databinding.FragmentHomeBinding;
import com.example.studentpal.domain.CourseModel;
import com.example.studentpal.domain.adapter.OngoingAdapter;
import com.example.studentpal.presenter.activity.AvatarManager;
import com.example.studentpal.presenter.activity.CourseDetailActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class Home_Fragment extends Fragment {

    private static final String PREFS_NAME = "StudentPalPrefs";

    private FragmentHomeBinding binding;
    private SharedPreferences   sharedPreferences;
    private GeminiService       geminiService;
    private OngoingAdapter      adapter;
    private final Handler       mainHandler = new Handler(Looper.getMainLooper());
    private final Gson          gson = new Gson();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sharedPreferences = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        geminiService     = GeminiService.getInstance(requireContext());

        // RecyclerView setup
        adapter = new OngoingAdapter(new ArrayList<>(), new OngoingAdapter.OnCourseClickListener() {
            @Override public void onCourseClick(CourseModel m) { openDetail(m); }
            @Override public void onStartClick(CourseModel m)  { openDetail(m); }
        });
        binding.viewYourCourses.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.viewYourCourses.setAdapter(adapter);
        binding.viewYourCourses.setNestedScrollingEnabled(false);

        // Greeting
        setupGreeting();

        // Refresh button
        binding.refreshSuggestionsButton.setOnClickListener(v -> {
            geminiService.clearCacheForInterests(loadInterestsFromPrefs());
            loadCourses();
        });

        // Welcome back speech after 2+ day absence
        long lastOpen = sharedPreferences.getLong("last_home_open_ms", 0L);
        long nowMs    = System.currentTimeMillis();
        long dayMs    = 24L * 60L * 60L * 1000L;
        if (lastOpen > 0 && (nowMs - lastOpen) >= 2 * dayMs) {
            mainHandler.postDelayed(() -> {
                if (!isAdded()) return;
                com.example.studentpal.AvatarSpeechManager.speak(requireContext(),
                        "Welcome back! Ready to study today?");
                AvatarManager.getInstance().setMood(AvatarManager.Mood.HAPPY);
            }, 1500);
        }
        sharedPreferences.edit().putLong("last_home_open_ms", nowMs).apply();

        showSkeleton();
        loadCourses();
    }

    // ── Greeting ──────────────────────────────────────────────────────────

    private void setupGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting = hour < 12 ? "Good morning 👋" :
                hour < 18 ? "Good afternoon 👋" : "Good evening 👋";
        binding.tvGreeting.setText(greeting);

        // Try to get user name from Firestore
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            String displayName = user.getDisplayName();
            if (displayName != null && !displayName.isEmpty()) {
                binding.tvUserName.setText(displayName);
            } else {
                FirebaseFirestore.getInstance()
                        .collection("users").document(user.getUid())
                        .get()
                        .addOnSuccessListener(doc -> {
                            if (!isAdded()) return;
                            String name = doc.getString("fullName");
                            if (name == null) name = doc.getString("name");
                            if (name != null && !name.isEmpty())
                                binding.tvUserName.setText(name);
                        });
            }
        }
    }

    // ── Load courses ──────────────────────────────────────────────────────

    private void loadCourses() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            // Not logged in — use SharedPrefs interests only
            loadCoursesFromGemini(loadInterestsFromPrefs(), new ArrayList<>());
            return;
        }

        // 1. Fetch user doc to get interests from Firestore
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (!isAdded()) return;
                    List<String> interests = getInterestsFromDoc(doc);
                    if (interests.isEmpty()) interests = loadInterestsFromPrefs();

                    // 2. Load per-course progress, then generate courses
                    final List<String> finalInterests = interests;
                    loadCoursesFromGemini(finalInterests, new ArrayList<>());
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    loadCoursesFromGemini(loadInterestsFromPrefs(), new ArrayList<>());
                });
    }

    @SuppressWarnings("unchecked")
    private List<String> getInterestsFromDoc(DocumentSnapshot doc) {
        if (!doc.exists()) return new ArrayList<>();
        Object raw = doc.get("interests");
        if (raw instanceof List) {
            List<?> list = (List<?>) raw;
            List<String> result = new ArrayList<>();
            for (Object o : list) if (o instanceof String) result.add((String) o);
            return result;
        }
        return new ArrayList<>();
    }

    private void loadCoursesFromGemini(List<String> interests, List<CourseModel> existing) {
        if (interests.isEmpty()) {
            hideSkeleton();
            if (existing.isEmpty()) {
                // Show mock courses as suggestions
                renderCourses(com.example.studentpal.data.MockCourses.getAll());
            } else {
                renderCourses(existing);
            }
            return;
        }

        geminiService.generateCourses(interests, new GeminiService.Callback() {
            @Override
            public void onSuccess(List<CourseModel> courses) {
                mainHandler.post(() -> {
                    if (!isAdded()) return;
                    hideSkeleton();
                    List<CourseModel> merged = new ArrayList<>(existing);
                    if (courses != null && !courses.isEmpty()) {
                        merged.addAll(courses);
                    }
                    if (merged.isEmpty()) {
                        // Fall back to mock data
                        renderCourses(com.example.studentpal.data.MockCourses.getAll());
                    } else {
                        renderCourses(merged);
                    }
                    loadProgress(merged);
                });
            }

            @Override
            public void onError(String message) {
                mainHandler.post(() -> {
                    if (!isAdded()) return;
                    hideSkeleton();
                    if (existing.isEmpty()) {
                        // Fall back to mock data
                        renderCourses(com.example.studentpal.data.MockCourses.getAll());
                    } else {
                        renderCourses(existing);
                    }
                });
            }
        });
    }

    /**
     * Fetch Firestore users/{uid}/progress/{courseId} for each course
     * and update completedSteps so the progress bars are accurate.
     */
    private void loadProgress(List<CourseModel> courses) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || !isAdded()) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        for (CourseModel course : courses) {
            if (course.getTitle() == null) continue;
            String courseId = course.getId() != null ? course.getId()
                    : course.getTitle().replaceAll("\\s+", "_").toLowerCase();
            course.setId(courseId);

            db.collection("users").document(user.getUid())
                    .collection("progress").document(courseId)
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (!isAdded()) return;
                        if (doc.exists()) {
                            Object raw = doc.get("completedSteps");
                            if (raw instanceof List) {
                                course.setCompletedSteps(((List<?>) raw).size());
                            }
                        }
                        // Re-render with updated progress
                        mainHandler.post(() -> {
                            if (isAdded()) adapter.submitList(courses);
                        });
                    });
        }
    }

    private void renderCourses(List<CourseModel> items) {
        binding.emptyState.setVisibility(View.GONE);
        binding.viewYourCourses.setVisibility(View.VISIBLE);
        adapter.submitList(items);
    }

    private void showEmptyState() {
        binding.viewYourCourses.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.VISIBLE);
    }

    // ── Skeleton ──────────────────────────────────────────────────────────

    private void showSkeleton() {
        binding.skeletonContainer.setVisibility(View.VISIBLE);
        binding.viewYourCourses.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.GONE);
        for (int i = 0; i < binding.skeletonContainer.getChildCount(); i++) {
            View card = binding.skeletonContainer.getChildAt(i);
            card.clearAnimation();
            Animation shimmer = new AlphaAnimation(0.35f, 1f);
            shimmer.setDuration(700);
            shimmer.setRepeatMode(Animation.REVERSE);
            shimmer.setRepeatCount(Animation.INFINITE);
            card.startAnimation(shimmer);
        }
    }

    private void hideSkeleton() {
        for (int i = 0; i < binding.skeletonContainer.getChildCount(); i++) {
            binding.skeletonContainer.getChildAt(i).clearAnimation();
        }
        binding.skeletonContainer.setVisibility(View.GONE);
    }

    // ── Navigation ────────────────────────────────────────────────────────

    private void openDetail(CourseModel m) {
        Intent intent = new Intent(requireContext(), CourseDetailActivity.class);
        intent.putExtra("course_model", m);
        startActivity(intent);
    }

    // ── Interests ─────────────────────────────────────────────────────────

    private List<String> loadInterestsFromPrefs() {
        Type type = new TypeToken<List<String>>(){}.getType();
        String json = sharedPreferences.getString("user_interests", "[]");
        List<String> list = gson.fromJson(json, type);
        return list != null ? list : new ArrayList<>();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
