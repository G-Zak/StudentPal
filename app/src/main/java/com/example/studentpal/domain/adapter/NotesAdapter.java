package com.example.studentpal.domain.adapter;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.domain.model.NoteModel;
import com.google.android.material.chip.Chip;
import com.google.android.material.card.MaterialCardView;

import java.text.DateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class NotesAdapter extends ListAdapter<NoteModel, NotesAdapter.NoteViewHolder> {

    public interface Listener {
        void onNoteClick(@NonNull NoteModel note);
        void onNoteLongPress(@NonNull View anchor, @NonNull NoteModel note);
    }

    private final Listener listener;
    private final Set<String> expandedSummaryIds = new HashSet<>();

    public NotesAdapter(@NonNull Listener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note_card, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    @Override
    public void onViewRecycled(@NonNull NoteViewHolder holder) {
        super.onViewRecycled(holder);
        holder.summaryCard.setVisibility(View.GONE);
    }

    public void toggleSummary(@NonNull NoteModel note) {
        String id = note.getId();
        if (TextUtils.isEmpty(id)) {
            return;
        }
        if (expandedSummaryIds.contains(id)) {
            expandedSummaryIds.remove(id);
        } else {
            expandedSummaryIds.add(id);
        }
        int position = getPositionForId(id);
        if (position != RecyclerView.NO_POSITION) {
            notifyItemChanged(position);
        }
    }

    public boolean isSummaryExpanded(@NonNull NoteModel note) {
        return !TextUtils.isEmpty(note.getId()) && expandedSummaryIds.contains(note.getId());
    }

    public void setSummaryExpanded(@NonNull NoteModel note, boolean expanded) {
        if (TextUtils.isEmpty(note.getId())) {
            return;
        }
        if (expanded) {
            expandedSummaryIds.add(note.getId());
        } else {
            expandedSummaryIds.remove(note.getId());
        }
    }

    private int getPositionForId(@NonNull String id) {
        for (int i = 0; i < getCurrentList().size(); i++) {
            NoteModel item = getCurrentList().get(i);
            if (id.equals(item.getId())) {
                return i;
            }
        }
        return RecyclerView.NO_POSITION;
    }

    private static final DiffUtil.ItemCallback<NoteModel> DIFF_CALLBACK = new DiffUtil.ItemCallback<NoteModel>() {
        @Override
        public boolean areItemsTheSame(@NonNull NoteModel oldItem, @NonNull NoteModel newItem) {
            if (oldItem.getId() == null || newItem.getId() == null) {
                return false;
            }
            return oldItem.getId().equals(newItem.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull NoteModel oldItem, @NonNull NoteModel newItem) {
            return safeEquals(oldItem.getTitle(), newItem.getTitle())
                    && safeEquals(oldItem.getBodyText(), newItem.getBodyText())
                    && safeEquals(oldItem.getAudioPath(), newItem.getAudioPath())
                    && safeEquals(oldItem.getImagePath(), newItem.getImagePath())
                    && safeEquals(oldItem.getLinkedCourseId(), newItem.getLinkedCourseId())
                    && safeEquals(oldItem.getAiSummary(), newItem.getAiSummary())
                    && safeEquals(oldItem.getCreatedAt(), newItem.getCreatedAt());
        }

        private boolean safeEquals(Object a, Object b) {
            return a == b || (a != null && a.equals(b));
        }
    };

    final class NoteViewHolder extends RecyclerView.ViewHolder {
        final View colorStrip;
        final TextView title;
        final TextView date;
        final TextView body;
        final Chip summaryChip;
        final Chip courseChip;
        final ImageView audioIcon;
        final ImageView scanIcon;
        final MaterialCardView summaryCard;
        final TextView summaryText;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            colorStrip = itemView.findViewById(R.id.noteColorStrip);
            title = itemView.findViewById(R.id.noteTitle);
            date = itemView.findViewById(R.id.noteDate);
            body = itemView.findViewById(R.id.noteBody);
            summaryChip = itemView.findViewById(R.id.noteSummaryChip);
            courseChip = itemView.findViewById(R.id.noteCourseChip);
            audioIcon = itemView.findViewById(R.id.noteAudioIcon);
            scanIcon = itemView.findViewById(R.id.noteScanIcon);
            summaryCard = itemView.findViewById(R.id.noteSummaryCard);
            summaryText = itemView.findViewById(R.id.noteSummaryText);
        }

        void bind(@NonNull NoteModel note) {
            title.setText(note.getTitle());
            body.setText(note.getPreviewText());
            date.setText(formatDate(note.getCreatedAt()));

            boolean hasCourse = !TextUtils.isEmpty(note.getLinkedCourseId());
            courseChip.setVisibility(hasCourse ? View.VISIBLE : View.GONE);
            courseChip.setText(hasCourse ? note.getLinkedCourseId() : "");

            audioIcon.setVisibility(note.hasAudio() ? View.VISIBLE : View.GONE);
            scanIcon.setVisibility(note.hasImage() ? View.VISIBLE : View.GONE);

            boolean showSummary = note.hasSummary();
            summaryChip.setVisibility(showSummary ? View.VISIBLE : View.GONE);
            summaryCard.setVisibility(showSummary && isSummaryExpanded(note) ? View.VISIBLE : View.GONE);
            summaryText.setText(note.getAiSummary());

            int stripColor = colorFor(note);
            if (colorStrip.getBackground() instanceof GradientDrawable) {
                ((GradientDrawable) colorStrip.getBackground()).setColor(stripColor);
            } else {
                colorStrip.setBackgroundColor(stripColor);
            }

            itemView.setOnClickListener(v -> listener.onNoteClick(note));
            itemView.setOnLongClickListener(v -> {
                listener.onNoteLongPress(itemView, note);
                return true;
            });
            summaryChip.setOnClickListener(v -> toggleSummary(note));
        }

        private int colorFor(@NonNull NoteModel note) {
            String seed = note.getLinkedCourseId();
            if (TextUtils.isEmpty(seed)) {
                return ContextCompat.getColor(itemView.getContext(), R.color.diff_beginner);
            }

            int index = Math.abs(seed.hashCode()) % 4;
            switch (index) {
                case 1:
                    return ContextCompat.getColor(itemView.getContext(), R.color.colorPrimaryNew);
                case 2:
                    return ContextCompat.getColor(itemView.getContext(), R.color.diff_advanced);
                case 3:
                    return ContextCompat.getColor(itemView.getContext(), R.color.diff_expert);
                case 0:
                default:
                    return ContextCompat.getColor(itemView.getContext(), R.color.diff_beginner);
            }
        }

        private String formatDate(Date dateValue) {
            if (dateValue == null) {
                return "";
            }
            return DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(dateValue);
        }
    }
}