package com.example.studentpal.domain.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class NoteModel {
    @SerializedName("id")
    private String id;

    @SerializedName("uid")
    private String uid;

    @SerializedName("title")
    private String title;

    @SerializedName("bodyText")
    private String bodyText;

    @SerializedName("audioPath")
    private String audioPath;

    @SerializedName("imagePath")
    private String imagePath;

    @SerializedName("linkedCourseId")
    private String linkedCourseId;

    @SerializedName("aiSummary")
    private String aiSummary;

    @SerializedName("tags")
    private List<String> tags;

    @SerializedName("createdAt")
    private Date createdAt;

    @SerializedName("updatedAt")
    private Date updatedAt;

    public NoteModel() {
        this.title = "Untitled";
        this.bodyText = "";
        this.aiSummary = "";
        this.tags = new ArrayList<>();
    }

    @Nullable
    public String getId() {
        return id;
    }

    public void setId(@Nullable String id) {
        this.id = id;
    }

    @Nullable
    public String getUid() {
        return uid;
    }

    public void setUid(@Nullable String uid) {
        this.uid = uid;
    }

    @NonNull
    public String getTitle() {
        return title != null && !title.trim().isEmpty() ? title : "Untitled";
    }

    public void setTitle(@Nullable String title) {
        this.title = title;
    }

    @NonNull
    public String getBodyText() {
        return bodyText != null ? bodyText : "";
    }

    public void setBodyText(@Nullable String bodyText) {
        this.bodyText = bodyText;
    }

    @Nullable
    public String getAudioPath() {
        return audioPath;
    }

    public void setAudioPath(@Nullable String audioPath) {
        this.audioPath = audioPath;
    }

    @Nullable
    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(@Nullable String imagePath) {
        this.imagePath = imagePath;
    }

    @Nullable
    public String getLinkedCourseId() {
        return linkedCourseId;
    }

    public void setLinkedCourseId(@Nullable String linkedCourseId) {
        this.linkedCourseId = linkedCourseId;
    }

    @NonNull
    public String getAiSummary() {
        return aiSummary != null ? aiSummary : "";
    }

    public void setAiSummary(@Nullable String aiSummary) {
        this.aiSummary = aiSummary;
    }

    @NonNull
    public List<String> getTags() {
        return tags != null ? tags : new ArrayList<>();
    }

    public void setTags(@Nullable List<String> tags) {
        this.tags = tags != null ? new ArrayList<>(tags) : new ArrayList<>();
    }

    @Nullable
    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(@Nullable Date createdAt) {
        this.createdAt = createdAt;
    }

    @Nullable
    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(@Nullable Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean hasAudio() {
        return audioPath != null && !audioPath.trim().isEmpty();
    }

    public boolean hasImage() {
        return imagePath != null && !imagePath.trim().isEmpty();
    }

    public boolean hasSummary() {
        return aiSummary != null && !aiSummary.trim().isEmpty();
    }

    @NonNull
    public String getPreviewText() {
        if (bodyText != null && !bodyText.trim().isEmpty()) {
            return bodyText.trim();
        }
        return aiSummary != null ? aiSummary.trim() : "";
    }
}