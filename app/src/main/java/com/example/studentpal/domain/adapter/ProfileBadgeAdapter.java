package com.example.studentpal.domain.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;

import java.util.ArrayList;
import java.util.List;

public class ProfileBadgeAdapter extends RecyclerView.Adapter<ProfileBadgeAdapter.VH> {

    public static class Item {
        public final String title;
        public final String emoji;
        public final boolean complete;

        public Item(String title, String emoji, boolean complete) {
            this.title = title != null ? title : "";
            this.emoji = emoji != null && !emoji.isEmpty() ? emoji : "📘";
            this.complete = complete;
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
                .inflate(R.layout.item_profile_badge, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Item it = items.get(position);
        h.emoji.setText(it.emoji);
        h.title.setText(it.title);
        float alpha = it.complete ? 1f : 0.42f;
        h.emoji.setAlpha(alpha);
        h.title.setAlpha(it.complete ? 1f : 0.55f);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView emoji;
        final TextView title;

        VH(@NonNull View itemView) {
            super(itemView);
            emoji = itemView.findViewById(R.id.badgeEmoji);
            title = itemView.findViewById(R.id.badgeTitle);
        }
    }
}
