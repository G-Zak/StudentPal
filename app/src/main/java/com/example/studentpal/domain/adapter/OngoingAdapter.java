package com.example.studentpal.domain.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.domain.CourseModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class OngoingAdapter extends RecyclerView.Adapter<OngoingAdapter.ViewHolder> {

    public interface OnCourseClickListener {
        void onCourseClick(CourseModel courseModel);
        void onStartClick(CourseModel courseModel);
    }

    private List<CourseModel> items;
    private final OnCourseClickListener listener;

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView cardView;
        final View             difficultyStrip;
        final TextView         emojiView;
        final TextView         titleView;
        final Chip             difficultyChip;
        final TextView         descriptionView;
        final ProgressBar      progressBar;
        final TextView         progressLabel;
        final Chip             fieldTagChip;
        final MaterialButton   startButton;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView        = itemView.findViewById(R.id.courseCardRoot);
            difficultyStrip = itemView.findViewById(R.id.difficulty_strip);
            emojiView       = itemView.findViewById(R.id.courseEmoji);
            titleView       = itemView.findViewById(R.id.courseTitle);
            difficultyChip  = itemView.findViewById(R.id.difficultyChip);
            descriptionView = itemView.findViewById(R.id.courseDescription);
            progressBar     = itemView.findViewById(R.id.startedCourseProgressBar);
            progressLabel   = itemView.findViewById(R.id.startedCourseProgressLabel);
            fieldTagChip    = itemView.findViewById(R.id.fieldTagChip);
            startButton     = itemView.findViewById(R.id.startCourseButton);
        }
    }

    public OngoingAdapter(List<CourseModel> items, OnCourseClickListener listener) {
        this.items    = items != null ? new ArrayList<>(items) : new ArrayList<>();
        this.listener = listener;
    }

    public void submitList(List<CourseModel> newItems) {
        if (newItems == null) newItems = new ArrayList<>();
        DiffUtil.DiffResult result = DiffUtil.calculateDiff(new CourseDiff(items, newItems));
        this.items = new ArrayList<>(newItems);
        result.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_course_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CourseModel item = items.get(position);
        Context ctx = holder.itemView.getContext();

        holder.emojiView.setText(item.getEmoji() != null ? item.getEmoji() : "📘");
        holder.titleView.setText(item.getTitle());
        holder.descriptionView.setText(item.getDescription());

        // Difficulty
        String diff = item.getDifficultyLevel() != null ? item.getDifficultyLevel() : "BEGINNER";
        int diffColor = difficultyColor(diff);
        holder.difficultyStrip.setBackgroundColor(diffColor);
        holder.difficultyChip.setText(diff.toUpperCase());
        holder.difficultyChip.setChipBackgroundColor(
                android.content.res.ColorStateList.valueOf(diffColor));
        holder.difficultyChip.setTextColor(Color.WHITE);

        // Progress
        int completed = item.getCompletedSteps();
        int total     = item.getEffectiveTotalSteps();
        int pct       = item.getProgressPercent();
        holder.progressBar.setProgress(pct);
        holder.progressBar.setProgressTintList(
                android.content.res.ColorStateList.valueOf(diffColor));

        // Compute mins left
        int stepsLeft   = Math.max(0, total - completed);
        int minsPerStep = avgMins(item);
        int minsLeft    = stepsLeft * minsPerStep;
        String label    = completed + " of " + total + " steps";
        if (minsLeft > 0) label += "  ·  ~" + minsLeft + " min left";
        holder.progressLabel.setText(label);

        // Field tag
        String tag = item.getFieldTag();
        holder.fieldTagChip.setVisibility(tag != null && !tag.isEmpty() ? View.VISIBLE : View.GONE);
        if (tag != null) holder.fieldTagChip.setText(tag);

        // Button
        holder.startButton.setText(completed > 0 ? "Continue" : "Start");

        // Clicks
        holder.cardView.setOnClickListener(v -> { if (listener != null) listener.onCourseClick(item); });
        holder.startButton.setOnClickListener(v -> { if (listener != null) listener.onStartClick(item); });
    }

    private int avgMins(CourseModel m) {
        if (m.getLearningSteps() != null && !m.getLearningSteps().isEmpty()) {
            int sum = 0;
            for (com.example.studentpal.domain.model.LearningStep s : m.getLearningSteps())
                sum += s.getEstimatedMinutes();
            return Math.max(1, sum / m.getLearningSteps().size());
        }
        return 20; // default
    }

    @Override public int getItemCount() { return items.size(); }

    private int difficultyColor(String diff) {
        String d = diff != null ? diff.toUpperCase() : "";
        switch (d) {
            case "INTERMEDIATE": return Color.parseColor("#1A63C2");
            case "ADVANCED":     return Color.parseColor("#FF8F00");
            case "EXPERT":       return Color.parseColor("#E53935");
            default:             return Color.parseColor("#009688"); // BEGINNER / teal
        }
    }

    // ── DiffUtil ──────────────────────────────────────────────────────────
    private static class CourseDiff extends DiffUtil.Callback {
        private final List<CourseModel> old;
        private final List<CourseModel> next;
        CourseDiff(List<CourseModel> old, List<CourseModel> next) { this.old = old; this.next = next; }
        @Override public int getOldListSize() { return old.size(); }
        @Override public int getNewListSize() { return next.size(); }
        @Override public boolean areItemsTheSame(int op, int np) {
            CourseModel o = old.get(op), n = next.get(np);
            if (o.getId() != null && n.getId() != null) return o.getId().equals(n.getId());
            return Objects.equals(o.getTitle(), n.getTitle());
        }
        @Override public boolean areContentsTheSame(int op, int np) {
            CourseModel o = old.get(op), n = next.get(np);
            return Objects.equals(o.getTitle(), n.getTitle())
                    && o.getCompletedSteps() == n.getCompletedSteps()
                    && o.getProgressPercent() == n.getProgressPercent();
        }
    }
}
