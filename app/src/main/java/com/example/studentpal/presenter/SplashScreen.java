package com.example.studentpal.presenter;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.airbnb.lottie.LottieAnimationView;
import com.example.studentpal.R;
import com.example.studentpal.presenter.activity.InterestSelectionActivity;
import com.example.studentpal.presenter.activity.MainActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashScreen extends AppCompatActivity {

    LottieAnimationView lottie;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash_screen);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        lottie = findViewById(R.id.lottie);
        lottie.animate().translationX(-2000).setDuration(2000).setStartDelay(2900);

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                checkUserSession();
            }
        }, 5000);
    }

    private void checkUserSession() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        
        if (currentUser != null) {
            // User is logged in, check if they finished onboarding (interests)
            SharedPreferences prefs = getSharedPreferences("StudentPalPrefs", MODE_PRIVATE);
            String interests = prefs.getString("user_interests", null);
            
            Intent intent;
            if (interests != null && !interests.isEmpty()) {
                // Already has interests, go to Home
                intent = new Intent(SplashScreen.this, MainActivity.class);
            } else {
                // Needs to select interests
                intent = new Intent(SplashScreen.this, InterestSelectionActivity.class);
            }
            startActivity(intent);
        } else {
            // No user logged in, go to Sign Up
            Intent intent = new Intent(SplashScreen.this, SignUpActivity.class);
            startActivity(intent);
        }
        finish();
    }
}
