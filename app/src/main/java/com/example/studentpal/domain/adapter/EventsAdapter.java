package com.example.studentpal.domain.adapter;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.domain.model.EventModel;
import com.example.studentpal.presenter.activity.EventDetailActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;

public class EventsAdapter extends RecyclerView.Adapter<EventsAdapter.ViewHolder> {

    private List<EventModel> items;
    private static final Gson GSON = new Gson();

    public EventsAdapter(List<EventModel> items) {
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
    }

    public void submitList(List<EventModel> newItems) {
        this.items = newItems != null ? new ArrayList<>(newItems) : new ArrayList<>();
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView cardRoot;
        final View             categoryBand;
        final TextView         categoryEmoji;
        final Chip             categoryChip;
        final TextView         priceBadge;
        final TextView         title;
        final TextView         dateTime;
        final TextView         venue;
        final TextView         attendees;
        final MaterialButton   saveBtn;
        final MaterialButton   registerBtn;

        public ViewHolder(@NonNull View v) {
            super(v);
            cardRoot      = v.findViewById(R.id.eventCardRoot);
            categoryBand  = v.findViewById(R.id.eventCategoryBand);
            categoryEmoji = v.findViewById(R.id.eventCategoryEmoji);
            categoryChip  = v.findViewById(R.id.eventCategoryChip);
            priceBadge    = v.findViewById(R.id.eventPriceBadge);
            title         = v.findViewById(R.id.eventTitle);
            dateTime      = v.findViewById(R.id.eventDateTime);
            venue         = v.findViewById(R.id.eventVenue);
            attendees     = v.findViewById(R.id.eventAttendees);
            saveBtn       = v.findViewById(R.id.eventSaveButton);
            registerBtn   = v.findViewById(R.id.eventRegisterButton);
        }
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_event_card, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        EventModel ev  = items.get(position);
        Context    ctx = h.itemView.getContext();

        // ── Category styling ─────────────────────────────────────────────
        String cat   = ev.getCategoryName() != null ? ev.getCategoryName() : "Event";
        int    color = categoryColor(cat);
        h.categoryBand.setBackgroundColor(color);
        h.categoryEmoji.setText(categoryEmoji(cat));
        h.categoryChip.setText(cat);
        h.categoryChip.setChipBackgroundColor(
            android.content.res.ColorStateList.valueOf(color));
        h.categoryChip.setTextColor(Color.WHITE);

        // ── Price badge ──────────────────────────────────────────────────
        boolean free = ev.isFree();
        h.priceBadge.setText(free ? "FREE" : (ev.getPrice() != null ? ev.getPrice() : "PAID"));
        h.priceBadge.setTextColor(free
            ? ctx.getColor(R.color.diff_beginner)
            : ctx.getColor(R.color.diff_advanced));

        // ── Content ──────────────────────────────────────────────────────
        h.title.setText(ev.getTitle() != null ? ev.getTitle() : "Untitled Event");
        h.dateTime.setText("📅  " + (ev.getStartFormatted() != null ? ev.getStartFormatted() : "TBD"));

        String venueTxt = ev.getVenueName() != null ? ev.getVenueName() : "";
        if (ev.getVenueAddress() != null && !ev.getVenueAddress().isEmpty()) {
            if (!venueTxt.isEmpty()) venueTxt += ", ";
            venueTxt += ev.getVenueAddress();
        }
        h.venue.setText("📍  " + (venueTxt.isEmpty() ? "Casablanca" : venueTxt));
        int cnt = ev.getAttendeeCount();
        h.attendees.setText(cnt > 0 ? "👥 " + cnt + " capacity" : "👥 Open event");

        // ── Open detail on card/register tap ─────────────────────────────
        View.OnClickListener openDetail = v -> openDetail(ctx, ev);
        h.cardRoot.setOnClickListener(openDetail);
        h.registerBtn.setOnClickListener(openDetail);

        // ── Save hides behind detail, but quick-save from list ───────────
        h.saveBtn.setOnClickListener(v -> openDetail(ctx, ev));
    }

    @Override public int getItemCount() { return items.size(); }

    // ── Navigation ────────────────────────────────────────────────────────

    private void openDetail(Context ctx, EventModel ev) {
        Intent i = new Intent(ctx, EventDetailActivity.class);
        i.putExtra(EventDetailActivity.EXTRA_EVENT_JSON, GSON.toJson(ev));
        ctx.startActivity(i);
    }

    // ── Styling helpers ───────────────────────────────────────────────────

    private String categoryEmoji(String cat) {
        if (cat == null) return "🎟️";
        String c = cat.toLowerCase();
        if (c.contains("edu") || c.contains("science") || c.contains("tech")) return "💻";
        if (c.contains("music"))   return "🎵";
        if (c.contains("art"))     return "🎨";
        if (c.contains("sport"))   return "⚽";
        if (c.contains("food"))    return "🍽️";
        if (c.contains("health"))  return "❤️";
        if (c.contains("fashion")) return "👗";
        if (c.contains("busi"))    return "💼";
        if (c.contains("community") || c.contains("charity")) return "🤝";
        return "🎓";
    }

    private int categoryColor(String cat) {
        if (cat == null) return Color.parseColor("#5B4CF5");
        String c = cat.toLowerCase();
        if (c.contains("tech") || c.contains("science")) return Color.parseColor("#009688");
        if (c.contains("music"))   return Color.parseColor("#E91E63");
        if (c.contains("art"))     return Color.parseColor("#FF8F00");
        if (c.contains("sport"))   return Color.parseColor("#1A63C2");
        if (c.contains("busi"))    return Color.parseColor("#455A64");
        if (c.contains("health"))  return Color.parseColor("#E53935");
        if (c.contains("food"))    return Color.parseColor("#6D4C41");
        return Color.parseColor("#5B4CF5");
    }
}
