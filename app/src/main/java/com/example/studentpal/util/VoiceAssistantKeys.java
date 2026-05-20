package com.example.studentpal.util;

/**
 * SharedPreferences keys for routing voice assistant results across fragments.
 */
public final class VoiceAssistantKeys {

    public static final String PREFS_NAME = "StudentPalPrefs";
    /** Query string applied to Add tab {@link androidx.appcompat.widget.SearchView}. */
    public static final String PENDING_ADD_SEARCH = "voice_pending_add_search";
    /** Message to send from Study Chat (voice default action). */
    public static final String PENDING_STUDY_CHAT = "voice_pending_study_chat";
    /** When 1, Events tab selects Study Chat sub-tab on next resume. */
    public static final String PENDING_EVENTS_SUBTAB = "voice_pending_events_subtab";

    private VoiceAssistantKeys() {}
}
