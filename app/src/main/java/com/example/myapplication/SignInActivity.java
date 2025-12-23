package com.example.myapplication;

import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.method.PasswordTransformationMethod;
import android.text.method.SingleLineTransformationMethod;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class SignInActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "UserPrefs";
    private static final String USER_TYPE_KEY = "userType";

    private EditText input1, input2;
    private Button signInButton;
    private ImageView roleImage, passwordToggle;
    private TextView createAccount, forgotPassword;

    private String role;
    private boolean passwordVisible = false;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_in);

        input1 = findViewById(R.id.input1);
        input2 = findViewById(R.id.input2);
        signInButton = findViewById(R.id.sign_in_button);
        roleImage = findViewById(R.id.role_image);
        createAccount = findViewById(R.id.create_account);
        passwordToggle = findViewById(R.id.password_toggle);
        forgotPassword = findViewById(R.id.forgot_password);
        TextView helpLink = findViewById(R.id.help_link);
        TextView aboutLink = findViewById(R.id.about_link);

        role = getIntent().getStringExtra("role");
        mAuth = FirebaseAuth.getInstance();

        if ("Teacher".equals(role)) {
            input1.setHint("Teacher ID");
            roleImage.setImageResource(R.drawable.teacher);
            signInButton.setBackgroundTintList(getResources().getColorStateList(R.color.teacher_color));
            input1.setFilters(new InputFilter[]{new InputFilter.LengthFilter(13)});
        } else {
            input1.setHint("Enrollment Number");
            roleImage.setImageResource(R.drawable.student);
            signInButton.setBackgroundTintList(getResources().getColorStateList(R.color.student_color));
            input1.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            input1.setFilters(new InputFilter[]{new InputFilter.LengthFilter(10)});
        }

        createAccount.setOnClickListener(v -> {
            Intent intent = new Intent(SignInActivity.this, SignUpActivity.class);
            intent.putExtra("role", role);
            startActivity(intent);
        });

        signInButton.setOnClickListener(v -> {
            String idOrEnrollment = input1.getText().toString().trim();
            String password = input2.getText().toString().trim();

            if (idOrEnrollment.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill in both fields", Toast.LENGTH_SHORT).show();
            } else {
                checkUserExists(idOrEnrollment, password, role);
            }
        });

        input2.setOnFocusChangeListener((v, hasFocus) -> {
            passwordToggle.setVisibility(hasFocus ? View.VISIBLE : View.GONE);
        });

        passwordToggle.setOnClickListener(v -> {
            passwordVisible = !passwordVisible;
            input2.setTransformationMethod(passwordVisible ? new SingleLineTransformationMethod() : new PasswordTransformationMethod());
            passwordToggle.setImageResource(passwordVisible ? R.drawable.open_eye : R.drawable.hide_eye);
            input2.setSelection(input2.getText().length());
        });

        forgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(SignInActivity.this, ForgotPasswordActivity.class);
            intent.putExtra("role", role);
            startActivity(intent);
        });
        helpLink.setOnClickListener(v -> startActivity(new Intent(SignInActivity.this, HelpActivity.class)));
        aboutLink.setOnClickListener(v -> startActivity(new Intent(SignInActivity.this, AboutUsActivity.class)));
    }

    private void checkUserExists(String idOrEnrollment, String password, String role) {
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("Users").child(role);
        usersRef.orderByChild(role.equals("Teacher") ? "teacherID" : "enrollmentNumber")
                .equalTo(idOrEnrollment) // Use equalTo to find the exact match
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            for (DataSnapshot userSnapshot : dataSnapshot.getChildren()) {
                                UserModel user = userSnapshot.getValue(UserModel.class);
                                if (user != null) {
                                    // Now that we've found the user by their FULL ID,
                                    // attempt Firebase authentication with their email and the entered password.
                                    mAuth.signInWithEmailAndPassword(user.getEmail(), password)
                                            .addOnCompleteListener(SignInActivity.this, task -> {
                                                if (task.isSuccessful()) {
                                                    saveUserType(role);
                                                    showSignInPopup();
                                                } else {
                                                    Toast.makeText(SignInActivity.this, "Authentication failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                                                }
                                            });
                                    return; // User found and login attempted, exit the listener
                                }
                            }
                        }
                        // If no user with the exact ID/Enrollment is found
                        Toast.makeText(SignInActivity.this, role.equals("Teacher") ? "Invalid Teacher ID." : "Invalid Enrollment Number.", Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        Toast.makeText(SignInActivity.this, "Database error: " + databaseError.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserType(String role) {
        SharedPreferences sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        sharedPreferences.edit().putString(USER_TYPE_KEY, role.toLowerCase()).apply();
    }

    private void showSignInPopup() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.popup_sign_in_success);
        dialog.setCancelable(false);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));

        Animation animation = AnimationUtils.loadAnimation(this, R.anim.zoom_in_animation);
        dialog.findViewById(R.id.popup_container).startAnimation(animation);

        dialog.findViewById(R.id.popup_ok_button).setOnClickListener(v -> {
            dialog.dismiss();
            navigateToHome();
        });
        dialog.show();
    }

    private void navigateToHome() {
        Intent intent = new Intent(SignInActivity.this, HomeActivity.class);
        intent.putExtra("showAnimation", true);
        startActivity(intent);
        finish();
    }
}