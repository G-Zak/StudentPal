package com.example.studentpal.data.local;

import com.example.studentpal.MyApplication;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.objectbox.Box;

public class NoteVectorStore {

    private static NoteVectorStore instance;
    private final Box<NoteChunk> box;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private NoteVectorStore() {
        box = MyApplication.boxStore.boxFor(NoteChunk.class);
    }

    public static synchronized NoteVectorStore getInstance() {
        if (instance == null) {
            instance = new NoteVectorStore();
        }
        return instance;
    }

    public void embedAndStore(String noteId, String courseId, final String fullText) {
        executor.execute(() -> {
            String textToProcess = fullText != null ? fullText : "";

            List<String> chunks = new ArrayList<>();
            String[] sentences = textToProcess.split("(?<=[.!?\\n])");
            StringBuilder current = new StringBuilder();
            for (String sentence : sentences) {
                if (current.length() + sentence.length() <= 400) {
                    current.append(sentence);
                } else {
                    if (current.length() > 0) {
                        chunks.add(current.toString().trim());
                    }
                    current = new StringBuilder(sentence);
                }
            }
            if (current.length() > 0) {
                chunks.add(current.toString().trim());
            }

            // Remove existing chunks for this note
            box.query(NoteChunk_.noteId.equal(noteId)).build().remove();

            LocalEmbedder embedder = LocalEmbedder.getInstance();
            if (embedder == null && MyApplication.applicationContext != null) {
                embedder = LocalEmbedder.getInstance(MyApplication.applicationContext);
            }

            List<NoteChunk> toInsert = new ArrayList<>();
            String createdAt = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            for (int i = 0; i < chunks.size(); i++) {
                String chunkText = chunks.get(i);
                NoteChunk c = new NoteChunk();
                c.noteId = noteId;
                c.courseId = courseId;
                c.chunkText = chunkText;
                c.chunkIndex = i;
                c.embedding = embedder != null ? embedder.embed(chunkText) : new float[512];
                c.createdAt = createdAt;
                toInsert.add(c);
            }

            if (!toInsert.isEmpty()) {
                box.put(toInsert);
            }
        });
    }

    public List<NoteChunk> search(String query, int topK) {
        LocalEmbedder embedder = LocalEmbedder.getInstance();
        if (embedder == null && MyApplication.applicationContext != null) {
            embedder = LocalEmbedder.getInstance(MyApplication.applicationContext);
        }

        float[] queryVec = embedder != null ? embedder.embed(query) : new float[512];
        return box.query(NoteChunk_.embedding.nearestNeighbors(queryVec, topK)).build().find();
    }
}
