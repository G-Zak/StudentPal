# 06 - Caméra et Reconnaissance Vocale

## 📸 Système de Scan OCR

Le système de scan utilise **ML Kit Text Recognition** de Google pour extraire du texte à partir d'images capturées ou sélectionnées.

## 🏗️ Architecture OCR

```
ScanNoteActivity
       ↓
┌──────────────────────────────┐
│  Camera Capture / Gallery    │
└──────────────────────────────┘
       ↓
   Image URI
       ↓
┌──────────────────────────────┐
│  ML Kit Text Recognition     │
│  (InputImage + TextRecognizer)│
└──────────────────────────────┘
       ↓
   Extracted Text
       ↓
┌──────────────────────────────┐
│  Display in EditText         │
│  User can edit               │
└──────────────────────────────┘
       ↓
   Save to Firestore
```

## 📦 Dépendances ML Kit

### build.gradle (app)

```gradle
dependencies {
    // ML Kit Text Recognition
    implementation 'com.google.mlkit:text-recognition:16.0.0'
    
    // CameraX pour capture
    implementation 'androidx.camera:camera-core:1.3.0'
    implementation 'androidx.camera:camera-camera2:1.3.0'
    implementation 'androidx.camera:camera-lifecycle:1.3.0'
    implementation 'androidx.camera:camera-view:1.3.0'
    
    // Image loading
    implementation 'com.github.bumptech.glide:glide:4.16.0'
}
```

## 📱 ScanNoteActivity

### ScanNoteActivity.java

```java
public class ScanNoteActivity extends AppCompatActivity {
    private static final String TAG = "ScanNote";
    private static final int CAMERA_PERMISSION_CODE = 100;
    
    private ImageView scannedImageView;
    private EditText titleEditText;
    private EditText contentEditText;
    private MaterialButton scanButton;
    private MaterialButton saveButton;
    private ProgressBar progressBar;
    
    private ActivityResultLauncher<Intent> cameraLauncher;
    private ActivityResultLauncher<PickVisualMediaRequest> galleryLauncher;
    private Uri currentImageUri;
    
    private TextRecognizer textRecognizer;
    private FirestoreNotesRepository notesRepository;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan_note);
        
        initViews();
        initMLKit();
        initRepository();
        setupActivityResultLaunchers();
        setupListeners();
    }
    
    private void initViews() {
        scannedImageView = findViewById(R.id.scannedImageView);
        titleEditText = findViewById(R.id.titleEditText);
        contentEditText = findViewById(R.id.contentEditText);
        scanButton = findViewById(R.id.scanButton);
        saveButton = findViewById(R.id.saveButton);
        progressBar = findViewById(R.id.progressBar);
        
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
    }
    
    private void initMLKit() {
        textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    }
    
    private void initRepository() {
        notesRepository = new FirestoreNotesRepository(
            FirebaseFirestore.getInstance(),
            FirebaseAuth.getInstance()
        );
    }
    
    private void setupActivityResultLaunchers() {
        // Camera launcher
        cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    if (imageUri != null) {
                        currentImageUri = imageUri;
                        displayImage(imageUri);
                        runTextRecognition(imageUri);
                    }
                }
            }
        );
        
        // Gallery launcher
        galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(),
            uri -> {
                if (uri != null) {
                    currentImageUri = uri;
                    displayImage(uri);
                    runTextRecognition(uri);
                }
            }
        );
    }
    
    private void setupListeners() {
        scanButton.setOnClickListener(v -> showImageSourceDialog());
        saveButton.setOnClickListener(v -> saveNote());
    }
    
    private void showImageSourceDialog() {
        BottomSheetDialog bottomSheet = new BottomSheetDialog(this);
        View sheetView = LayoutInflater.from(this)
            .inflate(R.layout.bottom_sheet_image_source, null);
        
        sheetView.findViewById(R.id.optionCamera).setOnClickListener(v -> {
            bottomSheet.dismiss();
            checkCameraPermissionAndCapture();
        });
        
        sheetView.findViewById(R.id.optionGallery).setOnClickListener(v -> {
            bottomSheet.dismiss();
            openGallery();
        });
        
        bottomSheet.setContentView(sheetView);
        bottomSheet.show();
    }
    
    private void checkCameraPermissionAndCapture() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.CAMERA},
                CAMERA_PERMISSION_CODE);
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                          @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    private void openCamera() {
        Intent intent = new Intent(this, CameraCaptureActivity.class);
        cameraLauncher.launch(intent);
    }
    
    private void openGallery() {
        galleryLauncher.launch(
            new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()
        );
    }
    
    private void displayImage(Uri imageUri) {
        Glide.with(this)
            .load(imageUri)
            .centerCrop()
            .into(scannedImageView);
        
        scannedImageView.setVisibility(View.VISIBLE);
    }
    
    private void runTextRecognition(Uri imageUri) {
        Log.d(TAG, "Starting text recognition");
        showProgress(true);
        
        try {
            InputImage image = InputImage.fromFilePath(this, imageUri);
            
            textRecognizer.process(image)
                .addOnSuccessListener(visionText -> {
                    Log.d(TAG, "Text recognition successful");
                    String recognizedText = visionText.getText();
                    
                    if (recognizedText == null || recognizedText.trim().isEmpty()) {
                        Toast.makeText(this, 
                            "No text found in image", 
                            Toast.LENGTH_SHORT).show();
                        Log.w(TAG, "No text detected");
                    } else {
                        contentEditText.setText(recognizedText);
                        contentEditText.setSelection(recognizedText.length());
                        Toast.makeText(this, 
                            "Text extracted successfully", 
                            Toast.LENGTH_SHORT).show();
                        Log.d(TAG, "Extracted " + recognizedText.length() + " characters");
                    }
                    
                    showProgress(false);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Text recognition failed", e);
                    Toast.makeText(this, 
                        "Failed to recognize text: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
                    showProgress(false);
                });
                
        } catch (IOException e) {
            Log.e(TAG, "Failed to load image", e);
            Toast.makeText(this, 
                "Failed to load image: " + e.getMessage(), 
                Toast.LENGTH_SHORT).show();
            showProgress(false);
        }
    }
    
    private void saveNote() {
        String title = titleEditText.getText().toString().trim();
        String content = contentEditText.getText().toString().trim();
        
        if (title.isEmpty()) {
            titleEditText.setError("Title is required");
            titleEditText.requestFocus();
            return;
        }
        
        if (content.isEmpty()) {
            Toast.makeText(this, "No content to save", Toast.LENGTH_SHORT).show();
            return;
        }
        
        showProgress(true);
        
        notesRepository.saveNote(title, content, "scan", 
            new FirestoreNotesRepository.SaveCallback() {
                @Override
                public void onSuccess(String noteId) {
                    showProgress(false);
                    Toast.makeText(ScanNoteActivity.this, 
                        "Note saved successfully", 
                        Toast.LENGTH_SHORT).show();
                    finish();
                }
                
                @Override
                public void onFailure(Exception e) {
                    showProgress(false);
                    Toast.makeText(ScanNoteActivity.this, 
                        "Failed to save note: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
                }
            });
    }
    
    private void showProgress(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        scanButton.setEnabled(!show);
        saveButton.setEnabled(!show);
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (textRecognizer != null) {
            textRecognizer.close();
        }
    }
}
```

## 🎤 Système de Notes Vocales

### VoiceNoteActivity.java

```java
public class VoiceNoteActivity extends AppCompatActivity {
    private static final String TAG = "VoiceNote";
    private static final int AUDIO_PERMISSION_CODE = 101;
    
    private EditText titleEditText;
    private EditText contentEditText;
    private FloatingActionButton recordButton;
    private MaterialButton saveButton;
    private TextView recordingStatusText;
    private ProgressBar progressBar;
    
    private SpeechRecognizer speechRecognizer;
    private Intent speechRecognizerIntent;
    private boolean isRecording = false;
    
    private FirestoreNotesRepository notesRepository;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voice_note);
        
        initViews();
        initRepository();
        initSpeechRecognizer();
        setupListeners();
    }
    
    private void initViews() {
        titleEditText = findViewById(R.id.titleEditText);
        contentEditText = findViewById(R.id.contentEditText);
        recordButton = findViewById(R.id.recordButton);
        saveButton = findViewById(R.id.saveButton);
        recordingStatusText = findViewById(R.id.recordingStatusText);
        progressBar = findViewById(R.id.progressBar);
        
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
    }
    
    private void initRepository() {
        notesRepository = new FirestoreNotesRepository(
            FirebaseFirestore.getInstance(),
            FirebaseAuth.getInstance()
        );
    }
    
    private void initSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, 
                "Speech recognition not available", 
                Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        
        speechRecognizerIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speechRecognizerIntent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        );
        speechRecognizerIntent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE,
            Locale.getDefault()
        );
        speechRecognizerIntent.putExtra(
            RecognizerIntent.EXTRA_PARTIAL_RESULTS,
            true
        );
        
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                Log.d(TAG, "Ready for speech");
                updateRecordingStatus("Listening...");
            }
            
            @Override
            public void onBeginningOfSpeech() {
                Log.d(TAG, "Speech started");
                updateRecordingStatus("Recording...");
            }
            
            @Override
            public void onRmsChanged(float rmsdB) {
                // Volume level changed
            }
            
            @Override
            public void onBufferReceived(byte[] buffer) {
                // Audio buffer received
            }
            
            @Override
            public void onEndOfSpeech() {
                Log.d(TAG, "Speech ended");
                updateRecordingStatus("Processing...");
            }
            
            @Override
            public void onError(int error) {
                String errorMessage = getErrorText(error);
                Log.e(TAG, "Speech recognition error: " + errorMessage);
                Toast.makeText(VoiceNoteActivity.this, 
                    "Error: " + errorMessage, 
                    Toast.LENGTH_SHORT).show();
                stopRecording();
            }
            
            @Override
            public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                );
                
                if (matches != null && !matches.isEmpty()) {
                    String recognizedText = matches.get(0);
                    appendToContent(recognizedText);
                    Log.d(TAG, "Recognized: " + recognizedText);
                }
                
                stopRecording();
            }
            
            @Override
            public void onPartialResults(Bundle partialResults) {
                ArrayList<String> matches = partialResults.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                );
                
                if (matches != null && !matches.isEmpty()) {
                    String partialText = matches.get(0);
                    updateRecordingStatus("Recognizing: " + partialText);
                }
            }
            
            @Override
            public void onEvent(int eventType, Bundle params) {
                // Event occurred
            }
        });
    }
    
    private void setupListeners() {
        recordButton.setOnClickListener(v -> {
            if (isRecording) {
                stopRecording();
            } else {
                checkAudioPermissionAndRecord();
            }
        });
        
        saveButton.setOnClickListener(v -> saveNote());
    }
    
    private void checkAudioPermissionAndRecord() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            startRecording();
        } else {
            ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.RECORD_AUDIO},
                AUDIO_PERMISSION_CODE);
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                          @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == AUDIO_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startRecording();
            } else {
                Toast.makeText(this, "Audio permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    private void startRecording() {
        isRecording = true;
        recordButton.setImageResource(R.drawable.ic_stop);
        recordButton.setBackgroundTintList(
            ColorStateList.valueOf(getColor(R.color.error))
        );
        recordingStatusText.setVisibility(View.VISIBLE);
        updateRecordingStatus("Starting...");
        
        speechRecognizer.startListening(speechRecognizerIntent);
        Log.d(TAG, "Recording started");
    }
    
    private void stopRecording() {
        isRecording = false;
        recordButton.setImageResource(R.drawable.ic_mic);
        recordButton.setBackgroundTintList(
            ColorStateList.valueOf(getColor(R.color.colorPrimaryNew))
        );
        recordingStatusText.setVisibility(View.GONE);
        
        speechRecognizer.stopListening();
        Log.d(TAG, "Recording stopped");
    }
    
    private void appendToContent(String text) {
        String currentContent = contentEditText.getText().toString();
        String newContent = currentContent.isEmpty() 
            ? text 
            : currentContent + " " + text;
        
        contentEditText.setText(newContent);
        contentEditText.setSelection(newContent.length());
    }
    
    private void updateRecordingStatus(String status) {
        recordingStatusText.setText(status);
    }
    
    private String getErrorText(int errorCode) {
        switch (errorCode) {
            case SpeechRecognizer.ERROR_AUDIO:
                return "Audio recording error";
            case SpeechRecognizer.ERROR_CLIENT:
                return "Client side error";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                return "Insufficient permissions";
            case SpeechRecognizer.ERROR_NETWORK:
                return "Network error";
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                return "Network timeout";
            case SpeechRecognizer.ERROR_NO_MATCH:
                return "No speech match";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                return "Recognition service busy";
            case SpeechRecognizer.ERROR_SERVER:
                return "Server error";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                return "No speech input";
            default:
                return "Unknown error";
        }
    }
    
    private void saveNote() {
        String title = titleEditText.getText().toString().trim();
        String content = contentEditText.getText().toString().trim();
        
        if (title.isEmpty()) {
            titleEditText.setError("Title is required");
            titleEditText.requestFocus();
            return;
        }
        
        if (content.isEmpty()) {
            Toast.makeText(this, "No content to save", Toast.LENGTH_SHORT).show();
            return;
        }
        
        progressBar.setVisibility(View.VISIBLE);
        
        notesRepository.saveNote(title, content, "voice", 
            new FirestoreNotesRepository.SaveCallback() {
                @Override
                public void onSuccess(String noteId) {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(VoiceNoteActivity.this, 
                        "Note saved successfully", 
                        Toast.LENGTH_SHORT).show();
                    finish();
                }
                
                @Override
                public void onFailure(Exception e) {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(VoiceNoteActivity.this, 
                        "Failed to save note: " + e.getMessage(), 
                        Toast.LENGTH_SHORT).show();
                }
            });
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
    }
}
```

## 📋 Permissions AndroidManifest.xml

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.RECORD_AUDIO" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />

<queries>
    <intent>
        <action android:name="android.speech.RecognitionService" />
    </intent>
</queries>
```

---

**Prochaine section** : [Système d'Avatar](./07-avatar-system.md)
