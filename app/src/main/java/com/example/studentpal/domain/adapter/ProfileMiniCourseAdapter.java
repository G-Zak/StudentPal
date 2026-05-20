package com.example.studentpal.domain.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;

import java.util.ArrayList;
import java.util.List;

public class ProfileMiniCourseAdapter extends RecyclerView.Adapter<ProfileMiniCourseAdapter.VH> {

    public static class Item {
        public final String title;
        public final String emoji;
        public final int progressPercent;

        public Item(String title, String emoji, int progressPercent) {
            this.title = title != null ? title : "";
            this.emoji = emoji != null && !emoji.isEmpty() ? emoji : "📘";
            this.progressPercent = Math.max(0, Math.min(100, progressPercent));
        }
    }

    private final List<Item> items = new ArrayList<>();

    public void submit(List<Item> next) {
        items.clear();
        if (next != null) items.addAll(next);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_profile_course_mini, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Item it = items.get(position);
        h.emoji.setText(it.emoji);
        h.title.setText(it.title);
        h.bar.setProgress(it.progressPercent);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView emoji;
        final TextView title;
        final ProgressBar bar;

        VH(@NonNull View itemView) {
            super(itemView);
            emoji = itemView.findViewById(R.id.miniCourseEmoji);
            title = itemView.findViewById(R.id.miniCourseTitle);
            bar = itemView.findViewById(R.id.miniCourseProgress);
        }
    }
}
