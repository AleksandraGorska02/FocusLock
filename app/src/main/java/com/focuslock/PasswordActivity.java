package com.focuslock;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class PasswordActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_password);

        EditText etPassword = findViewById(R.id.et_password);
        Button btnStart = findViewById(R.id.btn_start_app);

        btnStart.setOnClickListener(v -> {
            String password = etPassword.getText().toString();

            if (password.length() < 4) {
                Toast.makeText(this, "Password is too short!", Toast.LENGTH_SHORT).show();
                return;
            }

            // Save the password securely (Using standard Prefs for simplicity here)
            SharedPreferences prefs = getSharedPreferences("FocusLockSettings", MODE_PRIVATE);
            prefs.edit().putString("master_password", password).apply();

            // Navigate to the Dashboard
            Intent intent = new Intent(PasswordActivity.this, DashboardActivity.class);
            startActivity(intent);
            finish(); // Prevents going back to this screen
        });
    }
}