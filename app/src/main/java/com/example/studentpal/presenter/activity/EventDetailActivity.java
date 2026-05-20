package com.example.studentpal.presenter.activity;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.studentpal.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.gson.Gson;

import java.util.HashMap;
import java.util.Map;

public class EventDetailActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_JSON = "event_json";

    // Simple inline POJO (mirrors EventModel fields for Gson deserialization)
    private static class Ev {
        String id, title, description, startFormatted, venueName, venueAddress,
               url, price, categoryName;
        boolean free;
        int attendeeCount;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_detail);

        // Parse event from JSON extra
        String json = getIntent().getStringExtra(EXTRA_EVENT_JSON);
        Ev ev = null;
        if (json != null) {
            try { ev = new Gson().fromJson(json, Ev.class); } catch (Exception ignored) {}
        }

        // Toolbar back
        Toolbar toolbar = findViewById(R.id.eventDetailToolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayShowTitleEnabled(false);
        toolbar.setNavigationOnClickListener(v -> finish());

        if (ev == null) { finish(); return; }

        // ── Category colour ──────────────────────────────────────────────
        String cat = ev.categoryName != null ? ev.categoryName : "Event";
        int bandColor = categoryColor(cat);

        findViewById(R.id.detailCategoryBand).setBackgroundColor(bandColor);

        Chip catChip = findViewById(R.id.detailCategoryChip);
        catChip.setText(cat);
        catChip.setChipBackgroundColor(
            android.content.res.ColorStateList.valueOf(bandColor));
        catChip.setTextColor(Color.WHITE);

        // ── Price badge ──────────────────────────────────────────────────
        TextView priceBadge = findViewById(R.id.detailPriceBadge);
        priceBadge.setText(ev.free ? "FREE" : (ev.price != null ? ev.price : "PAID"));
        priceBadge.setTextColor(ev.free
            ? getColor(R.color.diff_beginner)
            : getColor(R.color.diff_advanced));

        // ── Content ──────────────────────────────────────────────────────
        ((TextView) findViewById(R.id.detailTitle))
            .setText(ev.title != null ? ev.title : "Untitled Event");

        ((TextView) findViewById(R.id.detailDateTime))
            .setText(ev.startFormatted != null ? ev.startFormatted : "Date TBD");

        StringBuilder venue = new StringBuilder();
        if (ev.venueName != null && !ev.venueName.isEmpty()) venue.append(ev.venueName);
        if (ev.venueAddress != null && !ev.venueAddress.isEmpty()) {
            if (venue.length() > 0) venue.append("\n");
            venue.append(ev.venueAddress);
        }
        ((TextView) findViewById(R.id.detailVenue))
            .setText(venue.length() > 0 ? venue.toString() : "Casablanca");

        ((TextView) findViewById(R.id.detailAttendees))
            .setText(ev.attendeeCount > 0 ? ev.attendeeCount + " people" : "Open event");

        String desc = ev.description != null && !ev.description.isEmpty()
            ? ev.description
            : "Join us for " + (ev.title != null ? ev.title : "this event") + " in Casablanca.";
        ((TextView) findViewById(R.id.detailDescription)).setText(desc);

        // ── Save button ──────────────────────────────────────────────────
        MaterialButton saveBtn = findViewById(R.id.detailSaveButton);
        Ev finalEv = ev;
        saveBtn.setOnClickListener(v -> saveEvent(finalEv, saveBtn));

        // ── Register button ──────────────────────────────────────────────
        MaterialButton registerBtn = findViewById(R.id.detailRegisterButton);
        registerBtn.setOnClickListener(v -> {
            String url = finalEv.url;
            if (url != null && !url.isEmpty() && !url.equals("https://www.eventbrite.com")) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } else {
                // Search Eventbrite for this event by name
                String query = Uri.encode(finalEv.title != null ? finalEv.title : "events casablanca");
                startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.eventbrite.com/d/morocco--casablanca/" + query + "/")));
            }
        });
    }

    // ── Firestore save ────────────────────────────────────────────────────

    private void saveEvent(Ev ev, MaterialButton btn) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Sign in to save events", Toast.LENGTH_SHORT).show();
            return;
        }
        Map<String, Object> data = new HashMap<>();
        data.put("id",    ev.id);
        data.put("title", ev.title);
        data.put("url",   ev.url);
        data.put("date",  ev.startFormatted);
        data.put("venue", ev.venueName);
        data.put("savedAt", FieldValue.serverTimestamp());

        String docId = (ev.id != null && !ev.id.isEmpty()) ? ev.id : ev.title;
        FirebaseFirestore.getInstance()
            .collection("users").document(user.getUid())
            .collection("savedEvents").document(docId)
            .set(data, SetOptions.merge())
            .addOnSuccessListener(v -> {
                btn.setText("Saved ✓");
                btn.setEnabled(false);
            })
            .addOnFailureListener(e ->
                Toast.makeText(this, "Could not save event", Toast.LENGTH_SHORT).show());
    }

    // ── Styling ───────────────────────────────────────────────────────────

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
