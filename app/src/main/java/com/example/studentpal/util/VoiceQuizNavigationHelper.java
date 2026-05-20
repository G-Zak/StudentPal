package com.example.studentpal.util;

import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.studentpal.R;
import com.example.studentpal.domain.model.LearningStep;
import com.example.studentpal.presenter.activity.QuizActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Resolves first enrolled course + first incomplete step and opens {@link QuizActivity}.
 */
public final class VoiceQuizNavigationHelper {

    public interface Callback {
        void onLaunched();

        void onCannotLaunch(String userMessage);
    }

    private VoiceQuizNavigationHelper() {}

    public static void launchNextQuiz(@NonNull AppCompatActivity activity, @NonNull Callback callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            callback.onCannotLaunch(activity.getString(R.string.login_to_add_courses));
            return;
        }
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("users").document(user.getUid()).collection("enrolledCourses").get()
                .addOnSuccessListener(snap -> {
                    if (snap == null || snap.isEmpty()) {
                        callback.onCannotLaunch(activity.getString(R.string.voice_quiz_no_enrollment));
                        return;
                    }
                    DocumentSnapshot courseDoc = snap.getDocuments().get(0);
                    List<LearningStep> steps = parseLearningPath(courseDoc);
                    if (steps.isEmpty()) {
                        callback.onCannotLaunch(activity.getString(R.string.voice_quiz_no_steps));
                        return;
                    }
                    String courseId = courseDoc.getId();
                    String titleRaw = courseDoc.getString("title");
                    final String courseTitle = (titleRaw != null && !titleRaw.isEmpty()) ? titleRaw : courseId;

                    db.collection("users").document(user.getUid())
                            .collection("progress").document(courseId)
                            .get()
                            .addOnSuccessListener(prog -> {
                                Set<String> done = new HashSet<>();
                                if (prog != null && prog.exists()) {
                                    Object raw = prog.get("completedSteps");
                                    if (raw instanceof List) {
                                        for (Object o : (List<?>) raw) {
                                            if (o != null) done.add(o.toString());
                                        }
                                    }
                                }
                                int stepIndex = -1;
                                LearningStep step = null;
                                for (int i = 0; i < steps.size(); i++) {
                                    String sid = String.valueOf(i);
                                    if (!done.contains(sid)) {
                                        stepIndex = i;
                                        step = steps.get(i);
                                        break;
                                    }
                                }
                                if (stepIndex < 0 || step == null) {
                                    stepIndex = Math.max(0, steps.size() - 1);
                                    step = steps.get(stepIndex);
                                }
                                String diff = step.getDifficulty() != null
                                        ? step.getDifficulty() : "BEGINNER";
                                Intent intent = new Intent(activity, QuizActivity.class);
                                intent.putExtra("courseTitle", courseTitle);
                                intent.putExtra("courseId", courseId);
                                intent.putExtra("stepIndex", stepIndex);
                                intent.putExtra("stepTitle", step.getTitle() != null ? step.getTitle() : "Review");
                                intent.putExtra("stepDifficulty", diff.toUpperCase(Locale.US));
                                activity.startActivity(intent);
                                callback.onLaunched();
                            })
                            .addOnFailureListener(e -> callback.onCannotLaunch(
                                    e.getMessage() != null ? e.getMessage() : "Progress load failed"));
                })
                .addOnFailureListener(e -> callback.onCannotLaunch(
                        e.getMessage() != null ? e.getMessage() : "Courses load failed"));
    }

    @SuppressWarnings("unchecked")
    private static List<LearningStep> parseLearningPath(DocumentSnapshot doc) {
        List<LearningStep> out = new ArrayList<>();
        Object raw = doc.get("learningPath");
        if (!(raw instanceof List)) return out;
        int idx = 0;
        for (Object item : (List<?>) raw) {
            if (item instanceof Map) {
                Map<String, Object> m = (Map<String, Object>) item;
                String title = str(m.get("title"));
                String desc = str(m.get("description"));
                String diff = str(m.get("difficulty"));
                if (diff.isEmpty()) diff = "BEGINNER";
                int mins = 15;
                Object em = m.get("estimatedMinutes");
                if (em instanceof Number) mins = ((Number) em).intValue();
                LearningStep s = new LearningStep(idx, title, desc, diff.toUpperCase(Locale.US), mins);
                out.add(s);
            } else if (item instanceof String) {
                out.add(new LearningStep(idx, (String) item, "", "BEGINNER", 15));
            }
            idx++;
        }
        return out;
    }

    private static String str(Object o) {
        return o != null ? o.toString() : "";
    }
}
