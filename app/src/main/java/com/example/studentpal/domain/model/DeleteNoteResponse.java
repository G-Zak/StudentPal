package com.example.studentpal.domain.model;

import com.google.gson.annotations.SerializedName;

public class DeleteNoteResponse {
    @SerializedName("message")
    private String message;

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
