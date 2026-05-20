# 07 - Système d'Avatar

## 👤 Vue d'ensemble

Le système d'avatar permet aux utilisateurs de personnaliser leur photo de profil avec :
- **Capture photo** via caméra frontale
- **Sélection galerie** avec photo picker
- **Crop circulaire** avec UCrop
- **Upload Firebase Storage** pour synchronisation cloud
- **Fallback initiales** si pas de photo

## 🏗️ Architecture

```
Profile_Fragment
       ↓
Camera FAB Click
       ↓
┌──────────────────────────────────┐
│  Bottom Sheet Options            │
│  - Take Photo                    │
│  - Choose from Gallery           │
│  - Remove Photo                  │
└──────────────────────────────────┘
       ↓
┌─────────────┬────────────────┐
│   Camera    │    Gallery     │
└─────────────┴────────────────┘
       ↓              ↓
ProfileCameraActivity  Photo Picker
       ↓              ↓
       └──────┬───────┘
              ↓
         UCrop (Circular)
              ↓
    ┌─────────────────────┐
    │  Save Local         │
    │  profile_photos/    │
    │  avatar.jpg         │
    └─────────────────────┘
              ↓
    ┌─────────────────────┐
    │  Upload Firebase    │
    │  Storage            │
    │  avatars/{uid}.jpg  │
    └─────────────────────┘
              ↓
    Display with Glide
```

## 📦 Dépendances

### build.gradle (app)

```gradle
dependencies {
    // UCrop pour crop d'image
    implementation 'com.github.yalantis:ucrop:2.2.8'
    
    // Glide pour chargement d'images
    implementation 'com.github.bumptech.glide:glide:4.16.0'
    annotationProcessor 'com.github.bumptech.glide:compiler:4.16.0'
    
    // Firebase Storage
    implementation 'com.google.firebase:firebase-storage:20.3.0'
    
    // CameraX
    implementation 'androidx.camera:camera-core:1.3.0'
    implementation 'androidx.camera:camera-camera2:1.3.0'
    implementation 'androidx.camera:camera-lifecycle:1.3.0'
    implementation 'androidx.camera:camera-view:1.3.0'
    
    // Material Components
    implementation 'com.google.android.material:material:1.11.0'
}
```

## 📱 Profile_Fragment - Gestion Avatar

### Initialisation

```java
public class Profile_Fragment extends Fragment {
    private static final String PREFS_NAME = "StudentPalPrefs";
    private static final String PROFILE_PHOTO_PATH = "profile_photo_path";
    private static final String PREF_REMOTE_AVATAR_URL = "profile_avatar_remote_url";
    private static final int PERMISSION_REQUEST_CODE = 100;
    
    private ShapeableImageView profileAvatar;
    private FloatingActionButton profileCameraFab;
    private SharedPreferences sharedPreferences;
    private FirebaseAuth firebaseAuth;
    
    private ActivityResultLauncher<PickVisualMediaRequest> pickVisualLauncher;
    private ActivityResultLauncher<Intent> uCropLauncher;
    private ActivityResultLauncher<Intent> profileCameraLauncher;
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        firebaseAuth = FirebaseAuth.getInstance();
        sharedPreferences = requireActivity().getSharedPreferences(
            PREFS_NAME, 
            requireActivity().MODE_PRIVATE
        );
        
        setupActivityResultLaunchers();
    }
    
    private void setupActivityResultLaunchers() {
        // Gallery picker
        pickVisualLauncher = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(),
            uri -> {
                if (uri != null) {
                    startAvatarCrop(uri);
                }
            }
        );
        
        // UCrop result
        uCropLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (!isAdded()) return;
                if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null) {
                    return;
                }
                Uri output = UCrop.getOutput(result.getData());
                if (output != null) {
                    onAvatarCropped(output);
                }
            }
        );
        
        // Camera result
        profileCameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (!isAdded()) return;
                if (result.getResultCode() != Activity.RESULT_OK) {
                    return;
                }
                Intent data = result.getData();
                if (data == null) {
                    Toast.makeText(requireContext(), 
                        "No image captured", 
                        Toast.LENGTH_SHORT).show();
                    return;
                }
                Uri uri = data.getData();
                if (uri == null) {
                    try {
                        String extra = data.getStringExtra(
                            ProfileCameraActivity.EXTRA_OUTPUT_URI
                        );
                        if (extra != null && !extra.isEmpty()) {
                            uri = Uri.parse(extra);
                        }
                    } catch (Exception e) {
                        Toast.makeText(requireContext(), 
                            "Failed to get image: " + e.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
                if (uri != null) {
                    startAvatarCrop(uri);
                } else {
                    Toast.makeText(requireContext(), 
                        "Failed to capture image", 
                        Toast.LENGTH_SHORT).show();
                }
            }
        );
    }
}
```

### Bottom Sheet Options

```java
private void showPhotoPickerBottomSheet() {
    BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(requireContext());
    View bottomSheetView = LayoutInflater.from(requireContext())
        .inflate(R.layout.bottom_sheet_photo_picker, null);
    bottomSheetDialog.setContentView(bottomSheetView);
    
    // Take Photo
    bottomSheetView.findViewById(R.id.takePhotoOption).setOnClickListener(v -> {
        bottomSheetDialog.dismiss();
        requestCameraPermissionForProfile();
    });
    
    // Choose from Gallery
    bottomSheetView.findViewById(R.id.chooseFromGalleryOption).setOnClickListener(v -> {
        bottomSheetDialog.dismiss();
        pickVisualLauncher.launch(
            new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()
        );
    });
    
    // Remove Photo
    bottomSheetView.findViewById(R.id.removePhotoOption).setOnClickListener(v -> {
        bottomSheetDialog.dismiss();
        removeProfilePhoto();
    });
    
    bottomSheetDialog.show();
}
```

### Gestion des Permissions

```java
private void requestCameraPermissionForProfile() {
    if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED) {
        launchProfileCamera();
    } else {
        if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            showCameraPermissionRationale();
        } else {
            requestPermissions(
                new String[]{Manifest.permission.CAMERA}, 
                PERMISSION_REQUEST_CODE
            );
        }
    }
}

private void showCameraPermissionRationale() {
    new AlertDialog.Builder(requireContext())
        .setTitle("Camera Permission")
        .setMessage("We need camera access to take profile photos. Please grant the permission.")
        .setPositiveButton("Allow", (dialog, which) ->
            requestPermissions(
                new String[]{Manifest.permission.CAMERA}, 
                PERMISSION_REQUEST_CODE
            )
        )
        .setNegativeButton("Deny", (dialog, which) -> {
            dialog.dismiss();
            Toast.makeText(requireContext(), 
                "Permission denied", 
                Toast.LENGTH_SHORT).show();
        })
        .show();
}

@Override
public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                       @NonNull int[] grantResults) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    if (requestCode == PERMISSION_REQUEST_CODE) {
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            launchProfileCamera();
        } else {
            Toast.makeText(requireContext(), 
                "Camera permission denied", 
                Toast.LENGTH_SHORT).show();
        }
    }
}

private void launchProfileCamera() {
    profileCameraLauncher.launch(
        new Intent(requireContext(), ProfileCameraActivity.class)
    );
}
```

### UCrop - Crop Circulaire

```java
private void startAvatarCrop(Uri sourceUri) {
    try {
        File outFile = new File(requireContext().getCacheDir(), "avatar_ucrop_dest.jpg");
        if (outFile.exists()) {
            outFile.delete();
        }
        
        String authority = requireContext().getPackageName() + ".fileprovider";
        Uri destUri = FileProvider.getUriForFile(requireContext(), authority, outFile);
        
        UCrop.Options opts = new UCrop.Options();
        opts.setCompressionFormat(android.graphics.Bitmap.CompressFormat.JPEG);
        opts.setCompressionQuality(92);
        opts.setCircleDimmedLayer(true); // Crop circulaire
        opts.setShowCropFrame(false);
        opts.setToolbarColor(ContextCompat.getColor(requireContext(), R.color.home_card_bg));
        opts.setStatusBarColor(ContextCompat.getColor(requireContext(), R.color.colorPrimaryNew));
        opts.setActiveControlsWidgetColor(ContextCompat.getColor(requireContext(), R.color.colorPrimaryNew));
        
        Intent uIntent = UCrop.of(sourceUri, destUri)
            .withAspectRatio(1f, 1f) // Ratio 1:1
            .withMaxResultSize(800, 800)
            .withOptions(opts)
            .getIntent(requireContext());
        
        uIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        uCropLauncher.launch(uIntent);
        
    } catch (Exception e) {
        Toast.makeText(requireContext(),
            e.getMessage() != null ? e.getMessage() : "Could not open crop",
            Toast.LENGTH_SHORT).show();
    }
}
```

### Sauvegarde Locale et Upload

```java
private void onAvatarCropped(Uri croppedUri) {
    try {
        // Créer le dossier local
        File dir = new File(requireContext().getFilesDir(), "profile_photos");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        
        // Copier le fichier croppé
        File out = new File(dir, "avatar.jpg");
        IoUtils.copyUriToFile(requireContext(), croppedUri, out);
        
        // Sauvegarder le chemin local
        String abs = out.getAbsolutePath();
        sharedPreferences.edit().putString(PROFILE_PHOTO_PATH, abs).apply();
        
        // Afficher l'avatar
        loadPhotoIntoAvatar(Uri.fromFile(out));
        
        // Upload vers Firebase Storage
        uploadAvatarToFirebase(out);
        
        Toast.makeText(requireContext(), 
            "Profile photo updated", 
            Toast.LENGTH_SHORT).show();
        
    } catch (Exception e) {
        Toast.makeText(requireContext(),
            e.getMessage() != null ? e.getMessage() : "Could not save photo",
            Toast.LENGTH_SHORT).show();
    }
}

private void uploadAvatarToFirebase(File file) {
    FirebaseUser user = firebaseAuth.getCurrentUser();
    if (user == null) return;
    
    Uri localUri = Uri.fromFile(file);
    StorageReference ref = FirebaseStorage.getInstance().getReference()
        .child("avatars")
        .child(user.getUid() + ".jpg");
    
    ref.putFile(localUri)
        .addOnSuccessListener(taskSnapshot -> {
            // Récupérer l'URL de téléchargement
            ref.getDownloadUrl()
                .addOnSuccessListener(downloadUri -> {
                    // Sauvegarder l'URL distante
                    sharedPreferences.edit()
                        .putString(PREF_REMOTE_AVATAR_URL, downloadUri.toString())
                        .apply();
                    Log.d("Avatar", "Uploaded to Firebase: " + downloadUri);
                })
                .addOnFailureListener(e -> {
                    Log.e("Avatar", "Failed to get download URL", e);
                });
        })
        .addOnFailureListener(e -> {
            Log.e("Avatar", "Failed to upload avatar", e);
        });
}
```

### Chargement de l'Avatar

```java
private void loadProfilePhoto() {
    // 1. Essayer le chemin local
    String path = sharedPreferences.getString(PROFILE_PHOTO_PATH, null);
    if (path != null && !path.isEmpty()) {
        File f = new File(path);
        if (f.exists()) {
            Glide.with(this)
                .load(f)
                .transform(new CircleCrop())
                .into(profileAvatar);
            return;
        }
        
        // Essayer comme URI
        try {
            Uri u = Uri.parse(path);
            Glide.with(this)
                .load(u)
                .transform(new CircleCrop())
                .into(profileAvatar);
            return;
        } catch (Exception ignored) {}
    }
    
    // 2. Essayer l'URL distante sauvegardée
    String remote = sharedPreferences.getString(PREF_REMOTE_AVATAR_URL, null);
    if (remote != null && !remote.isEmpty()) {
        Glide.with(this)
            .load(remote)
            .transform(new CircleCrop())
            .into(profileAvatar);
        return;
    }
    
    // 3. Essayer de télécharger depuis Firebase Storage
    FirebaseUser u = firebaseAuth.getCurrentUser();
    if (u != null) {
        FirebaseStorage.getInstance().getReference()
            .child("avatars")
            .child(u.getUid() + ".jpg")
            .getDownloadUrl()
            .addOnSuccessListener(uri -> {
                if (!isAdded()) return;
                Glide.with(Profile_Fragment.this)
                    .load(uri)
                    .transform(new CircleCrop())
                    .into(profileAvatar);
                
                // Sauvegarder l'URL pour la prochaine fois
                sharedPreferences.edit()
                    .putString(PREF_REMOTE_AVATAR_URL, uri.toString())
                    .apply();
            })
            .addOnFailureListener(e -> {
                // 4. Fallback vers initiales
                loadAvatarInitials();
            });
        return;
    }
    
    // 4. Fallback vers initiales
    loadAvatarInitials();
}

private void loadPhotoIntoAvatar(Uri photoUri) {
    Glide.with(this)
        .load(photoUri)
        .transform(new CircleCrop())
        .placeholder(R.drawable.ic_person)
        .error(R.drawable.ic_person)
        .into(profileAvatar);
}
```

### Avatar avec Initiales (Fallback)

```java
private void loadAvatarInitials() {
    FirebaseUser user = firebaseAuth.getCurrentUser();
    if (user != null && user.getEmail() != null && !user.getEmail().isEmpty()) {
        String initial = user.getEmail().substring(0, 1).toUpperCase(Locale.US);
        profileAvatar.setImageDrawable(new InitialAvatarDrawable(initial, 120));
    } else {
        profileAvatar.setImageDrawable(new InitialAvatarDrawable("?", 120));
    }
}
```

### Suppression de l'Avatar

```java
private void removeProfilePhoto() {
    new AlertDialog.Builder(requireContext())
        .setTitle("Remove Photo")
        .setMessage("Are you sure you want to remove your profile photo?")
        .setPositiveButton("Remove", (dialog, which) -> {
            // Supprimer les préférences
            sharedPreferences.edit()
                .remove(PROFILE_PHOTO_PATH)
                .remove(PREF_REMOTE_AVATAR_URL)
                .apply();
            
            // Supprimer de Firebase Storage
            FirebaseUser user = firebaseAuth.getCurrentUser();
            if (user != null) {
                FirebaseStorage.getInstance().getReference()
                    .child("avatars")
                    .child(user.getUid() + ".jpg")
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        Log.d("Avatar", "Deleted from Firebase");
                    })
                    .addOnFailureListener(e -> {
                        Log.e("Avatar", "Failed to delete from Firebase", e);
                    });
            }
            
            // Supprimer le fichier local
            File f = new File(requireContext().getFilesDir(), "profile_photos/avatar.jpg");
            if (f.exists()) {
                f.delete();
            }
            
            // Afficher les initiales
            loadAvatarInitials();
            
            Toast.makeText(requireContext(), 
                "Profile photo removed", 
                Toast.LENGTH_SHORT).show();
        })
        .setNegativeButton("Cancel", null)
        .show();
}
```

## 📷 ProfileCameraActivity

```java
public class ProfileCameraActivity extends AppCompatActivity {
    public static final String EXTRA_OUTPUT_URI = "extra_output_uri";
    private static final int REQ_PERM = 4401;
    
    private PreviewView previewView;
    private ImageCapture imageCapture;
    private Uri outputUri;
    
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera_capture);
        
        MaterialToolbar toolbar = findViewById(R.id.cameraToolbar);
        toolbar.setTitle(R.string.take_photo);
        toolbar.setNavigationOnClickListener(v -> finish());
        
        previewView = findViewById(R.id.cameraPreview);
        findViewById(R.id.btnCapture).setOnClickListener(v -> takePhoto());
        
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this, 
                new String[]{Manifest.permission.CAMERA}, 
                REQ_PERM
            );
        } else {
            startCamera();
        }
    }
    
    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = 
            ProcessCameraProvider.getInstance(this);
        
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();
                androidx.camera.core.Preview preview = 
                    new androidx.camera.core.Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());
                
                imageCapture = new ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build();
                
                provider.unbindAll();
                provider.bindToLifecycle(
                    this, 
                    CameraSelector.DEFAULT_FRONT_CAMERA, // Caméra frontale
                    preview, 
                    imageCapture
                );
            } catch (ExecutionException | InterruptedException e) {
                Toast.makeText(this, 
                    "Camera initialization failed", 
                    Toast.LENGTH_SHORT).show();
                finish();
            }
        }, ContextCompat.getMainExecutor(this));
    }
    
    private void takePhoto() {
        if (imageCapture == null) {
            Toast.makeText(this, "Camera not ready", Toast.LENGTH_SHORT).show();
            return;
        }
        
        try {
            File out = new File(getCacheDir(), 
                "profile_capture_" + System.currentTimeMillis() + ".jpg");
            ImageCapture.OutputFileOptions opts = 
                new ImageCapture.OutputFileOptions.Builder(out).build();
            
            imageCapture.takePicture(opts, ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults results) {
                        try {
                            String authority = getPackageName() + ".fileprovider";
                            outputUri = FileProvider.getUriForFile(
                                ProfileCameraActivity.this, 
                                authority, 
                                out
                            );
                            
                            Intent data = new Intent();
                            data.setData(outputUri);
                            data.putExtra(EXTRA_OUTPUT_URI, outputUri.toString());
                            data.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            setResult(RESULT_OK, data);
                            finish();
                        } catch (Exception e) {
                            Toast.makeText(ProfileCameraActivity.this,
                                "Failed to process image: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                            setResult(RESULT_CANCELED);
                            finish();
                        }
                    }
                    
                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        Toast.makeText(ProfileCameraActivity.this,
                            exception.getMessage() != null 
                                ? exception.getMessage() 
                                : "Capture failed",
                            Toast.LENGTH_SHORT).show();
                        setResult(RESULT_CANCELED);
                        finish();
                    }
                });
        } catch (Exception e) {
            Toast.makeText(this, 
                "Failed to take photo: " + e.getMessage(), 
                Toast.LENGTH_SHORT).show();
        }
    }
}
```

## 🎨 InitialAvatarDrawable

```java
public class InitialAvatarDrawable extends Drawable {
    private final String initial;
    private final Paint textPaint;
    private final Paint backgroundPaint;
    private final int size;
    
    public InitialAvatarDrawable(String initial, int sizeDp) {
        this.initial = initial;
        this.size = sizeDp;
        
        backgroundPaint = new Paint();
        backgroundPaint.setColor(Color.parseColor("#6200EE"));
        backgroundPaint.setStyle(Paint.Style.FILL);
        backgroundPaint.setAntiAlias(true);
        
        textPaint = new Paint();
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(sizeDp * 0.5f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setAntiAlias(true);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
    }
    
    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect bounds = getBounds();
        float centerX = bounds.exactCenterX();
        float centerY = bounds.exactCenterY();
        float radius = Math.min(bounds.width(), bounds.height()) / 2f;
        
        // Dessiner le cercle de fond
        canvas.drawCircle(centerX, centerY, radius, backgroundPaint);
        
        // Dessiner l'initiale
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textY = centerY - (fm.ascent + fm.descent) / 2;
        canvas.drawText(initial, centerX, textY, textPaint);
    }
    
    @Override
    public void setAlpha(int alpha) {
        textPaint.setAlpha(alpha);
        backgroundPaint.setAlpha(alpha);
    }
    
    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        textPaint.setColorFilter(colorFilter);
        backgroundPaint.setColorFilter(colorFilter);
    }
    
    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
```

---

**Prochaine section** : [Cartes et Géolocalisation](./08-maps-location.md)
