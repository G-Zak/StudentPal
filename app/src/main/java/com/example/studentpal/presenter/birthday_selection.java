package com.example.studentpal.presenter;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.studentpal.R;

import java.util.Calendar;

public class birthday_selection extends AppCompatActivity {
    private DatePicker datePicker;
    private Button nextButton;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_birthday_selection);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        datePicker = findViewById(R.id.date_picker);
        nextButton = findViewById(R.id.btn_next_inArea);
        sharedPreferences = getSharedPreferences("StudentPalPrefs", MODE_PRIVATE);

        // Set default to 18 years ago
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.YEAR, -18);
        datePicker.updateDate(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));

        nextButton.setOnClickListener(v -> handleNextClick());
    }

    private void handleNextClick() {
        int day = datePicker.getDayOfMonth();
        int month = datePicker.getMonth() + 1; // Month is 0-indexed
        int year = datePicker.getYear();

        // Format as YYYY-MM-DD
        String birthDate = String.format("%04d-%02d-%02d", year, month, day);

        // Save to SharedPreferences
        sharedPreferences.edit()
                .putString("user_birthday", birthDate)
                .apply();

        // Navigate to City_Uni_selection (Step 2 of 3)
        Intent intent = new Intent(birthday_selection.this, City_Uni_selection.class);
        startActivity(intent);
        finish();
    }
}