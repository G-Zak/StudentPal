package com.example.studentpal.data.api;

public class EnrollResponse {
    private boolean enrolled;

    public EnrollResponse() {}

    public EnrollResponse(boolean enrolled) {
        this.enrolled = enrolled;
    }

    public boolean isEnrolled() {
        return enrolled;
    }

    public void setEnrolled(boolean enrolled) {
        this.enrolled = enrolled;
    }
}
