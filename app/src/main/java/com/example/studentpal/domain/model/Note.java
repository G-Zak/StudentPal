package com.example.studentpal.domain.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Firestore note document under {@code users/{uid}/notes/{noteId}}.
 */
public class Note {

    @Nullable
    private String id;
    @NonNull
    private String text;
    @Nullable
    private String imageUrl;
    @Nullable
    private Timestamp createdAt;
    @Nullable
    private String sourceCourse;
    @Nullable
    private String aiSummary;
    @NonNull
    private List<String> tags;

    public Note() {
        this.text = "";
        this.aiSummary = "";
        this.tags = new ArrayList<>();
    }

    public Note(@Nullable String id, @NonNull String text, @Nullable String imageUrl,
                 @Nullable Timestamp createdAt, @Nullable String sourceCourse,
                 @Nullable String aiSummary, @Nullable List<String> tags) {
        this.id = id;
        this.text = text;
        this.imageUrl = imageUrl;
        this.createdAt = createdAt;
        this.sourceCourse = sourceCourse;
        this.aiSummary = aiSummary != null ? aiSummary : "";
        this.tags = tags != null ? new ArrayList<>(tags) : new ArrayList<>();
    }

    @Nullable
    public String getId() {
        return id;
    }

    public void setId(@Nullable String id) {
        this.id = id;
    }

    @NonNull
    public String getText() {
        return text;
    }

    public void setText(@NonNull String text) {
        this.text = text;
    }

    @Nullable
    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(@Nullable String imageUrl) {
        this.imageUrl = imageUrl;
    }

    @Nullable
    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(@Nullable Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    @Nullable
    public String getSourceCourse() {
        return sourceCourse;
    }

    public void setSourceCourse(@Nullable String sourceCourse) {
        this.sourceCourse = sourceCourse;
    }

    @Nullable
    public String getAiSummary() {
        return aiSummary;
    }

    public void setAiSummary(@Nullable String aiSummary) {
        this.aiSummary = aiSummary != null ? aiSummary : "";
    }

    @NonNull
    public List<String> getTags() {
        return tags;
    }

    public void setTags(@Nullable List<String> tags) {
        this.tags = tags != null ? new ArrayList<>(tags) : new ArrayList<>();
    }

    /**
     * Fields for merge/set excluding {@code createdAt} (caller adds server timestamp when needed).
     */
    @NonNull
    public Map<String, Object> toMapForWrite() {
        Map<String, Object> m = new HashMap<>();
        m.put("text", text);
        m.put("imageUrl", imageUrl != null ? imageUrl : "");
        m.put("sourceCourse", sourceCourse);
        m.put("aiSummary", aiSummary != null ? aiSummary : "");
        m.put("tags", tags);
        return m;
    }

    @NonNull
    @SuppressWarnings("unchecked")
    public static Note fromSnapshot(@NonNull DocumentSnapshot doc) {
        Note n = new Note();
        n.setId(doc.getId());
        String t = doc.getString("text");
        n.setText(t != null ? t : "");
        n.setImageUrl(doc.getString("imageUrl"));
        n.setCreatedAt(doc.getTimestamp("createdAt"));
        n.setSourceCourse(doc.getString("sourceCourse"));
        n.setAiSummary(doc.getString("aiSummary"));
        List<String> tagList = (List<String>) doc.get("tags");
        n.setTags(tagList);
        return n;
    }
}
