package com.focuslock;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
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
        updateDashboardVisuals();
        // This runs every time the screen becomes visible
        updateTimers();
    }
    private void showPasswordDialog() {
        // 1. Inflate the custom layout
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_password, null);

        // 2. Find the views inside the custom layout
        EditText input = dialogView.findViewById(R.id.et_dialog_password);
        Button btnCancel = dialogView.findViewById(R.id.btn_dialog_cancel);
        Button btnUnlock = dialogView.findViewById(R.id.btn_dialog_unlock);

        // 3. Build the Alert Dialog with the custom view
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        // Make the default Alert Dialog background transparent so the pixel_box_bg is visible
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        // 4. Set click listeners for the custom buttons
        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnUnlock.setOnClickListener(v -> {
            String enteredPassword = input.getText().toString();
            verifyPassword(enteredPassword);
            dialog.dismiss();
        });

        // 5. Show the dialog
        dialog.show();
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
                prefs.getInt("used_fb_reels", 0),
                prefs.getInt("limit_fb_reels", 0));
    }

    private void setTimerText(int textViewId, String label, int used, int limit) {
        TextView tv = findViewById(textViewId);
        // Format: "Instagram: 5 / 30 min"
        String text = String.format("%s: %d / %d min", label, used, limit);
        tv.setText(text);
    }

    private void updateDashboardVisuals() {
        SharedPreferences prefs = getSharedPreferences("FocusLockSettings", MODE_PRIVATE);

        // YouTube
        formatDashboardText(findViewById(R.id.tv_yt_app_timer), prefs.getBoolean("enable_yt_app", true));
        formatDashboardText(findViewById(R.id.tv_yt_shorts_timer), prefs.getBoolean("enable_yt_shorts", true));

        // Instagram
        formatDashboardText(findViewById(R.id.tv_ig_app_timer), prefs.getBoolean("enable_ig_app", true));
        formatDashboardText(findViewById(R.id.tv_ig_shorts_timer), prefs.getBoolean("enable_ig_shorts", true));

        // Facebook
        formatDashboardText(findViewById(R.id.tv_fb_app_timer), prefs.getBoolean("enable_fb_app", true));
        formatDashboardText(findViewById(R.id.tv_fb_shorts_timer), prefs.getBoolean("enable_fb_shorts", true));
    }

    private void formatDashboardText(TextView textView, boolean isEnabled) {
        if (isEnabled) {
            // Normal State
            textView.setAlpha(1.0f);
            textView.setPaintFlags(textView.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
        } else {
            // Disabled State: Cross it out and fade it
            textView.setAlpha(0.3f); // Even dimmer than the config screen for focus
            textView.setPaintFlags(textView.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);

            // Optional: Change the text to show it's OFF
            String currentText = textView.getText().toString();
            if (!currentText.contains("[OFF]")) {
                textView.setText(currentText + " [OFF]");
            }
        }
    }
}