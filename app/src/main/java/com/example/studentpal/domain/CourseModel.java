package com.example.studentpal.domain;

import android.os.Parcel;
import android.os.Parcelable;

import com.example.studentpal.domain.model.LearningStep;

import java.util.ArrayList;
import java.util.List;

/**
 * Full course model – Parcelable so it can be passed between activities.
 * Legacy fields (durationWeeks / learningPath as strings) kept for
 * backward compatibility with existing GeminiService cache.
 */
public class CourseModel implements Parcelable {

    // ── Core fields ──────────────────────────────────────────────────────
    private String id;
    private String title;
    private String description;
    private String emoji;
    private String category;
    private String difficultyLevel;   // BEGINNER / INTERMEDIATE / ADVANCED / EXPERT
    private int    totalWeeks;
    private int    totalSteps;
    private int    completedSteps;
    private String fieldTag;          // which interest/subject this belongs to
    private long   createdAt;

    /** Structured learning path (new). */
    private List<LearningStep> learningPath;

    // ── Legacy fields (kept to not break GeminiService JSON cache) ───────
    private int    durationWeeks;     // same as totalWeeks, kept for Gson compat
    private int    progressPercent;   // derived, not stored

    // ── Constructors ─────────────────────────────────────────────────────
    public CourseModel() {
        this.learningPath = new ArrayList<>();
    }

    /** Legacy constructor used by GeminiService fallback. */
    public CourseModel(String title, String description, int durationWeeks,
                       String difficultyLevel, String emoji, List<String> legacyPath) {
        this.title          = title;
        this.description    = description;
        this.durationWeeks  = durationWeeks;
        this.totalWeeks     = durationWeeks;
        this.difficultyLevel = difficultyLevel;
        this.emoji          = emoji;
        this.learningPath   = buildStepsFromStrings(legacyPath, difficultyLevel);
        this.totalSteps     = this.learningPath.size();
        this.createdAt      = System.currentTimeMillis();
    }

    // ── Parcelable ───────────────────────────────────────────────────────
    protected CourseModel(Parcel in) {
        id             = in.readString();
        title          = in.readString();
        description    = in.readString();
        emoji          = in.readString();
        category       = in.readString();
        difficultyLevel = in.readString();
        totalWeeks     = in.readInt();
        totalSteps     = in.readInt();
        completedSteps = in.readInt();
        fieldTag       = in.readString();
        createdAt      = in.readLong();
        learningPath   = in.createTypedArrayList(LearningStep.CREATOR);
        durationWeeks  = in.readInt();
        progressPercent = in.readInt();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(title);
        dest.writeString(description);
        dest.writeString(emoji);
        dest.writeString(category);
        dest.writeString(difficultyLevel);
        dest.writeInt(totalWeeks);
        dest.writeInt(totalSteps);
        dest.writeInt(completedSteps);
        dest.writeString(fieldTag);
        dest.writeLong(createdAt);
        dest.writeTypedList(learningPath);
        dest.writeInt(durationWeeks);
        dest.writeInt(progressPercent);
    }

    @Override public int describeContents() { return 0; }

    public static final Creator<CourseModel> CREATOR = new Creator<CourseModel>() {
        @Override public CourseModel createFromParcel(Parcel in) { return new CourseModel(in); }
        @Override public CourseModel[] newArray(int size) { return new CourseModel[size]; }
    };

    // ── Derived helpers ──────────────────────────────────────────────────

    /** Progress 0–100 computed from completedSteps / totalSteps. */
    public int getProgressPercent() {
        int total = getEffectiveTotalSteps();
        return total == 0 ? 0 : Math.round((completedSteps * 100f) / total);
    }

    public void setProgressPercent(int p) { this.progressPercent = p; }

    public int getEffectiveTotalSteps() {
        if (totalSteps > 0) return totalSteps;
        return learningPath != null ? learningPath.size() : 0;
    }

    /** Build proper LearningStep list from plain strings (legacy Gemini output). */
    public static List<LearningStep> buildStepsFromStrings(List<String> strings, String difficulty) {
        List<LearningStep> steps = new ArrayList<>();
        if (strings == null) return steps;
        for (int i = 0; i < strings.size(); i++) {
            steps.add(new LearningStep(i, strings.get(i), "", difficulty, 20));
        }
        return steps;
    }

    /** Convenience: get the string-only learning path for QuizActivity compat. */
    public List<String> getLearningPath() {
        List<String> titles = new ArrayList<>();
        if (learningPath != null) {
            for (LearningStep s : learningPath) titles.add(s.getTitle());
        }
        return titles;
    }

    public List<LearningStep> getLearningSteps() {
        return learningPath != null ? learningPath : new ArrayList<>();
    }

    public void setLearningPath(List<String> strings) {
        this.learningPath = buildStepsFromStrings(strings, difficultyLevel);
        this.totalSteps   = this.learningPath.size();
    }

    public void setLearningSteps(List<LearningStep> steps) {
        this.learningPath = steps;
        this.totalSteps   = steps != null ? steps.size() : 0;
    }

    // ── Getters / Setters ────────────────────────────────────────────────
    public String  getId()                      { return id; }
    public void    setId(String v)              { this.id = v; }
    public String  getTitle()                   { return title; }
    public void    setTitle(String v)           { this.title = v; }
    public String  getDescription()             { return description; }
    public void    setDescription(String v)     { this.description = v; }
    public String  getEmoji()                   { return emoji; }
    public void    setEmoji(String v)           { this.emoji = v; }
    public String  getCategory()                { return category; }
    public void    setCategory(String v)         { this.category = v; }
    public String  getDifficultyLevel()         { return difficultyLevel; }
    public void    setDifficultyLevel(String v) { this.difficultyLevel = v; }
    public int     getTotalWeeks()              { return totalWeeks > 0 ? totalWeeks : durationWeeks; }
    public void    setTotalWeeks(int v)         { this.totalWeeks = v; this.durationWeeks = v; }
    public int     getTotalSteps()              { return getEffectiveTotalSteps(); }
    public void    setTotalSteps(int v)         { this.totalSteps = v; }
    public int     getCompletedSteps()          { return completedSteps; }
    public void    setCompletedSteps(int v)     { this.completedSteps = v; }
    public String  getFieldTag()                { return fieldTag; }
    public void    setFieldTag(String v)        { this.fieldTag = v; }
    public long    getCreatedAt()               { return createdAt; }
    public void    setCreatedAt(long v)         { this.createdAt = v; }
    // Legacy compat
    public int     getDurationWeeks()           { return getTotalWeeks(); }
    public void    setDurationWeeks(int v)      { this.durationWeeks = v; this.totalWeeks = v; }
}