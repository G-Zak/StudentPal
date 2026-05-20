package com.example.studentpal.data.firestore;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.studentpal.domain.model.Note;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Central access layer for the StudentPal Firestore schema.
 * <p><b>users/{uid}</b> — {@code name}, {@code email}, {@code photoUrl}, {@code country},
 * {@code city}, {@code university}, {@code fieldOfStudy}, {@code interests} (List&lt;String&gt;),
 * {@code onboarding_complete} (boolean), {@code createdAt}, {@code lastActiveAt},
 * {@code streakCount} (int), {@code streakLastDate} (String {@code yyyy-MM-dd}).</p>
 * <p><b>users/{uid}/progress/{courseId}</b> — {@code courseId}, {@code completedSteps} (List&lt;Integer&gt;),
 * {@code startedAt}, {@code completedAt} (nullable), {@code lastAccessedAt}.</p>
 * <p><b>users/{uid}/notes/{noteId}</b> — {@code text}, {@code imageUrl}, {@code createdAt},
 * {@code sourceCourse} (nullable), {@code tags} (List&lt;String&gt;).</p>
 * <p><b>users/{uid}/notifications/{notifId}</b> — {@code type}, {@code title}, {@code subtitle},
 * {@code read}, {@code createdAt}, {@code actionData} (Map).</p>
 * <p><b>users/{uid}/savedSpots/{placeId}</b> — {@code name}, {@code lat}, {@code lng}, {@code type}, {@code savedAt}.</p>
 * <p><b>courses/{courseId}</b> — {@code title}, {@code description}, {@code emoji}, {@code category},
 * {@code difficultyLevel}, {@code totalWeeks}, {@code createdBy} ({@code "ai"} or uid),
 * {@code fieldTag}, {@code learningPath} (List of maps with {@code index}, {@code title},
 * {@code description}, {@code difficulty}, {@code estimatedMinutes}).</p>
 * <p><b>events/{eventId}</b> — {@code name}, {@code type}, {@code description}, {@code lat}, {@code lng},
 * {@code city}, {@code date}, {@code createdBy} (uid), {@code interestedCount} (int).</p>
 * <p>{@link #getNotes} requires a composite index on {@code notes} for {@code createdAt}.</p>
 */
public final class FirestoreManager {

    private static final String COL_USERS = "users";
    private static final String COL_PROGRESS = "progress";
    private static final String COL_NOTES = "notes";
    private static final String COL_NOTIFICATIONS = "notifications";
    private static final String COL_COURSES = "courses";

    private static volatile FirestoreManager instance;
    private final FirebaseFirestore db;

    private FirestoreManager() {
        db = FirebaseFirestore.getInstance();
    }

    @NonNull
    public static FirestoreManager getInstance() {
        if (instance == null) {
            synchronized (FirestoreManager.class) {
                if (instance == null) {
                    instance = new FirestoreManager();
                }
            }
        }
        return instance;
    }

    @NonNull
    public FirebaseFirestore firestore() {
        return db;
    }

    // ── users/{uid} ───────────────────────────────────────────────────────

    /**
     * Merge-writes profile fields on {@code users/{uid}}.
     */
    public static void saveUserProfile(@NonNull String uid, @NonNull Map<String, Object> data) {
        getInstance().db.collection(COL_USERS).document(uid).set(data, SetOptions.merge());
    }

    public static void getUserProfile(@NonNull String uid,
                                      @NonNull OnSuccessListener<DocumentSnapshot> onSuccess) {
        getInstance().db.collection(COL_USERS).document(uid).get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(logFailure("getUserProfile"));
    }

    // ── users/{uid}/progress/{courseId} ───────────────────────────────────

    /**
     * Upserts progress: {@code completedSteps} as {@code List<Integer>}, touches timestamps.
     */
    public static void saveCourseProgress(@NonNull String uid, @NonNull String courseId,
                                          @NonNull List<Integer> completedSteps) {
        DocumentReference ref = getInstance().db.collection(COL_USERS).document(uid)
                .collection(COL_PROGRESS).document(courseId);
        ref.get().addOnSuccessListener(doc -> {
            Map<String, Object> upd = new HashMap<>();
            upd.put("courseId", courseId);
            upd.put("completedSteps", completedSteps);
            upd.put("lastAccessedAt", FieldValue.serverTimestamp());
            if (!doc.exists()) {
                upd.put("startedAt", FieldValue.serverTimestamp());
                upd.put("completedAt", null);
            }
            ref.set(upd, SetOptions.merge());
        }).addOnFailureListener(logFailure("saveCourseProgress"));
    }

    public static void getCourseProgress(@NonNull String uid, @NonNull String courseId,
                                         @NonNull ProgressCallback callback) {
        getInstance().db.collection(COL_USERS).document(uid)
                .collection(COL_PROGRESS).document(courseId).get()
                .addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(callback::onFailure);
    }

    // ── users/{uid}/notifications/{notifId} ───────────────────────────────

    /**
     * Creates a notification with an auto-generated id.
     */
    public static void addNotification(@NonNull String uid, @NonNull String type,
                                       @NonNull String title, @NonNull String subtitle,
                                       @Nullable Map<String, Object> actionData) {
        Map<String, Object> doc = new HashMap<>();
        doc.put("type", type);
        doc.put("title", title);
        doc.put("subtitle", subtitle);
        doc.put("read", false);
        doc.put("createdAt", FieldValue.serverTimestamp());
        doc.put("actionData", actionData != null ? actionData : new HashMap<>());
        getInstance().db.collection(COL_USERS).document(uid)
                .collection(COL_NOTIFICATIONS).add(doc)
                .addOnFailureListener(logFailure("addNotification"));
    }

    // ── users/{uid}/notes/{noteId} ──────────────────────────────────────────

    public static void saveNote(@NonNull String uid, @NonNull Note note) {
        DocumentReference ref;
        if (note.getId() != null && !note.getId().isEmpty()) {
            ref = getInstance().db.collection(COL_USERS).document(uid)
                    .collection(COL_NOTES).document(note.getId());
        } else {
            ref = getInstance().db.collection(COL_USERS).document(uid)
                    .collection(COL_NOTES).document();
        }
        Map<String, Object> data = new HashMap<>(note.toMapForWrite());
        if (note.getCreatedAt() != null) {
            data.put("createdAt", note.getCreatedAt());
        } else {
            data.put("createdAt", FieldValue.serverTimestamp());
        }
        ref.set(data, SetOptions.merge())
                .addOnFailureListener(logFailure("saveNote"));
    }

    public static void getNotes(@NonNull String uid, @NonNull NotesCallback callback) {
        getInstance().db.collection(COL_USERS).document(uid).collection(COL_NOTES)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(qs -> {
                    List<Note> list = new ArrayList<>();
                    for (QueryDocumentSnapshot d : qs) {
                        list.add(Note.fromSnapshot(d));
                    }
                    callback.onSuccess(list);
                })
                .addOnFailureListener(callback::onFailure);
    }

    // ── courses/{courseId} ────────────────────────────────────────────────

    /**
     * Returns course documents whose {@code category} is in {@code categories} (max 30 values for {@code whereIn}).
     */
    public static void getCoursesByCategory(@NonNull List<String> categories,
                                            @NonNull CoursesCallback callback) {
        if (categories.isEmpty()) {
            callback.onSuccess(new ArrayList<>());
            return;
        }
        List<String> capped = categories.size() > 30 ? categories.subList(0, 30) : categories;
        getInstance().db.collection(COL_COURSES)
                .whereIn("category", capped)
                .get()
                .addOnSuccessListener(qs -> {
                    List<Map<String, Object>> out = new ArrayList<>();
                    for (QueryDocumentSnapshot d : qs) {
                        out.add(new HashMap<>(d.getData() != null ? d.getData() : new HashMap<>()));
                    }
                    callback.onSuccess(out);
                })
                .addOnFailureListener(callback::onFailure);
    }

    private static OnFailureListener logFailure(@NonNull String op) {
        return e -> android.util.Log.w("FirestoreManager", op + " failed", e);
    }

    public interface ProgressCallback {
        void onSuccess(@NonNull DocumentSnapshot snapshot);

        void onFailure(@NonNull Exception e);
    }

    public interface NotesCallback {
        void onSuccess(@NonNull List<Note> notes);

        void onFailure(@NonNull Exception e);
    }

    public interface CoursesCallback {
        void onSuccess(@NonNull List<Map<String, Object>> courses);

        void onFailure(@NonNull Exception e);
    }
}
