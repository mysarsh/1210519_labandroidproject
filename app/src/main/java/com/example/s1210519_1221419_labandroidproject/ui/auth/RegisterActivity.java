package com.example.s1210519_labandroidproject.ui.auth;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.s1210519_labandroidproject.R;
import com.example.s1210519_labandroidproject.database.DatabaseHelper;

public class RegisterActivity extends AppCompatActivity {

    DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Set up the registration form layout
        setContentView(R.layout.activity_register);

        db = new DatabaseHelper(this);

        EditText etFirstName = findViewById(R.id.etFirstName);
        EditText etLastName = findViewById(R.id.etLastName);
        EditText etEmail = findViewById(R.id.etRegisterEmail);
        EditText etPassword = findViewById(R.id.etRegisterPassword);
        EditText etConfirmPassword = findViewById(R.id.etConfirmPassword);
        Button btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(v -> {
            String firstName = etFirstName.getText().toString().trim();
            String lastName = etLastName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            String confirmPassword = etConfirmPassword.getText().toString().trim();

            // Reset errors and colors
            resetFieldColors(etFirstName, etLastName, etEmail, etPassword, etConfirmPassword);

            boolean isValid = true;

            // Validate first name
            if (firstName.length() < 3 || firstName.length() > 10) {
                etFirstName.setError("First name must be 3-10 characters");
                setFieldErrorColor(etFirstName);
                isValid = false;
            }

            // Validate last name
            if (lastName.length() < 3 || lastName.length() > 10) {
                etLastName.setError("Last name must be 3-10 characters");
                setFieldErrorColor(etLastName);
                isValid = false;
            }

            // Validate email format
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.setError("Invalid email format");
                setFieldErrorColor(etEmail);
                isValid = false;
            }

            // Validate password length
            if (password.length() < 6 || password.length() > 12) {
                etPassword.setError("Password must be 6-12 characters");
                setFieldErrorColor(etPassword);
                isValid = false;
            }

            // Validate password strength
            if (!password.matches(".*[0-9].*") || !password.matches(".*[A-Z].*") || !password.matches(".*[a-z].*")) {
                etPassword.setError("Password must contain uppercase, lowercase, and number");
                setFieldErrorColor(etPassword);
                isValid = false;
            }

            // Validate confirm password
            if (!password.equals(confirmPassword)) {
                etConfirmPassword.setError("Passwords do not match");
                setFieldErrorColor(etConfirmPassword);
                isValid = false;
            }

            // If all valid, register
            if (isValid) {
                if (db.insertUser(email, firstName, lastName, password)) {
                    // Seed default categories for this user
                    db.insertCategory(email, "Salary", "income");
                    db.insertCategory(email, "Scholarship", "income");
                    db.insertCategory(email, "Other", "income");

                    db.insertCategory(email, "Food", "expense");
                    db.insertCategory(email, "Bills", "expense");
                    db.insertCategory(email, "Entertainment", "expense");
                    db.insertCategory(email, "Transport", "expense");

                    Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show();
                    finish(); // Go back to LoginActivity
                } else {
                    Toast.makeText(this, "Email already exists!", Toast.LENGTH_SHORT).show();
                    setFieldErrorColor(etEmail);
                }
            }
        });
    }

    private void resetFieldColors(EditText... fields) {
        for (EditText field : fields) {
            field.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.darker_gray));
        }
    }

    private void setFieldErrorColor(EditText field) {
        field.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.holo_red_light));
    }
}
