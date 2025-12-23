package com.example.myapplication;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.method.PasswordTransformationMethod;
import android.text.method.SingleLineTransformationMethod;
import android.util.Log; // Import Log
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat; // Import date formatting
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class SignUpActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private String role, fName, lName, mobile, emailAddress, pass;
    private String teacherID = ""; // Initialize
    private String enrollmentNumber = ""; // Initialize
    private ImageView passwordToggle, confirmPasswordToggle;
    private EditText password, confirmPassword;
    private boolean passwordVisible = false, confirmPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        mAuth = FirebaseAuth.getInstance();

        ImageView roleImage = findViewById(R.id.role_image);
        EditText firstName = findViewById(R.id.first_name);
        EditText lastName = findViewById(R.id.last_name);
        EditText mobileNumber = findViewById(R.id.mobile_number);
        EditText email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        confirmPassword = findViewById(R.id.confirm_password);
        EditText teacherIdField = findViewById(R.id.teacher_id);
        EditText enrollmentNumberField = findViewById(R.id.enrollment_number);
        Button signUpButton = findViewById(R.id.sign_up_button);
        passwordToggle = findViewById(R.id.password_toggle);
        confirmPasswordToggle = findViewById(R.id.confirm_password_toggle);

        role = getIntent().getStringExtra("role");

        if ("Teacher".equals(role)) {
            roleImage.setImageResource(R.drawable.teacher);
            signUpButton.setBackgroundColor(getResources().getColor(R.color.teacher_color, null));
            teacherIdField.setVisibility(View.VISIBLE);
            enrollmentNumberField.setVisibility(View.GONE);
        } else {
            roleImage.setImageResource(R.drawable.student);
            signUpButton.setBackgroundColor(getResources().getColor(R.color.student_color, null));
            teacherIdField.setVisibility(View.GONE);
            enrollmentNumberField.setVisibility(View.VISIBLE);
        }

        // Teacher ID Input Filter
        teacherIdField.setFilters(new InputFilter[]{
                new InputFilter() {
                    @Override
                    public CharSequence filter(CharSequence source, int start, int end, Spanned dest, int dstart, int dend) {
                        String current = dest.toString();
                        String newString = current.substring(0, dstart) + source.subSequence(start, end) + current.substring(dend);

                        if (newString.matches("TE_[A-Z]{2}(CO|ET|ME|CE|IT)\\d{0,4}")) {
                            return source;
                        } else if (newString.length() <= 12) {
                            return source;
                        } else if (newString.length() > 12 && dstart <= 12) {
                            return source;
                        } else if (newString.length() > 12 && dstart > 12) {
                            return "";
                        }
                        return "";
                    }
                }
        });

        // Enrollment Number Input Filter
        enrollmentNumberField.setFilters(new InputFilter[]{
                new InputFilter() {
                    @Override
                    public CharSequence filter(CharSequence source, int start, int end, Spanned dest, int dstart, int dend) {
                        String current = dest.toString();
                        int allowedLength = 10;

                        int keep = allowedLength - (dest.length() - (dend - dstart));

                        if (keep <= 0) {
                            return "";
                        } else if (keep >= end - start) {
                            return source;
                        } else {
                            keep += start - end;
                            return source.subSequence(start, start + keep);
                        }
                    }
                }
        });

        signUpButton.setOnClickListener(v -> {
            fName = firstName.getText().toString().trim();
            lName = lastName.getText().toString().trim();
            mobile = mobileNumber.getText().toString().trim();
            emailAddress = email.getText().toString().trim();
            pass = password.getText().toString().trim();
            String confirmPass = confirmPassword.getText().toString().trim();
            teacherID = teacherIdField.getText().toString().trim();
            enrollmentNumber = enrollmentNumberField.getText().toString().trim();

            // Client-side validation checks
            if (fName.isEmpty() || lName.isEmpty() || mobile.isEmpty() || emailAddress.isEmpty() || pass.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!pass.equals(confirmPass)) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!validateMobileNumber(mobile)) {
                return;
            }
            if (!validateEmail(emailAddress)) {
                return;
            }

            final String lastFourDigits;
            if ("Teacher".equals(role)) {
                if (!validateTeacherID(teacherID, fName, lName)) {
                    return;
                }
                lastFourDigits = teacherID.substring(teacherID.length() - 4);
            } else if ("Student".equals(role) && !validateEnrollmentNumber(enrollmentNumber)) {
                return;
            } else {
                lastFourDigits = null;
            }

            // Database check for mobile number uniqueness (COMMON FOR BOTH)
            DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("Users");
            usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot dataSnapshot) {
                    boolean mobileExists = false;
                    for (DataSnapshot roleSnapshot : dataSnapshot.getChildren()) {
                        for (DataSnapshot userSnapshot : roleSnapshot.getChildren()) {
                            UserModel user = userSnapshot.getValue(UserModel.class);
                            if (user != null && user.getMobileNumber() != null && user.getMobileNumber().equals(mobile)) {
                                mobileExists = true;
                                break;
                            }
                        }
                        if (mobileExists) break;
                    }

                    if (mobileExists) {
                        Toast.makeText(SignUpActivity.this, "Mobile number already in use.", Toast.LENGTH_LONG).show();
                    } else {
                        // Mobile is unique, proceed with email check
                        // Database check for email uniqueness (COMMON FOR BOTH)
                        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
                            @Override
                            public void onDataChange(DataSnapshot dataSnapshot) {
                                boolean emailExists = false;
                                for (DataSnapshot roleSnapshot : dataSnapshot.getChildren()) { // Iterate through Teacher and Student
                                    for (DataSnapshot userSnapshot : roleSnapshot.getChildren()) {
                                        UserModel user = userSnapshot.getValue(UserModel.class);
                                        if (user != null && user.getEmail() != null && user.getEmail().equals(emailAddress)) {
                                            emailExists = true;
                                            break;
                                        }
                                    }
                                    if (emailExists)
                                        break;
                                }

                                if (emailExists) {
                                    Toast.makeText(SignUpActivity.this, "Email address already in use.", Toast.LENGTH_LONG).show();
                                } else {
                                    // Email is unique, proceed with role-specific checks
                                    if ("Student".equals(role)) {
                                        // Enrollment number check (STUDENT ONLY)
                                        DatabaseReference studentsRef = FirebaseDatabase.getInstance().getReference("Users/Student");
                                        String lastThreeDigits = enrollmentNumber.substring(enrollmentNumber.length() - 3);

                                        studentsRef.orderByChild("enrollmentNumber")
                                                .startAt("").endAt(enrollmentNumber)
                                                .addListenerForSingleValueEvent(new ValueEventListener() {
                                                    @Override
                                                    public void onDataChange(DataSnapshot dataSnapshot) {
                                                        boolean enrollmentExists = false;
                                                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                                                            UserModel user = snapshot.getValue(UserModel.class);
                                                            if (user != null && user.getEnrollmentNumber() != null && user.getEnrollmentNumber().endsWith(lastThreeDigits)) {
                                                                enrollmentExists = true;
                                                                break;
                                                            }
                                                        }

                                                        if (enrollmentExists) {
                                                            Toast.makeText(SignUpActivity.this, "Enrollment number with last 3 digits already exists.", Toast.LENGTH_LONG).show();
                                                        } else {
                                                            // If enrollment is unique, show popup
                                                            showSignUpPopup();
                                                        }
                                                    }

                                                    @Override
                                                    public void onCancelled(DatabaseError databaseError) {
                                                        Toast.makeText(SignUpActivity.this, "Database error: " + databaseError.getMessage(), Toast.LENGTH_LONG).show();
                                                    }
                                                });
                                    } else {
                                        // Teacher ID Uniqueness Check
                                        DatabaseReference teachersRef = FirebaseDatabase.getInstance().getReference("Users/Teacher");
                                        teachersRef.addListenerForSingleValueEvent(new ValueEventListener() {
                                            @Override
                                            public void onDataChange(DataSnapshot dataSnapshot) {
                                                boolean teacherIdExists = false;
                                                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                                                    UserModel user = snapshot.getValue(UserModel.class);
                                                    if (user != null && user.getTeacherID() != null &&
                                                            user.getTeacherID().endsWith(lastFourDigits)) {
                                                        // Check initials if last 4 digits match
                                                        if (user.getTeacherID().substring(3, 5).equals(teacherID.substring(3, 5))) {
                                                            // Check department if initials and last 4 digits match
                                                            if (user.getTeacherID().substring(6, 8).equals(teacherID.substring(6, 8))) {
                                                                // Initials, last 4 digits, and department match, reject registration
                                                                teacherIdExists = true;
                                                                break;
                                                            }
                                                        }
                                                    }
                                                }

                                                if (teacherIdExists) {
                                                    Toast.makeText(SignUpActivity.this, "Teacher ID with last 4 digits, initials, and department already exists.", Toast.LENGTH_LONG).show();
                                                } else {
                                                    // If teacher ID is unique, show popup
                                                    showSignUpPopup();
                                                }
                                            }

                                            @Override
                                            public void onCancelled(DatabaseError databaseError) {
                                                Toast.makeText(SignUpActivity.this, "Database error: " + databaseError.getMessage(), Toast.LENGTH_LONG).show();
                                            }
                                        });
                                    }
                                }
                            }

                            @Override
                            public void onCancelled(DatabaseError databaseError) {
                                Toast.makeText(SignUpActivity.this, "Database error: " + databaseError.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                }

                @Override
                public void onCancelled(DatabaseError databaseError) {
                    Toast.makeText(SignUpActivity.this, "Database error: " + databaseError.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        });

        mobileNumber.setFilters(new InputFilter[]{new InputFilter.LengthFilter(10)});

        mobileNumber.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int start, int before, int after) {
                String currentInput = charSequence.toString();
                if (!currentInput.matches("[0-9]*")) {
                    mobileNumber.setText(currentInput.replaceAll("[^0-9]", ""));
                    mobileNumber.setSelection(mobileNumber.getText().length());
                }
            }

            @Override
            public void afterTextChanged(Editable editable) {
            }
        });

        password.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) {
                    passwordToggle.setVisibility(View.VISIBLE);
                } else {
                    passwordToggle.setVisibility(View.GONE);
                }
            }
        });

        confirmPassword.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) {
                    confirmPasswordToggle.setVisibility(View.VISIBLE);
                } else {
                    confirmPasswordToggle.setVisibility(View.GONE);
                }
            }
        });

        passwordToggle.setOnClickListener(v -> {
            passwordVisible = !passwordVisible;
            if (passwordVisible) {
                password.setTransformationMethod(new SingleLineTransformationMethod());
                passwordToggle.setImageResource(R.drawable.open_eye);
            } else {
                password.setTransformationMethod(new PasswordTransformationMethod());
                passwordToggle.setImageResource(R.drawable.hide_eye);
            }
            password.setSelection(password.getText().length());
        });

        confirmPasswordToggle.setOnClickListener(v -> {
            confirmPasswordVisible = !confirmPasswordVisible;
            if (confirmPasswordVisible) {
                confirmPassword.setTransformationMethod(new SingleLineTransformationMethod());
                confirmPasswordToggle.setImageResource(R.drawable.open_eye);
            } else {
                confirmPassword.setTransformationMethod(new PasswordTransformationMethod());
                confirmPasswordToggle.setImageResource(R.drawable.hide_eye);
            }
            confirmPassword.setSelection(confirmPassword.getText().length());
        });
    }

    private boolean validateMobileNumber(String mobile) {
        if (mobile.length() != 10) {
            Toast.makeText(this, "Mobile Number must be exactly 10 digits", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (!mobile.matches("[0-9]{10}")) {
            Toast.makeText(this, "Mobile Number must contain only digits", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private boolean validateTeacherID(String teacherID, String fName, String lName) {
        if (!teacherID.startsWith("TE_")) {
            Toast.makeText(this, "Teacher ID must start with 'TE_'", Toast.LENGTH_SHORT).show();
            return false;
        }

        String[] parts = teacherID.split("_");
        if (parts.length != 4) {
            Toast.makeText(this, "Invalid Teacher ID format", Toast.LENGTH_SHORT).show();
            return false;
        }

        String firstNameInitial = fName.substring(0, 1).toUpperCase();
        String lastNameInitial = lName.substring(0, 1).toUpperCase();
        String expectedInitials = firstNameInitial + lastNameInitial;

        if (!parts[1].equals(expectedInitials)) {
            Toast.makeText(this, "Teacher ID must contain First and Last name initials", Toast.LENGTH_SHORT).show();
            return false;
        }

        List<String> allowedDepartments = Arrays.asList("CO", "ET", "ME", "CE", "IT");
        if (!allowedDepartments.contains(parts[2])) {
            Toast.makeText(this, "Invalid department code in Teacher ID", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (!parts[3].matches("\\d{4}") || Integer.parseInt(parts[3]) < 1 || Integer.parseInt(parts[3]) > 9999) {
            Toast.makeText(this, "Last 4 digits must be between 0001 and 9999", Toast.LENGTH_SHORT).show();
            return false;
        }

        return true;
    }

    private boolean validateEnrollmentNumber(String enrollmentNumber) {
        if (enrollmentNumber.length() != 10) {
            Toast.makeText(this, "Enrollment Number must be exactly 10 characters long", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (!enrollmentNumber.matches("\\d{10}")) {
            Toast.makeText(this, "Enrollment Number must contain only numbers", Toast.LENGTH_SHORT).show();
            return false;
        }

        String yearPart = enrollmentNumber.substring(0, 2);
        String fixedPart = enrollmentNumber.substring(2, 6);
        String numberPart = enrollmentNumber.substring(6);

        int year = Integer.parseInt(yearPart);
        if (year < 22) {
            Toast.makeText(this, "Year must be 22 or higher", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (!fixedPart.equals("0134")) {
            Toast.makeText(this, "Middle part must be '0134'", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (!numberPart.matches("\\d{4}") || Integer.parseInt(numberPart) < 1 || Integer.parseInt(numberPart) > 9999) {
            Toast.makeText(this, "Last 4 digits must be between 0001 and 9999", Toast.LENGTH_SHORT).show();
            return false;
        }

        return true;
    }

    private boolean validateEmail(String email) {
        String emailRegex = "^[a-zA-Z0-9_+&-]+(?:\\.[a-zA-Z0-9_+&-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";
        Pattern pattern = Pattern.compile(emailRegex);

        if (email == null || !pattern.matcher(email).matches()) {
            Toast.makeText(this, "Invalid Email Address", Toast.LENGTH_SHORT).show();
            return false;
        } else if (!email.endsWith("@gmail.com")) {
            Toast.makeText(this, "Only @gmail.com emails are allowed", Toast.LENGTH_SHORT).show();
            return false;
        } else {
            return true;
        }
    }

    private void saveUserDataToRealtimeDB(String userId) {
        DatabaseReference databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(role).child(userId);

        // Change the date format here!
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd hh:mm a", Locale.getDefault()); // 12-hour format with AM/PM
        String joinedDate = sdf.format(new Date());

        UserModel user = new UserModel(fName, lName, mobile, emailAddress, pass, teacherID, enrollmentNumber, joinedDate);

        databaseReference.setValue(user).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(SignUpActivity.this, "User Details Stored Successfully", Toast.LENGTH_SHORT).show();

                Intent intent = new Intent(SignUpActivity.this, SignInActivity.class);
                intent.putExtra("role", role);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(SignUpActivity.this, "Failed to Store User Details", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showSignUpPopup() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.popup_sign_up_success);

        dialog.setCanceledOnTouchOutside(false);
        dialog.setCancelable(false);

        dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));

        Button okButton = dialog.findViewById(R.id.popup_ok_button);
        Animation animation = AnimationUtils.loadAnimation(this, R.anim.zoom_in_animation);
        dialog.findViewById(R.id.popup_container).startAnimation(animation);

        okButton.setOnClickListener(v -> {
            dialog.dismiss();
            // Now call registerUserInFirebase() here, because we already checked enrollment
            mAuth.createUserWithEmailAndPassword(emailAddress, pass)
                    .addOnCompleteListener(SignUpActivity.this, task -> {
                        if (task.isSuccessful()) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            if (user != null) {
                                String userId = user.getUid();
                                saveUserDataToRealtimeDB(userId);
                            }
                        } else {
                            Toast.makeText(SignUpActivity.this, "Registration Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
        });

        dialog.show();
    }


    private void registerUserInFirebase() {
        DatabaseReference studentsRef = FirebaseDatabase.getInstance().getReference("Users/Student");
        String lastThreeDigits = enrollmentNumber.substring(enrollmentNumber.length() - 3);

        studentsRef.orderByChild("enrollmentNumber")
                .startAt("").endAt(enrollmentNumber)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        boolean enrollmentExists = false;
                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            UserModel user = snapshot.getValue(UserModel.class);
                            if (user != null && user.getEnrollmentNumber() != null && user.getEnrollmentNumber().endsWith(lastThreeDigits)) {
                                enrollmentExists = true;
                                break;
                            }
                        }

                        if (enrollmentExists) {
                            Toast.makeText(SignUpActivity.this, "Enrollment number with last 3 digits already exists.", Toast.LENGTH_LONG).show();
                        } else {
                            // Proceed with registration
                            mAuth.createUserWithEmailAndPassword(emailAddress, pass)
                                    .addOnCompleteListener(SignUpActivity.this, task -> {
                                        if (task.isSuccessful()) {
                                            FirebaseUser user = mAuth.getCurrentUser();
                                            if (user != null) {
                                                String userId = user.getUid();
                                                saveUserDataToRealtimeDB(userId);
                                            }
                                        } else {
                                            Toast.makeText(SignUpActivity.this, "Registration Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                                        }
                                    });
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        Toast.makeText(SignUpActivity.this, "Database error: " + databaseError.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }
}
