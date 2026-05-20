package com.example.studentpal.data.localai;

import androidx.annotation.NonNull;

import java.util.concurrent.atomic.AtomicLong;

public final class LocalChatMessage {

    public enum Role {
        USER,
        ASSISTANT,
        SYSTEM
    }

    private static final AtomicLong NEXT_ID = new AtomicLong(1L);

    private final long id;
    private final Role role;
    private final String text;

    public LocalChatMessage(@NonNull Role role, @NonNull String text) {
        this.id = NEXT_ID.getAndIncrement();
        this.role = role;
        this.text = text;
    }

    LocalChatMessage(long id, @NonNull Role role, @NonNull String text) {
        this.id = id;
        this.role = role;
        this.text = text;
    }

    public LocalChatMessage withText(@NonNull String newText) {
        return new LocalChatMessage(id, role, newText);
    }

    public long getId() {
        return id;
    }

    @NonNull
    public Role getRole() {
        return role;
    }

    @NonNull
    public String getText() {
        return text;
    }

    public boolean isUser() {
        return role == Role.USER;
    }

    public boolean isAssistant() {
        return role == Role.ASSISTANT;
    }

    public boolean isSystem() {
        return role == Role.SYSTEM;
    }
}
