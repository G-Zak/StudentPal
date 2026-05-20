package com.example.studentpal.presenter.fragments;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.data.MockCourses;
import com.example.studentpal.databinding.FragmentAddBinding;
import com.example.studentpal.domain.CourseModel;
import com.example.studentpal.domain.model.LearningStep;
import com.example.studentpal.presenter.activity.CourseDetailActivity;
import com.google.android.material.chip.Chip;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Add_Fragment extends Fragment implements CourseBrowserBottomSheet.Listener {

    private FragmentAddBinding binding;
    private final List<CourseModel> enrolledCourses = new ArrayList<>();
    private final EnrolledCourseAdapter adapter = new EnrolledCourseAdapter();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAddBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.enrolledCoursesRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.enrolledCoursesRecycler.setAdapter(adapter);
        binding.fabAddCourse.setOnClickListener(v -> showCourseBrowser());

        refreshEnrolledCourses();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshEnrolledCourses();
    }

    private void showCourseBrowser() {
        ArrayList<String> enrolledIds = new ArrayList<>();
        for (CourseModel course : enrolledCourses) {
            if (course.getId() != null) enrolledIds.add(course.getId());
        }
        CourseBrowserBottomSheet sheet = CourseBrowserBottomSheet.newInstance(enrolledIds);
        sheet.show(getChildFragmentManager(), "course_browser");
    }

    private void refreshEnrolledCourses() {
        if (!isAdded() || binding == null) return;

        // ── PHASE 1: Show immediately — never leave the screen blank ──
        List<CourseModel> cached = com.example.studentpal.data.EnrollmentCache.getAll(requireContext());
        if (!cached.isEmpty()) {
            showingMockSuggestions = false;
            enrolledCourses.clear();
            enrolledCourses.addAll(cached);
        } else {
            // Nothing in cache yet — show mock suggestions right now
            showingMockSuggestions = true;
            enrolledCourses.clear();
            List<CourseModel> mock = com.example.studentpal.data.MockCourses.getAll();
            for (int i = 0; i < Math.min(4, mock.size()); i++) {
                enrolledCourses.add(mock.get(i));
            }
        }
        updateUi(); // always paint something synchronously

        // ── PHASE 2: Sync from Firestore in background ──
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return; // local data is already shown

        FirebaseFirestore.getInstance()
                .collection("users").document(user.getUid())
                .collection("enrolledCourses")
                .get()
                .addOnSuccessListener(snap -> {
                    if (!isAdded() || binding == null) return;
                    List<CourseModel> fromFirestore = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : snap) {
                        fromFirestore.add(documentToCourse(doc));
                    }
                    if (!fromFirestore.isEmpty()) {
                        // Firestore has real enrollments — replace cache and UI
                        com.example.studentpal.data.EnrollmentCache.replaceAll(
                                requireContext(), fromFirestore);
                        showingMockSuggestions = false;
                        enrolledCourses.clear();
                        enrolledCourses.addAll(fromFirestore);
                        updateUi();
                    }
                    // else: Firestore empty — keep local cache / mock suggestions already shown
                })
                .addOnFailureListener(e -> android.util.Log.w("Add_Fragment",
                        "Firestore sync failed, showing local data: " + e.getMessage()));
    }

    private boolean showingMockSuggestions = false;

    /**
     * Show the first 3 mock courses as "suggested" when the user has no enrolled courses yet.
     */
    private void showMockEnrolled() {
        showingMockSuggestions = true;
        enrolledCourses.clear();
        List<CourseModel> mock = MockCourses.getAll();
        for (int i = 0; i < Math.min(3, mock.size()); i++) {
            enrolledCourses.add(mock.get(i));
        }
        updateUi();
    }

    private void updateUi() {
        if (binding == null) return;
        adapter.submitList(new ArrayList<>(enrolledCourses));
        if (showingMockSuggestions) {
            binding.addScreenSubtitle.setText("💡 Suggested — tap Enroll to add a course");
        } else {
            int n = enrolledCourses.size();
            binding.addScreenSubtitle.setText(
                    n == 1 ? "You are enrolled in 1 course"
                           : "You are enrolled in " + n + " courses");
        }
        // Always show the recycler (never a blank screen)
        binding.enrolledCoursesRecycler.setVisibility(View.VISIBLE);
        binding.enrolledEmptyState.setVisibility(View.GONE);
    }

    @Override
    public void onCourseEnrolled() {
        // Local cache was already updated by CourseBrowserBottomSheet — just refresh the list
        refreshEnrolledCourses();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private CourseModel documentToCourse(QueryDocumentSnapshot doc) {
        CourseModel c = new CourseModel();
        c.setId(doc.getId());
        c.setTitle(doc.getString("title"));
        c.setEmoji(doc.getString("emoji"));
        c.setDescription(doc.getString("description"));
        String cat = doc.getString("category");
        if (cat == null) cat = doc.getString("fieldTag");
        c.setCategory(cat);
        c.setFieldTag(cat);
        String diff = doc.getString("difficultyLevel");
        if (diff != null) c.setDifficultyLevel(diff.toUpperCase(Locale.US));
        Long tw = doc.getLong("totalWeeks");
        if (tw != null) c.setTotalWeeks(tw.intValue());
        Long ts = doc.getLong("totalSteps");
        if (ts != null) c.setTotalSteps(ts.intValue());

        // Build steps from learningPath if available
        Object lp = doc.get("learningPath");
        if (lp instanceof List) {
            List<LearningStep> steps = new ArrayList<>();
            int idx = 0;
            for (Object o : (List<?>) lp) {
                if (o != null) {
                    steps.add(new LearningStep(idx++, o.toString(), "", c.getDifficultyLevel(), 20));
                }
            }
            if (!steps.isEmpty()) c.setLearningSteps(steps);
        }
        return c;
    }

    // ── Inner adapter ─────────────────────────────────────────────────────

    private class EnrolledCourseAdapter extends RecyclerView.Adapter<EnrolledCourseAdapter.VH> {
        private final List<CourseModel> items = new ArrayList<>();

        void submitList(List<CourseModel> data) {
            items.clear();
            if (data != null) items.addAll(data);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_enrolled_course, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            CourseModel course = items.get(position);
            int total = course.getEffectiveTotalSteps();
            int done = course.getCompletedSteps();
            int pct = total == 0 ? 0 : Math.min(100, Math.round((done * 100f) / total));

            holder.emoji.setText(course.getEmoji() != null ? course.getEmoji() : "📘");
            holder.title.setText(course.getTitle() != null ? course.getTitle() : "");
            String diff = course.getDifficultyLevel() != null
                    ? course.getDifficultyLevel().toUpperCase(Locale.US) : "BEGINNER";
            holder.difficultyBadge.setText(diff);
            holder.difficultyBadge.setChipBackgroundColor(
                    ColorStateList.valueOf(difficultyColor(diff)));
            holder.progressBar.setProgress(pct);
            holder.progressText.setText(String.format(Locale.getDefault(),
                    "%d of %d steps completed", done, Math.max(total, 1)));

            // Make the whole card AND the button open the course detail
            android.view.View.OnClickListener openDetail = v -> {
                Intent intent = new Intent(requireContext(), CourseDetailActivity.class);
                intent.putExtra("course_model", course);
                startActivity(intent);
            };
            holder.btnContinue.setOnClickListener(openDetail);
            holder.itemView.setOnClickListener(openDetail);
        }

        @Override
        public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            final TextView emoji;
            final TextView title;
            final Chip difficultyBadge;
            final android.widget.ProgressBar progressBar;
            final TextView progressText;
            final View btnContinue;

            VH(@NonNull View itemView) {
                super(itemView);
                emoji = itemView.findViewById(R.id.enrolledEmoji);
                title = itemView.findViewById(R.id.enrolledTitle);
                difficultyBadge = itemView.findViewById(R.id.difficultyBadge);
                progressBar = itemView.findViewById(R.id.enrolledProgressBar);
                progressText = itemView.findViewById(R.id.enrolledProgressText);
                btnContinue = itemView.findViewById(R.id.btnContinue);
            }
        }
    }

    private int difficultyColor(String diff) {
        switch (diff != null ? diff.toUpperCase(Locale.US) : "") {
            case "INTERMEDIATE": return 0xFF1A63C2;
            case "ADVANCED":     return 0xFFFF8F00;
            case "EXPERT":       return 0xFFE53935;
            default:             return 0xFF009688;
        }
    }
}
