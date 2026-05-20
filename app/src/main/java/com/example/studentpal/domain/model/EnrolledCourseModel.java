package com.example.studentpal.domain.model;

import com.example.studentpal.domain.CourseModel;
import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;
import java.util.Date;

public class EnrolledCourseModel {
    @SerializedName("courseId")
    private String courseId;

    @SerializedName("title")
    private String title;

    @SerializedName("emoji")
    private String emoji;

    @SerializedName("description")
    private String description;

    @SerializedName("category")
    private String category;

    @SerializedName("fieldTag")
    private String fieldTag;

    @SerializedName("difficultyLevel")
    private String difficultyLevel;

    @SerializedName("totalWeeks")
    private int totalWeeks;

    @SerializedName("learningPath")
    private List<LearningStep> learningPath = new ArrayList<>();

    @SerializedName("totalSteps")
    private int totalSteps;

    @SerializedName("completedSteps")
    private List<Object> completedSteps = new ArrayList<>();

    @SerializedName("enrolledAt")
    private Date enrolledAt;

    @SerializedName("lastAccessedAt")
    private Date lastAccessedAt;

    @SerializedName("totalProgressPercent")
    private int totalProgressPercent;

    public EnrolledCourseModel() {
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getEmoji() {
        return emoji;
    }

    public void setEmoji(String emoji) {
        this.emoji = emoji;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getFieldTag() {
        return fieldTag;
    }

    public void setFieldTag(String fieldTag) {
        this.fieldTag = fieldTag;
    }

    public String getDifficultyLevel() {
        return difficultyLevel;
    }

    public void setDifficultyLevel(String difficultyLevel) {
        this.difficultyLevel = difficultyLevel;
    }

    public int getTotalWeeks() {
        return totalWeeks;
    }

    public void setTotalWeeks(int totalWeeks) {
        this.totalWeeks = totalWeeks;
    }

    public List<LearningStep> getLearningPath() {
        return learningPath;
    }

    public void setLearningPath(List<LearningStep> learningPath) {
        this.learningPath = learningPath != null ? learningPath : new ArrayList<>();
    }

    public int getTotalSteps() {
        return totalSteps > 0 ? totalSteps : (learningPath != null ? learningPath.size() : 0);
    }

    public void setTotalSteps(int totalSteps) {
        this.totalSteps = totalSteps;
    }

    public List<Object> getCompletedSteps() {
        return completedSteps;
    }

    public void setCompletedSteps(List<Object> completedSteps) {
        this.completedSteps = completedSteps != null ? completedSteps : new ArrayList<>();
    }

    public Date getEnrolledAt() {
        return enrolledAt;
    }

    public void setEnrolledAt(Date enrolledAt) {
        this.enrolledAt = enrolledAt;
    }

    public Date getLastAccessedAt() {
        return lastAccessedAt;
    }

    public void setLastAccessedAt(Date lastAccessedAt) {
        this.lastAccessedAt = lastAccessedAt;
    }

    public int getTotalProgressPercent() {
        return totalProgressPercent;
    }

    public void setTotalProgressPercent(int totalProgressPercent) {
        this.totalProgressPercent = totalProgressPercent;
    }

    public CourseModel toCourseModel() {
        CourseModel course = new CourseModel();
        course.setId(courseId);
        course.setTitle(title);
        course.setEmoji(emoji);
        course.setDescription(description);
        course.setDifficultyLevel(difficultyLevel != null ? difficultyLevel : "BEGINNER");
        course.setTotalWeeks(totalWeeks);
        course.setFieldTag(fieldTag != null ? fieldTag : category);
        if (learningPath != null) {
            course.setLearningSteps(learningPath);
        }
        course.setTotalSteps(getTotalSteps());
        course.setCompletedSteps(getCompletedStepCount());
        return course;
    }

    public int getCompletedStepCount() {
        return completedSteps != null ? completedSteps.size() : 0;
    }
}
