package com.example.myapplication;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class ReportIssueActivity extends AppCompatActivity {

    EditText issueDateEditText, issueTimeEditText, issueDescriptionEditText, contactNameEditText, contactEmailPhoneEditText, additionalCommentsEditText;
    Calendar calendar;
    Spinner issueTypeSpinner;
    Button submitButton;
    ImageView backButton;

    private DatabaseReference databaseReference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_issue);

        issueDateEditText = findViewById(R.id.issueDateEditText);
        issueTimeEditText = findViewById(R.id.issueTimeEditText);
        calendar = Calendar.getInstance();
        issueTypeSpinner = findViewById(R.id.issueTypeSpinner);
        issueDescriptionEditText = findViewById(R.id.issueDescriptionEditText);
        contactNameEditText = findViewById(R.id.contactNameEditText);
        contactEmailPhoneEditText = findViewById(R.id.contactEmailPhoneEditText);
        additionalCommentsEditText = findViewById(R.id.additionalCommentsEditText);
        submitButton = findViewById(R.id.submitButton);
        backButton = findViewById(R.id.backButton);

        issueDateEditText.setOnClickListener(v -> showDatePickerDialog());
        issueTimeEditText.setOnClickListener(v -> showTimePickerDialog());

        FirebaseDatabase database = FirebaseDatabase.getInstance();
        databaseReference = database.getReference("issues");

        submitButton.setOnClickListener(v -> submitIssue());

        backButton.setOnClickListener(v -> {
            Intent intent = new Intent(ReportIssueActivity.this, HomeActivity.class);
            intent.putExtra("loadProfileFragment", true);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
    }

    private void submitIssue() {
        String issueType = issueTypeSpinner.getSelectedItem().toString();
        String issueDescription = issueDescriptionEditText.getText().toString();
        String issueDate = issueDateEditText.getText().toString();
        String issueTime = issueTimeEditText.getText().toString();
        String contactName = contactNameEditText.getText().toString();
        String contactInfo = contactEmailPhoneEditText.getText().toString();
        String additionalComments = additionalCommentsEditText.getText().toString();

        String issueId = databaseReference.push().getKey();

        Issue issue = new Issue(issueType, issueDescription, issueDate, issueTime, contactName, contactInfo, additionalComments);

        databaseReference.child(issueId).setValue(issue)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(ReportIssueActivity.this, "Issue submitted successfully", Toast.LENGTH_SHORT).show();
                    clearForm();

                    // Navigate back to ProfileFragment
                    Intent intent = new Intent(ReportIssueActivity.this, HomeActivity.class);
                    intent.putExtra("openProfile", true); // Flag to open ProfileFragment
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                    finish(); // Close ReportIssueActivity
                })
                .addOnFailureListener(e ->
                        Toast.makeText(ReportIssueActivity.this, "Failed to submit issue", Toast.LENGTH_SHORT).show()
                );
    }


    private void clearForm() {
        issueTypeSpinner.setSelection(0);
        issueDescriptionEditText.setText("");
        issueDateEditText.setText("");
        issueTimeEditText.setText("");
        contactNameEditText.setText("");
        contactEmailPhoneEditText.setText("");
        additionalCommentsEditText.setText("");
    }

    private void showDatePickerDialog() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, monthOfYear, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, monthOfYear);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateDateEditText();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    private void showTimePickerDialog() {
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    calendar.set(Calendar.MINUTE, minute);
                    updateTimeEditText();
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                false
        );
        timePickerDialog.show();
    }

    private void updateDateEditText() {
        String dateFormat = "MM/dd/yyyy";
        SimpleDateFormat sdf = new SimpleDateFormat(dateFormat, Locale.getDefault());
        issueDateEditText.setText(sdf.format(calendar.getTime()));
    }

    private void updateTimeEditText() {
        String timeFormat = "hh:mm a";
        SimpleDateFormat sdf = new SimpleDateFormat(timeFormat, Locale.getDefault());
        issueTimeEditText.setText(sdf.format(calendar.getTime()));
    }

    public static class Issue {
        public String issueType;
        public String issueDescription;
        public String issueDate;
        public String issueTime;
        public String contactName;
        public String contactInfo;
        public String additionalComments;

        public Issue() {
        }

        public Issue(String issueType, String issueDescription, String issueDate, String issueTime, String contactName, String contactInfo, String additionalComments) {
            this.issueType = issueType;
            this.issueDescription = issueDescription;
            this.issueDate = issueDate;
            this.issueTime = issueTime;
            this.contactName = contactName;
            this.contactInfo = contactInfo;
            this.additionalComments = additionalComments;
        }
    }
}