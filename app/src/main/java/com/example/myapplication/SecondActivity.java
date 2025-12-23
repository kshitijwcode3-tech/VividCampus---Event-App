package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;

public class SecondActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_second);

        // Check if the user is already logged in
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String userType = prefs.getString("userType", null);

        if (userType != null) {
            // User is logged in, go to HomeActivity
            Intent intent = new Intent(this, HomeActivity.class);
            startActivity(intent);
            finish(); // Close SecondActivity
        } else {
            // User is not logged in, show the teacher/student choice
            LinearLayout teacherDiv = findViewById(R.id.teacher_div);
            LinearLayout studentDiv = findViewById(R.id.student_div);

            // Load entry animations
            Animation slideInLeft = AnimationUtils.loadAnimation(this, R.anim.slide_in_left);
            Animation slideInRight = AnimationUtils.loadAnimation(this, R.anim.slide_in_right);

            // Apply animations when activity starts
            teacherDiv.startAnimation(slideInLeft);
            studentDiv.startAnimation(slideInRight);

            // Click Listeners for Navigation
            teacherDiv.setOnClickListener(v -> {
                Intent intent = new Intent(SecondActivity.this, SignInActivity.class);
                intent.putExtra("role", "Teacher");
                startActivity(intent);
            });

            studentDiv.setOnClickListener(v -> {
                Intent intent = new Intent(SecondActivity.this, SignInActivity.class);
                intent.putExtra("role", "Student");
                startActivity(intent);
            });
        }
    }
}