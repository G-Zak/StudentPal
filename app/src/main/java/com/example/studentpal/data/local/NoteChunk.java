package com.example.studentpal.data.local;

import io.objectbox.annotation.Entity;
import io.objectbox.annotation.Id;
import io.objectbox.annotation.HnswIndex;
import io.objectbox.annotation.VectorDistanceType;

@Entity
public class NoteChunk {

    @Id
    public long id;

    public String noteId;
    public String courseId;
    public String chunkText;
    public int chunkIndex;
    public String createdAt;

    @HnswIndex(dimensions = 512L, distanceType = VectorDistanceType.COSINE)
    public float[] embedding;

    public NoteChunk() {
    }

    public NoteChunk(String noteId, String courseId, String chunkText, int chunkIndex,
                     String createdAt, float[] embedding) {
        this.noteId = noteId;
        this.courseId = courseId;
        this.chunkText = chunkText;
        this.chunkIndex = chunkIndex;
        this.createdAt = createdAt;
        this.embedding = embedding;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getNoteId() {
        return noteId;
    }

    public void setNoteId(String noteId) {
        this.noteId = noteId;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public String getChunkText() {
        return chunkText;
    }

    public void setChunkText(String chunkText) {
        this.chunkText = chunkText;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public void setChunkIndex(int chunkIndex) {
        this.chunkIndex = chunkIndex;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public float[] getEmbedding() {
        return embedding;
    }

    public void setEmbedding(float[] embedding) {
        this.embedding = embedding;
    }
}
