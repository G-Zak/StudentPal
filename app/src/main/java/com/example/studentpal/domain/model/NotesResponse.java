package com.example.studentpal.domain.model;

import java.util.ArrayList;
import java.util.List;

public class NotesResponse {
    private List<NoteModel> notes = new ArrayList<>();

    public List<NoteModel> getNotes() {
        return notes;
    }

    public void setNotes(List<NoteModel> notes) {
        this.notes = notes != null ? notes : new ArrayList<>();
    }
}