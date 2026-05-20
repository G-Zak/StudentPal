package com.example.studentpal.domain;

public class OngoingCourse {
    private String title;
    private String date;
    private int progressPercent;
    private String picPath;

    public OngoingCourse(String title, String date, int progressPercent, String picPath) {
        this.title = title;
        this.date = date;
        this.progressPercent = progressPercent;
        this.picPath = picPath;
    }

    // Getters and setters if needed

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public int getProgressPercent() {
        return progressPercent;
    }

    public void setProgressPercent(int progressPercent) {
        this.progressPercent = progressPercent;
    }

    public String getPicPath() {
        return picPath;
    }

    public void setPicPath(String picPath) {
        this.picPath = picPath;
    }

}
