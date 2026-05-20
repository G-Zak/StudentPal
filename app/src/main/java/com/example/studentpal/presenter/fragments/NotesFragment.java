package com.example.studentpal.presenter.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.data.api.GeminiNotesHelper;
import com.example.studentpal.data.repository.FirestoreNotesRepository;
import com.example.studentpal.domain.ViewModel.NotesViewModel;
import com.example.studentpal.domain.adapter.NotesAdapter;
import com.example.studentpal.domain.model.NoteModel;
import com.example.studentpal.presenter.activity.ScanNoteActivity;
import com.example.studentpal.presenter.activity.TypeNoteActivity;
import com.example.studentpal.presenter.activity.VoiceNoteActivity;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class NotesFragment extends Fragment {

    private enum SortMode {
        NEWEST,
        OLDEST,
        COURSE
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, Runnable> pendingDeleteCallbacks = new HashMap<>();
    private final List<NoteModel> allNotes = new ArrayList<>();

    private NotesViewModel viewModel;
    private NotesAdapter adapter;
    private RecyclerView recyclerView;
    private SearchView searchView;
    private TextView toolbarTitle;
    private ImageButton searchButton;
    private ImageButton sortButton;
    private LinearLayout emptyState;
    private LinearLayout skeletonContainer;
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeRefreshLayout;
    private SortMode sortMode = SortMode.NEWEST;
    private String currentQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notes, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new NotesViewModel();

        recyclerView = view.findViewById(R.id.rvNotes);
        searchView = view.findViewById(R.id.notesSearchView);
        toolbarTitle = view.findViewById(R.id.notesToolbarTitle);
        searchButton = view.findViewById(R.id.notesSearchButton);
        sortButton = view.findViewById(R.id.notesSortButton);
        emptyState = view.findViewById(R.id.notesEmptyState);
        skeletonContainer = view.findViewById(R.id.notesSkeletonContainer);
        swipeRefreshLayout = view.findViewById(R.id.notesSwipeRefresh);
        ExtendedFloatingActionButton fab = view.findViewById(R.id.fabNewNote);

        adapter = new NotesAdapter(new NotesAdapter.Listener() {
            @Override
            public void onNoteClick(@NonNull NoteModel note) {
                if (note.hasSummary()) {
                    adapter.toggleSummary(note);
                } else {
                    Snackbar.make(requireView(), "Long press a note for actions", Snackbar.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onNoteLongPress(@NonNull View anchor, @NonNull NoteModel note) {
                showContextMenu(anchor, note);
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setItemAnimator(new DefaultItemAnimator());
        recyclerView.setAdapter(adapter);

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) {
                    return;
                }
                NoteModel note = adapter.getCurrentList().get(position);
                scheduleDelete(note);
            }
        }).attachToRecyclerView(recyclerView);

        swipeRefreshLayout.setOnRefreshListener(() -> viewModel.refreshNotes());

        searchButton.setOnClickListener(v -> showSearch());
        sortButton.setOnClickListener(v -> showSortMenu(v));
        fab.setOnClickListener(v -> showSpeedDial());

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                currentQuery = query != null ? query.trim() : "";
                applyFilters();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                currentQuery = newText != null ? newText.trim() : "";
                applyFilters();
                return true;
            }
        });
        searchView.setOnCloseListener(() -> {
            hideSearch();
            currentQuery = "";
            applyFilters();
            return false;
        });

        viewModel.getNotes().observe(getViewLifecycleOwner(), notes -> {
            allNotes.clear();
            if (notes != null) {
                allNotes.addAll(notes);
            }
            applyFilters();
        });
        viewModel.getLoading().observe(getViewLifecycleOwner(), this::renderLoading);
        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (!TextUtils.isEmpty(message) && isAdded()) {
                Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG).show();
            }
        });

        showSkeleton();
        viewModel.refreshNotes();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh list whenever the fragment becomes visible (e.g. returning from note editor)
        if (viewModel != null) viewModel.refreshNotes();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        for (Runnable runnable : pendingDeleteCallbacks.values()) {
            handler.removeCallbacks(runnable);
        }
        pendingDeleteCallbacks.clear();
    }

    private void renderLoading(@Nullable Boolean loading) {
        boolean isLoading = loading != null && loading;
        swipeRefreshLayout.setRefreshing(isLoading);
        if (isLoading) {
            showSkeleton();
        } else {
            hideSkeleton();
        }
    }

    private void applyFilters() {
        List<NoteModel> filtered = new ArrayList<>();
        for (NoteModel note : allNotes) {
            if (matchesQuery(note, currentQuery)) {
                filtered.add(note);
            }
        }

        sortNotes(filtered);
        adapter.submitList(new ArrayList<>(filtered));

        boolean hasItems = !filtered.isEmpty();
        recyclerView.setVisibility(hasItems ? View.VISIBLE : View.VISIBLE);
        emptyState.setVisibility(hasItems ? View.GONE : View.VISIBLE);
        if (hasItems) {
            emptyState.bringToFront();
        }
    }

    private boolean matchesQuery(@NonNull NoteModel note, @NonNull String query) {
        if (query.isEmpty()) {
            return true;
        }
        String lower = query.toLowerCase(Locale.getDefault());
        return safeLower(note.getTitle()).contains(lower)
                || safeLower(note.getBodyText()).contains(lower)
                || safeLower(note.getPreviewText()).contains(lower);
    }

    private void sortNotes(@NonNull List<NoteModel> notes) {
        Comparator<NoteModel> dateDesc = (left, right) -> compareDates(right.getCreatedAt(), left.getCreatedAt());
        Comparator<NoteModel> dateAsc = (left, right) -> compareDates(left.getCreatedAt(), right.getCreatedAt());
        Comparator<NoteModel> courseComparator = (left, right) -> {
            Collator collator = Collator.getInstance(Locale.getDefault());
            String leftCourse = left.getLinkedCourseId() != null ? left.getLinkedCourseId() : "";
            String rightCourse = right.getLinkedCourseId() != null ? right.getLinkedCourseId() : "";
            int byCourse = collator.compare(leftCourse, rightCourse);
            if (byCourse != 0) {
                return byCourse;
            }
            return compareDates(right.getCreatedAt(), left.getCreatedAt());
        };

        switch (sortMode) {
            case OLDEST:
                Collections.sort(notes, dateAsc);
                break;
            case COURSE:
                Collections.sort(notes, courseComparator);
                break;
            case NEWEST:
            default:
                Collections.sort(notes, dateDesc);
                break;
        }
    }

    private int compareDates(@Nullable Date left, @Nullable Date right) {
        long leftValue = left != null ? left.getTime() : Long.MIN_VALUE;
        long rightValue = right != null ? right.getTime() : Long.MIN_VALUE;
        return Long.compare(leftValue, rightValue);
    }

    private String safeLower(@Nullable String value) {
        return value == null ? "" : value.toLowerCase(Locale.getDefault());
    }

    private void showSearch() {
        toolbarTitle.setVisibility(View.GONE);
        searchView.setVisibility(View.VISIBLE);
        searchView.setIconified(false);
        searchView.requestFocus();
    }

    private void hideSearch() {
        searchView.setQuery("", false);
        searchView.setIconified(true);
        searchView.setVisibility(View.GONE);
        toolbarTitle.setVisibility(View.VISIBLE);
    }

    private void showSortMenu(@NonNull View anchor) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenuInflater().inflate(R.menu.note_sort_menu, menu.getMenu());
        menu.setOnMenuItemClickListener(this::onSortMenuItemClicked);
        menu.show();
    }

    private boolean onSortMenuItemClicked(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.sort_newest) {
            sortMode = SortMode.NEWEST;
        } else if (itemId == R.id.sort_oldest) {
            sortMode = SortMode.OLDEST;
        } else if (itemId == R.id.sort_course) {
            sortMode = SortMode.COURSE;
        } else {
            return false;
        }
        applyFilters();
        return true;
    }

    private void showSpeedDial() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheet = LayoutInflater.from(requireContext()).inflate(R.layout.bottom_sheet_speed_dial, null);
        MaterialButton typeButton = sheet.findViewById(R.id.speedDialTypeNote);
        MaterialButton scanButton = sheet.findViewById(R.id.speedDialScanNote);
        MaterialButton voiceButton = sheet.findViewById(R.id.speedDialVoiceNote);

        typeButton.setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(requireContext(), TypeNoteActivity.class));
        });
        scanButton.setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(requireContext(), ScanNoteActivity.class));
        });
        voiceButton.setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(requireContext(), VoiceNoteActivity.class));
        });

        dialog.setContentView(sheet);
        dialog.show();
    }

    private void showContextMenu(@NonNull View anchor, @NonNull NoteModel note) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenuInflater().inflate(R.menu.note_context_menu, menu.getMenu());
        menu.setOnMenuItemClickListener(item -> handleContextAction(item, note));
        menu.show();
    }

    private boolean handleContextAction(@NonNull MenuItem item, @NonNull NoteModel note) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_edit_note) {
            openEditor(note);
            return true;
        } else if (itemId == R.id.action_share_note) {
            shareNote(note);
            return true;
        } else if (itemId == R.id.action_delete_note) {
            scheduleDelete(note);
            return true;
        } else if (itemId == R.id.action_link_course) {
            Snackbar.make(requireView(), "Link to course coming soon", Snackbar.LENGTH_SHORT).show();
            return true;
        } else if (itemId == R.id.action_summarize_note) {
            summarizeNoteWithAi(note);
            return true;
        }
        return false;
    }

    private void openEditor(@NonNull NoteModel note) {
        Intent intent = new Intent(requireContext(), TypeNoteActivity.class);
        intent.putExtra(TypeNoteActivity.EXTRA_NOTE_ID, note.getId());
        intent.putExtra(TypeNoteActivity.EXTRA_NOTE_TITLE, note.getTitle());
        intent.putExtra(TypeNoteActivity.EXTRA_NOTE_BODY, note.getBodyText());
        intent.putExtra(TypeNoteActivity.EXTRA_NOTE_COURSE, note.getLinkedCourseId());
        intent.putExtra(TypeNoteActivity.EXTRA_NOTE_SUMMARY, note.getAiSummary());
        startActivity(intent);
    }

    private void shareNote(@NonNull NoteModel note) {
        StringBuilder builder = new StringBuilder();
        builder.append(note.getTitle()).append("\n\n");
        builder.append(note.getBodyText());
        if (note.hasSummary()) {
            builder.append("\n\nAI Summary:\n").append(note.getAiSummary());
        }
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, note.getTitle());
        shareIntent.putExtra(Intent.EXTRA_TEXT, builder.toString());
        startActivity(Intent.createChooser(shareIntent, "Share note"));
    }

    private void scheduleDelete(@NonNull NoteModel note) {
        String noteId = note.getId();
        if (TextUtils.isEmpty(noteId)) {
            Snackbar.make(requireView(), "This note cannot be deleted", Snackbar.LENGTH_SHORT).show();
            return;
        }

        int previousIndex = allNotes.indexOf(note);
        if (previousIndex >= 0) {
            allNotes.remove(previousIndex);
            applyFilters();
        }

        Runnable pending = () -> viewModel.deleteNote(noteId, new NotesViewModel.ActionCallback() {
            @Override
            public void onSuccess() {
                pendingDeleteCallbacks.remove(noteId);
                if (isAdded()) {
                    Snackbar.make(requireView(), "Note deleted", Snackbar.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(@NonNull String message) {
                pendingDeleteCallbacks.remove(noteId);
                if (!allNotes.contains(note)) {
                    allNotes.add(note);
                    applyFilters();
                }
                if (isAdded()) {
                    Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG).show();
                }
            }
        });

        pendingDeleteCallbacks.put(noteId, pending);
        handler.postDelayed(pending, 5000L);

        Snackbar snackbar = Snackbar.make(requireView(), "Note deleted", Snackbar.LENGTH_LONG);
        snackbar.setDuration(5000);
        snackbar.setAction("Undo", v -> {
            Runnable callback = pendingDeleteCallbacks.remove(noteId);
            if (callback != null) {
                handler.removeCallbacks(callback);
            }
            if (!allNotes.contains(note)) {
                allNotes.add(note);
                applyFilters();
            }
        });
        snackbar.addCallback(new Snackbar.Callback() {
            @Override
            public void onDismissed(Snackbar transientBottomBar, int event) {
                if (pendingDeleteCallbacks.containsKey(noteId)) {
                    pendingDeleteCallbacks.remove(noteId);
                }
            }
        });
        snackbar.show();
    }

    private void summarizeNoteWithAi(@NonNull NoteModel note) {
        if (note.getId() == null) return;
        String body = note.getBodyText();
        if (body == null || body.trim().isEmpty()) {
            Snackbar.make(requireView(), "Note has no text to summarize", Snackbar.LENGTH_SHORT).show();
            return;
        }

        Snackbar.make(requireView(), "✨ Summarizing with AI...", Snackbar.LENGTH_LONG).show();

        GeminiNotesHelper.summarizeStudentNotes(body, new GeminiNotesHelper.Callback() {
            @Override
            public void onSuccess(String markdownPlainText) {
                if (!isAdded()) return;
                // Save summary back to Firestore
                new FirestoreNotesRepository().updateNote(
                        note.getId(),
                        note.getTitle(),
                        note.getBodyText(),
                        note.getAudioPath(),
                        note.getImagePath(),
                        note.getLinkedCourseId(),
                        markdownPlainText,
                        new FirestoreNotesRepository.SaveCallback() {
                            @Override
                            public void onSuccess(@NonNull com.example.studentpal.domain.model.NoteModel updatedNote) {
                                if (!isAdded()) return;
                                Snackbar.make(requireView(), "Summary saved!", Snackbar.LENGTH_SHORT).show();
                                viewModel.refreshNotes();
                            }
                            @Override
                            public void onError(@NonNull String error) {
                                if (!isAdded()) return;
                                Snackbar.make(requireView(), "Saved locally: " + markdownPlainText.substring(0, Math.min(60, markdownPlainText.length())), Snackbar.LENGTH_LONG).show();
                            }
                        }
                );
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Snackbar.make(requireView(), "AI error: " + message, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    private void showSkeleton() {
        skeletonContainer.removeAllViews();
        skeletonContainer.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        emptyState.setVisibility(View.GONE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < 3; i++) {
            View card = inflater.inflate(R.layout.item_note_skeleton, skeletonContainer, false);
            Animation shimmer = new AlphaAnimation(0.45f, 1f);
            shimmer.setDuration(700);
            shimmer.setRepeatMode(Animation.REVERSE);
            shimmer.setRepeatCount(Animation.INFINITE);
            card.startAnimation(shimmer);
            skeletonContainer.addView(card);
        }
    }

    private void hideSkeleton() {
        skeletonContainer.clearAnimation();
        skeletonContainer.removeAllViews();
        skeletonContainer.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);
    }
}
