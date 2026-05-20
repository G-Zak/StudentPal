package com.example.studentpal.domain.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

public class CreateNoteRequest {
    @SerializedName("title")
    public String title;

    @SerializedName("bodyText")
    public String bodyText;

    @SerializedName("audioPath")
    public String audioPath;

    @SerializedName("imagePath")
    public String imagePath;

    @SerializedName("linkedCourseId")
    public String linkedCourseId;

    @SerializedName("aiSummary")
    public String aiSummary;

    public CreateNoteRequest(@Nullable String title,
                             @Nullable String bodyText,
                             @Nullable String audioPath,
                             @Nullable String imagePath,
                             @Nullable String linkedCourseId,
                             @Nullable String aiSummary) {
        this.title = title != null && !title.trim().isEmpty() ? title.trim() : null;
        this.bodyText = bodyText != null && !bodyText.trim().isEmpty() ? bodyText.trim() : null;
        this.audioPath = audioPath != null && !audioPath.trim().isEmpty() ? audioPath.trim() : null;
        this.imagePath = imagePath != null && !imagePath.trim().isEmpty() ? imagePath.trim() : null;
        this.linkedCourseId = linkedCourseId != null && !linkedCourseId.trim().isEmpty() ? linkedCourseId.trim() : null;
        this.aiSummary = aiSummary != null && !aiSummary.trim().isEmpty() ? aiSummary.trim() : null;
    }

    public static CreateNoteRequest typedNote(@Nullable String title,
                                              @Nullable String bodyText,
                                              @Nullable String linkedCourseId) {
        return new CreateNoteRequest(title, bodyText, null, null, linkedCourseId, null);
    }
}