package com.example.myapplication;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Calendar;
import java.util.Locale;

public class EventForm extends AppCompatActivity {

    private DatabaseReference eventsRef;
    private EditText titleEditText, descriptionEditText;
    private TextView startTimeTextView, endTimeTextView;
    private String startTime, endTime, date;
    private EventModel eventToEdit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_form);
        ImageView backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(v -> finish()); // Go back to the previous activity
        FirebaseDatabase database = FirebaseDatabase.getInstance();
        eventsRef = database.getReference("events");

        titleEditText = findViewById(R.id.title);
        descriptionEditText = findViewById(R.id.event_description);
        startTimeTextView = findViewById(R.id.start_time);
        endTimeTextView = findViewById(R.id.end_time);

        startTimeTextView.setOnClickListener(v -> showTimePickerDialog(true));
        endTimeTextView.setOnClickListener(v -> showTimePickerDialog(false));

        date = getIntent().getStringExtra("date");
        eventToEdit = (EventModel) getIntent().getSerializableExtra("event");
        String eventKey = getIntent().getStringExtra("key");

        if (eventToEdit != null) {
            titleEditText.setText(eventToEdit.getTitle());
            descriptionEditText.setText(eventToEdit.getDescription());
            startTimeTextView.setText(eventToEdit.getStartTime());
            endTimeTextView.setText(eventToEdit.getEndTime());
            startTime = eventToEdit.getStartTime();
            endTime = eventToEdit.getEndTime();
        }

        Button selectVolunteersButton = findViewById(R.id.select_volunteers_button);
        selectVolunteersButton.setOnClickListener(v -> {
            String title = titleEditText.getText().toString();
            String description = descriptionEditText.getText().toString();

            if (title.isEmpty() || startTime == null || endTime == null || description.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            // Save the scheduled date to SharedPreferences
            SharedPreferences eventPrefs = getSharedPreferences("EventPrefs", MODE_PRIVATE);
            SharedPreferences.Editor editor = eventPrefs.edit();
            editor.putString("last_scheduled_event", date);
            editor.apply();

            // Pass all event details to SelectVolunteersActivity
            Intent intent = new Intent(EventForm.this, SelectVolunteersActivity.class);
            intent.putExtra("date", date);
            intent.putExtra("title", title);
            intent.putExtra("startTime", startTime);
            intent.putExtra("endTime", endTime);
            intent.putExtra("description", description);
            intent.putExtra("key", eventKey);
            startActivity(intent);

            // No longer saving the event here - will be saved in SelectVolunteersActivity
            finish();
        });
    }

    private void showTimePickerDialog(final boolean isStartTime) {
        final Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);

        new TimePickerDialog(this, (view, hourOfDay, minute1) -> {
            String amPm;
            int displayHour;

            if (hourOfDay >= 12) {
                amPm = "PM";
                displayHour = hourOfDay == 12 ? 12 : hourOfDay - 12;
            } else {
                amPm = "AM";
                displayHour = hourOfDay == 0 ? 12 : hourOfDay;
            }

            String time = String.format(Locale.getDefault(), "%02d:%02d %s", displayHour, minute1, amPm);
            if (isStartTime) {
                startTime = time;
                startTimeTextView.setText(time);
            } else {
                endTime = time;
                endTimeTextView.setText(time);
            }
        }, hour, minute, false).show(); // Use false for 12-hour format
    }
}