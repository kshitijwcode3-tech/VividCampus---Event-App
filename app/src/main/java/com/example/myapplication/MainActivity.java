package com.example.myapplication;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.AnimatedVectorDrawable;
import android.os.Build.VERSION_CODES;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.myapplication.R;
import com.example.myapplication.SecondActivity;

public class MainActivity extends AppCompatActivity {

    Animation zoomIn, slideIn;
    private static final String PREFS_NAME = "UserPrefs";
    private static final String USER_TYPE_KEY = "userType";

    @RequiresApi(api = VERSION_CODES.LOLLIPOP)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        );

        getWindow().setStatusBarColor(Color.TRANSPARENT);

        zoomIn = AnimationUtils.loadAnimation(this, R.anim.zoom_in);
        slideIn = AnimationUtils.loadAnimation(this, R.anim.slide_in_bottom);

        ImageView logo = findViewById(R.id.logo);
        ImageView animVec = findViewById(R.id.animatedVector);
        TextView title = findViewById(R.id.title);

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                logo.setVisibility(View.VISIBLE);
                animVec.setVisibility(View.VISIBLE);
                title.setVisibility(View.VISIBLE);
                if (VERSION_CODES.LOLLIPOP <= android.os.Build.VERSION.SDK_INT) {
                    AnimatedVectorDrawable drawable = (AnimatedVectorDrawable) animVec.getDrawable();
                    drawable.start();
                }
                logo.startAnimation(zoomIn);
                title.startAnimation(slideIn);
            }
        }, 300);

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                checkLoginStatus(); // Call checkLoginStatus here
            }
        }, 2000);
    }

    private void checkLoginStatus() {
        SharedPreferences sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String userType = sharedPreferences.getString(USER_TYPE_KEY, null);

        Log.d("SharedPreferences", "User type retrieved: " + userType);

        if (userType != null) {
            Log.d("SharedPreferences", "User logged in, redirecting to HomeActivity");
            startActivity(new Intent(MainActivity.this, HomeActivity.class));
        } else {
            Log.d("SharedPreferences", "User not logged in, redirecting to SecondActivity");
            startActivity(new Intent(MainActivity.this, SecondActivity.class));
        }
        finish();
    }
}