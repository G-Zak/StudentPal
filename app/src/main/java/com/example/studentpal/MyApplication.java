package com.example.studentpal;

import android.app.Application;

import com.example.studentpal.data.local.MyObjectBox;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;

import io.objectbox.BoxStore;

public class MyApplication extends Application {

    public static Application applicationContext;
    public static BoxStore boxStore;

    @Override
    public void onCreate() {
        super.onCreate();
        applicationContext = this;
        boxStore = MyObjectBox.builder().androidContext(this).build();
        enableFirestorePersistence();
    }

    protected void enableFirestorePersistence() {
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(true)
                .setCacheSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                .build();
        firestore.setFirestoreSettings(settings);
    }
}