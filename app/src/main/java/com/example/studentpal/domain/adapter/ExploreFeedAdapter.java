package com.example.studentpal.domain.adapter;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.presenter.activity.EventDetailActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;

public class ExploreFeedAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_PLACE = 0;
    private static final int TYPE_EVENT = 1;
    private static final Gson GSON = new Gson();

    private final List<FeedItem> items = new ArrayList<>();
    @Nullable
    private Callbacks callbacks;

    public interface Callbacks {
        void onDirectionsRequested(@NonNull PlaceCard placeCard);

        void onSaveSpotRequested(@NonNull PlaceCard placeCard);

        void onOpenEventRequested(@NonNull EventCard eventCard);

        void onSaveEventRequested(@NonNull EventCard eventCard);
    }

    public abstract static class FeedItem {
        abstract int getViewType();
    }

    public static final class PlaceItem extends FeedItem {
        public final PlaceCard placeCard;

        public PlaceItem(@NonNull PlaceCard placeCard) {
            this.placeCard = placeCard;
        }

        @Override
        int getViewType() {
            return TYPE_PLACE;
        }
    }

    public static final class EventItem extends FeedItem {
        public final EventCard eventCard;

        public EventItem(@NonNull EventCard eventCard) {
            this.eventCard = eventCard;
        }

        @Override
        int getViewType() {
            return TYPE_EVENT;
        }
    }

    public static final class PlaceCard {
        public final String placeId;
        public final String name;
        public final float rating;
        public final float distanceMeters;
        public final double latitude;
        public final double longitude;
        public final String type;

        public PlaceCard(@NonNull String placeId, @NonNull String name, float rating, float distanceMeters,
                         double latitude, double longitude, @Nullable String type) {
            this.placeId = placeId;
            this.name = name;
            this.rating = rating;
            this.distanceMeters = distanceMeters;
            this.latitude = latitude;
            this.longitude = longitude;
            this.type = type;
        }
    }

    public static final class EventCard {
        public final String id;
        public final String title;
        public final String description;
        public final String startFormatted;
        public final String venueName;
        public final String venueAddress;
        public final String url;
        public final boolean free;
        public final String price;
        public final int attendeeCount;
        public final String categoryName;
        public final double latitude;
        public final double longitude;
        public final String city;

        public EventCard(String id, String title, String description, String startFormatted,
                         String venueName, String venueAddress, String url, boolean free,
                         String price, int attendeeCount, String categoryName,
                         double latitude, double longitude, String city) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.startFormatted = startFormatted;
            this.venueName = venueName;
            this.venueAddress = venueAddress;
            this.url = url;
            this.free = free;
            this.price = price;
            this.attendeeCount = attendeeCount;
            this.categoryName = categoryName;
            this.latitude = latitude;
            this.longitude = longitude;
            this.city = city;
        }
    }

    public void setCallbacks(@Nullable Callbacks callbacks) {
        this.callbacks = callbacks;
    }

    public void submitItems(@Nullable List<FeedItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).getViewType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_EVENT) {
            return new EventViewHolder(inflater.inflate(R.layout.item_event_card, parent, false));
        }
        return new PlaceViewHolder(inflater.inflate(R.layout.item_place_card, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        FeedItem item = items.get(position);
        if (holder instanceof PlaceViewHolder && item instanceof PlaceItem) {
            bindPlace((PlaceViewHolder) holder, ((PlaceItem) item).placeCard);
        } else if (holder instanceof EventViewHolder && item instanceof EventItem) {
            bindEvent((EventViewHolder) holder, ((EventItem) item).eventCard);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private void bindPlace(@NonNull PlaceViewHolder holder, @NonNull PlaceCard placeCard) {
        holder.placeName.setText(placeCard.name);
        holder.placeRating.setText(placeCard.rating > 0 ? "⭐ " + String.format(java.util.Locale.US, "%.1f", placeCard.rating) : "⭐ New");
        holder.placeDistance.setText(Math.round(placeCard.distanceMeters) + " m away");
        holder.placeTypeIcon.setText(placeEmoji(placeCard.type));
        holder.placeOpenBadge.setText(placeLabel(placeCard.type));

        holder.itemView.setOnClickListener(v -> {
            if (callbacks != null) {
                callbacks.onSaveSpotRequested(placeCard);
            }
        });
        holder.directionsButton.setOnClickListener(v -> {
            if (callbacks != null) {
                callbacks.onDirectionsRequested(placeCard);
            }
        });
    }

    private void bindEvent(@NonNull EventViewHolder holder, @NonNull EventCard eventCard) {
        int bandColor = categoryColor(eventCard.categoryName);
        holder.categoryBand.setBackgroundColor(bandColor);
        holder.categoryEmoji.setText(categoryEmoji(eventCard.categoryName));
        holder.categoryChip.setText(eventCard.categoryName != null && !eventCard.categoryName.isEmpty()
                ? eventCard.categoryName : "Event");
        holder.categoryChip.setChipBackgroundColor(ColorStateList.valueOf(bandColor));
        holder.categoryChip.setTextColor(Color.WHITE);

        holder.priceBadge.setText(eventCard.free ? "FREE" : (eventCard.price != null && !eventCard.price.isEmpty() ? eventCard.price : "PAID"));
        holder.priceBadge.setTextColor(eventCard.free ? holder.itemView.getContext().getColor(R.color.diff_beginner)
                : holder.itemView.getContext().getColor(R.color.diff_advanced));

        holder.title.setText(eventCard.title != null && !eventCard.title.isEmpty() ? eventCard.title : "Untitled Event");
        holder.dateTime.setText("📅  " + (eventCard.startFormatted != null && !eventCard.startFormatted.isEmpty() ? eventCard.startFormatted : "TBD"));

        String venue = eventCard.venueName != null ? eventCard.venueName : "";
        if (eventCard.venueAddress != null && !eventCard.venueAddress.isEmpty()) {
            if (!venue.isEmpty()) {
                venue += ", ";
            }
            venue += eventCard.venueAddress;
        }
        holder.venue.setText("📍  " + (venue.isEmpty() ? (eventCard.city != null && !eventCard.city.isEmpty() ? eventCard.city : "Casablanca") : venue));
        holder.attendees.setText(eventCard.attendeeCount > 0 ? "👥 " + eventCard.attendeeCount + " going" : "👥 Open event");

        holder.cardRoot.setOnClickListener(v -> {
            if (callbacks != null) {
                callbacks.onOpenEventRequested(eventCard);
            }
        });
        holder.registerButton.setOnClickListener(v -> {
            if (callbacks != null) {
                callbacks.onOpenEventRequested(eventCard);
            }
        });
        holder.saveButton.setOnClickListener(v -> {
            if (callbacks != null) {
                callbacks.onSaveEventRequested(eventCard);
            }
        });
    }

    private String placeEmoji(@Nullable String type) {
        if (type == null) return "📍";
        String normalized = type.toLowerCase(java.util.Locale.US);
        if (normalized.contains("library")) return "📚";
        if (normalized.contains("cafe")) return "☕";
        if (normalized.contains("cowork")) return "💻";
        return "📍";
    }

    private String placeLabel(@Nullable String type) {
        if (type == null) return "Open";
        String normalized = type.toLowerCase(java.util.Locale.US);
        if (normalized.contains("library")) return "Library";
        if (normalized.contains("cafe")) return "Cafe";
        if (normalized.contains("cowork")) return "Coworking";
        return "Open";
    }

    private String categoryEmoji(@Nullable String cat) {
        if (cat == null) return "🎟️";
        String c = cat.toLowerCase(java.util.Locale.US);
        if (c.contains("edu") || c.contains("science") || c.contains("tech")) return "💻";
        if (c.contains("music")) return "🎵";
        if (c.contains("art")) return "🎨";
        if (c.contains("sport")) return "⚽";
        if (c.contains("food")) return "🍽️";
        if (c.contains("health")) return "❤️";
        if (c.contains("fashion")) return "👗";
        if (c.contains("busi")) return "💼";
        if (c.contains("community") || c.contains("charity")) return "🤝";
        return "🎓";
    }

    private int categoryColor(@Nullable String cat) {
        if (cat == null) return Color.parseColor("#5B4CF5");
        String c = cat.toLowerCase(java.util.Locale.US);
        if (c.contains("tech") || c.contains("science")) return Color.parseColor("#009688");
        if (c.contains("music")) return Color.parseColor("#E91E63");
        if (c.contains("art")) return Color.parseColor("#FF8F00");
        if (c.contains("sport")) return Color.parseColor("#1A63C2");
        if (c.contains("busi")) return Color.parseColor("#455A64");
        if (c.contains("health")) return Color.parseColor("#E53935");
        if (c.contains("food")) return Color.parseColor("#6D4C41");
        return Color.parseColor("#5B4CF5");
    }

    private static final class PlaceViewHolder extends RecyclerView.ViewHolder {
        final TextView placeTypeIcon;
        final TextView placeName;
        final TextView placeOpenBadge;
        final TextView placeRating;
        final TextView placeDistance;
        final MaterialButton directionsButton;

        PlaceViewHolder(@NonNull View itemView) {
            super(itemView);
            placeTypeIcon = itemView.findViewById(R.id.icon_emoji);
            placeName = itemView.findViewById(R.id.place_name);
            placeOpenBadge = itemView.findViewById(R.id.open_badge);
            placeRating = itemView.findViewById(R.id.rating_stars);
            placeDistance = itemView.findViewById(R.id.distance_badge);
            directionsButton = itemView.findViewById(R.id.btn_directions);
        }
    }

    private static final class EventViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView cardRoot;
        final View categoryBand;
        final TextView categoryEmoji;
        final Chip categoryChip;
        final TextView priceBadge;
        final TextView title;
        final TextView dateTime;
        final TextView venue;
        final TextView attendees;
        final MaterialButton saveButton;
        final MaterialButton registerButton;

        EventViewHolder(@NonNull View itemView) {
            super(itemView);
            cardRoot = itemView.findViewById(R.id.eventCardRoot);
            categoryBand = itemView.findViewById(R.id.eventCategoryBand);
            categoryEmoji = itemView.findViewById(R.id.eventCategoryEmoji);
            categoryChip = itemView.findViewById(R.id.eventCategoryChip);
            priceBadge = itemView.findViewById(R.id.eventPriceBadge);
            title = itemView.findViewById(R.id.eventTitle);
            dateTime = itemView.findViewById(R.id.eventDateTime);
            venue = itemView.findViewById(R.id.eventVenue);
            attendees = itemView.findViewById(R.id.eventAttendees);
            saveButton = itemView.findViewById(R.id.eventSaveButton);
            registerButton = itemView.findViewById(R.id.eventRegisterButton);
        }
    }
}