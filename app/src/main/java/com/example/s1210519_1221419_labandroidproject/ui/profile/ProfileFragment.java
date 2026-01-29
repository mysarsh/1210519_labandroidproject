package com.example.s1210519_labandroidproject.ui.profile;


import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.s1210519_labandroidproject.R;
import com.example.s1210519_labandroidproject.database.DatabaseHelper;

public class ProfileFragment extends Fragment {

    private DatabaseHelper db;
    private SharedPreferences prefs;
    private String currentEmail;

    // View mode elements
    private LinearLayout llViewMode;
    private TextView tvFirstName, tvLastName, tvEmail;
    private Button btnEditProfile, btnChangePassword;

    // Edit profile mode elements
    private LinearLayout llEditMode;
    private EditText etFirstNameEdit, etLastNameEdit;
    private TextView tvErrorEdit;
    private Button btnSaveProfile, btnCancelEdit;

    // Change password mode elements
    private LinearLayout llChangePasswordMode;
    private EditText etCurrentPassword, etNewPassword, etConfirmNewPassword;
    private TextView tvErrorPassword;
    private Button btnSavePassword, btnCancelPassword;

    public static ProfileFragment newInstance() {
        // Create a new instance of the profile fragment
        return new ProfileFragment();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialize database and shared preferences
        db = new DatabaseHelper(getContext());
        prefs = getContext().getSharedPreferences("user_prefs", getContext().MODE_PRIVATE);
        currentEmail = prefs.getString("logged_in_email", "");

        // Initialize view elements
        initializeViews(view);

        // Load user profile
        loadProfile();

        // Set up listeners
        setupListeners();
    }

    private void initializeViews(View view) {
        // View mode
        llViewMode = view.findViewById(R.id.llViewMode);
        tvFirstName = view.findViewById(R.id.tvFirstName);
        tvLastName = view.findViewById(R.id.tvLastName);
        tvEmail = view.findViewById(R.id.tvEmail);
        btnEditProfile = view.findViewById(R.id.btnEditProfile);
        btnChangePassword = view.findViewById(R.id.btnChangePassword);

        // Edit mode
        llEditMode = view.findViewById(R.id.llEditMode);
        etFirstNameEdit = view.findViewById(R.id.etFirstNameEdit);
        etLastNameEdit = view.findViewById(R.id.etLastNameEdit);
        tvErrorEdit = view.findViewById(R.id.tvErrorEdit);
        btnSaveProfile = view.findViewById(R.id.btnSaveProfile);
        btnCancelEdit = view.findViewById(R.id.btnCancelEdit);

        // Change password mode
        llChangePasswordMode = view.findViewById(R.id.llChangePasswordMode);
        etCurrentPassword = view.findViewById(R.id.etCurrentPassword);
        etNewPassword = view.findViewById(R.id.etNewPassword);
        etConfirmNewPassword = view.findViewById(R.id.etConfirmNewPassword);
        tvErrorPassword = view.findViewById(R.id.tvErrorPassword);
        btnSavePassword = view.findViewById(R.id.btnSavePassword);
        btnCancelPassword = view.findViewById(R.id.btnCancelPassword);
    }

    private void loadProfile() {
        Cursor c = db.getUserProfile(currentEmail);
        if (c.getCount() > 0) {
            c.moveToFirst();
            String firstName = c.getString(0);
            String lastName = c.getString(1);
            String email = c.getString(2);

            tvFirstName.setText(firstName);
            tvLastName.setText(lastName);
            tvEmail.setText(email);

            // Set edit fields with current values
            etFirstNameEdit.setText(firstName);
            etLastNameEdit.setText(lastName);
        }
        c.close();
    }

    private void setupListeners() {
        btnEditProfile.setOnClickListener(v -> showEditMode());
        btnChangePassword.setOnClickListener(v -> showChangePasswordMode());

        btnCancelEdit.setOnClickListener(v -> showViewMode());
        btnSaveProfile.setOnClickListener(v -> saveProfile());

        btnCancelPassword.setOnClickListener(v -> showViewMode());
        btnSavePassword.setOnClickListener(v -> savePassword());
    }

    private void showViewMode() {
        llViewMode.setVisibility(View.VISIBLE);
        llEditMode.setVisibility(View.GONE);
        llChangePasswordMode.setVisibility(View.GONE);
        tvErrorEdit.setText("");
        tvErrorPassword.setText("");
    }

    private void showEditMode() {
        llViewMode.setVisibility(View.GONE);
        llEditMode.setVisibility(View.VISIBLE);
        llChangePasswordMode.setVisibility(View.GONE);
        tvErrorEdit.setText("");
    }

    private void showChangePasswordMode() {
        llViewMode.setVisibility(View.GONE);
        llEditMode.setVisibility(View.GONE);
        llChangePasswordMode.setVisibility(View.VISIBLE);
        etCurrentPassword.setText("");
        etNewPassword.setText("");
        etConfirmNewPassword.setText("");
        tvErrorPassword.setText("");
    }

    private void saveProfile() {
        String firstName = etFirstNameEdit.getText().toString().trim();
        String lastName = etLastNameEdit.getText().toString().trim();

        // Validate
        tvErrorEdit.setText("");
        if (firstName.isEmpty() || lastName.isEmpty()) {
            tvErrorEdit.setText("Please fill in all fields");
            return;
        }

        if (firstName.length() < 3 || firstName.length() > 10) {
            tvErrorEdit.setText("First name must be 3-10 characters");
            return;
        }

        if (lastName.length() < 3 || lastName.length() > 10) {
            tvErrorEdit.setText("Last name must be 3-10 characters");
            return;
        }

        // Update in database
        if (db.updateUserProfile(currentEmail, firstName, lastName)) {
            Toast.makeText(getContext(), "Profile updated successfully", Toast.LENGTH_SHORT).show();
            loadProfile();
            showViewMode();
        } else {
            tvErrorEdit.setText("Failed to update profile");
        }
    }

    private void savePassword() {
        String currentPassword = etCurrentPassword.getText().toString();
        String newPassword = etNewPassword.getText().toString();
        String confirmPassword = etConfirmNewPassword.getText().toString();

        // Validate
        tvErrorPassword.setText("");
        if (currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
            tvErrorPassword.setText("Please fill in all fields");
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            tvErrorPassword.setText("Passwords do not match");
            return;
        }

        if (newPassword.length() < 6 || newPassword.length() > 12) {
            tvErrorPassword.setText("Password must be 6-12 characters");
            return;
        }

        // Check password complexity
        boolean hasUpper = !newPassword.equals(newPassword.toLowerCase());
        boolean hasLower = !newPassword.equals(newPassword.toUpperCase());
        boolean hasDigit = newPassword.matches(".*\\d.*");

        if (!hasUpper || !hasLower || !hasDigit) {
            tvErrorPassword.setText("Password must contain uppercase, lowercase, and number");
            return;
        }

        // Change password
        if (db.changePassword(currentEmail, currentPassword, newPassword)) {
            Toast.makeText(getContext(), "Password changed successfully", Toast.LENGTH_SHORT).show();
            showViewMode();
        } else {
            tvErrorPassword.setText("Current password is incorrect");
        }
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

}