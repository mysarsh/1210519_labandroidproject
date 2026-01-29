package com.example.s1210519_labandroidproject.ui.auth;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.example.s1210519_labandroidproject.R;
import com.example.s1210519_labandroidproject.database.DatabaseHelper;
import com.example.s1210519_labandroidproject.ui.main.MainActivity;

public class LoginActivity extends AppCompatActivity {

    DatabaseHelper db;
    SharedPreferences sharedPreferences;
    SharedPreferences.Editor editor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Check and apply dark mode theme based on user preference
        SharedPreferences appPrefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        boolean isDarkMode = appPrefs.getBoolean("theme_dark", false);
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
        
        setContentView(R.layout.activity_login1);

        db = new DatabaseHelper(this);

        EditText etEmail = findViewById(R.id.etEmail);
        EditText etPassword = findViewById(R.id.etPassword);
        CheckBox cbRemember = findViewById(R.id.cbRememberMe);
        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnRegister = findViewById(R.id.btnRegister);

        sharedPreferences = getSharedPreferences("user_prefs", MODE_PRIVATE);
        editor = sharedPreferences.edit();

        // Auto-fill email if Remember Me was checked
        String savedEmail = sharedPreferences.getString("email", "");
        if (!savedEmail.isEmpty()) {
            etEmail.setText(savedEmail);
            cbRemember.setChecked(true);
        }

        // Login button click
        btnLogin.setOnClickListener(v -> {
            // Validate and attempt login
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Enter email and password", Toast.LENGTH_SHORT).show();
                return;
            }

            if (db.checkUser(email, password)) {
                // Save email if Remember Me checked
                if (cbRemember.isChecked()) {
                    editor.putString("email", email);
                } else {
                    editor.remove("email");
                }
                // Save current logged-in user
                editor.putString("logged_in_email", email);
                editor.apply();

                // Open MainActivity
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                finish();
            } else {
                Toast.makeText(this, "Invalid email or password", Toast.LENGTH_SHORT).show();
            }
        });

        // Register button click
        btnRegister.setOnClickListener(v -> startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
    }
}
