package com.example.studentpal.presenter.activity;

import android.Manifest;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.pm.PackageManager;
import android.media.Image;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Size;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.example.studentpal.AvatarSpeechManager;
import com.example.studentpal.R;
import com.example.studentpal.data.api.GeminiStudyChatHelper;
import com.example.studentpal.view.AvatarCanvasView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.common.PointF3D;
import com.google.mlkit.vision.facemesh.FaceMesh;
import com.google.mlkit.vision.facemesh.FaceMeshDetection;
import com.google.mlkit.vision.facemesh.FaceMeshDetector;
import com.google.mlkit.vision.facemesh.FaceMeshDetectorOptions;
import com.google.mlkit.vision.facemesh.FaceMeshPoint;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;

/**
 * Full-screen avatar with:
 *  - Real-time face tracking (ML Kit Face Mesh → AvatarCanvasView)
 *  - Voice output  (TTS via AvatarSpeechManager + lip sync)
 *  - Voice input   (SpeechRecognizer → Gemini → TTS response)
 */
public class AvatarActivity extends AppCompatActivity {

    // ── Views ─────────────────────────────────────────────────────────
    private AvatarCanvasView    avatarCanvas;
    private PreviewView         previewView;
    private View                cameraPreviewCard;
    private ImageButton         btnToggleCamera;
    private ImageButton         btnClose;
    private ImageButton         btnMute;
    private FloatingActionButton btnTalk;
    private TextView            tvEmotion;
    private View                listeningBubble;
    private TextView            tvBubbleText;

    // ── Camera / face mesh ────────────────────────────────────────────
    private FaceMeshDetector      faceMeshDetector;
    private ProcessCameraProvider cameraProvider;
    private boolean               cameraVisible = true;

    // ── TTS / lip sync ────────────────────────────────────────────────
    private boolean  isMuted       = false;
    private boolean  isLipSyncing  = false;
    private final Handler lipHandler  = new Handler(Looper.getMainLooper());
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Runnable lipSyncLoop;

    // ── Voice input (STT) ─────────────────────────────────────────────
    private SpeechRecognizer speechRecognizer;
    private boolean          isListening   = false;
    private boolean          isThinking    = false;   // waiting for Gemini

    // ── Idle yawn ─────────────────────────────────────────────────────
    private static final long IDLE_YAWN_MS = 5L * 60L * 1000L;
    private final Runnable yawnRunnable = this::doYawnAnimation;

    // ── Permissions ───────────────────────────────────────────────────
    private final ActivityResultLauncher<String[]> multiPermLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    results -> {
                        boolean cam = Boolean.TRUE.equals(results.get(Manifest.permission.CAMERA));
                        boolean mic = Boolean.TRUE.equals(results.get(Manifest.permission.RECORD_AUDIO));
                        if (cam) startCamera();
                        if (!mic) Toast.makeText(this, "Mic needed to talk to avatar", Toast.LENGTH_SHORT).show();
                    });

    // ── Lifecycle ─────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_avatar);

        avatarCanvas      = findViewById(R.id.avatarCanvas);
        previewView       = findViewById(R.id.avatarPreviewView);
        cameraPreviewCard = findViewById(R.id.cameraPreviewCard);
        btnToggleCamera   = findViewById(R.id.btnToggleCamera);
        btnClose          = findViewById(R.id.btnCloseAvatar);
        btnMute           = findViewById(R.id.btnMuteAvatar);
        btnTalk           = findViewById(R.id.btnTalkToAvatar);
        tvEmotion         = findViewById(R.id.tvEmotion);
        listeningBubble   = findViewById(R.id.listeningBubble);
        tvBubbleText      = findViewById(R.id.tvBubbleText);

        // Face mesh detector
        faceMeshDetector = FaceMeshDetection.getClient(
                new FaceMeshDetectorOptions.Builder()
                        .setUseCase(FaceMeshDetectorOptions.FACE_MESH)
                        .build());

        // Button listeners
        btnClose.setOnClickListener(v -> finish());
        btnMute.setOnClickListener(v -> toggleMute());
        btnTalk.setOnClickListener(v -> {
            if (isListening) stopListening();
            else startListening();
        });
        btnToggleCamera.setOnClickListener(v -> {
            cameraVisible = !cameraVisible;
            cameraPreviewCard.setVisibility(cameraVisible ? View.VISIBLE : View.GONE);
            btnToggleCamera.setAlpha(cameraVisible ? 1f : 0.4f);
        });

        // TTS + lip sync
        AvatarSpeechManager.getInstance().init(this);
        AvatarSpeechManager.getInstance().setLipSyncCallback(
                new AvatarSpeechManager.LipSyncCallback() {
                    @Override public void onSpeechStart(String id) { mainHandler.post(() -> startLipSync()); }
                    @Override public void onSpeechDone(String id)  {
                        mainHandler.post(() -> {
                            stopLipSync();
                            // Restore natural expression after speaking
                            if (!isThinking) {
                                avatarCanvas.setAvatarState(0.1f, 0.85f, 0.85f, 0f, 0f, 0f, "neutral");
                            }
                        });
                    }
                });

        // Observe app-driven moods
        AvatarManager.getInstance().getMoodLiveData().observe(this, this::applyMoodToAvatar);

        // Request both permissions at once
        List<String> needed = new ArrayList<>();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.CAMERA);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.RECORD_AUDIO);

        if (needed.isEmpty()) {
            startCamera();
            initSpeechRecognizer();
        } else {
            multiPermLauncher.launch(needed.toArray(new String[0]));
        }

        // Greeting after TTS is ready
        mainHandler.postDelayed(() ->
                speakWithEmotion("Hi! Tap the mic button and ask me anything!", "happy"), 1200);

        scheduleIdleTimer();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mainHandler.removeCallbacks(yawnRunnable);
        stopLipSync();
        if (faceMeshDetector != null) { try { faceMeshDetector.close(); } catch (Exception ignored) {} }
        if (cameraProvider   != null) cameraProvider.unbindAll();
        if (speechRecognizer != null) { speechRecognizer.destroy(); speechRecognizer = null; }
        AvatarSpeechManager.getInstance().clearLipSyncCallback();
    }

    // ── Camera ────────────────────────────────────────────────────────

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                cameraProvider = future.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setTargetResolution(new Size(640, 480))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analysis.setAnalyzer(Executors.newSingleThreadExecutor(), this::analyzeFrame);

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(
                        this, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis);
            } catch (ExecutionException | InterruptedException e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Camera unavailable", Toast.LENGTH_SHORT).show());
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void analyzeFrame(@NonNull ImageProxy proxy) {
        Image img = proxy.getImage();
        if (img == null) { proxy.close(); return; }
        InputImage input = InputImage.fromMediaImage(img, proxy.getImageInfo().getRotationDegrees());
        faceMeshDetector.process(input)
                .addOnSuccessListener(faces -> {
                    proxy.close();
                    // Only drive expression from face when avatar is idle (not listening/thinking/speaking)
                    if (!faces.isEmpty() && !isListening && !isThinking && !isLipSyncing) {
                        updateAvatarFromFace(faces.get(0));
                    }
                })
                .addOnFailureListener(e -> proxy.close());
    }

    // ── Face mesh → avatar params ─────────────────────────────────────

    private void updateAvatarFromFace(@NonNull FaceMesh face) {
        final Map<Integer, float[]> pts = new HashMap<>();
        for (FaceMeshPoint p : face.getAllPoints()) {
            PointF3D pos = p.getPosition();
            pts.put(p.getIndex(), new float[]{pos.getX(), pos.getY()});
        }

        android.graphics.Rect bb = face.getBoundingBox();
        float fW = Math.max(1f, bb.width()), fH = Math.max(1f, bb.height());

        float mouthOpen = measure(pts, 13, 14, fH, 0.10f);
        float smile     = measureSmile(pts.get(61), pts.get(291), fW);
        float leftOpen  = measure(pts, 159, 145, fH, 0.075f);
        float rightOpen = measure(pts, 386, 374, fH, 0.075f);
        float leftBrow  = brow(pts.get(70),  pts.get(159), fH);
        float rightBrow = brow(pts.get(300), pts.get(386), fH);

        String emotion = classifyEmotion(smile, (leftOpen + rightOpen) / 2f, mouthOpen, (leftBrow + rightBrow) / 2f);

        final float fs = smile, flo = leftOpen, fro = rightOpen,
                flb = leftBrow, frb = rightBrow, fmo = mouthOpen;
        final String fe = emotion;
        mainHandler.post(() -> {
            if (!isDestroyed()) {
                avatarCanvas.setAvatarState(fs, flo, fro, flb, frb, fmo, fe);
                setEmotionLabel(fe);
            }
        });
    }

    private float measure(Map<Integer, float[]> pts, int a, int b, float fH, float norm) {
        float[] pa = pts.get(a), pb = pts.get(b);
        if (pa == null || pb == null) return 0.5f;
        return clamp(Math.abs(pb[1] - pa[1]) / (fH * norm), 0f, 1f);
    }

    private float measureSmile(float[] lc, float[] rc, float fW) {
        if (lc == null || rc == null) return 0f;
        return clamp((Math.abs(rc[0] - lc[0]) / (fW * 0.35f) - 1f) * 2.2f, -1f, 1f);
    }

    private float brow(float[] browPt, float[] eyePt, float fH) {
        if (browPt == null || eyePt == null) return 0f;
        return clamp((eyePt[1] - browPt[1]) / (fH * 0.07f) - 1f, -1f, 1f);
    }

    private String classifyEmotion(float smile, float avgOpen, float mouthOpen, float avgBrow) {
        if (smile > 0.55f && avgOpen > 0.4f) return "happy";
        if (mouthOpen > 0.38f)               return "surprised";
        if (avgBrow < -0.20f)                return "thinking";
        if (smile < -0.30f)                  return "sad";
        return "neutral";
    }

    private void setEmotionLabel(String e) {
        switch (e) {
            case "happy":     tvEmotion.setText("😊  Happy");     break;
            case "surprised": tvEmotion.setText("😲  Surprised"); break;
            case "thinking":  tvEmotion.setText("🤔  Thinking");  break;
            case "sad":       tvEmotion.setText("😢  Sad");       break;
            default:          tvEmotion.setText("😐  Neutral");   break;
        }
    }

    // ── Voice input (STT) ─────────────────────────────────────────────

    private void initSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return;
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle p) {
                mainHandler.post(() -> {
                    avatarCanvas.setAvatarState(0.1f, 1f, 1f, 0.6f, 0.6f, 0f, "surprised");
                    tvEmotion.setText("👂  Listening…");
                    showBubble("Listening…");
                });
            }
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rms) {}
            @Override public void onBufferReceived(byte[] buf) {}
            @Override public void onEndOfSpeech() {
                mainHandler.post(() -> {
                    avatarCanvas.setAvatarState(-0.1f, 0.7f, 0.7f, -0.3f, -0.3f, 0f, "thinking");
                    tvEmotion.setText("🤔  Thinking…");
                    showBubble("Thinking…");
                    setBtnTalkState(false);
                });
            }
            @Override public void onError(int error) {
                mainHandler.post(() -> {
                    isListening = false;
                    setBtnTalkState(false);
                    hideBubble();
                    avatarCanvas.setAvatarState(0.1f, 0.85f, 0.85f, 0f, 0f, 0f, "neutral");
                    tvEmotion.setText("😐  Neutral");
                    if (error != SpeechRecognizer.ERROR_NO_MATCH
                            && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        Toast.makeText(AvatarActivity.this,
                                "Mic error — try again", Toast.LENGTH_SHORT).show();
                    }
                });
            }
            @Override public void onResults(Bundle results) {
                List<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                String text = (matches != null && !matches.isEmpty()) ? matches.get(0) : "";
                mainHandler.post(() -> {
                    isListening = false;
                    if (!text.isEmpty()) {
                        showBubble("You: " + text);
                        askGemini(text);
                    } else {
                        hideBubble();
                        restoreNeutral();
                    }
                });
            }
            @Override public void onPartialResults(Bundle partial) {
                List<String> p = partial.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (p != null && !p.isEmpty()) {
                    mainHandler.post(() -> showBubble("You: " + p.get(0) + "…"));
                }
            }
            @Override public void onEvent(int t, Bundle p) {}
        });
    }

    private void startListening() {
        if (speechRecognizer == null) {
            initSpeechRecognizer();
            if (speechRecognizer == null) {
                Toast.makeText(this, "Speech recognition not available", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        if (isThinking) { Toast.makeText(this, "Still thinking…", Toast.LENGTH_SHORT).show(); return; }

        isListening = true;
        setBtnTalkState(true);

        android.content.Intent intent = new android.content.Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        speechRecognizer.startListening(intent);
    }

    private void stopListening() {
        isListening = false;
        setBtnTalkState(false);
        if (speechRecognizer != null) speechRecognizer.stopListening();
    }

    private void setBtnTalkState(boolean listening) {
        if (btnTalk == null) return;
        if (listening) {
            btnTalk.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(0xFFE53935)); // red while listening
        } else {
            btnTalk.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(0xFF5B4CF5)); // purple idle
        }
    }

    // ── Gemini → TTS response ─────────────────────────────────────────

    private void askGemini(String userText) {
        isThinking = true;
        avatarCanvas.setAvatarState(-0.1f, 0.7f, 0.7f, -0.4f, -0.4f, 0f, "thinking");
        resetIdleTimer();

        GeminiStudyChatHelper.reply(userText, new GeminiStudyChatHelper.Callback() {
            @Override
            public void onSuccess(String reply) {
                isThinking = false;
                showBubble(reply);
                speakWithEmotion(reply, detectSentiment(reply));
                resetIdleTimer();
            }

            @Override
            public void onError(String message) {
                isThinking = false;
                hideBubble();
                restoreNeutral();
                // Speak a fallback instead of showing a toast
                speakWithEmotion("I'm having trouble connecting right now. Please try again.", "sad");
            }
        });
    }

    /** Guess the emotional tone of a Gemini reply for better avatar expression. */
    private String detectSentiment(String text) {
        if (text == null) return "neutral";
        String lower = text.toLowerCase(Locale.US);
        if (lower.contains("great") || lower.contains("excellent") || lower.contains("well done")
                || lower.contains("congratulations") || lower.contains("perfect")) return "happy";
        if (lower.contains("sorry") || lower.contains("unfortunately") || lower.contains("difficult"))
            return "sad";
        if (lower.contains("?") || lower.contains("interesting") || lower.contains("wow"))
            return "surprised";
        if (lower.contains("think") || lower.contains("consider") || lower.contains("complex"))
            return "thinking";
        return "neutral";
    }

    private void speakWithEmotion(String text, String emotion) {
        applyMoodFromEmotion(emotion);
        AvatarSpeechManager.speak(this, text);
    }

    private void applyMoodFromEmotion(String emotion) {
        switch (emotion) {
            case "happy":
                avatarCanvas.setAvatarState(0.9f, 0.9f, 0.9f, 0.3f, 0.3f, 0f, "happy");
                tvEmotion.setText("😊  Happy");
                break;
            case "sad":
                avatarCanvas.setAvatarState(-0.6f, 0.6f, 0.6f, -0.5f, -0.5f, 0f, "sad");
                tvEmotion.setText("😢  Sad");
                break;
            case "surprised":
                avatarCanvas.setAvatarState(0.1f, 1f, 1f, 0.8f, 0.8f, 0.6f, "surprised");
                tvEmotion.setText("😲  Surprised");
                break;
            case "thinking":
                avatarCanvas.setAvatarState(-0.1f, 0.7f, 0.7f, -0.4f, -0.4f, 0f, "thinking");
                tvEmotion.setText("🤔  Thinking");
                break;
            default:
                avatarCanvas.setAvatarState(0.1f, 0.85f, 0.85f, 0f, 0f, 0f, "neutral");
                tvEmotion.setText("😐  Neutral");
        }
    }

    private void restoreNeutral() {
        avatarCanvas.setAvatarState(0.1f, 0.85f, 0.85f, 0f, 0f, 0f, "neutral");
        tvEmotion.setText("😐  Neutral");
    }

    // ── Bubble helpers ────────────────────────────────────────────────

    private void showBubble(String text) {
        if (tvBubbleText != null) tvBubbleText.setText(text);
        if (listeningBubble != null) listeningBubble.setVisibility(View.VISIBLE);
    }

    private void hideBubble() {
        if (listeningBubble != null) listeningBubble.setVisibility(View.GONE);
    }

    // ── Mood reactions (from AvatarManager) ──────────────────────────

    private void applyMoodToAvatar(AvatarManager.Mood mood) {
        if (mood == null) return;
        switch (mood) {
            case HAPPY:
                avatarCanvas.setAvatarState(0.95f, 0.9f, 0.9f, 0.3f, 0.3f, 0f, "happy");
                tvEmotion.setText("😊  Happy");
                ObjectAnimator sx = ObjectAnimator.ofFloat(avatarCanvas, "scaleX", 1f, 1.18f, 1f);
                ObjectAnimator sy = ObjectAnimator.ofFloat(avatarCanvas, "scaleY", 1f, 1.18f, 1f);
                AnimatorSet bounce = new AnimatorSet();
                bounce.playTogether(sx, sy);
                bounce.setDuration(460);
                bounce.start();
                break;
            case SAD:
                avatarCanvas.setAvatarState(-0.7f, 0.6f, 0.6f, -0.6f, -0.6f, 0f, "sad");
                tvEmotion.setText("😢  Sad");
                break;
            case SURPRISED:
                avatarCanvas.setAvatarState(0.1f, 1f, 1f, 0.9f, 0.9f, 0.75f, "surprised");
                tvEmotion.setText("😲  Surprised");
                break;
            case THINKING:
                avatarCanvas.setAvatarState(-0.1f, 0.7f, 0.7f, -0.4f, -0.4f, 0f, "thinking");
                tvEmotion.setText("🤔  Thinking");
                break;
            default:
                restoreNeutral();
                break;
        }
    }

    // ── TTS / lip sync ────────────────────────────────────────────────

    private void startLipSync() {
        isLipSyncing = true;
        lipSyncLoop = new Runnable() {
            @Override public void run() {
                if (!isLipSyncing) return;
                float t = (System.currentTimeMillis() % 250) / 250f;
                avatarCanvas.setMouthOpenness(0.20f + 0.50f * (float) Math.abs(Math.sin(t * Math.PI)));
                lipHandler.postDelayed(this, 60);
            }
        };
        lipHandler.post(lipSyncLoop);
    }

    private void stopLipSync() {
        isLipSyncing = false;
        if (lipSyncLoop != null) lipHandler.removeCallbacks(lipSyncLoop);
        if (!isDestroyed()) avatarCanvas.setMouthOpenness(0f);
    }

    private void toggleMute() {
        isMuted = !isMuted;
        AvatarSpeechManager.getInstance().setMuted(isMuted);
        if (btnMute != null) btnMute.setAlpha(isMuted ? 0.35f : 1f);
        if (isMuted) stopLipSync();
        Toast.makeText(this, isMuted ? "Avatar muted" : "Avatar unmuted", Toast.LENGTH_SHORT).show();
    }

    // ── Idle yawn ─────────────────────────────────────────────────────

    private void scheduleIdleTimer() {
        mainHandler.removeCallbacks(yawnRunnable);
        mainHandler.postDelayed(yawnRunnable, IDLE_YAWN_MS);
    }

    private void resetIdleTimer() {
        mainHandler.removeCallbacks(yawnRunnable);
        mainHandler.postDelayed(yawnRunnable, IDLE_YAWN_MS);
    }

    private void doYawnAnimation() {
        if (isListening || isThinking || isLipSyncing) { scheduleIdleTimer(); return; }
        ValueAnimator y = ValueAnimator.ofFloat(0f, 0.95f, 0.45f, 0.85f, 0f);
        y.setDuration(3000);
        y.addUpdateListener(a -> {
            float v = (float) a.getAnimatedValue();
            avatarCanvas.setMouthOpenness(v);
            avatarCanvas.setLeftEyeOpenness(Math.max(0.12f, 1f - v * 0.75f));
            avatarCanvas.setRightEyeOpenness(Math.max(0.12f, 1f - v * 0.75f));
        });
        y.start();
        scheduleIdleTimer();
    }

    // ── Helpers ───────────────────────────────────────────────────────

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
