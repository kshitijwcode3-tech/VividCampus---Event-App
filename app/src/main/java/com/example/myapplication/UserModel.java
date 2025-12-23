package com.example.myapplication;

public class UserModel {
    public String firstName, lastName, mobileNumber, email, password, teacherID, enrollmentNumber, joinedDate;

    public UserModel() {
        // Default constructor required for Firebase
    }

    public UserModel(String firstName, String lastName, String mobileNumber, String email, String password, String teacherID, String enrollmentNumber, String joinedDate) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.mobileNumber = mobileNumber;
        this.email = email;
        this.password = password;
        this.teacherID = teacherID;
        this.enrollmentNumber = enrollmentNumber;
        this.joinedDate = joinedDate;
    }

    // Add getter methods
    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEnrollmentNumber() {
        return enrollmentNumber;
    }
    public String getMobileNumber() {
        return mobileNumber;
    }
    public String getEmail() {
        return email;
    }
    public String getTeacherID() {
        return teacherID;
    }
    public String getJoinedDate() {
        return joinedDate;
    }
}