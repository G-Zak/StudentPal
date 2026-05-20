package com.example.studentpal.presenter.fragments;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.data.api.CoursesApiClient;
import com.example.studentpal.data.api.CoursesApiService;
import com.example.studentpal.domain.CourseModel;
import com.example.studentpal.presenter.activity.CourseDetailActivity;
import com.example.studentpal.domain.model.EnrolledCourseModel;
import com.example.studentpal.databinding.FragmentAddBinding;
import com.google.android.material.chip.Chip;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AddFragment extends Fragment implements CourseBrowserBottomSheet.Listener {

    private FragmentAddBinding binding;
    private CoursesApiService api;
    private final List<EnrolledCourseModel> enrolledCourses = new ArrayList<>();
    private final EnrolledCourseAdapter adapter = new EnrolledCourseAdapter();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAddBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = CoursesApiClient.service();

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
        for (EnrolledCourseModel course : enrolledCourses) {
            if (course.getCourseId() != null) {
                enrolledIds.add(course.getCourseId());
            }
        }
        CourseBrowserBottomSheet sheet = CourseBrowserBottomSheet.newInstance(enrolledIds);
        sheet.setTargetFragment(this, 0);
        sheet.show(getParentFragmentManager(), "course_browser");
    }

    private void refreshEnrolledCourses() {
        if (!isAdded()) return;
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            enrolledCourses.clear();
            adapter.submitList(enrolledCourses);
            updateSubtitle();
            updateEmptyState();
            return;
        }

        api.getEnrolledCourses().enqueue(new Callback<List<EnrolledCourseModel>>() {
            @Override
            public void onResponse(@NonNull Call<List<EnrolledCourseModel>> call, @NonNull Response<List<EnrolledCourseModel>> response) {
                if (!isAdded() || binding == null) return;
                if (response.isSuccessful() && response.body() != null) {
                    enrolledCourses.clear();
                    enrolledCourses.addAll(response.body());
                    adapter.submitList(enrolledCourses);
                    updateSubtitle();
                    updateEmptyState();
                } else {
                    showError("Failed to load courses");
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<EnrolledCourseModel>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                showError(t.getMessage() != null ? t.getMessage() : "Failed to load courses");
            }
        });
    }

    private void showError(String message) {
        if (binding == null) return;
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }

    private void updateSubtitle() {
        if (binding == null) return;
        binding.addScreenSubtitle.setText(String.format(Locale.getDefault(), "You are enrolled in %d courses", enrolledCourses.size()));
    }

    private void updateEmptyState() {
        if (binding == null) return;
        boolean empty = enrolledCourses.isEmpty();
        binding.enrolledEmptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.enrolledCoursesRecycler.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onCourseEnrolled() {
        refreshEnrolledCourses();
    }

    private class EnrolledCourseAdapter extends RecyclerView.Adapter<EnrolledCourseAdapter.VH> {
        private final List<EnrolledCourseModel> items = new ArrayList<>();

        void submitList(List<EnrolledCourseModel> data) {
            items.clear();
            if (data != null) items.addAll(data);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_enrolled_course, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            EnrolledCourseModel course = items.get(position);
            CourseModel courseModel = course.toCourseModel();
            int completedCount = course.getCompletedStepCount();
            int totalSteps = Math.max(course.getTotalSteps(), courseModel.getEffectiveTotalSteps());
            int percent = course.getTotalProgressPercent();
            if (percent <= 0 && totalSteps > 0) {
                percent = Math.min(100, Math.round((completedCount * 100f) / totalSteps));
            }

            holder.emoji.setText(course.getEmoji() != null ? course.getEmoji() : "📘");
            holder.title.setText(course.getTitle() != null ? course.getTitle() : "");
            holder.difficultyBadge.setText(course.getDifficultyLevel() != null ? course.getDifficultyLevel().toUpperCase(Locale.US) : "BEGINNER");
            holder.progressBar.setProgress(Math.max(0, Math.min(100, percent)));
            holder.progressText.setText(String.format(Locale.getDefault(), "%d of %d steps completed", completedCount, Math.max(totalSteps, 1)));
            holder.difficultyBadge.setChipBackgroundColor(ColorStateList.valueOf(difficultyColor(holder.difficultyBadge.getText().toString())));

            holder.btnContinue.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), CourseDetailActivity.class);
                intent.putExtra("course_model", courseModel);
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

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
        String value = diff == null ? "" : diff.toUpperCase(Locale.US);
        switch (value) {
            case "INTERMEDIATE": return 0xFF1A63C2;
            case "ADVANCED": return 0xFFFF8F00;
            case "EXPERT": return 0xFFE53935;
            default: return 0xFF009688;
        }
    }
}