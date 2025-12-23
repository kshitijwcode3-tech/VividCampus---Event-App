//VolunteersModel
package com.example.myapplication;

public class VolunteersModel {
    private String studentName;
    private String enrollmentNumber;

    public VolunteersModel() {
        // Default constructor required for Firebase
    }

    public VolunteersModel(String studentName, String enrollmentNumber) {
        this.studentName = studentName;
        this.enrollmentNumber = enrollmentNumber;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getEnrollmentNumber() {
        return enrollmentNumber;
    }

    public void setEnrollmentNumber(String enrollmentNumber) {
        this.enrollmentNumber = enrollmentNumber;
    }
}