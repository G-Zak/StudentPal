package com.example.studentpal.presenter.activity;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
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

import com.example.studentpal.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.util.concurrent.ExecutionException;

/**
 * CameraX capture for profile photo; returns {@link Intent#setData(Uri)} on success.
 */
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
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQ_PERM);
        } else {
            startCamera();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERM) {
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
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA,
                        preview, imageCapture);
            } catch (ExecutionException | InterruptedException e) {
                Toast.makeText(this, R.string.camera_permission_denied, Toast.LENGTH_SHORT).show();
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
            File out = new File(getCacheDir(), "profile_capture_" + System.currentTimeMillis() + ".jpg");
            ImageCapture.OutputFileOptions opts = new ImageCapture.OutputFileOptions.Builder(out).build();
            imageCapture.takePicture(opts, ContextCompat.getMainExecutor(this),
                    new ImageCapture.OnImageSavedCallback() {
                        @Override
                        public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                            try {
                                String authority = getPackageName() + ".fileprovider";
                                outputUri = FileProvider.getUriForFile(ProfileCameraActivity.this, authority, out);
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
                                    exception.getMessage() != null ? exception.getMessage() : "Capture failed",
                                    Toast.LENGTH_SHORT).show();
                            setResult(RESULT_CANCELED);
                            finish();
                        }
                    });
        } catch (Exception e) {
            Toast.makeText(this, "Failed to take photo: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
