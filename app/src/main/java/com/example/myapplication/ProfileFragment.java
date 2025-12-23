package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.Html;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class ProfileFragment extends Fragment {

    private static final String PREFS_NAME = "UserPrefs";
    private static final String USER_TYPE_KEY = "userType";
    private static final String TAG = "ProfileFragment";

    private TextView profileInitials, profileName, profileEmail, profileId, profileRoleDisplay, profileJoinedDate, profileMobile;
    private DatabaseReference databaseReference;
    private String role;
    private ScrollView scrollView;
    private boolean isViewCreated = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        profileInitials = view.findViewById(R.id.profile_initials);
        profileName = view.findViewById(R.id.profile_name);
        profileEmail = view.findViewById(R.id.profile_email);
        profileId = view.findViewById(R.id.profile_id);
        profileRoleDisplay = view.findViewById(R.id.profile_role_display);
        profileJoinedDate = view.findViewById(R.id.profile_joined_date);
        profileMobile = view.findViewById(R.id.profile_mobile);
        scrollView = view.findViewById(R.id.profile_scroll_view);

        SharedPreferences sharedPreferences = getActivity().getSharedPreferences(PREFS_NAME, getActivity().MODE_PRIVATE);
        role = sharedPreferences.getString(USER_TYPE_KEY, "");
        Log.d(TAG, "User Role from SharedPreferences: " + role);

        if (role == null || role.isEmpty()) {
            Log.d(TAG, "Role is empty, will try both paths");
            role = "teacher";
        }

        updateRoleText();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(getActivity(), "User not authenticated", Toast.LENGTH_SHORT).show();
            Log.d(TAG, "User is null, not authenticated");
            Intent intent = new Intent(getActivity(), SecondActivity.class);
            startActivity(intent);
            getActivity().finish();
            return view;
        } else {
            Log.d(TAG, "User ID: " + user.getUid());
        }

        String userId = user.getUid();
        String dbRole = role.substring(0, 1).toUpperCase() + role.substring(1);
        databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(dbRole).child(userId);
        Log.d(TAG, "Database Reference: " + databaseReference.toString());

        loadUserProfile(userId, user.getEmail());
        resetScrollView();

        isViewCreated = true;

        return view;
    }

    private void updateRoleText() {
        if (role != null && !role.isEmpty()) {
            profileRoleDisplay.setText(role.toUpperCase());
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isViewCreated) {
            resetScrollView();
        }
    }

    private void resetScrollView() {
        if (scrollView != null) {
            scrollView.post(() -> scrollView.scrollTo(0, 0));
        }
    }

    private void loadUserProfile(String userId, String userEmail) {
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("Users");
        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                boolean userFound = false;

                if (dataSnapshot.child("Teacher").child(userId).exists()) {
                    role = "teacher";
                    userFound = true;
                } else if (dataSnapshot.child("Student").child(userId).exists()) {
                    role = "student";
                    userFound = true;
                }

                if (userFound) {
                    if (getActivity() != null) {
                        SharedPreferences sharedPreferences = getActivity().getSharedPreferences(PREFS_NAME, getActivity().MODE_PRIVATE);
                        SharedPreferences.Editor editor = sharedPreferences.edit();
                        editor.putString(USER_TYPE_KEY, role);
                        editor.apply();
                    }

                    updateRoleText();

                    String dbRole = role.substring(0, 1).toUpperCase()+ role.substring(1);
                    databaseReference = FirebaseDatabase.getInstance().getReference("Users").child(dbRole).child(userId);
                    loadUserDataFromReference(userId, userEmail);
                } else {
                    showDataError();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Error checking user role: " + databaseError.getMessage());
                showDataError();
            }
        });
    }

    private void loadUserDataFromReference(String userId, String userEmail) {
        databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    String firstName = dataSnapshot.child("firstName").getValue(String.class);
                    String lastName = dataSnapshot.child("lastName").getValue(String.class);
                    updateProfileIdTextView(dataSnapshot);

                    Log.d(TAG, "User data retrieved - First Name: " + firstName + ", Last Name: " + lastName);

                    if (firstName != null && lastName != null) {
                        profileName.setText(firstName + " " + lastName);
                        profileEmail.setText(Html.fromHtml(userEmail));
                        String initials = firstName.substring(0, 1).toUpperCase();
                        profileInitials.setText(initials);

                        setProfileCircleColor(firstName + lastName);

                        String joinedDate = dataSnapshot.child("joinedDate").getValue(String.class);
                        if (joinedDate != null) {
                            profileJoinedDate.setText(Html.fromHtml(joinedDate));
                        } else {
                            profileJoinedDate.setText("Joined: Not Available");
                        }

                        String mobile = dataSnapshot.child("mobileNumber").getValue(String.class);
                        if (mobile != null) {
                            profileMobile.setText(Html.fromHtml(mobile));
                        } else {
                            profileMobile.setText("Mobile: Not Available");
                        }

                        Log.d(TAG, "Profile updated successfully");
                    } else {
                        Log.e(TAG, "First or last name is null for user: " + userId);
                        showDataError();
                    }
                } else {
                    Log.d(TAG, "Profile data not found at path: " + databaseReference.toString());
                    showDataError();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Database Error: " + databaseError.getMessage());
                showDataError();
            }
        });
    }

    private void setProfileCircleColor(String name) {
        int hash = name.hashCode();

        int[] colors = new int[]{
                0xFF1976D2,
                0xFF388E3C,
                0xFFE64A19,
                0xFF7B1FA2,
                0xFFC2185B,
                0xFF512DA8,
                0xFF455A64,
                0xFF00796B,
                0xFFF57C00,
                0xFF303F9F
        };

        int colorIndex = Math.abs(hash) % colors.length;
        int backgroundColor = colors[colorIndex];

        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(backgroundColor);

        profileInitials.setBackground(shape);
    }

    private void showDataError() {
        Log.e(TAG, "Could not find user data in any path");
        if (getActivity() != null) {
            Toast.makeText(getActivity(), "Could not load profile data", Toast.LENGTH_SHORT).show();

            profileName.setText("User");
            profileEmail.setText("No email available");
            profileId.setText("ID: Not Available");
            profileInitials.setText("U");
            profileRoleDisplay.setText("ROLE: UNKNOWN");
            profileJoinedDate.setText("Joined: Not Available");
            profileMobile.setText("Mobile: Not Available");

            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(0xFF757575);
            profileInitials.setBackground(shape);
        }
    }

    private void updateProfileIdTextView(DataSnapshot dataSnapshot) {
        String idField = null;
        if ("teacher".equalsIgnoreCase(role)) {
            idField = dataSnapshot.child("teacherID").getValue(String.class);
            if (idField != null) {
                profileId.setText(Html.fromHtml(idField));
            } else {
                profileId.setText("Teacher ID: Not Available");
            }
        } else {
            idField = dataSnapshot.child("enrollmentNumber").getValue(String.class);
            if (idField != null) {
                profileId.setText(Html.fromHtml(idField));
            } else {
                profileId.setText("Enrollment Number: Not Available");
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        isViewCreated = false;
    }
}