package com.example.studentpal.domain.model;

import androidx.annotation.Nullable;

public class NoteEnvelope {
    private String id;
    private NoteModel note;

    @Nullable
    public String getId() {
        return id;
    }

    public void setId(@Nullable String id) {
        this.id = id;
    }

    @Nullable
    public NoteModel getNote() {
        return note;
    }

    public void setNote(@Nullable NoteModel note) {
        this.note = note;
    }
}