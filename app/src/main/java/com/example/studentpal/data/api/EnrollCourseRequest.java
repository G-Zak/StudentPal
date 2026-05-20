package com.example.studentpal.data.api;

public class EnrollCourseRequest {
    private String courseId;

    public EnrollCourseRequest() {}

    public EnrollCourseRequest(String courseId) {
        this.courseId = courseId;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }
}
