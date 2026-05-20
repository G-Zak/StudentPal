package com.example.studentpal.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.studentpal.domain.CourseModel;
import com.example.studentpal.domain.model.LearningStep;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * Local enrollment cache stored in SharedPreferences.
 *
 * This guarantees enrolled courses are ALWAYS visible immediately — even
 * before Firestore responds — and survives offline sessions.
 *
 * Usage:
 *   EnrollmentCache.add(context, course);   // on enroll
 *   List<CourseModel> list = EnrollmentCache.getAll(context);  // on display
 */
public final class EnrollmentCache {

    private static final String PREFS_NAME = "StudentPalPrefs";
    private static final String KEY        = "local_enrolled_courses_v2";
    private static final Gson   GSON       = new Gson();

    private EnrollmentCache() {}

    /** Save a newly enrolled course locally (idempotent — no duplicates). */
    public static void add(Context context, CourseModel course) {
        if (context == null || course == null) return;
        List<CourseModel> existing = getAll(context);

        // Remove any stale entry with the same id
        String id = course.getId();
        if (id != null) {
            existing.removeIf(c -> id.equals(c.getId()));
        }

        existing.add(0, course);   // newest first
        save(context, existing);
    }

    /** Return all locally-cached enrolled courses (may be empty, never null). */
    public static List<CourseModel> getAll(Context context) {
        if (context == null) return new ArrayList<>();
        String json = prefs(context).getString(KEY, "[]");
        try {
            Type type = new TypeToken<List<CourseModel>>() {}.getType();
            List<CourseModel> list = GSON.fromJson(json, type);
            return list != null ? list : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** Remove a course by id (e.g. if the user un-enrolls). */
    public static void remove(Context context, String courseId) {
        if (context == null || courseId == null) return;
        List<CourseModel> list = getAll(context);
        list.removeIf(c -> courseId.equals(c.getId()));
        save(context, list);
    }

    /** Replace the entire cache with a fresh Firestore snapshot. */
    public static void replaceAll(Context context, List<CourseModel> courses) {
        if (context == null) return;
        save(context, courses != null ? courses : new ArrayList<>());
    }

    public static boolean isEmpty(Context context) {
        return getAll(context).isEmpty();
    }

    // ── Internals ─────────────────────────────────────────────────────

    private static void save(Context context, List<CourseModel> courses) {
        prefs(context).edit().putString(KEY, GSON.toJson(courses)).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
