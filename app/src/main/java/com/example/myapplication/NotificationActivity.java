package com.example.myapplication;

import android.app.DatePickerDialog;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.view.animation.LayoutAnimationController;
import android.widget.EditText;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class NotificationActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private EventAdapter notificationAdapter;
    private List<EventModel> allNotificationList; // To hold all loaded notifications
    private List<EventModel> displayedNotificationList; // To hold filtered notifications
    private DatabaseReference databaseReference;
    private ImageView backButton;
    private EditText searchBar;
    private ImageView calendarIcon;
    private ImageView resetButton; // Add this
    private Calendar selectedDateCalendar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification);

        backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(v -> onBackPressed());

        // Initialize Search Bar
        searchBar = findViewById(R.id.search_bar);
        searchBar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterNotifications(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Initialize Calendar Icon
        calendarIcon = findViewById(R.id.calendar_icon);
        calendarIcon.setOnClickListener(v -> showDatePickerDialog());

        // Initialize Reset Button
        resetButton = findViewById(R.id.reset_button);
        resetButton.setOnClickListener(v -> resetDateFilter()); // Add this listener

        recyclerView = findViewById(R.id.notification_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        allNotificationList = new ArrayList<>();
        displayedNotificationList = new ArrayList<>();
        notificationAdapter = new EventAdapter(this, displayedNotificationList, true, false);
        recyclerView.setAdapter(notificationAdapter);

        databaseReference = FirebaseDatabase.getInstance().getReference("events");

        // Initialize selected date
        selectedDateCalendar = null; // Initially no date selected

        loadEvents();
    }

    private void showDatePickerDialog() {
        Calendar now = Calendar.getInstance();
        int year = now.get(Calendar.YEAR);
        int month = now.get(Calendar.MONTH);
        int day = now.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dpd = new DatePickerDialog(this,
                (view, yearSelected, monthOfYear, dayOfMonth) -> {
                    selectedDateCalendar = Calendar.getInstance();
                    selectedDateCalendar.set(yearSelected, monthOfYear, dayOfMonth);
                    filterNotificationsByDate();
                },
                year,
                month,
                day);
        dpd.show();
    }

    private void filterNotificationsByDate() {
        displayedNotificationList.clear();
        if (selectedDateCalendar != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            String selectedDateStr = sdf.format(selectedDateCalendar.getTime());
            for (EventModel event : allNotificationList) {
                if (event.getDate().equals(selectedDateStr)) {
                    displayedNotificationList.add(event);
                }
            }
        } else {
            displayedNotificationList.addAll(allNotificationList);
        }
        notificationAdapter.notifyDataSetChanged();
        runLayoutAnimation(recyclerView);
    }

    private void filterNotifications(String searchText) {
        displayedNotificationList.clear();
        if (searchText.isEmpty()) {
            // If search is empty, show all notifications (or filtered by date)
            if (selectedDateCalendar != null) {
                filterNotificationsByDate();
            } else {
                displayedNotificationList.addAll(allNotificationList);
            }
        } else {
            String lowerCaseSearchText = searchText.toLowerCase();
            for (EventModel event : allNotificationList) {
                if (event.getTitle().toLowerCase().contains(lowerCaseSearchText)) {
                    if (selectedDateCalendar != null) {
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                        String selectedDateStr = sdf.format(selectedDateCalendar.getTime());
                        if (event.getDate().equals(selectedDateStr)) {
                            displayedNotificationList.add(event);
                        }
                    } else {
                        displayedNotificationList.add(event);
                    }
                }
            }
        }
        notificationAdapter.notifyDataSetChanged();
        runLayoutAnimation(recyclerView);
    }

    private void loadEvents() {
        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                allNotificationList.clear();
                for (DataSnapshot dateSnapshot : dataSnapshot.getChildren()) {
                    for (DataSnapshot eventSnapshot : dateSnapshot.getChildren()) {
                        EventModel event = eventSnapshot.getValue(EventModel.class);
                        if (event != null) {
                            event.setDate(dateSnapshot.getKey());
                            allNotificationList.add(event);
                        }
                    }
                }
                // Initial display
                displayedNotificationList.clear();
                displayedNotificationList.addAll(allNotificationList);
                notificationAdapter.notifyDataSetChanged();
                runLayoutAnimation(recyclerView);
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                // Handle error
            }
        });
    }

    private void runLayoutAnimation(RecyclerView recyclerView) {
        Context context = recyclerView.getContext();
        LayoutAnimationController controller =
                AnimationUtils.loadLayoutAnimation(context, R.anim.layout_animation_fall_down);

        recyclerView.setLayoutAnimation(controller);
        recyclerView.scheduleLayoutAnimation();
    }

    // New method to reset the date filter
    private void resetDateFilter() {
        selectedDateCalendar = null;
        filterNotifications(""); // Trigger a filter with empty text to show all (considering any search)
    }
}