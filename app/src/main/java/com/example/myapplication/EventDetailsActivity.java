package com.example.myapplication;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import java.util.List;

public class EventDetailsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_details);

        EventModel event = (EventModel) getIntent().getSerializableExtra("event");
        int color = getIntent().getIntExtra("color", Color.parseColor("#E0E0E0"));

        TextView titleTextView = findViewById(R.id.event_details_title);
        TextView startTimeTextView = findViewById(R.id.event_details_start_time);
        TextView endTimeTextView = findViewById(R.id.event_details_end_time);
        TextView timeDisplayTextView = findViewById(R.id.event_time_display);
        TextView descriptionContentTextView = findViewById(R.id.event_details_description_content);

        TableLayout tableLayout = findViewById(R.id.volunteer_table);
        ImageView backButton = findViewById(R.id.backButton);

        backButton.setOnClickListener(v -> finish());

        LinearLayout eventDetailsView = findViewById(R.id.event_details_view);
        eventDetailsView.setBackgroundColor(color);

        if (event != null) {
            titleTextView.setText(event.getTitle());

            String startTime = (event.getStartTime() != null && !event.getStartTime().isEmpty() ? event.getStartTime() : "Not Available");
            String endTime = (event.getEndTime() != null && !event.getEndTime().isEmpty() ? event.getEndTime() : "Not Available");

            startTimeTextView.setText(startTime);
            endTimeTextView.setText(endTime);

            if (startTime.equals("Not Available") || endTime.equals("Not Available")) {
                timeDisplayTextView.setText("Time: Not Available");
            } else {
                timeDisplayTextView.setText(String.format("%s - %s", startTime, endTime));
            }

            // Set the description content directly, preserving formatting
            String description = event.getDescription();
            descriptionContentTextView.setText(description);

            List<String> volunteers = event.getVolunteerNames();
            List<String> enrollmentNumbers = event.getEnrollmentNumbers();
            if (volunteers != null && !volunteers.isEmpty() && enrollmentNumbers != null && !enrollmentNumbers.isEmpty()) {
                displayVolunteerTable(volunteers, enrollmentNumbers, tableLayout);
            } else {
                addNoVolunteersRow(tableLayout);
            }
        } else {
            titleTextView.setText("No Event Data Available");
            timeDisplayTextView.setText("Time: Not Available");
            descriptionContentTextView.setText("Not Available");
        }
    }

    private void displayVolunteerTable(List<String> volunteers, List<String> enrollmentNumbers, TableLayout tableLayout) {
        TableRow headerRow = new TableRow(this);
        headerRow.addView(createHeaderTextView("Volunteer Names"));
        headerRow.addView(createHeaderTextView("Enrollment Numbers"));
        headerRow.setBackgroundColor(Color.parseColor("#4CAF50"));
        tableLayout.addView(headerRow);

        for (int i = 0; i < volunteers.size(); i++) {
            TableRow row = new TableRow(this);
            if (i % 2 == 0) {
                row.setBackgroundColor(Color.parseColor("#E8F5E9"));
            } else {
                row.setBackgroundColor(Color.WHITE);
            }
            row.addView(createDataTextView(volunteers.get(i)));
            row.addView(createDataTextView(enrollmentNumbers.get(i)));
            tableLayout.addView(row);

            if (i < volunteers.size() - 1) {
                TableRow dividerRow = new TableRow(this);
                View divider = new View(this);
                divider.setLayoutParams(new TableRow.LayoutParams(TableRow.LayoutParams.MATCH_PARENT, 1));
                divider.setBackgroundColor(Color.LTGRAY);
                dividerRow.addView(divider);
                tableLayout.addView(dividerRow);
            }
        }
    }

    private TextView createHeaderTextView(String text) {
        TextView textView = new TextView(this);
        textView.setText(text);
        textView.setTextSize(18);
        textView.setTextColor(Color.WHITE);
        textView.setGravity(Gravity.CENTER);
        textView.setPadding(16, 16, 16, 16);
        textView.setBackground(createBorderedBackground(Color.parseColor("#4CAF50")));
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        return textView;
    }

    private TextView createDataTextView(String text) {
        TextView textView = new TextView(this);
        textView.setText(text);
        textView.setTextSize(16);
        textView.setTextColor(Color.BLACK);
        textView.setGravity(Gravity.CENTER);
        textView.setPadding(16, 16, 16, 16);
        textView.setBackground(createBorderedBackground(Color.TRANSPARENT));
        return textView;
    }

    private void addNoVolunteersRow(TableLayout tableLayout) {
        TableRow row = new TableRow(this);
        TextView textView = createDataTextView("No Volunteers");
        textView.setLayoutParams(new TableRow.LayoutParams(TableRow.LayoutParams.MATCH_PARENT, TableRow.LayoutParams.WRAP_CONTENT));
        row.addView(textView);
        tableLayout.addView(row);
    }

    private GradientDrawable createBorderedBackground(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setStroke(0, Color.TRANSPARENT);
        shape.setColor(color);
        shape.setCornerRadius(8);
        return shape;
    }
}