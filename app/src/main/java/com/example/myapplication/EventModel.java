package com.example.myapplication;

import java.util.List;
import java.io.Serializable;

public class EventModel implements Serializable {
    private String title;
    private String startTime;
    private String endTime;
    private String description;
    private String date;
    private String key; // Add this line
    private List<String> volunteerNames; // Changed field name to volunteerNames
    private List<String> enrollmentNumbers;
    public EventModel() {} // Required empty constructor for Firebase

    public EventModel(String title, String startTime, String endTime, String description) {
        this.title = title;
        this.startTime = startTime;
        this.endTime = endTime;
        this.description = description;
    }

    // Getters and Setters
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public List<String> getVolunteerNames() { return volunteerNames; } // Changed getter name
    public void setVolunteerNames(List<String> volunteerNames) { this.volunteerNames = volunteerNames; } // Changed setter name

    public List<String> getEnrollmentNumbers() {
        return enrollmentNumbers;
    }
    public void setEnrollmentNumbers(List<String> enrollmentNumbers) {
        this.enrollmentNumbers = enrollmentNumbers;
    }
    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }
}