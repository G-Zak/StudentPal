package com.example.studentpal.presenter.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.data.api.EventbriteApiClient;
import com.example.studentpal.presenter.activity.NotesScanActivity;
import com.example.studentpal.util.VoiceAssistantKeys;
import com.example.studentpal.domain.adapter.EventsAdapter;
import com.example.studentpal.domain.model.EventModel;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class EventsFragment extends Fragment {

    private View            loadingContainer;
    private View            emptyState;
    private RecyclerView    recyclerView;
    private EventsAdapter   adapter;
    private ChipGroup       chipGroup;
    private View            refreshBtn;
    private TabLayout       eventsMainTabLayout;
    private View            eventsPanel;
    private View            mapsContainer;

    private final EventbriteApiClient api = new EventbriteApiClient();
    private final Handler mainHandler     = new Handler(Looper.getMainLooper());

    // Full list cached — filtered locally per chip selection
    private final List<EventModel> allEvents = new ArrayList<>();
    private boolean loaded = false;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_events, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(root, savedInstanceState);

        loadingContainer = root.findViewById(R.id.eventsLoadingContainer);
        emptyState       = root.findViewById(R.id.eventsEmptyState);
        recyclerView     = root.findViewById(R.id.eventsRecyclerView);
        chipGroup        = root.findViewById(R.id.eventsCategoryChips);
        refreshBtn       = root.findViewById(R.id.eventsRefreshBtn);
        eventsMainTabLayout = root.findViewById(R.id.eventsMainTabLayout);
        eventsPanel      = root.findViewById(R.id.eventsPanel);
        mapsContainer    = root.findViewById(R.id.studyChatContainer);
        FloatingActionButton fabScanNote = root.findViewById(R.id.fabScanNote);
        fabScanNote.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotesScanActivity.class)));

        adapter = new EventsAdapter(new ArrayList<>());
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        // Filter chip changes — filter cached list in-memory (no extra API call)
        chipGroup.setOnCheckedStateChangeListener((group, ids) -> {
            if (!ids.isEmpty()) filterAndRender(ids.get(0));
        });

        refreshBtn.setOnClickListener(v -> {
            loaded = false;
            fetchEvents();
        });

        // Only fetch once per fragment lifecycle
        if (!loaded) fetchEvents();

        setupMainTabs();
        applyPendingVoiceTab();
    }

    private void setupMainTabs() {
        if (eventsMainTabLayout.getTabCount() > 0) {
            showEventsPanel();
            return;
        }
        eventsMainTabLayout.addTab(eventsMainTabLayout.newTab().setText(R.string.tab_events));
        eventsMainTabLayout.addTab(eventsMainTabLayout.newTab().setText("Maps"));
        showEventsPanel();
        eventsMainTabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 0) showEventsPanel();
                else showMapsPanel();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    private void showEventsPanel() {
        eventsPanel.setVisibility(View.VISIBLE);
        mapsContainer.setVisibility(View.GONE);
    }

    private void showMapsPanel() {
        eventsPanel.setVisibility(View.GONE);
        mapsContainer.setVisibility(View.VISIBLE);
    }

    private void applyPendingVoiceTab() {
        SharedPreferences p = requireContext().getSharedPreferences(
                VoiceAssistantKeys.PREFS_NAME, Context.MODE_PRIVATE);
        if (p.getInt(VoiceAssistantKeys.PENDING_EVENTS_SUBTAB, 0) != 1) return;
        p.edit().remove(VoiceAssistantKeys.PENDING_EVENTS_SUBTAB).apply();
        if (eventsMainTabLayout.getTabCount() > 1) {
            TabLayout.Tab t = eventsMainTabLayout.getTabAt(1);
            if (t != null) eventsMainTabLayout.selectTab(t);
            showMapsPanel();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        applyPendingVoiceTab();
    }

    // ── Fetch ─────────────────────────────────────────────────────────────

    private void fetchEvents() {
        showLoading();
        api.fetchEvents("", new EventbriteApiClient.EventsCallback() {
            @Override
            public void onSuccess(List<EventModel> events) {
                mainHandler.post(() -> {
                    if (!isAdded()) return;
                    allEvents.clear();
                    if (events != null) allEvents.addAll(events);
                    loaded = true;

                    // Apply active chip
                    int checkedId = chipGroup.getCheckedChipId();
                    filterAndRender(checkedId != View.NO_ID ? checkedId : R.id.chipEvAll);
                });
            }

            @Override
            public void onError(String message) {
                // onError is only called for truly unrecoverable cases now;
                // the API client returns mock data on failure.
                mainHandler.post(() -> {
                    if (!isAdded()) return;
                    showEmpty();
                });
            }
        });
    }

    // ── Filter ────────────────────────────────────────────────────────────

    private void filterAndRender(int chipId) {
        String keyword = chipKeyword(chipId);
        List<EventModel> filtered = new ArrayList<>();

        if (keyword.isEmpty()) {
            filtered.addAll(allEvents);
        } else {
            for (EventModel ev : allEvents) {
                String cat = ev.getCategoryName() != null
                        ? ev.getCategoryName().toLowerCase(java.util.Locale.US) : "";
                if (cat.contains(keyword)) filtered.add(ev);
            }
            if (filtered.isEmpty()) filtered.addAll(allEvents); // fallback to all
        }

        if (filtered.isEmpty()) showEmpty();
        else { adapter.submitList(filtered); showList(); }
    }

    private String chipKeyword(int chipId) {
        if (chipId == R.id.chipEvEdu)   return "edu";
        if (chipId == R.id.chipEvTech)  return "tech";
        if (chipId == R.id.chipEvBiz)   return "busi";
        if (chipId == R.id.chipEvArts)  return "art";
        if (chipId == R.id.chipEvMusic) return "music";
        return "";  // All
    }

    // ── UI state ──────────────────────────────────────────────────────────

    private void showLoading() {
        loadingContainer.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);
        recyclerView.setVisibility(View.GONE);
    }

    private void showEmpty() {
        loadingContainer.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
    }

    private void showList() {
        loadingContainer.setVisibility(View.GONE);
        emptyState.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);
    }
}
