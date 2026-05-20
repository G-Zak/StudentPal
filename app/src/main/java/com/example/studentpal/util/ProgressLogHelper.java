package com.example.studentpal.util;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Logs one document per calendar day under {@code users/{uid}/progressLog/{yyyy-MM-dd}}
 * for streak calculation on the profile screen.
 */
public final class ProgressLogHelper {

    private ProgressLogHelper() {}

    public static void markActiveToday() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        Map<String, Object> data = new HashMap<>();
        data.put("at", FieldValue.serverTimestamp());
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .collection("progressLog")
                .document(day)
                .set(data, SetOptions.merge());
    }
}
