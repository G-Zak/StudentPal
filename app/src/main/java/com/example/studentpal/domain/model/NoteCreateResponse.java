package com.example.studentpal.domain.model;

import com.google.gson.annotations.SerializedName;

public class NoteCreateResponse {
    @SerializedName("noteId")
    private String noteId;

    @SerializedName("title")
    private String title;

    @SerializedName("createdAt")
    private String createdAt;

    public String getNoteId() {
        return noteId;
    }

    public void setNoteId(String noteId) {
        this.noteId = noteId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
