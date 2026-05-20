package com.example.studentpal.domain.adapter;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.domain.CourseStepViewItem;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;

import java.util.List;

public class CourseStepAdapter extends RecyclerView.Adapter<CourseStepAdapter.ViewHolder> {

    public interface OnStepActionListener {
        void onTakeQuiz(CourseStepViewItem item);
        void onMarkKnown(CourseStepViewItem item);
    }

    private final List<CourseStepViewItem> items;
    private final OnStepActionListener     listener;

    public CourseStepAdapter(List<CourseStepViewItem> items, OnStepActionListener listener) {
        this.items    = items;
        this.listener = listener;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView nodeCircle;
        final TextView         stepNumber;
        final TextView         checkmark;
        final TextView         lockIcon;
        final TextView         stepBadge;
        final Chip             difficultyChip;
        final TextView         stepTitle;
        final TextView         stepDescription;
        final TextView         timeLabel;
        final MaterialButton   takeQuizButton;
        final MaterialButton   markKnownButton;
        final View             stepActionRow;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            nodeCircle      = itemView.findViewById(R.id.timelineStepCircle);
            stepNumber      = itemView.findViewById(R.id.timelineStepNumber);
            checkmark       = itemView.findViewById(R.id.timelineCheckmark);
            lockIcon        = itemView.findViewById(R.id.timelineLockIcon);
            stepBadge       = itemView.findViewById(R.id.stepBadge);
            difficultyChip  = itemView.findViewById(R.id.stepDifficultyChip);
            stepTitle       = itemView.findViewById(R.id.timelineStepTitle);
            stepDescription = itemView.findViewById(R.id.timelineStepDescription);
            timeLabel       = itemView.findViewById(R.id.stepTimeLabel);
            takeQuizButton  = itemView.findViewById(R.id.timelineTakeQuizButton);
            markKnownButton = itemView.findViewById(R.id.timelineMarkKnownButton);
            stepActionRow   = itemView.findViewById(R.id.stepActionRow);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_learning_step, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CourseStepViewItem item = items.get(position);
        Context ctx = holder.itemView.getContext();

        // Step badge
        holder.stepBadge.setText("Step " + (item.getIndex() + 1));

        // Difficulty chip
        String diff = item.getDifficulty() != null ? item.getDifficulty() : "BEGINNER";
        holder.difficultyChip.setText(diff.toUpperCase());
        holder.difficultyChip.setChipBackgroundColor(
                android.content.res.ColorStateList.valueOf(diffColor(diff)));
        holder.difficultyChip.setTextColor(Color.WHITE);

        // Title + description
        holder.stepTitle.setText(item.getTitle());
        holder.stepDescription.setText(item.getDescription());
        holder.stepDescription.setVisibility(
                item.getDescription() != null && !item.getDescription().isEmpty()
                        ? View.VISIBLE : View.GONE);

        // Time
        int mins = item.getEstimatedMinutes();
        holder.timeLabel.setText("⏱ ~" + (mins > 0 ? mins : 20) + " min");

        // Stop any ongoing animations
        holder.nodeCircle.animate().cancel();
        holder.nodeCircle.setAlpha(1f);

        if (item.isCompleted()) {
            // ── Completed: green filled circle, checkmark, no buttons ──
            holder.nodeCircle.setStrokeWidth(0);
            holder.nodeCircle.setCardBackgroundColor(ctx.getColor(R.color.diff_beginner));
            holder.stepNumber.setVisibility(View.GONE);
            holder.checkmark.setVisibility(View.VISIBLE);
            holder.lockIcon.setVisibility(View.GONE);
            holder.stepActionRow.setVisibility(View.GONE);
            holder.stepTitle.setAlpha(1f);
            holder.stepDescription.setAlpha(0.75f);
        } else {
            // ── Incomplete: numbered circle, both action buttons ──
            holder.nodeCircle.setStrokeWidth(3);
            holder.nodeCircle.setStrokeColor(ctx.getColor(R.color.colorPrimaryNew));
            holder.nodeCircle.setCardBackgroundColor(ctx.getColor(R.color.auth_surface));
            holder.stepNumber.setVisibility(View.VISIBLE);
            holder.stepNumber.setTextColor(ctx.getColor(R.color.colorPrimaryNew));
            holder.stepNumber.setText(String.valueOf(item.getIndex() + 1));
            holder.checkmark.setVisibility(View.GONE);
            holder.lockIcon.setVisibility(View.GONE);
            holder.stepActionRow.setVisibility(View.VISIBLE);
            holder.stepTitle.setAlpha(1f);
            holder.stepDescription.setAlpha(0.85f);

            holder.markKnownButton.setOnClickListener(v -> {
                if (listener != null) listener.onMarkKnown(item);
            });
            holder.takeQuizButton.setOnClickListener(v -> {
                if (listener != null) listener.onTakeQuiz(item);
            });
        }
    }

    @Override public int getItemCount() { return items == null ? 0 : items.size(); }

    private int diffColor(String diff) {
        String d = diff != null ? diff.toUpperCase() : "";
        switch (d) {
            case "INTERMEDIATE": return Color.parseColor("#1A63C2");
            case "ADVANCED":     return Color.parseColor("#FF8F00");
            case "EXPERT":       return Color.parseColor("#E53935");
            default:             return Color.parseColor("#009688");
        }
    }
}
