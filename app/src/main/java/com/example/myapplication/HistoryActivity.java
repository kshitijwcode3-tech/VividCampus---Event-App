package com.example.myapplication;

import android.app.DatePickerDialog;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.view.animation.LayoutAnimationController;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class HistoryActivity extends AppCompatActivity {

    private static final String TAG = "HistoryActivity";
    private RecyclerView historyRecyclerView;
    private EventAdapter historyAdapter;
    private List<EventModel> allHistoryEventList; // To hold all loaded events
    private List<EventModel> displayedHistoryEventList; // To hold filtered events
    private DatabaseReference eventsRef;
    private EditText searchBar;
    private ImageView calendarIcon;
    private ImageView resetButton; // Add this
    private Calendar selectedDateCalendar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        // Setup back button
        ImageView backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(v -> finish());

        // Initialize Search Bar
        searchBar = findViewById(R.id.search_bar);
        searchBar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterEvents(s.toString());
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

        // Initialize RecyclerView
        historyRecyclerView = findViewById(R.id.history_recycler_view);
        historyRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Initialize adapter with empty list
        allHistoryEventList = new ArrayList<>();
        displayedHistoryEventList = new ArrayList<>();
        historyAdapter = new EventAdapter(this, displayedHistoryEventList, false); // Not teacher view
        historyRecyclerView.setAdapter(historyAdapter);

        // Database reference
        eventsRef = FirebaseDatabase.getInstance().getReference("events");

        // Initialize selected date
        selectedDateCalendar = null; // Initially no date selected

        // Load events
        loadEventsFromFirebase();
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
                    filterEventsByDate();
                },
                year,
                month,
                day);
        dpd.show();
    }

    private void filterEventsByDate() {
        displayedHistoryEventList.clear();
        if (selectedDateCalendar != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            String selectedDateStr = sdf.format(selectedDateCalendar.getTime());
            for (EventModel event : allHistoryEventList) {
                if (event.getDate().equals(selectedDateStr)) {
                    displayedHistoryEventList.add(event);
                }
            }
        } else {
            displayedHistoryEventList.addAll(allHistoryEventList);
        }
        historyAdapter.notifyDataSetChanged();
        runLayoutAnimation(historyRecyclerView);
    }

    private void filterEvents(String searchText) {
        displayedHistoryEventList.clear();
        if (searchText.isEmpty()) {
            // If search is empty, show all events (or filtered by date)
            if (selectedDateCalendar != null) {
                filterEventsByDate();
            } else {
                displayedHistoryEventList.addAll(allHistoryEventList);
            }
        } else {
            String lowerCaseSearchText = searchText.toLowerCase();
            for (EventModel event : allHistoryEventList) {
                if (event.getTitle().toLowerCase().contains(lowerCaseSearchText)) {
                    if (selectedDateCalendar != null) {
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                        String selectedDateStr = sdf.format(selectedDateCalendar.getTime());
                        if (event.getDate().equals(selectedDateStr)) {
                            displayedHistoryEventList.add(event);
                        }
                    } else {
                        displayedHistoryEventList.add(event);
                    }
                }
            }
        }
        historyAdapter.notifyDataSetChanged();
        runLayoutAnimation(historyRecyclerView);
    }

    /**
     * Loads expired events from Firebase
     */
    private void loadEventsFromFirebase() {
        try {
            eventsRef.addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    try {
                        // Clear previous events
                        allHistoryEventList.clear();
                        Log.d(TAG, "Database has " + dataSnapshot.getChildrenCount() + " date nodes");

                        // Process each date in the database
                        for (DataSnapshot dateSnapshot : dataSnapshot.getChildren()) {
                            String dateStr = dateSnapshot.getKey();

                            if (dateStr == null) {
                                continue;
                            }

                            Log.d(TAG, "Processing date: " + dateStr + " with " + dateSnapshot.getChildrenCount() + " events");

                            // Process each event for this date
                            for (DataSnapshot eventSnapshot : dateSnapshot.getChildren()) {
                                try {
                                    EventModel event = eventSnapshot.getValue(EventModel.class);

                                    if (event != null) {
                                        // Set date and key
                                        event.setDate(dateStr);
                                        event.setKey(eventSnapshot.getKey());

                                        // Check if event has expired
                                        if (checkEventExpired(dateStr, event.getEndTime())) {
                                            Log.d(TAG, "Adding expired event: " + event.getTitle());
                                            allHistoryEventList.add(event);
                                        } else {
                                            Log.d(TAG, "Event not expired: " + event.getTitle());
                                        }
                                    }
                                } catch (Exception e) {
                                    Log.e(TAG, "Error processing event: " + e.getMessage());
                                }
                            }
                        }

                        // Update displayed list based on current filters
                        if (selectedDateCalendar != null) {
                            filterEventsByDate();
                        } else if (!searchBar.getText().toString().isEmpty()) {
                            filterEvents(searchBar.getText().toString());
                        } else {
                            displayedHistoryEventList.clear();
                            if (!allHistoryEventList.isEmpty()) {
                                displayedHistoryEventList.addAll(allHistoryEventList);
                            } else {
                                // Add a placeholder item when no events are found
                                EventModel noEventsPlaceholder = new EventModel();
                                noEventsPlaceholder.setTitle("No completed events found");
                                noEventsPlaceholder.setDate(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date()));
                                displayedHistoryEventList.add(noEventsPlaceholder);
                            }
                            runOnUiThread(() -> {
                                historyAdapter.notifyDataSetChanged();
                                runLayoutAnimation(historyRecyclerView);
                            });
                        }

                        // If no events are found, display the placeholder
                        if (allHistoryEventList.isEmpty() && displayedHistoryEventList.isEmpty()) {
                            runOnUiThread(() -> {
                                displayedHistoryEventList.clear();
                                EventModel noEventsPlaceholder = new EventModel();
                                noEventsPlaceholder.setTitle("No completed events found");
                                noEventsPlaceholder.setDate(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date()));
                                displayedHistoryEventList.add(noEventsPlaceholder);
                                historyAdapter.notifyDataSetChanged();
                                runLayoutAnimation(historyRecyclerView);
                            });
                        } else if (!allHistoryEventList.isEmpty() && displayedHistoryEventList.isEmpty() && selectedDateCalendar != null) {
                            runOnUiThread(() -> {
                                displayedHistoryEventList.clear();
                                EventModel noEventsPlaceholder = new EventModel();
                                noEventsPlaceholder.setTitle("No completed events found on this date");
                                noEventsPlaceholder.setDate(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(selectedDateCalendar.getTime()));
                                displayedHistoryEventList.add(noEventsPlaceholder);
                                historyAdapter.notifyDataSetChanged();
                                runLayoutAnimation(historyRecyclerView);
                            });
                        } else if (!allHistoryEventList.isEmpty() && displayedHistoryEventList.isEmpty() && !searchBar.getText().toString().isEmpty()) {
                            runOnUiThread(() -> {
                                displayedHistoryEventList.clear();
                                EventModel noEventsPlaceholder = new EventModel();
                                noEventsPlaceholder.setTitle("No completed events found matching this title");
                                noEventsPlaceholder.setDate(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date()));
                                displayedHistoryEventList.add(noEventsPlaceholder);
                                historyAdapter.notifyDataSetChanged();
                                runLayoutAnimation(historyRecyclerView);
                            });
                        } else if (!displayedHistoryEventList.isEmpty()) {
                            runOnUiThread(() -> {
                                historyAdapter.notifyDataSetChanged();
                                runLayoutAnimation(historyRecyclerView);
                            });
                        }

                        // Log final list size
                        Log.d(TAG, "Final history list size: " + displayedHistoryEventList.size());
                    } catch (Exception e) {
                        Log.e(TAG, "Error in onDataChange: " + e.getMessage());
                        e.printStackTrace();
                        showError("Error loading history: " + e.getMessage());
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Log.e(TAG, "Database error: " + databaseError.getMessage());
                    showError("Error loading history: " + databaseError.getMessage());
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error setting up database listener: " + e.getMessage());
            e.printStackTrace();
            showError("Error connecting to database: " + e.getMessage());
        }
    }

    /**
     * Applies fall-down animation to the RecyclerView items
     */
    private void runLayoutAnimation(RecyclerView recyclerView) {
        Context context = recyclerView.getContext();
        LayoutAnimationController controller =
                AnimationUtils.loadLayoutAnimation(context, R.anim.layout_animation_fall_down);

        recyclerView.setLayoutAnimation(controller);
        recyclerView.scheduleLayoutAnimation();
    }

    /**
     * Determines if an event has expired based on date and time
     */
    private boolean checkEventExpired(String dateStr, String endTimeStr) {
        try {
            if (dateStr == null || endTimeStr == null) {
                return false;
            }

            // Convert endTimeStr to 24-hour format if it's in 12-hour format
            if (endTimeStr.contains("AM") || endTimeStr.contains("PM")) {
                endTimeStr = convertTimeTo24Hour(endTimeStr);
                if (endTimeStr == null) {
                    return false;
                }
            }

            // Create date-time string and parse it
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            String dateTimeStr = dateStr + " " + endTimeStr;
            Date eventEndTime = sdf.parse(dateTimeStr);

            if (eventEndTime != null) {
                Date currentTime = new Date();
                return currentTime.after(eventEndTime);
            }
        } catch (ParseException e) {
            Log.e(TAG, "Error parsing date or time: " + e.getMessage());
        } catch (Exception e) {
            Log.e(TAG, "Unexpected error checking event expiry: " + e.getMessage());
        }
        return false;
    }

    /**
     * Converts 12-hour time format to 24-hour format
     */
    private String convertTimeTo24Hour(String time12Hour) {
        try {
            SimpleDateFormat sdf12 = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            SimpleDateFormat sdf24 = new SimpleDateFormat("HH:mm", Locale.getDefault());
            Date date = sdf12.parse(time12Hour);
            if (date != null) {
                return sdf24.format(date);
            }
        } catch (ParseException e) {
            Log.e(TAG, "Error converting time format: " + e.getMessage());
        }
        return null;
    }

    private void showError(final String message) {
        runOnUiThread(() -> {
            Toast.makeText(HistoryActivity.this, message, Toast.LENGTH_SHORT).show();
        });
    }

    // New method to reset the date filter
    private void resetDateFilter() {
        selectedDateCalendar = null;
        filterEvents(""); // Trigger a filter with empty text to show all (considering any search)
    }
}