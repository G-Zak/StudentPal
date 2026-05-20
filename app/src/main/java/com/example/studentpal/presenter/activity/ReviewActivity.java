package com.example.studentpal.presenter.activity;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.studentpal.R;
import com.example.studentpal.data.api.GeminiNotesHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ReviewActivity extends AppCompatActivity {

    public static final String EXTRA_RECOGNIZED_TEXT = "recognized_text";
    public static final String EXTRA_IMAGE_URI = "image_uri";

    private ImageView reviewPhoto;
    private View photoCard;
    private MaterialButton btnTogglePhoto;
    private TextInputEditText reviewNoteText;
    private TextInputEditText reviewSourceCourse;
    private boolean photoVisible = true;

    private Uri imageUri;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review_note);

        MaterialToolbar toolbar = findViewById(R.id.reviewToolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        reviewPhoto = findViewById(R.id.reviewPhoto);
        photoCard = findViewById(R.id.photoCard);
        btnTogglePhoto = findViewById(R.id.btnTogglePhoto);
        reviewNoteText = findViewById(R.id.reviewNoteText);
        reviewSourceCourse = findViewById(R.id.reviewSourceCourse);

        String text = getIntent().getStringExtra(EXTRA_RECOGNIZED_TEXT);
        reviewNoteText.setText(text != null ? text : "");

        String uriStr = getIntent().getStringExtra(EXTRA_IMAGE_URI);
        if (uriStr != null && !uriStr.isEmpty()) {
            imageUri = Uri.parse(uriStr);
            Glide.with(this).load(imageUri).into(reviewPhoto);
            DisplayMetrics dm = getResources().getDisplayMetrics();
            int h = Math.round(dm.heightPixels * 0.4f);
            reviewPhoto.getLayoutParams().height = h;
            reviewPhoto.requestLayout();
        } else {
            photoCard.setVisibility(View.GONE);
            btnTogglePhoto.setVisibility(View.GONE);
        }

        btnTogglePhoto.setOnClickListener(v -> {
            photoVisible = !photoVisible;
            photoCard.setVisibility(photoVisible ? View.VISIBLE : View.GONE);
            btnTogglePhoto.setText(photoVisible ? R.string.toggle_photo_hide : R.string.toggle_photo_show);
        });
        btnTogglePhoto.setText(R.string.toggle_photo_hide);

        findViewById(R.id.btnSaveNote).setOnClickListener(v -> saveNote());
        findViewById(R.id.btnCopy).setOnClickListener(v -> copyText());
        findViewById(R.id.btnAskAi).setOnClickListener(v -> askAi());
    }

    private void saveNote() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, R.string.login_to_add_courses, Toast.LENGTH_SHORT).show();
            return;
        }
        String body = reviewNoteText.getText() != null ? reviewNoteText.getText().toString().trim() : "";
        if (body.isEmpty()) {
            Toast.makeText(this, R.string.recognized_text_hint, Toast.LENGTH_SHORT).show();
            return;
        }
        String courseRaw = reviewSourceCourse.getText() != null
                ? reviewSourceCourse.getText().toString().trim() : "";
        final String course = courseRaw.isEmpty() ? getString(R.string.source_course_none) : courseRaw;

        String noteId = UUID.randomUUID().toString();
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Runnable writeFirestore = () -> {
            Map<String, Object> doc = new HashMap<>();
            doc.put("text", body);
            doc.put("createdAt", FieldValue.serverTimestamp());
            doc.put("sourceCourse", course);
            db.collection("users").document(user.getUid())
                    .collection("notes")
                    .document(noteId)
                    .set(doc)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, R.string.note_saved, Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> Toast.makeText(this,
                            e.getMessage() != null ? e.getMessage() : "Save failed",
                            Toast.LENGTH_LONG).show());
        };

        if (imageUri != null) {
            StorageReference ref = FirebaseStorage.getInstance().getReference()
                    .child("notes")
                    .child(user.getUid())
                    .child(noteId + ".jpg");
            ref.putFile(imageUri)
                    .addOnSuccessListener(taskSnapshot -> ref.getDownloadUrl()
                            .addOnSuccessListener(downloadUri -> {
                                Map<String, Object> doc = new HashMap<>();
                                doc.put("text", body);
                                doc.put("imageUrl", downloadUri.toString());
                                doc.put("createdAt", FieldValue.serverTimestamp());
                                doc.put("sourceCourse", course);
                                db.collection("users").document(user.getUid())
                                        .collection("notes")
                                        .document(noteId)
                                        .set(doc)
                                        .addOnSuccessListener(unused -> {
                                            Toast.makeText(this, R.string.note_saved, Toast.LENGTH_SHORT).show();
                                            finish();
                                        })
                                        .addOnFailureListener(e -> Toast.makeText(this,
                                                e.getMessage() != null ? e.getMessage() : "Save failed",
                                                Toast.LENGTH_LONG).show());
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this,
                                        e.getMessage() != null ? e.getMessage() : "Upload URL failed",
                                        Toast.LENGTH_LONG).show();
                                writeFirestore.run();
                            }))
                    .addOnFailureListener(e -> {
                        Toast.makeText(this,
                                e.getMessage() != null ? e.getMessage() : "Image upload failed",
                                Toast.LENGTH_LONG).show();
                        writeFirestore.run();
                    });
        } else {
            writeFirestore.run();
        }
    }

    private void copyText() {
        String body = reviewNoteText.getText() != null ? reviewNoteText.getText().toString() : "";
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("note", body));
            Toast.makeText(this, R.string.copy, Toast.LENGTH_SHORT).show();
        }
    }

    private void askAi() {
        String body = reviewNoteText.getText() != null ? reviewNoteText.getText().toString().trim() : "";
        if (body.isEmpty()) {
            Toast.makeText(this, R.string.recognized_text_hint, Toast.LENGTH_SHORT).show();
            return;
        }
        BottomSheetDialog wait = new BottomSheetDialog(this);
        TextView tv = new TextView(this);
        tv.setPadding(48, 48, 48, 48);
        tv.setText(R.string.ai_loading);
        wait.setContentView(tv);
        wait.setCancelable(false);
        wait.show();

        GeminiNotesHelper.summarizeStudentNotes(body, new GeminiNotesHelper.Callback() {
            @Override
            public void onSuccess(String resultText) {
                wait.dismiss();
                showAiBottomSheet(resultText);
            }

            @Override
            public void onError(String message) {
                wait.dismiss();
                Toast.makeText(ReviewActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showAiBottomSheet(String resultText) {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View v = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_ai_note_result, null);
        TextView content = v.findViewById(R.id.aiResultText);
        content.setText(resultText);
        v.findViewById(R.id.aiResultClose).setOnClickListener(x -> sheet.dismiss());
        sheet.setContentView(v);
        sheet.show();
    }
}
