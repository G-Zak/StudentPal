package com.example.studentpal.domain.model;

import android.os.Parcel;
import android.os.Parcelable;

public class LearningStep implements Parcelable {
    private int    index;
    private String title;
    private String description;
    private String difficulty;      // BEGINNER / INTERMEDIATE / ADVANCED / EXPERT
    private int    estimatedMinutes;
    private boolean completed;

    public LearningStep() {}

    public LearningStep(int index, String title, String description,
                        String difficulty, int estimatedMinutes) {
        this.index            = index;
        this.title            = title;
        this.description      = description;
        this.difficulty       = difficulty;
        this.estimatedMinutes = estimatedMinutes;
        this.completed        = false;
    }

    // ── Parcelable ──────────────────────────────────────────────────────
    protected LearningStep(Parcel in) {
        index            = in.readInt();
        title            = in.readString();
        description      = in.readString();
        difficulty       = in.readString();
        estimatedMinutes = in.readInt();
        completed        = in.readByte() != 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(index);
        dest.writeString(title);
        dest.writeString(description);
        dest.writeString(difficulty);
        dest.writeInt(estimatedMinutes);
        dest.writeByte((byte) (completed ? 1 : 0));
    }

    @Override public int describeContents() { return 0; }

    public static final Creator<LearningStep> CREATOR = new Creator<LearningStep>() {
        @Override public LearningStep createFromParcel(Parcel in) { return new LearningStep(in); }
        @Override public LearningStep[] newArray(int size) { return new LearningStep[size]; }
    };

    // ── Accessors ───────────────────────────────────────────────────────
    public int     getIndex()            { return index; }
    public void    setIndex(int v)       { this.index = v; }
    public String  getTitle()            { return title; }
    public void    setTitle(String v)    { this.title = v; }
    public String  getDescription()      { return description; }
    public void    setDescription(String v) { this.description = v; }
    public String  getDifficulty()       { return difficulty; }
    public void    setDifficulty(String v) { this.difficulty = v; }
    public int     getEstimatedMinutes() { return estimatedMinutes; }
    public void    setEstimatedMinutes(int v) { this.estimatedMinutes = v; }
    public boolean isCompleted()         { return completed; }
    public void    setCompleted(boolean v) { this.completed = v; }
}
