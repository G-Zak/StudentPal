package com.example.studentpal.presenter.activity;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

/**
 * Singleton LiveData hub for avatar mood.
 * Any part of the app can call AvatarManager.getInstance().setMood(Mood.HAPPY)
 * and AvatarActivity (or the header emoji) will react immediately.
 */
public class AvatarManager {

    public enum Mood { NEUTRAL, HAPPY, SAD, SURPRISED, THINKING }

    private static volatile AvatarManager INSTANCE;
    private final MutableLiveData<Mood> moodLiveData = new MutableLiveData<>(Mood.NEUTRAL);

    private AvatarManager() {}

    public static AvatarManager getInstance() {
        if (INSTANCE == null) {
            synchronized (AvatarManager.class) {
                if (INSTANCE == null) INSTANCE = new AvatarManager();
            }
        }
        return INSTANCE;
    }

    /** Observe this from any LifecycleOwner to react to mood changes. */
    public LiveData<Mood> getMoodLiveData() { return moodLiveData; }

    /** Thread-safe — can be called from background threads. */
    public void setMood(Mood mood) {
        if (mood != null) moodLiveData.postValue(mood);
    }

    public Mood getCurrentMood() {
        Mood m = moodLiveData.getValue();
        return m != null ? m : Mood.NEUTRAL;
    }
}
