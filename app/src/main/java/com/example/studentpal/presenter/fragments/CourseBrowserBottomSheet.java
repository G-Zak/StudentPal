package com.example.studentpal.presenter.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.data.api.CoursesApiClient;
import com.example.studentpal.data.api.EnrollCourseRequest;
import com.example.studentpal.domain.CourseModel;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CourseBrowserBottomSheet extends BottomSheetDialogFragment {

    public interface Listener {
        void onCourseEnrolled();
    }

    private static final String ARG_ENROLLED_IDS = "enrolled_ids";

    public static CourseBrowserBottomSheet newInstance(ArrayList<String> enrolledIds) {
        CourseBrowserBottomSheet sheet = new CourseBrowserBottomSheet();
        Bundle args = new Bundle();
        args.putStringArrayList(ARG_ENROLLED_IDS, enrolledIds);
        sheet.setArguments(args);
        return sheet;
    }

    private final CoursesAdapter adapter = new CoursesAdapter();
    private final List<CourseModel> allCourses = new ArrayList<>();
    private final Set<String> enrolledIds = new LinkedHashSet<>();

    private ChipGroup categoryChipGroup;
    private SearchView searchView;
    private RecyclerView recyclerView;
    private TextView emptyState;
    private Listener listener;
    private String activeCategory = "all";
    private String activeQuery = "";

    @Override
    public void onAttach(@NonNull android.content.Context context) {
        super.onAttach(context);
        if (getParentFragment() instanceof Listener) {
            listener = (Listener) getParentFragment();
        } else if (context instanceof Listener) {
            listener = (Listener) context;
        }
    }

    @NonNull
    @Override
    public android.app.Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.setOnShowListener(d -> {
            View bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                ViewGroup.LayoutParams params = bottomSheet.getLayoutParams();
                params.height = ViewGroup.LayoutParams.MATCH_PARENT;
                bottomSheet.setLayoutParams(params);
            }
        });
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_course_browser, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        enrolledIds.clear();
        ArrayList<String> args = getArguments() != null ? getArguments().getStringArrayList(ARG_ENROLLED_IDS) : null;
        if (args != null) enrolledIds.addAll(args);

        view.findViewById(R.id.btnCloseBrowser).setOnClickListener(v -> dismiss());
        categoryChipGroup = view.findViewById(R.id.categoryChipGroup);
        searchView = view.findViewById(R.id.browserSearchView);
        recyclerView = view.findViewById(R.id.browserCoursesRecycler);
        emptyState = view.findViewById(R.id.browserEmptyState);

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        categoryChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            Chip chip = group.findViewById(checkedId);
            activeCategory = chip != null ? normalizeCategory(chip.getText().toString()) : "all";
            applyFilters();
        });

        searchView.setIconifiedByDefault(false);
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                activeQuery = query != null ? query.trim() : "";
                applyFilters();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                activeQuery = newText != null ? newText.trim() : "";
                applyFilters();
                return true;
            }
        });

        adapter.setOnEnrollClick(course -> {
            String uid = com.google.firebase.auth.FirebaseAuth.getInstance().getUid();
            if (uid == null) {
                android.widget.Toast.makeText(requireContext(),
                        "Please sign in to enroll", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }

            // Ensure the course has a stable id
            if (course.getId() == null || course.getId().isEmpty()) {
                course.setId(stableCourseId(course));
            }
            final String courseId = course.getId();

            // ── STEP 1: Save to LOCAL CACHE immediately (instant UI update) ──
            com.example.studentpal.data.EnrollmentCache.add(requireContext(), course);
            if (listener != null) listener.onCourseEnrolled(); // refresh Add_Fragment NOW
            dismissAllowingStateLoss();

            // ── STEP 2: Persist to Firestore in background ────────────────────
            java.util.Map<String, Object> data = new java.util.HashMap<>();
            data.put("title",           course.getTitle());
            data.put("emoji",           course.getEmoji());
            data.put("category",        course.getCategory());
            data.put("fieldTag",        course.getFieldTag());
            data.put("difficultyLevel", course.getDifficultyLevel());
            data.put("totalWeeks",      course.getTotalWeeks());
            data.put("totalSteps",      course.getEffectiveTotalSteps());
            data.put("enrolledAt",      com.google.firebase.Timestamp.now());
            java.util.List<String> stepTitles = course.getLearningPath();
            if (stepTitles != null && !stepTitles.isEmpty()) {
                data.put("learningPath", stepTitles);
            }

            com.google.firebase.firestore.FirebaseFirestore db =
                    com.google.firebase.firestore.FirebaseFirestore.getInstance();
            db.collection("users").document(uid)
                    .collection("enrolledCourses")
                    .document(courseId)
                    .set(data)
                    .addOnSuccessListener(v ->
                            // Also mirror into global courses catalog
                            db.collection("courses").document(courseId)
                                    .set(data, com.google.firebase.firestore.SetOptions.merge()))
                    .addOnFailureListener(e -> android.util.Log.w("CourseBrowser",
                            "Firestore write failed (local cache still valid): " + e.getMessage()));
        });

        loadCourses();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null) {
            View bottomSheet = ((BottomSheetDialog) getDialog()).findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                ViewGroup.LayoutParams params = bottomSheet.getLayoutParams();
                params.height = ViewGroup.LayoutParams.MATCH_PARENT;
                bottomSheet.setLayoutParams(params);
            }
        }
    }

    private void loadCourses() {
        CoursesApiClient.service().getCourses().enqueue(new Callback<List<CourseModel>>() {
            @Override
            public void onResponse(@NonNull Call<List<CourseModel>> call, @NonNull Response<List<CourseModel>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    allCourses.clear();
                    for (CourseModel course : response.body()) {
                        if (!enrolledIds.contains(stableCourseId(course))) {
                            allCourses.add(course);
                        }
                    }
                    applyFilters();
                } else {
                    loadMockCourses();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<CourseModel>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                loadMockCourses();
            }
        });
    }

    private void loadMockCourses() {
        allCourses.clear();
        for (CourseModel course : com.example.studentpal.data.MockCourses.getAll()) {
            if (!enrolledIds.contains(stableCourseId(course))) {
                allCourses.add(course);
            }
        }
        applyFilters();
    }

    private void applyFilters() {
        List<CourseModel> filtered = new ArrayList<>();
        for (CourseModel course : allCourses) {
            if (!"all".equals(activeCategory)) {
                String courseCategory = normalizeCategory(course.getFieldTag() != null ? course.getFieldTag() : course.getCategory());
                String plainCategory = normalizeCategory(course.getFieldTag() != null ? course.getFieldTag() : course.getCategory());
                if (!activeCategory.equals(courseCategory) && !activeCategory.equals(plainCategory)) {
                    continue;
                }
            }

            if (!activeQuery.isEmpty() && !matchesQuery(course, activeQuery)) {
                continue;
            }

            filtered.add(course);
        }

        adapter.submitList(filtered);
        showEmpty(filtered.isEmpty());
    }

    private boolean matchesQuery(CourseModel course, String query) {
        String q = query.toLowerCase(Locale.US);
        return safe(course.getTitle()).contains(q)
                || safe(course.getDescription()).contains(q)
                || safe(course.getFieldTag()).contains(q)
                || safe(course.getEmoji()).contains(q);
    }

    private void showEmpty(boolean empty) {
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private String safe(String value) {
        return value == null ? "" : value.toLowerCase(Locale.US);
    }

    private String normalizeCategory(String value) {
        if (value == null) return "all";
        String v = value.trim().toLowerCase(Locale.US);
        if (v.contains("program")) return "programming";
        if (v.contains("design")) return "design";
        if (v.contains("language")) return "languages";
        if (v.contains("science")) return "sciences";
        if (v.contains("business")) return "business";
        if (v.contains("math")) return "math";
        if (v.contains("other")) return "other";
        return v;
    }

    private String stableCourseId(CourseModel course) {
        if (course.getId() != null && !course.getId().isEmpty()) return course.getId();
        if (course.getTitle() != null) return course.getTitle().replaceAll("\\s+", "_").toLowerCase(Locale.US);
        return "";
    }

    private class CoursesAdapter extends RecyclerView.Adapter<CoursesAdapter.VH> {
        private final List<CourseModel> items = new ArrayList<>();
        private EnrollClickListener enrollClickListener;

        void setOnEnrollClick(EnrollClickListener listener) {
            this.enrollClickListener = listener;
        }

        void submitList(List<CourseModel> courses) {
            items.clear();
            if (courses != null) items.addAll(courses);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_browse_course, parent, false);
            return new VH(view);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            CourseModel course = items.get(position);
            holder.emoji.setText(course.getEmoji() != null ? course.getEmoji() : "📘");
            holder.title.setText(course.getTitle() != null ? course.getTitle() : "");
            holder.categoryChip.setText(course.getFieldTag() != null ? course.getFieldTag() : course.getCategory());
            holder.difficultyChip.setText(course.getDifficultyLevel() != null ? course.getDifficultyLevel().toUpperCase(Locale.US) : "BEGINNER");
            holder.duration.setText(String.format(Locale.getDefault(), "%d weeks · %d steps", Math.max(1, course.getTotalWeeks()), Math.max(1, course.getEffectiveTotalSteps())));
            holder.description.setText(course.getDescription() != null ? course.getDescription() : "");
            holder.addButton.setText("Enroll");
            holder.addButton.setEnabled(true);
            holder.addButton.setAlpha(1f);
            holder.addButton.setOnClickListener(v -> {
                if (enrollClickListener != null) {
                    enrollClickListener.onEnroll(course);
                }
            });

            int color = difficultyColor(course.getDifficultyLevel());
            holder.difficultyChip.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(color));
            holder.difficultyChip.setTextColor(android.graphics.Color.WHITE);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final TextView emoji;
            final TextView title;
            final Chip categoryChip;
            final Chip difficultyChip;
            final TextView duration;
            final TextView description;
            final com.google.android.material.button.MaterialButton addButton;

            VH(@NonNull View itemView) {
                super(itemView);
                emoji = itemView.findViewById(R.id.browseCourseEmoji);
                title = itemView.findViewById(R.id.browseCourseTitle);
                categoryChip = itemView.findViewById(R.id.browseCategoryChip);
                difficultyChip = itemView.findViewById(R.id.browseDifficultyChip);
                duration = itemView.findViewById(R.id.browseDurationText);
                description = itemView.findViewById(R.id.browseCourseDescription);
                addButton = itemView.findViewById(R.id.browseAddCourseButton);
            }
        }
    }

    interface EnrollClickListener {
        void onEnroll(CourseModel course);
    }

    private int difficultyColor(String diff) {
        String value = diff == null ? "" : diff.toUpperCase(Locale.US);
        switch (value) {
            case "INTERMEDIATE": return 0xFF1A63C2;
            case "ADVANCED": return 0xFFFF8F00;
            case "EXPERT": return 0xFFE53935;
            default: return 0xFF009688;
        }
    }
}
