package com.example.studentpal.presenter;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentpal.R;

public class Add_Info extends AppCompatActivity {
    private EditText firstNameField;
    private EditText lastNameField;
    private EditText phoneField;
    private Button nextButton;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_info);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize fields
        firstNameField = findViewById(R.id.edit_text_name_field);
        lastNameField = findViewById(R.id.edit_text_lastname_field);
        phoneField = findViewById(R.id.edit_text_phoneNum);
        nextButton = findViewById(R.id.btn_next_inArea);
        sharedPreferences = getSharedPreferences("StudentPalPrefs", MODE_PRIVATE);

        // Set click listener for Next button
        nextButton.setOnClickListener(v -> handleNextClick());
    }

    private void handleNextClick() {
        String firstName = firstNameField.getText().toString().trim();
        String lastName = lastNameField.getText().toString().trim();
        String phone = phoneField.getText().toString().trim();

        // Validate inputs
        if (firstName.isEmpty() || lastName.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Save to SharedPreferences
        sharedPreferences.edit()
                .putString("user_first_name", firstName)
                .putString("user_last_name", lastName)
                .putString("user_phone", phone)
                .apply();

        // Navigate to birthday_selection
        Intent intent = new Intent(Add_Info.this, birthday_selection.class);
        startActivity(intent);
        finish();
    }
}