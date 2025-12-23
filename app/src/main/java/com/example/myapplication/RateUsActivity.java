package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class RateUsActivity extends AppCompatActivity {

    private ImageView backButton;
    private RatingBar ratingBar;
    private EditText feedbackEditText;
    private Button submitButton;
    private DatabaseReference ratingsReference;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rate_us);

        backButton = findViewById(R.id.backButton);
        ratingBar = findViewById(R.id.ratingBar);
        feedbackEditText = findViewById(R.id.feedbackEditText);
        submitButton = findViewById(R.id.submitButton);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        userId = user.getUid();
        ratingsReference = FirebaseDatabase.getInstance().getReference("ratings").child(userId);

        backButton.setOnClickListener(v -> navigateToProfile());

        submitButton.setOnClickListener(v -> {
            if (ratingBar.getRating() > 0) { // Check if a rating has been given
                submitRating();
            } else {
                Toast.makeText(this, "Please provide a rating.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void submitRating() {
        float rating = ratingBar.getRating();
        String feedback = feedbackEditText.getText().toString();

        RatingData ratingData = new RatingData(rating, feedback);

        String ratingId = ratingsReference.push().getKey();

        ratingsReference.child(ratingId).setValue(ratingData)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Thank You For Your Feedback", Toast.LENGTH_SHORT).show();
                    navigateToProfile();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to submit rating.", Toast.LENGTH_SHORT).show();
                });
    }

    private void navigateToProfile() {
        Intent intent = new Intent(RateUsActivity.this, HomeActivity.class);
        intent.putExtra("loadProfileFragment", true);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    public static class RatingData {
        public float rating;
        public String feedback;

        public RatingData() {
        }

        public RatingData(float rating, String feedback) {
            this.rating = rating;
            this.feedback = feedback;
        }
    }
}