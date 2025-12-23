package com.example.myapplication;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class SelectVolunteersActivity extends AppCompatActivity implements StudentAdapter.OnStudentSelectedListener {

    private RecyclerView recyclerView;
    private StudentAdapter studentAdapter;
    private List<UserModel> studentList = new ArrayList<>();
    private DatabaseReference usersRef, eventsRef;
    private SearchView searchView;
    private TextView selectedCountTextView;
    private Toolbar topToolbar;
    private ImageView backButton;
    private TextView rightButton;
    private TextView wrongButton;
    private Handler handler = new Handler();
    private Runnable updateRunnable;
    private ActivityResultLauncher<String> requestPermissionLauncher;
    private boolean notificationPermissionGranted = false;

    private String eventDate, eventTitle, eventStartTime, eventEndTime, eventDescription, eventKey;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_select_volunteers);

        usersRef = FirebaseDatabase.getInstance().getReference("Users/Student");
        eventsRef = FirebaseDatabase.getInstance().getReference("events");

        Intent intent = getIntent();

        eventDate = intent.getStringExtra("date");
        eventTitle = intent.getStringExtra("title");
        eventStartTime = intent.getStringExtra("startTime");
        eventEndTime = intent.getStringExtra("endTime");
        eventDescription = intent.getStringExtra("description");
        eventKey = intent.getStringExtra("key");

        topToolbar = findViewById(R.id.top_toolbar);
        backButton = findViewById(R.id.backButton5);
        rightButton = findViewById(R.id.rightButton);
        wrongButton = findViewById(R.id.wrongButton);

        backButton.setOnClickListener(v -> {
            Intent backIntent = new Intent(SelectVolunteersActivity.this, EventForm.class);
            backIntent.putExtra("date", eventDate);
            backIntent.putExtra("title", eventTitle);
            backIntent.putExtra("startTime", eventStartTime);
            backIntent.putExtra("endTime", eventEndTime);
            backIntent.putExtra("description", eventDescription);
            backIntent.putExtra("key", eventKey);
            startActivity(backIntent);
            finish();
        });


        rightButton.setOnClickListener(v -> showConfirmationDialog());

        wrongButton.setOnClickListener(v -> resetPage());

        recyclerView = findViewById(R.id.recycler_view_students);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        searchView = findViewById(R.id.search_view);
        selectedCountTextView = findViewById(R.id.selected_count_text_view);

        studentAdapter = new StudentAdapter(studentList);
        studentAdapter.setOnStudentSelectedListener(this);
        recyclerView.setAdapter(studentAdapter);

        // Initialize notification permission
        initializeNotificationPermission();

        setSearchViewColors();
        loadStudentNames();
        setupSearch();
    }

    private void initializeNotificationPermission() {
        // Initialize the permission launcher
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    notificationPermissionGranted = isGranted;
                    if (!isGranted) {
                        Toast.makeText(this,
                                "Notification permission denied. You won't receive event notifications.",
                                Toast.LENGTH_LONG).show();
                    }
                });

        // Check notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionGranted = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;

            if (!notificationPermissionGranted) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        } else {
            // For Android 12 and below, permission is granted at install time
            notificationPermissionGranted = true;
        }
    }

    private void resetPage() {
        searchView.setQuery("", false);
        searchView.clearFocus();
        studentAdapter.clearSelection();
        selectedCountTextView.setText("\uD83D\uDCCC Selected Volunteers : 0");
        loadStudentNames();
    }

    private void showConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View customView = getLayoutInflater().inflate(R.layout.dialog_event_scheduling, null);
        builder.setView(customView);

        AlertDialog dialog = builder.create();
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.setCanceledOnTouchOutside(false);
        dialog.setCancelable(false);
        dialog.show();
        dialog.getWindow().setLayout(700, WindowManager.LayoutParams.WRAP_CONTENT);

        Animation zoomIn = AnimationUtils.loadAnimation(this, R.anim.zoom_in_animation);
        customView.startAnimation(zoomIn);

        TextView btnCancel = customView.findViewById(R.id.btnCancel);
        TextView btnConfirm = customView.findViewById(R.id.btnConfirm);

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnConfirm.setOnClickListener(v -> {
            saveEventAndVolunteers();
            dialog.dismiss();
            navigateToEventsFragment();
        });
    }

    private void saveEventAndVolunteers() {
        // Create a complete event object with all details
        EventModel event = new EventModel(eventTitle, eventStartTime, eventEndTime, eventDescription);
        event.setDate(eventDate);

        // Get and set selected volunteers
        List<UserModel> selectedStudents = studentAdapter.getSelectedStudents();
        List<String> selectedStudentNames = new ArrayList<>();
        List<String> selectedEnrollmentNumbers = new ArrayList<>();

        for (UserModel student : selectedStudents) {
            selectedStudentNames.add(student.getFirstName() + " " + student.getLastName());
            selectedEnrollmentNumbers.add(student.getEnrollmentNumber());
        }

        event.setVolunteerNames(selectedStudentNames);
        event.setEnrollmentNumbers(selectedEnrollmentNumbers);

        // Save or update the event in Firebase
        DatabaseReference eventRef = eventsRef.child(eventDate);
        if (eventKey != null && !eventKey.isEmpty()) {
            // Update existing event
            eventRef.child(eventKey).setValue(event)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(SelectVolunteersActivity.this, "Event updated successfully", Toast.LENGTH_SHORT).show();
                        // Send notification after successful save
                        if (notificationPermissionGranted) {
                            sendEventNotification(event);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(SelectVolunteersActivity.this, "Error updating event: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        } else {
            // Create new event
            eventRef.push().setValue(event)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(SelectVolunteersActivity.this, "Event saved successfully", Toast.LENGTH_SHORT).show();
                        // Send notification after successful save
                        if (notificationPermissionGranted) {
                            sendEventNotification(event);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(SelectVolunteersActivity.this, "Error saving event: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }

    private void sendEventNotification(EventModel event) {
        String channelId = "event_channel";
        String channelName = "Event Notifications";

        // Create notification channel for Android 8.0 and above
        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId,
                    channelName,
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Notifications for scheduled events");
            notificationManager.createNotificationChannel(channel);
        }

        // Create the notification content intent
        Intent intent = new Intent(this, NotificationActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        // Use appropriate flag based on Android version
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, flags);

        // Build the notification with only the event title
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("New Event: " + event.getTitle())
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        // Generate unique notification ID using the current timestamp
        int notificationId = (int) System.currentTimeMillis();
        notificationManager.notify(notificationId, builder.build());
    }

    private void navigateToEventsFragment() {
        Intent intent = new Intent(SelectVolunteersActivity.this, HomeActivity.class);
        intent.putExtra("showEventsFragment", true);
        startActivity(intent);
        finish();
    }

    private void setSearchViewColors() {
        try {
            Field searchField = SearchView.class.getDeclaredField("mSearchSrcTextView");
            searchField.setAccessible(true);
            EditText searchText = (EditText) searchField.get(searchView);

            searchText.setTextColor(Color.BLACK);
            searchText.setHintTextColor(Color.GRAY);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            e.printStackTrace();
        }
    }

    private void loadStudentNames() {
        usersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (updateRunnable != null) {
                    handler.removeCallbacks(updateRunnable);
                }

                updateRunnable = () -> {
                    studentList.clear();
                    for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                        UserModel student = snapshot.getValue(UserModel.class);
                        if (student != null) {
                            studentList.add(student);
                        }
                    }
                    Collections.sort(studentList, Comparator.comparing(UserModel::getEnrollmentNumber));
                    studentAdapter.updateList(studentList);
                    studentAdapter.notifyDataSetChanged();
                };

                handler.postDelayed(updateRunnable, 500);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(SelectVolunteersActivity.this, "Error fetching student names.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupSearch() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filter(query);
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filter(newText);
                return true;
            }
        });
    }

    private void filter(String text) {
        List<UserModel> filteredList = new ArrayList<>();
        for (UserModel student : studentList) {
            if (student.getFirstName().toLowerCase().contains(text.toLowerCase()) ||
                    student.getLastName().toLowerCase().contains(text.toLowerCase()) ||
                    student.getEnrollmentNumber().toLowerCase().contains(text.toLowerCase())) {
                filteredList.add(student);
            }
        }
        studentAdapter.updateList(filteredList);
    }

    @Override
    public void onStudentSelected(int selectedCount) {
        selectedCountTextView.setText("\uD83D\uDCCC Selected Volunteers : " + String.valueOf(selectedCount));
    }
}