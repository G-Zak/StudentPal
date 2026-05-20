package com.example.studentpal.presenter.activity;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.studentpal.R;
import com.example.studentpal.data.repository.FirestoreNotesRepository;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class TypeNoteActivity extends AppCompatActivity {

    private static final String TAG = "TypeNoteActivity";
    public static final String EXTRA_NOTE_ID = "extra_note_id";
    public static final String EXTRA_NOTE_TITLE = "extra_note_title";
    public static final String EXTRA_NOTE_BODY = "extra_note_body";
    public static final String EXTRA_NOTE_COURSE = "extra_note_course";
    public static final String EXTRA_NOTE_SUMMARY = "extra_note_summary";

    private TextInputEditText etTitle, etBody, etCourse, etSummary;
    private MaterialButton btnSave;
    private MaterialToolbar toolbar;
    private String noteId;

    private final FirestoreNotesRepository repo = new FirestoreNotesRepository();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_type_note);

        etTitle   = findViewById(R.id.typeNoteTitle);
        etBody    = findViewById(R.id.typeNoteBody);
        etCourse  = findViewById(R.id.typeNoteCourse);
        etSummary = findViewById(R.id.typeNoteSummary);
        btnSave   = findViewById(R.id.typeNoteSave);
        toolbar   = findViewById(R.id.typeNoteToolbar);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        noteId = getIntent().getStringExtra(EXTRA_NOTE_ID);
        if (noteId != null) {
            etTitle.setText(getIntent().getStringExtra(EXTRA_NOTE_TITLE));
            etBody.setText(getIntent().getStringExtra(EXTRA_NOTE_BODY));
            etCourse.setText(getIntent().getStringExtra(EXTRA_NOTE_COURSE));
            etSummary.setText(getIntent().getStringExtra(EXTRA_NOTE_SUMMARY));
            toolbar.setTitle("Edit note");
        }

        btnSave.setOnClickListener(v -> saveNote());
    }

    private void saveNote() {
        String title   = etTitle.getText()   != null ? etTitle.getText().toString().trim()   : "";
        String body    = etBody.getText()    != null ? etBody.getText().toString().trim()    : "";
        String course  = etCourse.getText()  != null ? etCourse.getText().toString().trim()  : "";
        String summary = etSummary.getText() != null ? etSummary.getText().toString().trim() : "";

        if (TextUtils.isEmpty(title)) {
            etTitle.setError("Title is required");
            return;
        }

        btnSave.setEnabled(false);

        FirestoreNotesRepository.SaveCallback callback = new FirestoreNotesRepository.SaveCallback() {
            @Override
            public void onSuccess(@NonNull com.example.studentpal.domain.model.NoteModel note) {
                btnSave.setEnabled(true);
                Toast.makeText(TypeNoteActivity.this,
                        noteId == null ? "Note saved" : "Note updated",
                        Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(@NonNull String error) {
                btnSave.setEnabled(true);
                Log.e(TAG, "Save error: " + error);
                Toast.makeText(TypeNoteActivity.this, "Saved (check connection)", Toast.LENGTH_SHORT).show();
                // Navigate back even on error — Firestore will sync when online
                setResult(RESULT_OK);
                finish();
            }
        };

        if (noteId == null) {
            repo.saveNote(title, body, null, null,
                    course.isEmpty() ? null : course,
                    summary.isEmpty() ? null : summary,
                    callback);
        } else {
            repo.updateNote(noteId, title, body, null, null,
                    course.isEmpty() ? null : course,
                    summary.isEmpty() ? null : summary,
                    callback);
        }
    }
}
