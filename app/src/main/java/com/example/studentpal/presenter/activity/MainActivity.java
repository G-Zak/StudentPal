package com.example.studentpal.presenter.activity;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.View;
import android.view.Window;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.OutOfQuotaPolicy;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.example.studentpal.R;
import com.example.studentpal.domain.adapter.AdapterViewPager;
import com.example.studentpal.presenter.fragments.Add_Fragment;
import com.example.studentpal.presenter.fragments.EventsFragment;
import com.example.studentpal.presenter.fragments.Home_Fragment;
import com.example.studentpal.presenter.fragments.NotesFragment;
import com.example.studentpal.presenter.fragments.Profile_Fragment;
import com.example.studentpal.presenter.fragments.LocalAiChatFragment;
import com.example.studentpal.util.VoiceAssistantKeys;
import com.example.studentpal.util.VoiceQuizNavigationHelper;
import com.example.studentpal.BuildConfig;
import com.example.studentpal.workers.ModelDownloadWorker;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Locale;

import android.Manifest;

public class MainActivity extends AppCompatActivity {

    private static final String ACTION_SEARCH = "search";
    private static final String ACTION_QUIZ = "quiz";
    private static final String ACTION_EXPLORE = "explore";
    private static final String ACTION_CHAT = "chat";
    private static final String AI_PREFS_NAME = "local_ai_models";

    private ViewPager2 pagerMain;
    private SharedPreferences prefs;
    private SharedPreferences aiPrefs;
    private View aiDownloadBanner;
    private ProgressBar aiDownloadProgress;
    private TextView aiDownloadText;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private SpeechRecognizer speechRecognizer;
    private Intent speechIntent;
    private Dialog listeningDialog;
    private AnimatorSet pulseAnimator;
    private TextView voiceStatusText;
    private boolean aiPromptShownThisLaunch = false;
    private final ActivityResultLauncher<String> recordAudioPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startVoiceFlow();
                else Toast.makeText(this, R.string.voice_mic_permission, Toast.LENGTH_LONG).show();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        prefs = getSharedPreferences(VoiceAssistantKeys.PREFS_NAME, MODE_PRIVATE);
        aiPrefs = getSharedPreferences(AI_PREFS_NAME, MODE_PRIVATE);

        pagerMain = findViewById(R.id.pagerMain);
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigationView);
        aiDownloadBanner = findViewById(R.id.aiDownloadBanner);
        aiDownloadProgress = findViewById(R.id.aiDownloadProgress);
        aiDownloadText = findViewById(R.id.aiDownloadText);
        aiDownloadProgress.setProgress(0);

        AdapterViewPager adapter = new AdapterViewPager(this);
        pagerMain.setAdapter(adapter);
        pagerMain.setOffscreenPageLimit(2);
        pagerMain.setCurrentItem(0, false);

        pagerMain.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                switch (position) {
                    case 0:
                        bottomNav.setSelectedItemId(R.id.nav_notes);
                        break;
                    case 1:
                        bottomNav.setSelectedItemId(R.id.nav_events);
                        break;
                    case 2:
                        bottomNav.setSelectedItemId(R.id.nav_add);
                        break;
                    case 3:
                        bottomNav.setSelectedItemId(R.id.nav_chat);
                        break;
                    case 4:
                        bottomNav.setSelectedItemId(R.id.nav_profile);
                        break;
                }
                super.onPageSelected(position);
            }
        });

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_notes) pagerMain.setCurrentItem(0);
            else if (id == R.id.nav_events) pagerMain.setCurrentItem(1);
            else if (id == R.id.nav_add) pagerMain.setCurrentItem(2);
            else if (id == R.id.nav_chat) pagerMain.setCurrentItem(3);
            else if (id == R.id.nav_profile) pagerMain.setCurrentItem(4);
            return true;
        });

        observeModelDownloadWork();
        maybePromptForLocalAiDownload(savedInstanceState);

    }

    private void maybePromptForLocalAiDownload(Bundle savedInstanceState) {
        if (savedInstanceState != null || aiPromptShownThisLaunch) {
            return;
        }
        if (aiPrefs.getBoolean(ModelDownloadWorker.KEY_MODELS_DOWNLOADED, false)) {
            hideAiDownloadBanner();
            return;
        }

        aiPromptShownThisLaunch = true;
        new AlertDialog.Builder(this)
            .setTitle("Download local AI?")
            .setMessage("Downloads the embedder and Qwen model directly to your phone.\n\nBest on Wi-Fi.")
                .setPositiveButton("Download", (dialog, which) -> enqueueLocalAiDownload())
                .setNegativeButton("Not now", null)
                .show();
    }

    private void enqueueLocalAiDownload() {
        aiPrefs.edit()
                .remove(ModelDownloadWorker.KEY_DOWNLOAD_ERROR)
                .putBoolean(ModelDownloadWorker.KEY_MODELS_DOWNLOADED, false)
                .apply();

        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(BuildConfig.DEBUG ? NetworkType.CONNECTED : NetworkType.UNMETERED)
            .build();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ModelDownloadWorker.class)
                .setConstraints(constraints)
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build();

        WorkManager.getInstance(this).enqueueUniqueWork(
                ModelDownloadWorker.UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
        );
        showAiDownloadBanner();
        aiDownloadProgress.setIndeterminate(true);
        aiDownloadText.setText("Starting download…");
    }

    private void observeModelDownloadWork() {
        WorkManager.getInstance(this)
                .getWorkInfosForUniqueWorkLiveData(ModelDownloadWorker.UNIQUE_WORK_NAME)
                .observe(this, workInfos -> {
                    if (workInfos == null || workInfos.isEmpty()) {
                        if (!aiPrefs.getBoolean(ModelDownloadWorker.KEY_MODELS_DOWNLOADED, false)) {
                            hideAiDownloadBanner();
                        }
                        return;
                    }

                    WorkInfo info = workInfos.get(0);
                    WorkInfo.State state = info.getState();
                    int progress = info.getProgress().getInt(ModelDownloadWorker.KEY_PROGRESS, 0);
                    String phase = info.getProgress().getString(ModelDownloadWorker.KEY_PHASE);

                    if (state == WorkInfo.State.BLOCKED) {
                        showAiDownloadBanner();
                        aiDownloadProgress.setIndeterminate(true);
                        aiDownloadText.setText(BuildConfig.DEBUG
                                ? "Waiting for network…"
                                : "Waiting for Wi‑Fi (unmetered)…");
                    } else if (state == WorkInfo.State.RUNNING || state == WorkInfo.State.ENQUEUED) {
                        showAiDownloadBanner();
                        String label = phase != null && !phase.isEmpty() ? phase : "Downloading local AI…";
                        if (state == WorkInfo.State.ENQUEUED && progress == 0) {
                            aiDownloadProgress.setIndeterminate(true);
                            if (info.getRunAttemptCount() > 0) {
                                label = "Retrying download…";
                            }
                        } else {
                            aiDownloadProgress.setIndeterminate(false);
                            aiDownloadProgress.setProgress(progress);
                        }
                        aiDownloadText.setText(label);
                    } else if (state == WorkInfo.State.SUCCEEDED) {
                        aiPrefs.edit().putBoolean(ModelDownloadWorker.KEY_MODELS_DOWNLOADED, true).apply();
                        showAiReadyBanner();
                    } else if (state == WorkInfo.State.FAILED || state == WorkInfo.State.CANCELLED) {
                        String err = aiPrefs.getString(ModelDownloadWorker.KEY_DOWNLOAD_ERROR, null);
                        if (err != null && !err.isEmpty()) {
                            Toast.makeText(this, "Local AI download failed: " + err, Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this, "Local AI download failed", Toast.LENGTH_SHORT).show();
                        }
                        hideAiDownloadBanner();
                    }
                });
    }

    private void showAiDownloadBanner() {
        if (aiDownloadBanner != null) {
            aiDownloadBanner.setVisibility(View.VISIBLE);
        }
    }

    private void showAiReadyBanner() {
        if (aiDownloadBanner == null || aiDownloadProgress == null || aiDownloadText == null) {
            return;
        }
        aiDownloadBanner.setVisibility(View.VISIBLE);
        aiDownloadProgress.setIndeterminate(false);
        aiDownloadProgress.setProgress(100);
        aiDownloadText.setText("Local AI ready ✓");
        mainHandler.postDelayed(this::hideAiDownloadBanner, 3000L);
    }

    private void hideAiDownloadBanner() {
        if (aiDownloadBanner != null) {
            aiDownloadBanner.setVisibility(View.GONE);
        }
    }

    public void startVoiceFlow() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, R.string.voice_no_speech, Toast.LENGTH_LONG).show();
            return;
        }
        speechIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speechIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        speechIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        speechIntent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);

        dismissListeningUi();
        listeningDialog = new Dialog(this, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen);
        listeningDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        listeningDialog.setContentView(R.layout.dialog_voice_listening);
        Window w = listeningDialog.getWindow();
        if (w != null) {
            w.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT);
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        listeningDialog.setCancelable(false);

        voiceStatusText = listeningDialog.findViewById(R.id.voiceStatusText);
        View pulseRing = listeningDialog.findViewById(R.id.voicePulseRing);
        startPulse(pulseRing);

        listeningDialog.findViewById(R.id.voiceCancelButton).setOnClickListener(v -> cancelVoiceListening());

        destroySpeechRecognizer();
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
            }

            @Override
            public void onBeginningOfSpeech() {
            }

            @Override
            public void onRmsChanged(float rmsdB) {
            }

            @Override
            public void onBufferReceived(byte[] buffer) {
            }

            @Override
            public void onEndOfSpeech() {
            }

            @Override
            public void onError(int error) {
                runOnUiThread(() -> {
                    dismissListeningUi();
                    if (error != SpeechRecognizer.ERROR_CLIENT) {
                        Toast.makeText(MainActivity.this, R.string.voice_no_speech, Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onResults(Bundle results) {
                String text = firstResult(results);
                runOnUiThread(() -> handleFinalSpeech(text));
            }

            @Override
            public void onPartialResults(Bundle partialResults) {
                String text = firstResult(partialResults);
                if (text != null && !text.isEmpty() && voiceStatusText != null) {
                    runOnUiThread(() -> voiceStatusText.setText(text));
                }
            }

            @Override
            public void onEvent(int eventType, Bundle params) {
            }
        });

        speechRecognizer.startListening(speechIntent);
        listeningDialog.show();
    }

    private static String firstResult(Bundle bundle) {
        if (bundle == null) return "";
        ArrayList<String> list = bundle.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (list == null || list.isEmpty()) return "";
        return list.get(0) != null ? list.get(0).trim() : "";
    }

    private void handleFinalSpeech(String text) {
        dismissListeningUi();
        if (text == null || text.isEmpty()) {
            Toast.makeText(this, R.string.voice_no_speech, Toast.LENGTH_SHORT).show();
            return;
        }
        String action = detectAction(text.toLowerCase(Locale.US));
        String actionLabel = actionLabelFor(action);
        View anchor = findViewById(R.id.main);
        Snackbar snack = Snackbar.make(anchor,
                getString(R.string.voice_snack_format, text, actionLabel),
                Snackbar.LENGTH_SHORT);
        snack.addCallback(new Snackbar.Callback() {
            @Override
            public void onDismissed(Snackbar transientBottomBar, int event) {
                performVoiceNavigation(action, text);
            }
        });
        snack.show();
    }

    private void performVoiceNavigation(String action, String fullText) {
        switch (action) {
            case ACTION_SEARCH:
                prefs.edit().putString(VoiceAssistantKeys.PENDING_ADD_SEARCH, fullText).commit();
                pagerMain.setCurrentItem(2, true);
                break;
            case ACTION_QUIZ:
                VoiceQuizNavigationHelper.launchNextQuiz(this, new VoiceQuizNavigationHelper.Callback() {
                    @Override
                    public void onLaunched() {
                    }

                    @Override
                    public void onCannotLaunch(String userMessage) {
                        Toast.makeText(MainActivity.this, userMessage, Toast.LENGTH_LONG).show();
                    }
                });
                break;
            case ACTION_EXPLORE:
                pagerMain.setCurrentItem(0, true);
                break;
            case ACTION_CHAT:
            default:
                prefs.edit()
                        .putString(VoiceAssistantKeys.PENDING_STUDY_CHAT, fullText)
                        .putInt(VoiceAssistantKeys.PENDING_EVENTS_SUBTAB, 1)
                        .commit();
                pagerMain.setCurrentItem(3, true);
                break;
        }
    }

    private static String detectAction(String lower) {
        if (containsPhrase(lower, "add course") || containsPhrase(lower, "find course")
                || containsPhrase(lower, "search")) {
            return ACTION_SEARCH;
        }
        if (containsPhrase(lower, "quiz") || containsPhrase(lower, "test me")
                || containsPhrase(lower, "practice")) {
            return ACTION_QUIZ;
        }
        if (containsPhrase(lower, "where") || containsPhrase(lower, "study spot")
                || containsPhrase(lower, "library")) {
            return ACTION_EXPLORE;
        }
        return ACTION_CHAT;
    }

    private static boolean containsPhrase(String haystack, String needle) {
        return haystack.contains(needle);
    }

    private String actionLabelFor(String action) {
        switch (action) {
            case ACTION_SEARCH:
                return getString(R.string.voice_action_search);
            case ACTION_QUIZ:
                return getString(R.string.voice_action_quiz);
            case ACTION_EXPLORE:
                return getString(R.string.voice_action_explore);
            default:
                return getString(R.string.voice_action_chat);
        }
    }

    private void cancelVoiceListening() {
        if (speechRecognizer != null) {
            try {
                speechRecognizer.stopListening();
            } catch (Exception ignored) {
            }
        }
        dismissListeningUi();
    }

    private void dismissListeningUi() {
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            pulseAnimator = null;
        }
        if (listeningDialog != null && listeningDialog.isShowing()) {
            try {
                listeningDialog.dismiss();
            } catch (Exception ignored) {
            }
        }
        listeningDialog = null;
        voiceStatusText = null;
    }

    private void destroySpeechRecognizer() {
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
    }

    private void startPulse(View ring) {
        if (ring == null) return;
        ObjectAnimator sx = ObjectAnimator.ofFloat(ring, View.SCALE_X, 1f, 1.22f);
        sx.setRepeatCount(ObjectAnimator.INFINITE);
        sx.setRepeatMode(ObjectAnimator.REVERSE);
        ObjectAnimator sy = ObjectAnimator.ofFloat(ring, View.SCALE_Y, 1f, 1.22f);
        sy.setRepeatCount(ObjectAnimator.INFINITE);
        sy.setRepeatMode(ObjectAnimator.REVERSE);
        pulseAnimator = new AnimatorSet();
        pulseAnimator.playTogether(sx, sy);
        pulseAnimator.setDuration(900);
        pulseAnimator.start();
    }

    @Override
    protected void onDestroy() {
        cancelVoiceListening();
        destroySpeechRecognizer();
        super.onDestroy();
    }
}
