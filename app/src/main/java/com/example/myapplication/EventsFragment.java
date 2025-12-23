//EventsFragment.java
package com.example.myapplication;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public class EventsFragment extends Fragment {

    private static final int REQUEST_CODE_EVENT_FORM = 1001;
    private TextView monthName;
    private String userRole = "student";
    private GridView calendarGrid, daysGrid;
    private ImageView leftArrow, rightArrow;
    private GestureDetector gestureDetector;
    private int selectedYear;
    private int selectedMonth;
    private int selectedDay;
    private int selectedPosition = -1;
    private RecyclerView eventsRecyclerView;
    private EventAdapter eventAdapter;
    private List<EventModel> eventList = new ArrayList<>();
    private LinearLayout eventsContainer;

    private static final String PREFS_NAME = "UserPrefs";
    private static final String USER_TYPE_KEY = "userType";

    private DatabaseReference eventsRef;
    private ValueEventListener eventsListener;
    private String formattedDate;
    private HashMap<String, Boolean> eventDays = new HashMap<>();
    private Context mContext;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        mContext = context;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_events, container, false);

        monthName = view.findViewById(R.id.month_name);
        calendarGrid = view.findViewById(R.id.calendar_grid);
        daysGrid = view.findViewById(R.id.days_grid);
        leftArrow = view.findViewById(R.id.left_arrow);
        rightArrow = view.findViewById(R.id.right_arrow);
        eventsRecyclerView = view.findViewById(R.id.events_recycler_view);
        eventsContainer = view.findViewById(R.id.events_container);

        eventsRecyclerView.setLayoutManager(new LinearLayoutManager(mContext));
        boolean isTeacher = userRole.equals("teacher");
        eventAdapter = new EventAdapter(mContext, eventList, false, isTeacher);

        eventAdapter.setOnEventDeletedListener(new EventAdapter.OnEventDeletedListener() {
            @Override
            public void onEventDeleted() {
                loadEventDataForMonth(selectedYear, selectedMonth);
                displayEventsForDate(selectedYear, selectedMonth, selectedDay);
            }
        });

        eventsRecyclerView.setAdapter(eventAdapter);

        SharedPreferences sharedPreferences = mContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        userRole = sharedPreferences.getString(USER_TYPE_KEY, "student");

        FirebaseDatabase database = FirebaseDatabase.getInstance();
        eventsRef = database.getReference("events");

        SharedPreferences eventPrefs = mContext.getSharedPreferences("EventPrefs", Context.MODE_PRIVATE);
        String savedEventDate = eventPrefs.getString("last_scheduled_event", null);

        Calendar today = Calendar.getInstance();
        if (savedEventDate != null) {
            String[] dateParts = savedEventDate.split("-");
            if (dateParts.length == 3) {
                selectedYear = Integer.parseInt(dateParts[0]);
                selectedMonth = Integer.parseInt(dateParts[1]) - 1;
                selectedDay = Integer.parseInt(dateParts[2]);

                eventPrefs.edit().remove("last_scheduled_event").apply();
            } else {
                selectedYear = today.get(Calendar.YEAR);
                selectedMonth = today.get(Calendar.MONTH);
                selectedDay = today.get(Calendar.DAY_OF_MONTH);
            }
        } else {
            selectedYear = today.get(Calendar.YEAR);
            selectedMonth = today.get(Calendar.MONTH);
            selectedDay = today.get(Calendar.DAY_OF_MONTH);
        }

        loadEventDataForMonth(selectedYear, selectedMonth);
        updateCalendar();
        displayEventsForDate(selectedYear, selectedMonth, selectedDay);

        leftArrow.setOnClickListener(v -> {
            if (selectedMonth == 0) {
                selectedMonth = 11;
                selectedYear--;
            } else {
                selectedMonth--;
            }
            selectedPosition = -1;
            loadEventDataForMonth(selectedYear, selectedMonth);
            updateCalendar();
            displayEventsForDate(selectedYear, selectedMonth, selectedDay);
        });

        rightArrow.setOnClickListener(v -> {
            if (selectedMonth == 11) {
                selectedMonth = 0;
                selectedYear++;
            } else {
                selectedMonth++;
            }
            selectedPosition = -1;
            loadEventDataForMonth(selectedYear, selectedMonth);
            updateCalendar();
            displayEventsForDate(selectedYear, selectedMonth, selectedDay);
        });

        gestureDetector = new GestureDetector(mContext, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (selectedPosition != -1) {
                    if (isSelectable(selectedYear, selectedMonth, selectedDay)) {
                        if ("teacher".equals(userRole)) {
                            if (!isDateInPast(selectedYear, selectedMonth, selectedDay)) {
                                openEventForm();
                            } else {
                                Toast.makeText(mContext, "Cannot create events for past dates", Toast.LENGTH_SHORT).show();
                            }
                        } else if ("student".equals(userRole)) {
                            Toast.makeText(mContext, "Viewing calendar only", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(mContext, "No events scheduled for this past date", Toast.LENGTH_SHORT).show();
                    }
                }
                return super.onDoubleTap(e);
            }
        });

        calendarGrid.setOnTouchListener((v, event) -> gestureDetector.onTouchEvent(event));

        return view;
    }

    private boolean isDateInPast(int year, int month, int day) {
        Calendar today = Calendar.getInstance();
        Calendar checkDate = Calendar.getInstance();
        checkDate.set(year, month, day);

        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        return checkDate.before(today);
    }

    private boolean isSelectable(int year, int month, int day) {
        Calendar today = Calendar.getInstance();
        Calendar checkDate = Calendar.getInstance();
        checkDate.set(year, month, day);

        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        if (!checkDate.before(today)) {
            return true;
        }

        String formattedDate = String.format("%04d-%02d-%02d", year, month + 1, day);
        return eventDays.containsKey(formattedDate) && eventDays.get(formattedDate);
    }

    @Override
    public void onPause() {
        super.onPause();
        if (eventsListener != null && formattedDate != null) {
            eventsRef.child(formattedDate).removeEventListener(eventsListener);
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        SharedPreferences sharedPreferences = mContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        userRole = sharedPreferences.getString(USER_TYPE_KEY, "student");
        Log.d("EventsFragment", "User Role in onResume: '" + userRole + "'");
        boolean isTeacher = userRole.equals("teacher");
        Log.d("EventsFragment", "Is Teacher in onResume: " + isTeacher);
        eventAdapter = new EventAdapter(mContext, eventList, false, isTeacher);
        eventsRecyclerView.setAdapter(eventAdapter);

        SharedPreferences eventPrefs = mContext.getSharedPreferences("EventPrefs", Context.MODE_PRIVATE);
        String savedEventDate = eventPrefs.getString("last_scheduled_event", null);

        if (savedEventDate != null) {
            String[] dateParts = savedEventDate.split("-");
            if (dateParts.length == 3) {
                selectedYear = Integer.parseInt(dateParts[0]);
                selectedMonth = Integer.parseInt(dateParts[1]) - 1;
                selectedDay = Integer.parseInt(dateParts[2]);

                eventPrefs.edit().remove("last_scheduled_event").apply();

                loadEventDataForMonth(selectedYear, selectedMonth);
                updateCalendar();
            }
        }

        if (formattedDate != null) {
            displayEventsForDate(selectedYear, selectedMonth, selectedDay);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (eventsListener != null && formattedDate != null) {
            eventsRef.child(formattedDate).removeEventListener(eventsListener);
            eventsListener = null;
        }
    }

    private void loadEventDataForMonth(int year, int month) {
        eventDays.clear();

        Calendar calendar = Calendar.getInstance();
        calendar.set(year, month, 1);
        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);

        eventsRef.orderByKey().startAt(String.format("%04d-%02d-01", year, month + 1))
                .endAt(String.format("%04d-%02d-%02d", year, month + 1, daysInMonth))
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        eventDays.clear();
                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            String date = snapshot.getKey();
                            eventDays.put(date, true);
                        }
                        updateCalendar();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e("Firebase Error", databaseError.getMessage());
                        if (mContext != null) {
                            Toast.makeText(mContext, "Error fetching events: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private void updateCalendar() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(selectedYear, selectedMonth, 1);
        SimpleDateFormat monthFormat = new SimpleDateFormat("MMMM", Locale.getDefault());
        monthName.setText(monthFormat.format(calendar.getTime()));

        List<String> daysOfWeek = new ArrayList<>();
        daysOfWeek.add("S");
        daysOfWeek.add("M");
        daysOfWeek.add("T");
        daysOfWeek.add("W");
        daysOfWeek.add("T");
        daysOfWeek.add("F");
        daysOfWeek.add("S");

        ArrayAdapter<String> daysAdapter = new ArrayAdapter<>(mContext, android.R.layout.simple_list_item_1, daysOfWeek) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView textView = (TextView) view;
                textView.setTextColor(getResources().getColor(android.R.color.black));
                textView.setGravity(Gravity.CENTER);
                textView.setTypeface(null, android.graphics.Typeface.BOLD);
                return view;
            }
        };
        daysGrid.setAdapter(daysAdapter);

        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        int firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK);
        List<String> dates = new ArrayList<>();
        for (int i = 1; i < firstDayOfWeek; i++) {
            dates.add("");
        }
        for (int i = 1; i <= daysInMonth; i++) {
            dates.add(String.valueOf(i));
        }

        ArrayAdapter<String> datesAdapter = new ArrayAdapter<>(mContext, android.R.layout.simple_list_item_1, dates) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView textView = (TextView) view;
                textView.setGravity(Gravity.CENTER);
                textView.setPadding(0, 20, 0, 20);
                textView.setTextColor(getResources().getColor(android.R.color.black));
                textView.setTypeface(null, android.graphics.Typeface.BOLD);

                int dayOfMonth = position - (firstDayOfWeek - 2);
                if (dayOfMonth > 0 && dayOfMonth <= daysInMonth) {
                    Calendar dateCalendar = Calendar.getInstance();
                    dateCalendar.set(selectedYear, selectedMonth, dayOfMonth);
                    int dayOfWeek = dateCalendar.get(Calendar.DAY_OF_WEEK);

                    if (dayOfWeek == Calendar.SUNDAY) {
                        textView.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                    }

                    String formattedDate = String.format("%04d-%02d-%02d", selectedYear, selectedMonth + 1, dayOfMonth);
                    boolean hasEvent = eventDays.containsKey(formattedDate) && eventDays.get(formattedDate);

                    if (isDateInPast(selectedYear, selectedMonth, dayOfMonth)) {
                        if (hasEvent) {
                            textView.setBackgroundResource(R.drawable.circle_background);
                            textView.setAlpha(0.8f);
                        } else {
                            textView.setBackgroundResource(R.drawable.circle_background);
                            textView.setAlpha(0.5f);
                        }
                    } else {
                        textView.setBackgroundResource(R.drawable.light_circle_background);
                        textView.setAlpha(1.0f);
                    }

                    if (hasEvent) {
                        textView.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, R.drawable.red_dot);
                    } else {
                        textView.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
                    }

                    if (dayOfMonth == selectedDay) {
                        textView.setBackgroundResource(R.drawable.selected_circle_background);
                        selectedPosition = position;
                    }
                } else {
                    textView.setBackgroundColor(getResources().getColor(android.R.color.transparent));
                }

                return view;
            }
        };

        calendarGrid.setAdapter(datesAdapter);

        calendarGrid.setOnItemClickListener((parent, view, position, id) -> {
            String dayStr = dates.get(position);
            if (!dayStr.isEmpty()) {
                int day = Integer.parseInt(dayStr);

                if (isSelectable(selectedYear, selectedMonth, day)) {
                    selectedPosition = position;
                    selectedDay = day;
                    updateCalendar();
                    displayEventsForDate(selectedYear, selectedMonth, selectedDay);
                } else {
                    Toast.makeText(mContext, "No events scheduled for this past date", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void displayEventsForDate(int year, int month, int day) {
        formattedDate = String.format("%04d-%02d-%02d", year, month + 1, day);

        if (eventsListener != null) {
            eventsRef.child(formattedDate).removeEventListener(eventsListener);
        }

        eventsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                eventList.clear();
                HashMap<String, EventModel> uniqueEvents = new HashMap<>();
                Calendar now = Calendar.getInstance(Locale.getDefault());

                if (dataSnapshot.exists()) {
                    for (DataSnapshot eventSnapshot : dataSnapshot.getChildren()) {
                        EventModel event = eventSnapshot.getValue(EventModel.class);
                        if (event != null) {
                            event.setDate(formattedDate);
                            event.setKey(eventSnapshot.getKey());

                            // Check if the event has NOT expired
                            if (!isEventExpired(formattedDate, event.getEndTime())) {
                                String eventKey = event.getDate() + event.getTitle() + event.getStartTime();
                                uniqueEvents.put(eventKey, event);
                            }
                        }
                    }

                    eventList.addAll(uniqueEvents.values());
                    eventsContainer.setVisibility(View.VISIBLE);
                } else {
                    EventModel noEvent = new EventModel();
                    noEvent.setDate(formattedDate);
                    noEvent.setTitle("No events scheduled for this date");
                    noEvent.setStartTime("");
                    noEvent.setEndTime("");
                    noEvent.setDescription("");
                    eventList.add(noEvent);
                    eventsContainer.setVisibility(View.VISIBLE);
                }
                eventAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("Firebase Error", databaseError.getMessage());
                if (mContext != null) {
                    Toast.makeText(mContext, "Error fetching events: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        };

        eventsRef.child(formattedDate).addValueEventListener(eventsListener);
    }

    private void deleteEvent(String eventKey) {
        eventsRef.child(formattedDate).child(eventKey).removeValue()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(mContext, "Event deleted successfully", Toast.LENGTH_SHORT).show();
                    displayEventsForDate(selectedYear, selectedMonth, selectedDay);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(mContext, "Error deleting event: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void openEventForm() {
        Intent intent = new Intent(mContext, EventForm.class);
        intent.putExtra("date", String.format("%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay));
        startActivityForResult(intent, REQUEST_CODE_EVENT_FORM);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_CODE_EVENT_FORM && resultCode == Activity.RESULT_OK && data != null) {
            String scheduledDate = data.getStringExtra("scheduledDate");

            if (scheduledDate != null) {
                try {
                    String[] dateParts = scheduledDate.split("-");
                    if (dateParts.length == 3) {
                        int newYear = Integer.parseInt(dateParts[0]);
                        int newMonth = Integer.parseInt(dateParts[1]) - 1;
                        int newDay = Integer.parseInt(dateParts[2]);

                        // Check if the scheduled date is different from the current selected date
                        if (newYear != selectedYear || newMonth != selectedMonth || newDay != selectedDay) {
                            // If different, move the selector to the new date
                            selectedYear = newYear;
                            selectedMonth = newMonth;
                            selectedDay = newDay;
                            selectedPosition = -1;
                        }

                        // Refresh the calendar and events
                        loadEventDataForMonth(selectedYear, selectedMonth);
                        updateCalendar();
                        displayEventsForDate(selectedYear, selectedMonth, selectedDay);
                    }
                } catch (NumberFormatException e) {
                    Log.e("EventsFragment", "Error parsing scheduled date: " + scheduledDate);
                }
            }
        }
    }

    /**
     * Determines if an event has expired based on date and time (without any delay)
     */
    private boolean isEventExpired(String dateStr, String endTimeStr) {
        try {
            // Parse the date
            String[] dateParts = dateStr.split("-");
            if (dateParts.length != 3) {
                Log.e("EventsFragment", "Invalid date format: " + dateStr);
                return false;
            }

            int year = Integer.parseInt(dateParts[0]);
            int month = Integer.parseInt(dateParts[1]) - 1; // Calendar months are 0-based
            int day = Integer.parseInt(dateParts[2]);

            // Parse the end time
            String[] timeParts = endTimeStr.split(":");
            if (timeParts.length != 2) {
                Log.e("EventsFragment", "Invalid time format: " + endTimeStr);
                return false;
            }

            int hour = Integer.parseInt(timeParts[0]);
            int minute = Integer.parseInt(timeParts[1]);

            // Create a Calendar instance for the event's end time
            Calendar eventEnd = Calendar.getInstance();
            eventEnd.set(year, month, day, hour, minute, 0);
            eventEnd.set(Calendar.MILLISECOND, 0);

            // Get the current time
            Calendar now = Calendar.getInstance();

            // Check if the current time is AFTER the event's end time
            if (now.after(eventEnd)) {
                Log.d("EventsFragment", "Event has expired: " + dateStr + " " + endTimeStr);
                return true;
            } else {
                Log.d("EventsFragment", "Event has not expired yet: " + dateStr + " " + endTimeStr);
                return false;
            }

        } catch (Exception e) {
            Log.e("EventsFragment", "Error checking event expiration: " + e.getMessage());
            return false;
        }
    }
}