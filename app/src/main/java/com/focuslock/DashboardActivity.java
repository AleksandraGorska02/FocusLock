package com.focuslock;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class DashboardActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        Button btnReconfigure = findViewById(R.id.btn_reconfigure);
        btnReconfigure.setOnClickListener(v -> showPasswordDialog());
    }

    // Add this NEW method
    @Override
    protected void onResume() {
        super.onResume();
        // This runs every time the screen becomes visible
        updateTimers();
    }
    private void showPasswordDialog() {
        // 1. Create an input field for the password
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setHint("Enter Master Password");

        // 2. Build the Alert Dialog
        new AlertDialog.Builder(this)
                .setTitle("Security Check")
                .setMessage("Enter your password to change settings.")
                .setView(input) // Add the input field to the dialog
                .setPositiveButton("Unlock", (dialog, which) -> {
                    String enteredPassword = input.getText().toString();
                    verifyPassword(enteredPassword);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
    private void verifyPassword(String enteredPassword) {
        SharedPreferences prefs = getSharedPreferences("FocusLockSettings", MODE_PRIVATE);
        String savedPassword = prefs.getString("master_password", "");

        if (enteredPassword.equals(savedPassword)) {
            // Password Correct: Go to Config Screen
            Intent intent = new Intent(DashboardActivity.this, MainActivity.class);

            // NEW: Add a flag so MainActivity knows we came from the unlocked Dashboard
            intent.putExtra("from_dashboard", true);

            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, "Incorrect Password!", Toast.LENGTH_SHORT).show();
        }
    }
    private void updateTimers() {
        SharedPreferences prefs = getSharedPreferences("FocusLockSettings", MODE_PRIVATE);

        // Helper to format the string "Platform: Used / Limit min"
        setTimerText(R.id.tv_ig_app_timer, "Instagram",
                prefs.getInt("used_ig_app", 0),
                prefs.getInt("limit_ig_app", 0));

        setTimerText(R.id.tv_ig_shorts_timer, "IG Reels",
                prefs.getInt("used_ig_shorts", 0),
                prefs.getInt("limit_ig_shorts", 0));

        setTimerText(R.id.tv_yt_app_timer, "YouTube",
                prefs.getInt("used_yt_app", 0),
                prefs.getInt("limit_yt_app", 0));

        setTimerText(R.id.tv_yt_shorts_timer, "YT Shorts",
                prefs.getInt("used_yt_shorts", 0),
                prefs.getInt("limit_yt_shorts", 0));

        setTimerText(R.id.tv_fb_app_timer, "Facebook",
                prefs.getInt("used_fb_app", 0),
                prefs.getInt("limit_fb_app", 0));

        setTimerText(R.id.tv_fb_shorts_timer, "FB Reels",
                prefs.getInt("used_fb_shorts", 0),
                prefs.getInt("limit_fb_shorts", 0));
    }

    private void setTimerText(int textViewId, String label, int used, int limit) {
        TextView tv = findViewById(textViewId);
        // Format: "Instagram: 5 / 30 min"
        String text = String.format("%s: %d / %d min", label, used, limit);
        tv.setText(text);
    }
}