package com.example.studentpal.data.localai;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.studentpal.data.local.NoteChunk;
import com.example.studentpal.data.local.NoteVectorStore;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class RAGService {

    public interface RAGCallback {
        void onToken(String token);

        void onComplete(List<NoteChunk> chunks);

        void onNoContext();

        void onModelNotReady();
    }

    private static final RAGService INSTANCE = new RAGService();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private RAGService() {
    }

    public static RAGService getInstance() {
        return INSTANCE;
    }

    public void query(Context context, String userQ, String courseId, RAGCallback cb) {
        executor.execute(() -> {
            if (!LocalLLM.getInstance().isReady()) {
                mainHandler.post(cb::onModelNotReady);
                return;
            }

            List<NoteChunk> chunks = NoteVectorStore.getInstance().search(userQ, 4);

            // Build prompt — use notes as context if available, otherwise answer generally
            final String prompt;
            if (chunks.isEmpty()) {
                // No relevant notes found — still answer as a general study assistant
                prompt = "<start_of_turn>user\n"
                        + "You are StudentPal, a helpful academic study assistant. "
                        + "Answer the following question clearly and helpfully. "
                        + "If it's a general knowledge question, answer it. "
                        + "If it's personal or unrelated to study, politely redirect.\n\n"
                        + "Question: " + userQ + "\n"
                        + "<end_of_turn>\n"
                        + "<start_of_turn>model\n";
            } else {
                StringBuilder ctx = new StringBuilder();
                for (NoteChunk c : chunks) {
                    ctx.append("--- From your notes ---\n").append(c.chunkText).append("\n\n");
                }
                prompt = "<start_of_turn>user\n"
                        + "You are StudentPal, a helpful academic study assistant. "
                        + "Here are the student's relevant notes:\n\n"
                        + ctx.toString()
                        + "Question: " + userQ + "\n"
                        + "<end_of_turn>\n"
                        + "<start_of_turn>model\n";
            }

            final List<NoteChunk> finalChunks = chunks;

            LocalLLM.getInstance().generateStreaming(prompt, new LocalLLM.StreamingCallback() {
                @Override
                public void onToken(String token) {
                    mainHandler.post(() -> cb.onToken(token));
                }

                @Override
                public void onDone() {
                    mainHandler.post(() -> cb.onComplete(finalChunks));
                }

                @Override
                public void onModelNotReady() {
                    mainHandler.post(cb::onModelNotReady);
                }
            });
        });
    }
}
