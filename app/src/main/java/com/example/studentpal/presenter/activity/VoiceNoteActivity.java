package com.example.studentpal.presenter.activity;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.studentpal.BuildConfig;
import com.example.studentpal.R;
import com.example.studentpal.data.api.NotesApiClient;
import com.example.studentpal.data.repository.FirestoreNotesRepository;
import com.example.studentpal.domain.model.CreateNoteRequest;
import com.example.studentpal.domain.model.EnrolledCourseModel;
import com.example.studentpal.domain.model.NoteCreateResponse;
import com.example.studentpal.view.PulsingMicView;
import com.example.studentpal.view.WaveformView;
import android.net.Uri;
import java.text.SimpleDateFormat;
import java.util.Locale;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import retrofit2.Call;
import retrofit2.Callback;

public class VoiceNoteActivity extends AppCompatActivity {
    private static final int REQ_AUDIO = 2001;
    public static final String EXTRA_NOTE_TEXT = "extra_note_text";

    private Button tabQuick, tabLong;
    private View panelQuick, panelLong;

    // Quick
    private PulsingMicView pulsingMic;
    private TextView tvQuickTranscript;
    private Button btnQuickStartStop, btnQuickSave;
    private android.speech.SpeechRecognizer speechRecognizer;
    private android.content.Intent recogIntent;

    // Long
    private WaveformView waveform;
    private TextView tvLongTimer;
    private Button btnRecord, btnPause, btnStop, btnLongSave;
    private ProgressBar progressTranscribing;
    private EditText etLongTranscript;
    private MediaRecorder mediaRecorder;
    private File audioFile;
    private Handler ampHandler = new Handler(Looper.getMainLooper());
    private long recordStartMs = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voice_note);

        tabQuick = findViewById(R.id.tabQuick);
        tabLong = findViewById(R.id.tabLong);
        panelQuick = findViewById(R.id.panelQuick);
        panelLong = findViewById(R.id.panelLong);

        tabQuick.setOnClickListener(v -> showQuick());
        tabLong.setOnClickListener(v -> showLong());

        // Quick
        pulsingMic = findViewById(R.id.pulsingMic);
        tvQuickTranscript = findViewById(R.id.tvQuickTranscript);
        btnQuickStartStop = findViewById(R.id.btnQuickStartStop);
        btnQuickSave = findViewById(R.id.btnQuickSave);

        btnQuickStartStop.setOnClickListener(v -> toggleQuick());
        btnQuickSave.setOnClickListener(v -> saveVoiceNote(tvQuickTranscript.getText().toString(), ""));

        // Long
        waveform = findViewById(R.id.waveform);
        tvLongTimer = findViewById(R.id.tvLongTimer);
        btnRecord = findViewById(R.id.btnRecord);
        btnPause = findViewById(R.id.btnPause);
        btnStop = findViewById(R.id.btnStop);
        btnLongSave = findViewById(R.id.btnLongSave);
        progressTranscribing = findViewById(R.id.progressTranscribing);
        etLongTranscript = findViewById(R.id.etLongTranscript);

        btnRecord.setOnClickListener(v -> startRecording());
        btnPause.setOnClickListener(v -> pauseRecording());
        btnStop.setOnClickListener(v -> stopRecordingAndTranscribe());
        btnLongSave.setOnClickListener(v -> saveVoiceNote(etLongTranscript.getText().toString(), audioFile != null ? audioFile.getAbsolutePath() : ""));

        findViewById(R.id.btnClose).setOnClickListener(v -> finish());

        checkAudioPermission();
        initSpeechRecognizer();
    }

    private void showQuick(){ panelQuick.setVisibility(View.VISIBLE); panelLong.setVisibility(View.GONE); }
    private void showLong(){ panelQuick.setVisibility(View.GONE); panelLong.setVisibility(View.VISIBLE); }

    private void checkAudioPermission(){
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED){
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, REQ_AUDIO);
        }
    }

    private void initSpeechRecognizer(){
        if (!android.speech.SpeechRecognizer.isRecognitionAvailable(this)) return;
        speechRecognizer = android.speech.SpeechRecognizer.createSpeechRecognizer(this);
        recogIntent = new android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        recogIntent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        recogIntent.putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);

        speechRecognizer.setRecognitionListener(new android.speech.RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) {}
            @Override public void onBeginningOfSpeech() { pulsingMic.setAmplitude(0.6f); }
            @Override public void onRmsChanged(float rmsdB) { pulsingMic.setAmplitude(Math.min(1f, rmsdB/10f)); }
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() { pulsingMic.setAmplitude(0f); }
            @Override public void onError(int error) { runOnUiThread(() -> tvQuickTranscript.setText("Error: " + error)); pulsingMic.setAmplitude(0f); }
            @Override public void onResults(Bundle results) {
                List<String> texts = results.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
                if (texts != null && !texts.isEmpty()) tvQuickTranscript.setText(texts.get(0));
                pulsingMic.setAmplitude(0f);
                runOnUiThread(() -> btnQuickSave.setVisibility(tvQuickTranscript.getText().length() > 0 ? View.VISIBLE : View.GONE));
            }
            @Override public void onPartialResults(Bundle partialResults) {
                List<String> parts = partialResults.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
                if (parts != null && !parts.isEmpty()) tvQuickTranscript.setText(parts.get(0));
            }
            @Override public void onEvent(int eventType, Bundle params) {}
        });
    }

    private boolean quickListening = false;
    private void toggleQuick(){
        if (!quickListening){
            speechRecognizer.startListening(recogIntent);
            quickListening = true; btnQuickStartStop.setText("Stop");
        } else {
            speechRecognizer.stopListening(); quickListening = false; btnQuickStartStop.setText("Start");
        }
    }

    // Long recording implementation
    private void startRecording(){
        try {
            audioFile = new File(getCacheDir(), "voice_"+System.currentTimeMillis()+".m4a");
            mediaRecorder = new MediaRecorder();
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mediaRecorder.setOutputFile(audioFile.getAbsolutePath());
            mediaRecorder.prepare();
            mediaRecorder.start();
            recordStartMs = System.currentTimeMillis();
            ampHandler.post(ampRunnable);
        } catch (IOException e){
            Toast.makeText(this, "Record failed", Toast.LENGTH_SHORT).show();
        }
    }

    private void pauseRecording(){
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N && mediaRecorder != null){
            mediaRecorder.pause();
        }
    }

    private void stopRecordingAndTranscribe(){
        try {
            if (mediaRecorder != null){
                mediaRecorder.stop();
                mediaRecorder.release();
                mediaRecorder = null;
            }
            ampHandler.removeCallbacks(ampRunnable);
            tvLongTimer.setText("00:00");
            transcribeAudioFile(audioFile);
        } catch (Exception e){
            Log.e("VoiceNote", "stop failed", e);
        }
    }

    private final Runnable ampRunnable = new Runnable() {
        @Override
        public void run() {
            try {
                if (mediaRecorder != null){
                    int amp = mediaRecorder.getMaxAmplitude();
                    waveform.pushAmplitude(amp);
                    long elapsed = (System.currentTimeMillis() - recordStartMs) / 1000;
                    int mins = (int)(elapsed/60); int secs = (int)(elapsed%60);
                    tvLongTimer.setText(String.format("%02d:%02d", mins, secs));
                }
            } catch (Exception ignored){}
            ampHandler.postDelayed(this, 100);
        }
    };

    private void transcribeAudioFile(File file){
        if (file == null || !file.exists()) return;
        progressTranscribing.setVisibility(View.VISIBLE);
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                byte[] bytes = toByteArray(file);
                String base64 = Base64.encodeToString(bytes, Base64.NO_WRAP);

                JSONObject body = new JSONObject();
                JSONObject content = new JSONObject();
                // Construct the simplified request body expected by Gemini
                // parts with inline_data and text instruction
                JSONObject inline = new JSONObject();
                inline.put("mime_type", "audio/mp4");
                inline.put("data", base64);

                JSONObject part1 = new JSONObject();
                part1.put("inline_data", inline);
                JSONObject part2 = new JSONObject();
                part2.put("text", "Transcribe this audio recording exactly. Return only the transcription text, nothing else.");

                // Build final structure
                JSONObject p = new JSONObject();
                p.put("parts", new org.json.JSONArray().put(part1).put(part2));

                body.put("contents", new org.json.JSONArray().put(p));

                OkHttpClient client = new OkHttpClient();
                MediaType JSON = MediaType.get("application/json; charset=utf-8");
                RequestBody reqBody = RequestBody.create(body.toString(), JSON);
                String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" + BuildConfig.GEMINI_API_KEY;
                Request req = new Request.Builder().url(url).post(reqBody).build();
                try (Response resp = client.newCall(req).execute()){
                    String respText = resp.body() != null ? resp.body().string() : "";
                    String transcript = extractGeminiTranscript(respText);
                    runOnUiThread(() -> {
                        progressTranscribing.setVisibility(View.GONE);
                        etLongTranscript.setText(transcript);
                        btnLongSave.setVisibility(transcript.length() > 0 ? View.VISIBLE : View.GONE);
                    });
                }
            } catch (Exception e){
                Log.e("VoiceNote", "transcribe failed", e);
                runOnUiThread(() -> {
                    progressTranscribing.setVisibility(View.GONE);
                    Toast.makeText(this, "Transcription failed", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private String extractGeminiTranscript(String responseBody) {
        if (responseBody == null || responseBody.isEmpty()) return "";
        try {
            JSONObject json = new JSONObject(responseBody);
            if (!json.has("candidates")) return responseBody;
            org.json.JSONArray candidates = json.optJSONArray("candidates");
            if (candidates == null || candidates.length() == 0) return "";
            JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
            if (content == null) return "";
            org.json.JSONArray parts = content.optJSONArray("parts");
            if (parts == null || parts.length() == 0) return "";
            JSONObject part = parts.getJSONObject(0);
            String text = part.optString("text", "");
            return text.trim();
        } catch (Exception ignored) {
            return responseBody;
        }
    }

    private static byte[] toByteArray(File file) throws IOException {
        try (FileInputStream in = new FileInputStream(file); ByteArrayOutputStream out = new ByteArrayOutputStream()){
            byte[] buf = new byte[4096]; int r;
            while ((r = in.read(buf)) != -1) out.write(buf,0,r);
            return out.toByteArray();
        }
    }

    // Save voice note shared logic: backend is the source of truth.
    private void saveVoiceNote(String text, String audioPath){
        showCoursePicker(chosenCourse -> {
            String uid = FirebaseAuth.getInstance().getUid();
            if (uid == null) { Toast.makeText(this, "Sign in required", Toast.LENGTH_SHORT).show(); return; }
            // Upload audio to Firebase Storage if an audio path is provided and file exists
            if (audioPath != null && !audioPath.isEmpty()) {
                File f = new File(audioPath);
                if (f.exists()) {
                    Uri fileUri = Uri.fromFile(f);
                    String storagePath = "notes/" + uid + "/" + System.currentTimeMillis() + ".m4a";
                    StorageReference ref = FirebaseStorage.getInstance().getReference().child(storagePath);
                    ref.putFile(fileUri).continueWithTask(task -> {
                        if (!task.isSuccessful()) throw task.getException();
                        return ref.getDownloadUrl();
                    }).addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            String downloadUrl = task.getResult() != null ? task.getResult().toString() : "";
                            saveToFirestore(text, chosenCourse, downloadUrl);
                                } else {
                                    // Fallback to local file path if upload fails.
                                    saveToFirestore(text, chosenCourse, audioPath);
                                }
                    });
                    return;
                }
            }

            // No audio to upload — save directly.
            saveToFirestore(text, chosenCourse, audioPath != null ? audioPath : "");
        });
    }

    private void saveToFirestore(String text, String chosenCourse, String audioUrl) {
        String dateStr = new SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(new Date());
        String title = "Voice note — " + dateStr;

        new FirestoreNotesRepository().saveNote(
                title, text,
                (audioUrl != null && !audioUrl.isEmpty()) ? audioUrl : null,
                null,
                (chosenCourse != null && !chosenCourse.isEmpty()) ? chosenCourse : null,
                null,
                new FirestoreNotesRepository.SaveCallback() {
                    @Override
                    public void onSuccess(com.example.studentpal.domain.model.NoteModel note) {
                        Intent result = new Intent();
                        result.putExtra(EXTRA_NOTE_TEXT, text);
                        setResult(Activity.RESULT_OK, result);
                        Toast.makeText(VoiceNoteActivity.this, "Voice note saved", Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onError(String error) {
                        Toast.makeText(VoiceNoteActivity.this, "Failed to save: " + error, Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private interface CourseChoiceCallback { void onChoose(String courseId); }

    private void showCoursePicker(CourseChoiceCallback cb) {
        BottomSheetDialog dlg = new BottomSheetDialog(this);
        View v = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_course_picker, null);
        ChipGroup cg = v.findViewById(R.id.chipGroupCourses);
        Button done = v.findViewById(R.id.btnCourseDone);

        String uid = FirebaseAuth.getInstance().getUid();
        if (uid != null) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("users").document(uid)
                    .collection("enrolledCourses")
                    .get()
                    .addOnSuccessListener(snap -> {
                        for (com.google.firebase.firestore.QueryDocumentSnapshot doc : snap) {
                            String courseId = doc.getId();
                            String courseName = doc.getString("title");
                            if (courseName == null || courseName.isEmpty()) courseName = courseId.replace('_', ' ');
                            Chip chip = new Chip(VoiceNoteActivity.this);
                            chip.setText(courseName);
                            chip.setTag(courseId);
                            cg.addView(chip);
                        }
                    });
        }

        done.setOnClickListener(x -> {
            int checked = cg.getCheckedChipId();
            String chosen = null;
            if (checked != View.NO_ID) {
                View c = cg.findViewById(checked);
                if (c != null) chosen = (String) c.getTag();
            }
            dlg.dismiss();
            cb.onChoose(chosen);
        });

        dlg.setContentView(v);
        dlg.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (speechRecognizer != null) speechRecognizer.destroy();
        if (mediaRecorder != null) mediaRecorder.release();
        ampHandler.removeCallbacksAndMessages(null);
    }
}
