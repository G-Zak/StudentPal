package com.example.studentpal.domain;

/**
 * View-layer item representing one step in the learning path.
 * Adds difficulty, description, estimatedMinutes compared to old version.
 */
public class CourseStepViewItem {
    private final int     index;
    private final String  title;
    private final String  description;
    private final String  difficulty;
    private final int     estimatedMinutes;
    private final boolean completed;
    private final boolean current;
    private final boolean locked;

    public CourseStepViewItem(int index, String title, String description,
                              String difficulty, int estimatedMinutes,
                              boolean completed, boolean current, boolean locked) {
        this.index            = index;
        this.title            = title;
        this.description      = description != null ? description : "";
        this.difficulty       = difficulty  != null ? difficulty  : "BEGINNER";
        this.estimatedMinutes = estimatedMinutes;
        this.completed        = completed;
        this.current          = current;
        this.locked           = locked;
    }

    /** Legacy constructor for backward-compat (description="", difficulty="BEGINNER", mins=20). */
    public CourseStepViewItem(int index, String title,
                              boolean completed, boolean current, boolean locked) {
        this(index, title, "", "BEGINNER", 20, completed, current, locked);
    }

    public int     getIndex()            { return index; }
    public String  getTitle()            { return title; }
    public String  getDescription()      { return description; }
    public String  getDifficulty()       { return difficulty; }
    public int     getEstimatedMinutes() { return estimatedMinutes; }
    public boolean isCompleted()         { return completed; }
    public boolean isCurrent()           { return current; }
    public boolean isLocked()            { return locked; }
}