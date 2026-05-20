package com.example.studentpal.presenter.activity;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.studentpal.BuildConfig;
import com.example.studentpal.R;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutionException;

/**
 * Captures a note photo and runs on-device ML Kit text recognition before {@link ReviewActivity}.
 */
public class NotesScanActivity extends AppCompatActivity {
    public static final String EXTRA_NOTE_TEXT = "extra_note_text";

    private PreviewView previewView;
    private ImageCapture imageCapture;
    private ImageView thumbImage;
    private View splitContainer;
    private ImageView capturedImageView;
    private EditText recognizedText;
    private Button btnRetake, btnSaveNote, btnAskAi;
    private String currentImagePath = "";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notes_scan);

        previewView = findViewById(R.id.previewView);
        thumbImage = findViewById(R.id.thumbImage);
        splitContainer = findViewById(R.id.splitContainer);
        capturedImageView = findViewById(R.id.capturedImageView);
        recognizedText = findViewById(R.id.recognizedText);
        btnRetake = findViewById(R.id.btnRetake);
        btnSaveNote = findViewById(R.id.btnSaveNote);
        btnAskAi = findViewById(R.id.btnAskAi);

        ImageButton btnCapture = findViewById(R.id.btnCapture);

        btnCapture.setOnClickListener(v -> takePhoto());
        btnRetake.setOnClickListener(v -> {
            splitContainer.setVisibility(View.GONE);
            previewView.setVisibility(View.VISIBLE);
        });

        btnSaveNote.setOnClickListener(v -> saveNote());
        btnAskAi.setOnClickListener(v -> askAi());

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 1001);
        } else {
            startCamera();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1001) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera();
            } else {
                Toast.makeText(this, R.string.camera_permission_denied, Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();
                androidx.camera.core.Preview preview = new androidx.camera.core.Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build();

                provider.unbindAll();
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA,
                        preview, imageCapture);
            } catch (ExecutionException | InterruptedException e) {
                Toast.makeText(this, R.string.camera_permission_denied, Toast.LENGTH_SHORT).show();
                finish();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void takePhoto() {
        if (imageCapture == null) return;
        File outDir = new File(getFilesDir(), "notes_photos");
        if (!outDir.exists()) outDir.mkdirs();
        File out = new File(outDir, "note_scan_" + System.currentTimeMillis() + ".jpg");
        ImageCapture.OutputFileOptions opts = new ImageCapture.OutputFileOptions.Builder(out).build();
        imageCapture.takePicture(opts, ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                        Uri fileUri = FileProvider.getUriForFile(NotesScanActivity.this, BuildConfig.APPLICATION_ID + ".fileprovider", out);
                        runTextRecognition(fileUri, out);
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        Toast.makeText(NotesScanActivity.this,
                                exception.getMessage() != null ? exception.getMessage() : "Capture failed",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void runTextRecognition(Uri fileUri, File fileOnDisk) {
        if (fileUri == null) {
            Toast.makeText(this, "No image to process", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, R.string.processing_scan, Toast.LENGTH_SHORT).show();
        currentImagePath = fileOnDisk != null ? fileOnDisk.getAbsolutePath() : "";
        try {
            InputImage image = InputImage.fromFilePath(this, fileUri);
            com.google.mlkit.vision.text.TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(image)
                    .addOnSuccessListener(visionText -> {
                        String text = visionText.getText();
                        if (text == null || text.trim().isEmpty()) {
                            text = "No text detected. You can edit below.";
                        }
                        String finalText = text;
                        runOnUiThread(() -> {
                            previewView.setVisibility(View.GONE);
                            splitContainer.setVisibility(View.VISIBLE);
                            thumbImage.setVisibility(View.VISIBLE);
                            if (fileOnDisk != null) {
                                capturedImageView.setImageBitmap(BitmapFactory.decodeFile(fileOnDisk.getAbsolutePath()));
                                thumbImage.setImageBitmap(BitmapFactory.decodeFile(fileOnDisk.getAbsolutePath()));
                            }
                            recognizedText.setText(finalText);
                            recognizedText.setSelection(finalText.length());
                            android.util.Log.d("NotesScan", "OCR success: " + finalText.length() + " chars");
                        });
                    })
                    .addOnFailureListener(e -> {
                        android.util.Log.e("NotesScan", "OCR failed", e);
                        runOnUiThread(() -> {
                            Toast.makeText(NotesScanActivity.this, "Text recognition failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            previewView.setVisibility(View.GONE);
                            splitContainer.setVisibility(View.VISIBLE);
                            thumbImage.setVisibility(View.VISIBLE);
                            if (fileOnDisk != null) {
                                capturedImageView.setImageBitmap(BitmapFactory.decodeFile(fileOnDisk.getAbsolutePath()));
                                thumbImage.setImageBitmap(BitmapFactory.decodeFile(fileOnDisk.getAbsolutePath()));
                            }
                            recognizedText.setText("OCR failed. Please type your notes.");
                        });
                    });
        } catch (Exception e) {
            android.util.Log.e("NotesScan", "Error processing image", e);
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void saveNote() {
        String text = recognizedText.getText() != null ? recognizedText.getText().toString() : "";
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            Toast.makeText(this, "You must be signed in", Toast.LENGTH_SHORT).show();
            return;
        }

        HashMap<String, Object> payload = new HashMap<>();
        payload.put("text", text);
        payload.put("createdAt", new Date());
        payload.put("sourceCourse", "");
        payload.put("linkedCourseId", "");
        payload.put("imagePath", currentImagePath);

        FirebaseFirestore.getInstance().collection("users").document(uid).collection("notes")
                .add(payload)
                .addOnSuccessListener(documentReference -> {
                    String noteId = documentReference.getId();
                    try {
                        Class<?> cls = Class.forName("com.example.studentpal.util.NoteVectorStore");
                        Object instance = cls.getMethod("getInstance", android.content.Context.class).invoke(null, this);
                        cls.getMethod("embedAndStore", String.class, String.class, String.class).invoke(instance, noteId, "", text);
                    } catch (Exception ignored) {}

                    Intent result = new Intent();
                    result.putExtra(EXTRA_NOTE_TEXT, text);
                    setResult(Activity.RESULT_OK, result);
                    Toast.makeText(this, "Note saved and indexed", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to save note", Toast.LENGTH_SHORT).show();
                });

        // Post to backend asynchronously with id token
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        FirebaseAuth.getInstance().getCurrentUser().getIdToken(false).addOnSuccessListener(getIdTokenResult -> {
            String idToken = getIdTokenResult.getToken();
            if (idToken == null) return;

            okhttp3.OkHttpClient client = new okhttp3.OkHttpClient();
            String backendUrl = "http://10.0.2.2:3000/api/v1/notes"; // adjust to your backend host
            okhttp3.MediaType JSON = okhttp3.MediaType.get("application/json; charset=utf-8");
                String bodyJson = "{\"text\": " + org.json.JSONObject.quote(text)
                        + ", \"linkedCourseId\": \"\""
                    + ", \"imagePath\": " + org.json.JSONObject.quote(currentImagePath)
                    + ", \"imageUrl\": \"\" }";
            okhttp3.RequestBody body = okhttp3.RequestBody.create(bodyJson, JSON);
            okhttp3.Request request = new okhttp3.Request.Builder()
                    .url(backendUrl)
                    .post(body)
                    .addHeader("Authorization", "Bearer " + idToken)
                    .build();

            Executors.newSingleThreadExecutor().execute(() -> {
                try (okhttp3.Response response = client.newCall(request).execute()) {
                    // no-op: logged for debugging
                } catch (IOException e) {
                    // ignore
                }
            });
        });
    }

    private void askAi() {
        String text = recognizedText.getText() != null ? recognizedText.getText().toString() : "";
        String message = "Explain this: " + (text.length() > 150 ? text.substring(0, 150) : text);

        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("openTab", "inbox");
        intent.putExtra("prefillMessage", message);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
        finish();
    }
}
