package com.example.studentpal.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.studentpal.domain.model.NoteModel;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirestoreNotesRepository {

    private static final String COLL_USERS = "users";
    private static final String COLL_NOTES = "notes";
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public interface LoadCallback {
        void onSuccess(@NonNull List<NoteModel> notes);
        void onError(@NonNull String error);
    }

    public interface SaveCallback {
        void onSuccess(@NonNull NoteModel note);
        void onError(@NonNull String error);
    }

    public interface DeleteCallback {
        void onSuccess();
        void onError(@NonNull String error);
    }

    @Nullable
    private String currentUid() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public void loadNotes(@NonNull LoadCallback callback) {
        String uid = currentUid();
        if (uid == null) {
            callback.onError("Not signed in");
            return;
        }
        db.collection(COLL_USERS).document(uid)
                .collection(COLL_NOTES)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<NoteModel> notes = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        NoteModel note = documentToNote(doc);
                        if (note != null) notes.add(note);
                    }
                    callback.onSuccess(notes);
                })
                .addOnFailureListener(e ->
                        callback.onError(e.getMessage() != null ? e.getMessage() : "Failed to load notes"));
    }

    public void saveNote(@NonNull String title,
                         @Nullable String bodyText,
                         @Nullable String audioPath,
                         @Nullable String imagePath,
                         @Nullable String linkedCourseId,
                         @Nullable String aiSummary,
                         @NonNull SaveCallback callback) {
        String uid = currentUid();
        if (uid == null) {
            callback.onError("Not signed in");
            return;
        }

        if (title == null || title.trim().isEmpty()) {
            callback.onError("Title cannot be empty");
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("uid", uid);
        data.put("title", title.trim());
        data.put("bodyText", bodyText != null ? bodyText.trim() : "");
        data.put("audioPath", audioPath != null ? audioPath.trim() : "");
        data.put("imagePath", imagePath != null ? imagePath.trim() : "");
        data.put("linkedCourseId", linkedCourseId != null ? linkedCourseId.trim() : "");
        data.put("aiSummary", aiSummary != null ? aiSummary.trim() : "");
        data.put("createdAt", Timestamp.now());
        data.put("updatedAt", Timestamp.now());

        db.collection(COLL_USERS).document(uid)
                .collection(COLL_NOTES)
                .add(data)
                .addOnSuccessListener(ref -> {
                    NoteModel note = new NoteModel();
                    note.setId(ref.getId());
                    note.setUid(uid);
                    note.setTitle(title.trim());
                    note.setBodyText(bodyText);
                    note.setAudioPath(audioPath);
                    note.setImagePath(imagePath);
                    note.setLinkedCourseId(linkedCourseId);
                    note.setAiSummary(aiSummary);
                    note.setCreatedAt(new Date());
                    android.util.Log.d("FirestoreNotes", "Note saved successfully: " + ref.getId());
                    callback.onSuccess(note);
                })
                .addOnFailureListener(e -> {
                    android.util.Log.e("FirestoreNotes", "Failed to save note", e);
                    callback.onError(e.getMessage() != null ? e.getMessage() : "Failed to save note");
                });
    }

    public void updateNote(@NonNull String noteId,
                           @NonNull String title,
                           @Nullable String bodyText,
                           @Nullable String audioPath,
                           @Nullable String imagePath,
                           @Nullable String linkedCourseId,
                           @Nullable String aiSummary,
                           @NonNull SaveCallback callback) {
        String uid = currentUid();
        if (uid == null) {
            callback.onError("Not signed in");
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("title", title);
        data.put("bodyText", bodyText != null ? bodyText : "");
        data.put("imagePath", imagePath != null ? imagePath : "");
        data.put("audioPath", audioPath != null ? audioPath : "");
        data.put("linkedCourseId", linkedCourseId != null ? linkedCourseId : "");
        data.put("aiSummary", aiSummary != null ? aiSummary : "");
        data.put("updatedAt", Timestamp.now());

        db.collection(COLL_USERS).document(uid)
                .collection(COLL_NOTES)
                .document(noteId)
                .update(data)
                .addOnSuccessListener(v -> {
                    NoteModel note = new NoteModel();
                    note.setId(noteId);
                    note.setUid(uid);
                    note.setTitle(title);
                    note.setBodyText(bodyText);
                    note.setAudioPath(audioPath);
                    note.setImagePath(imagePath);
                    note.setLinkedCourseId(linkedCourseId);
                    note.setAiSummary(aiSummary);
                    callback.onSuccess(note);
                })
                .addOnFailureListener(e ->
                        callback.onError(e.getMessage() != null ? e.getMessage() : "Failed to update note"));
    }

    public void deleteNote(@NonNull String noteId, @NonNull DeleteCallback callback) {
        String uid = currentUid();
        if (uid == null) {
            callback.onError("Not signed in");
            return;
        }
        db.collection(COLL_USERS).document(uid)
                .collection(COLL_NOTES)
                .document(noteId)
                .delete()
                .addOnSuccessListener(v -> callback.onSuccess())
                .addOnFailureListener(e ->
                        callback.onError(e.getMessage() != null ? e.getMessage() : "Failed to delete note"));
    }

    @Nullable
    private NoteModel documentToNote(@NonNull QueryDocumentSnapshot doc) {
        NoteModel note = new NoteModel();
        note.setId(doc.getId());
        note.setUid(doc.getString("uid"));
        String title = doc.getString("title");
        note.setTitle(title != null && !title.isEmpty() ? title : "Untitled");
        note.setBodyText(doc.getString("bodyText"));
        note.setAudioPath(doc.getString("audioPath"));
        note.setImagePath(doc.getString("imagePath"));
        note.setLinkedCourseId(doc.getString("linkedCourseId"));
        note.setAiSummary(doc.getString("aiSummary"));
        Timestamp ts = doc.getTimestamp("createdAt");
        if (ts != null) note.setCreatedAt(ts.toDate());
        Timestamp updTs = doc.getTimestamp("updatedAt");
        if (updTs != null) note.setUpdatedAt(updTs.toDate());
        return note;
    }
}
