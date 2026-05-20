package com.example.studentpal.domain.adapter;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.domain.CourseModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class BrowseCourseAdapter extends RecyclerView.Adapter<BrowseCourseAdapter.ViewHolder> {

    public interface Listener {
        void onAddClick(@NonNull CourseModel course, int position);
    }

    private List<CourseModel> items = new ArrayList<>();
    private final Set<String> enrolledIds = new HashSet<>();
    private final Listener listener;

    public BrowseCourseAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setEnrolledIds(Set<String> ids) {
        enrolledIds.clear();
        if (ids != null) enrolledIds.addAll(ids);
        notifyDataSetChanged();
    }

    public void submitList(List<CourseModel> newItems) {
        if (newItems == null) newItems = new ArrayList<>();
        DiffUtil.DiffResult result = DiffUtil.calculateDiff(new BrowseDiff(items, newItems));
        items = new ArrayList<>(newItems);
        result.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_browse_course, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        CourseModel c = items.get(position);
        String id = stableCourseId(c);

        h.emoji.setText(c.getEmoji() != null && !c.getEmoji().isEmpty() ? c.getEmoji() : "📘");
        h.title.setText(c.getTitle() != null ? c.getTitle() : "");
        String cat = c.getFieldTag() != null && !c.getFieldTag().isEmpty() ? c.getFieldTag() : "General";
        h.categoryChip.setText(cat);
        h.categoryChip.setClickable(false);

        String diff = c.getDifficultyLevel() != null ? c.getDifficultyLevel().toUpperCase(Locale.US) : "BEGINNER";
        h.difficultyChip.setText(diff);
        int diffColor = difficultyColor(diff);
        h.difficultyChip.setChipBackgroundColor(ColorStateList.valueOf(diffColor));
        h.difficultyChip.setTextColor(Color.WHITE);
        h.difficultyChip.setClickable(false);

        int weeks = c.getTotalWeeks();
        if (weeks <= 0) weeks = c.getDurationWeeks();
        h.duration.setText(h.itemView.getContext().getString(R.string.weeks_format, Math.max(weeks, 1)));

        h.description.setText(c.getDescription() != null ? c.getDescription() : "");

        int strip = categoryStripColor(cat);
        h.categoryStrip.setBackgroundColor(strip);

        boolean enrolled = enrolledIds.contains(id);
        if (enrolled) {
            h.addButton.setText(R.string.added_to_my_courses);
            h.addButton.setEnabled(false);
            h.addButton.setAlpha(0.65f);
        } else {
            h.addButton.setText(R.string.add_to_my_courses);
            h.addButton.setEnabled(true);
            h.addButton.setAlpha(1f);
        }

        h.addButton.setOnClickListener(v -> {
            if (!enrolled && listener != null) listener.onAddClick(c, h.getBindingAdapterPosition());
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static String stableCourseId(CourseModel c) {
        if (c.getId() != null && !c.getId().isEmpty()) return c.getId();
        if (c.getTitle() != null) return c.getTitle().replaceAll("\\s+", "_").toLowerCase(Locale.US);
        return "";
    }

    private static int difficultyColor(String diff) {
        String d = diff != null ? diff.toUpperCase(Locale.US) : "";
        switch (d) {
            case "INTERMEDIATE":
                return Color.parseColor("#1A63C2");
            case "ADVANCED":
                return Color.parseColor("#FF8F00");
            case "EXPERT":
                return Color.parseColor("#E53935");
            default:
                return Color.parseColor("#009688");
        }
    }

    private static int categoryStripColor(String category) {
        if (category == null) return Color.parseColor("#5B4CF5");
        String c = category.toLowerCase(Locale.US);
        if (c.contains("trend")) return Color.parseColor("#E91E63");
        if (c.contains("career")) return Color.parseColor("#1565C0");
        if (c.contains("language")) return Color.parseColor("#00897B");
        if (c.contains("science")) return Color.parseColor("#43A047");
        if (c.contains("tech")) return Color.parseColor("#5B4CF5");
        if (c.contains("art")) return Color.parseColor("#FB8C00");
        return Color.parseColor("#5B4CF5");
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final View categoryStrip;
        final TextView emoji;
        final TextView title;
        final Chip categoryChip;
        final Chip difficultyChip;
        final TextView duration;
        final TextView description;
        final MaterialButton addButton;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            categoryStrip = itemView.findViewById(R.id.categoryColorStrip);
            emoji = itemView.findViewById(R.id.browseCourseEmoji);
            title = itemView.findViewById(R.id.browseCourseTitle);
            categoryChip = itemView.findViewById(R.id.browseCategoryChip);
            difficultyChip = itemView.findViewById(R.id.browseDifficultyChip);
            duration = itemView.findViewById(R.id.browseDurationText);
            description = itemView.findViewById(R.id.browseCourseDescription);
            addButton = itemView.findViewById(R.id.browseAddCourseButton);
        }
    }

    private static class BrowseDiff extends DiffUtil.Callback {
        private final List<CourseModel> oldList;
        private final List<CourseModel> newList;

        BrowseDiff(List<CourseModel> oldList, List<CourseModel> newList) {
            this.oldList = oldList;
            this.newList = newList;
        }

        @Override
        public int getOldListSize() {
            return oldList.size();
        }

        @Override
        public int getNewListSize() {
            return newList.size();
        }

        @Override
        public boolean areItemsTheSame(int oldPos, int newPos) {
            return Objects.equals(stableCourseId(oldList.get(oldPos)), stableCourseId(newList.get(newPos)));
        }

        @Override
        public boolean areContentsTheSame(int oldPos, int newPos) {
            CourseModel o = oldList.get(oldPos);
            CourseModel n = newList.get(newPos);
            return Objects.equals(o.getTitle(), n.getTitle())
                    && Objects.equals(o.getDescription(), n.getDescription())
                    && Objects.equals(o.getFieldTag(), n.getFieldTag())
                    && o.getTotalWeeks() == n.getTotalWeeks();
        }
    }
}
