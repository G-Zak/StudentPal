package com.example.studentpal.presenter.activity;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.studentpal.BuildConfig;
import com.example.studentpal.R;
import com.example.studentpal.data.api.NotesApiClient;
import com.example.studentpal.data.repository.FirestoreNotesRepository;
import com.example.studentpal.domain.model.CreateNoteRequest;
import com.example.studentpal.domain.model.NoteCreateResponse;
import com.google.android.gms.tasks.Continuation;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ScanNoteActivity — CameraX capture, ML Kit recognition, review, upload and create note.
 */
public class ScanNoteActivity extends AppCompatActivity {

	private PreviewView previewView;
	private ImageButton btnGallery, btnCapture, btnFlash, btnEditText;
	private TextView scanHint;
	private View bottomOverlay;

	private View reviewContainer;
	private ImageView reviewImage;
	private EditText recognizedEditText;
	private Button btnRetake, btnSaveNote;

	private ImageCapture imageCapture;
	private Uri savedImageUri;
	private File lastSavedFile;
	private boolean flashOn = false;

	private ScaleGestureDetector scaleDetector;
	private float scaleFactor = 1f;

	private final ActivityResultLauncher<String> cameraPermissionLauncher = registerForActivityResult(
			new ActivityResultContracts.RequestPermission(), granted -> {
				if (granted) startCamera(); else { Toast.makeText(this, R.string.camera_permission_denied, Toast.LENGTH_SHORT).show(); finish(); }
			});

	private final ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
			new ActivityResultContracts.GetContent(), uri -> {
				if (uri != null) {
					onImagePicked(uri);
				}
			});

	@Override
	protected void onCreate(@Nullable Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_scan_note);

		previewView = findViewById(R.id.previewView);
		scanHint = findViewById(R.id.scanHint);
		bottomOverlay = findViewById(R.id.bottomOverlay);
		btnGallery = findViewById(R.id.btnGallery);
		btnCapture = findViewById(R.id.btnCapture);
		btnFlash = findViewById(R.id.btnFlash);

		reviewContainer = findViewById(R.id.reviewContainer);
		reviewImage = findViewById(R.id.reviewImage);
		recognizedEditText = findViewById(R.id.recognizedEditText);
		btnRetake = findViewById(R.id.btnRetake);
		btnSaveNote = findViewById(R.id.btnSaveNote);
		btnEditText = findViewById(R.id.btnEditText);

		btnGallery.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
		btnCapture.setOnClickListener(v -> takePhoto());
		btnFlash.setOnClickListener(v -> toggleFlash());

		btnRetake.setOnClickListener(v -> { showCameraState(); });
		btnSaveNote.setOnClickListener(v -> saveNote());
		btnEditText.setOnClickListener(v -> recognizedEditText.requestFocus());

		scaleDetector = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
			@Override
			public boolean onScale(ScaleGestureDetector detector) {
				scaleFactor *= detector.getScaleFactor();
				scaleFactor = Math.max(0.5f, Math.min(scaleFactor, 5.0f));
				reviewImage.setScaleX(scaleFactor);
				reviewImage.setScaleY(scaleFactor);
				return true;
			}
		});

		// Dismiss hint after 3s
		scanHint.postDelayed(() -> scanHint.setVisibility(View.GONE), 3000);

		// Request camera permission and start
		if (checkSelfPermission(Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
			startCamera();
		} else {
			cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
		}
	}

	@Override
	public boolean dispatchTouchEvent(MotionEvent ev) {
		scaleDetector.onTouchEvent(ev);
		return super.dispatchTouchEvent(ev);
	}

	private void startCamera() {
		ProcessCameraProvider.getInstance(this).addListener(() -> {
			try {
				ProcessCameraProvider provider = ProcessCameraProvider.getInstance(this).get();
				androidx.camera.core.Preview preview = new androidx.camera.core.Preview.Builder().build();
				preview.setSurfaceProvider(previewView.getSurfaceProvider());

				imageCapture = new ImageCapture.Builder()
						.setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
						.build();

				provider.unbindAll();
				provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture);
			} catch (InterruptedException | ExecutionException e) {
				Toast.makeText(this, R.string.camera_permission_denied, Toast.LENGTH_SHORT).show();
				finish();
			}
		}, ContextCompat.getMainExecutor(this));
	}

	private void toggleFlash() {
		if (imageCapture == null) return;
		flashOn = !flashOn;
		imageCapture.setFlashMode(flashOn ? ImageCapture.FLASH_MODE_ON : ImageCapture.FLASH_MODE_OFF);
		btnFlash.setImageResource(flashOn ? android.R.drawable.button_onoff_indicator_on : android.R.drawable.button_onoff_indicator_off);
	}

	private void takePhoto() {
		if (imageCapture == null) return;
		File outDir = new File(getFilesDir(), "notes_photos");
		if (!outDir.exists()) outDir.mkdirs();
		File out = new File(outDir, "scanned_note_" + System.currentTimeMillis() + ".jpg");
		ImageCapture.OutputFileOptions opts = new ImageCapture.OutputFileOptions.Builder(out).build();
		imageCapture.takePicture(opts, ContextCompat.getMainExecutor(this), new ImageCapture.OnImageSavedCallback() {
			@Override
			public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
				Uri fileUri = FileProvider.getUriForFile(ScanNoteActivity.this, BuildConfig.APPLICATION_ID + ".fileprovider", out);
				lastSavedFile = out;
				savedImageUri = fileUri;
				showReviewState(out, fileUri);
				runTextRecognition(fileUri);
			}

			@Override
			public void onError(@NonNull ImageCaptureException exception) {
				Toast.makeText(ScanNoteActivity.this, exception.getMessage() != null ? exception.getMessage() : "Capture failed", Toast.LENGTH_SHORT).show();
			}
		});
	}

	private void onImagePicked(Uri uri) {
		// For picked images, keep the content Uri
		savedImageUri = uri;
		lastSavedFile = null;
		showReviewState(null, uri);
		runTextRecognition(uri);
	}

	private void showReviewState(File fileOnDisk, Uri uri) {
		previewView.setVisibility(View.GONE);
		bottomOverlay.setVisibility(View.GONE);
		reviewContainer.setVisibility(View.VISIBLE);
		if (fileOnDisk != null) reviewImage.setImageBitmap(BitmapFactory.decodeFile(fileOnDisk.getAbsolutePath()));
		else reviewImage.setImageURI(uri);
		// reset scale
		scaleFactor = 1f;
		reviewImage.setScaleX(scaleFactor);
		reviewImage.setScaleY(scaleFactor);
	}

	private void showCameraState() {
		reviewContainer.setVisibility(View.GONE);
		previewView.setVisibility(View.VISIBLE);
		bottomOverlay.setVisibility(View.VISIBLE);
		savedImageUri = null;
		lastSavedFile = null;
	}

	private void runTextRecognition(Uri fileUri) {
		if (fileUri == null) {
			Toast.makeText(this, "No image to process", Toast.LENGTH_SHORT).show();
			return;
		}
		try {
			InputImage image = InputImage.fromFilePath(this, fileUri);
			com.google.mlkit.vision.text.TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
			recognizer.process(image)
					.addOnSuccessListener(visionText -> {
						String text = visionText.getText();
						if (text == null || text.trim().isEmpty()) {
							text = "No text detected. You can type your notes below.";
						}
						String finalText = text;
						runOnUiThread(() -> {
							recognizedEditText.setText(finalText);
							recognizedEditText.setSelection(finalText.length());
							android.util.Log.d("ScanNote", "Text recognized: " + finalText.length() + " chars");
						});
					})
					.addOnFailureListener(e -> {
						android.util.Log.e("ScanNote", "Text recognition failed", e);
						runOnUiThread(() -> {
							recognizedEditText.setText("Text recognition failed. Please type your notes.");
							Toast.makeText(this, "OCR failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
						});
					});
		} catch (Exception e) {
			android.util.Log.e("ScanNote", "Error loading image", e);
			recognizedEditText.setText("Error loading image. Please try again.");
			Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
		}
	}

	private void saveNote() {
		String editedText = recognizedEditText.getText() != null ? recognizedEditText.getText().toString().trim() : "";
		String uid = FirebaseAuth.getInstance().getUid();
		if (uid == null) {
			Toast.makeText(this, "You must be signed in", Toast.LENGTH_SHORT).show();
			return;
		}

		if (savedImageUri == null) {
			Toast.makeText(this, "No image to upload", Toast.LENGTH_SHORT).show();
			return;
		}

		btnSaveNote.setEnabled(false);

		// Try image upload first; save note text regardless
		String filename = "notes/" + uid + "/" + System.currentTimeMillis() + ".jpg";
		StorageReference ref = FirebaseStorage.getInstance().getReference().child(filename);
		UploadTask uploadTask = ref.putFile(savedImageUri);
		Task<Uri> urlTask = uploadTask.continueWithTask((Continuation<UploadTask.TaskSnapshot, Task<Uri>>) task -> {
			if (!task.isSuccessful()) throw task.getException();
			return ref.getDownloadUrl();
		});

		urlTask.addOnCompleteListener(task -> {
			String imageUrl = null;
			if (task.isSuccessful() && task.getResult() != null) {
				imageUrl = task.getResult().toString();
			}
			saveNoteToFirestore(editedText, imageUrl);
		});
	}

	private void saveNoteToFirestore(String editedText, String imageUrl) {
		String dateStr = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
		String title = "Scanned note — " + dateStr;

		new FirestoreNotesRepository().saveNote(
				title, editedText, null, imageUrl, null, null,
				new FirestoreNotesRepository.SaveCallback() {
					@Override
					public void onSuccess(com.example.studentpal.domain.model.NoteModel note) {
						btnSaveNote.setEnabled(true);
						Toast.makeText(ScanNoteActivity.this, "Note saved", Toast.LENGTH_SHORT).show();
						setResult(Activity.RESULT_OK);
						finish();
					}

					@Override
					public void onError(String error) {
						btnSaveNote.setEnabled(true);
						Toast.makeText(ScanNoteActivity.this, "Failed to save: " + error, Toast.LENGTH_SHORT).show();
					}
				}
		);
	}

}
