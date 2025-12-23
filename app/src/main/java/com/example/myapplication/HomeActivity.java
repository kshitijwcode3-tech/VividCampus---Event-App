package com.example.myapplication;

import android.animation.AnimatorInflater;
import android.animation.AnimatorSet;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

public class HomeActivity extends AppCompatActivity {

    private Toolbar toolbar;
    private TextView toolbarTitle;
    private BottomNavigationView bottomNavigationView;
    private FragmentManager fragmentManager;
    private Fragment activeFragment;
    private HomeFragment homeFragment;
    private EventsFragment eventsFragment;
    private ProfileFragment profileFragment;
    private ImageView notificationIcon, historyIcon, menuIcon;
    private LinearLayout animationLayout;
    private LinearLayout circle1, circle2, circle3;
    private CoordinatorLayout coordinatorLayout;
    private DrawerLayout drawerLayout;
    private LinearLayout menuLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        toolbar = findViewById(R.id.top_toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayShowTitleEnabled(false);
        toolbarTitle = toolbar.findViewById(R.id.toolbar_title);

        bottomNavigationView = findViewById(R.id.bottom_navigation);
        fragmentManager = getSupportFragmentManager();
        notificationIcon = findViewById(R.id.ic_notification);
        historyIcon = findViewById(R.id.ic_history);
        menuIcon = findViewById(R.id.ic_menu);
        animationLayout = findViewById(R.id.animation_layout);
        circle1 = findViewById(R.id.circle1);
        circle2 = findViewById(R.id.circle2);
        circle3 = findViewById(R.id.circle3);
        coordinatorLayout = findViewById(R.id.coordinator_layout);
        drawerLayout = findViewById(R.id.drawer_layout);
        menuLayout = findViewById(R.id.menu_layout);

        notificationIcon.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, NotificationActivity.class)));
        historyIcon.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, HistoryActivity.class)));

        menuIcon.setOnClickListener(v -> drawerLayout.openDrawer(menuLayout));

        findViewById(R.id.menu_share).setOnClickListener(v -> {
            shareApp();
            drawerLayout.closeDrawer(menuLayout);
        });
        findViewById(R.id.menu_rate).setOnClickListener(v -> {
            rateUs();
            drawerLayout.closeDrawer(menuLayout);
        });
        findViewById(R.id.menu_report).setOnClickListener(v -> {
            reportIssue();
            drawerLayout.closeDrawer(menuLayout);
        });
        findViewById(R.id.menu_help).setOnClickListener(v -> {
            help();
            drawerLayout.closeDrawer(menuLayout);
        });
        findViewById(R.id.menu_about).setOnClickListener(v -> {
            aboutUs();
            drawerLayout.closeDrawer(menuLayout);
        });
        findViewById(R.id.menu_logout).setOnClickListener(v -> {
            logout();
            drawerLayout.closeDrawer(menuLayout);
        });

        homeFragment = new HomeFragment();
        eventsFragment = new EventsFragment();
        profileFragment = new ProfileFragment();

        if (getIntent().getBooleanExtra("showAnimation", false)) {
            startAnimationAndLoadHome();
        } else if (getIntent().getBooleanExtra("showEventsFragment", false)) {
            loadFragment(eventsFragment, "EVENTS", "\uD83D\uDCCB Events", R.id.nav_events);
        } else if (getIntent().getBooleanExtra("loadProfileFragment", false)) {
            loadFragment(profileFragment, "PROFILE", "\uD83D\uDC64 Profile", R.id.nav_profile);
        } else if (savedInstanceState == null) {
            loadFragment(homeFragment, "HOME", "\uD83C\uDFE0 Home", R.id.nav_home);
        }

        bottomNavigationView.setOnItemSelectedListener(item -> {
            String title = "";
            String emoji = "";
            Fragment selectedFragment = null;

            if (item.getItemId() == R.id.nav_home) {
                selectedFragment = homeFragment;
                title = "Home";
                emoji = "\uD83C\uDFE0";
            } else if (item.getItemId() == R.id.nav_events) {
                selectedFragment = eventsFragment;
                title = "Events";
                emoji = "\uD83D\uDCCB";
            } else if (item.getItemId() == R.id.nav_profile) {
                selectedFragment = profileFragment;
                title = "Profile";
                emoji = "\uD83D\uDC64";
            }

            toolbarTitle.setText(emoji + " " + title);
            if (selectedFragment != null && activeFragment != selectedFragment) {
                loadFragment(selectedFragment, null, emoji + " " + title, item.getItemId());
            }
            return true;
        });
    }

    private void loadFragment(Fragment fragment, String tag, String title, int navItemId) {
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        if (activeFragment != null) {
            transaction.hide(activeFragment);
        }
        if (!fragment.isAdded()) {
            transaction.add(R.id.frame_container, fragment, tag).commit();
        } else {
            transaction.show(fragment).commit();
        }
        activeFragment = fragment;
        toolbarTitle.setText(title);
        if (navItemId != 0) {
            bottomNavigationView.setSelectedItemId(navItemId);
        }
    }

    private void startAnimationAndLoadHome() {
        coordinatorLayout.setBackgroundColor(Color.parseColor("#e6e7f2"));
        animationLayout.setVisibility(View.VISIBLE);

        toolbar.setVisibility(View.GONE);
        bottomNavigationView.setVisibility(View.GONE);

        startAnimations();
    }

    private void startAnimations() {
        AnimatorSet rotateAnimation = (AnimatorSet) AnimatorInflater.loadAnimator(this, R.anim.flip_animation);
        rotateAnimation.setTarget(circle1);
        rotateAnimation.start();

        AnimatorSet outerAnimation = (AnimatorSet) AnimatorInflater.loadAnimator(this, R.anim.outer_circle_animation);
        outerAnimation.setTarget(circle2);
        outerAnimation.start();

        AnimatorSet outerAnimation2 = (AnimatorSet) AnimatorInflater.loadAnimator(this, R.anim.outer_circle_animation);
        outerAnimation2.setTarget(circle3);
        outerAnimation2.start();

        new Handler().postDelayed(this::loadHomeFragment, 1000);
    }

    private void loadHomeFragment() {
        animationLayout.setVisibility(View.GONE);
        loadFragment(homeFragment, "HOME", "\uD83C\uDFE0 Home", R.id.nav_home);

        toolbar.setVisibility(View.VISIBLE);
        bottomNavigationView.setVisibility(View.VISIBLE);

        findViewById(R.id.frame_container).animate().alpha(1.0f).setDuration(500).start();
        bottomNavigationView.animate().alpha(1.0f).setDuration(500).start();
        toolbar.animate().alpha(1.0f).setDuration(500).start();
        coordinatorLayout.setBackgroundColor(getResources().getColor(android.R.color.white));
    }

    private void shareApp() {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Download our app");
        shareIntent.putExtra(Intent.EXTRA_TEXT, "Check out this awesome app: https://play.google.com/store/apps/details?id=" + getPackageName());
        startActivity(Intent.createChooser(shareIntent, "Share via"));
    }

    private void rateUs() {
        Intent intent = new Intent(this, RateUsActivity.class);
        startActivity(intent);
    }

    private void reportIssue() {
        Intent intent = new Intent(this, ReportIssueActivity.class);
        startActivity(intent);
    }

    private void help() {
        Intent intent = new Intent(this, HelpActivity.class);
        startActivity(intent);
    }

    private void aboutUs() {
        Intent intent = new Intent(this, AboutUsActivity.class);
        startActivity(intent);
    }

    private void logout() {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();

        FirebaseAuth.getInstance().signOut();

        Toast.makeText(this, "Logged Out!", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, SecondActivity.class);
        startActivity(intent);
        finish();
    }
}