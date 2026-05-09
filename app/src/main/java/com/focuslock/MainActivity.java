package com.focuslock; // Ensure this matches your package name!

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    // Define UI inputs


    // Inputs
    private EditText etYtApp, etYtShorts, etIgApp, etIgShorts, etFbApp, etFbReels; // Added FB
    // Switches
    private Switch swYtApp, swYtShorts, swIgApp, swIgShorts, swFbApp, swFbReels;


    private Button btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // --- NEW ROUTING LOGIC ---
        SharedPreferences prefs = getSharedPreferences("FocusLockSettings", MODE_PRIVATE);
        boolean fromDashboard = getIntent().getBooleanExtra("from_dashboard", false);

        // If the app is already set up (has a password) AND we didn't just unlock it from the dashboard
        if (prefs.contains("master_password") && !fromDashboard) {
            // Send them straight to the Dashboard
            startActivity(new Intent(this, DashboardActivity.class));
            finish(); // Close MainActivity so the back button doesn't bring them here
            return;   // Stop running the rest of the onCreate code
        }

        setContentView(R.layout.activity_main);

        // 1. Initialize Views
        etYtApp = findViewById(R.id.et_yt_app_limit);
        etYtShorts = findViewById(R.id.et_yt_shorts_limit);
        swYtApp = findViewById(R.id.switch_yt_app);       // NEW
        swYtShorts = findViewById(R.id.switch_yt_shorts); // NEW

        etIgApp = findViewById(R.id.et_ig_app_limit);
        etIgShorts = findViewById(R.id.et_ig_shorts_limit);
        swIgApp = findViewById(R.id.switch_ig_app);       // NEW
        swIgShorts = findViewById(R.id.switch_ig_shorts); // NEW

        etFbApp = findViewById(R.id.et_fb_app_limit);
        etFbReels = findViewById(R.id.et_fb_reels_limit);
        swFbApp = findViewById(R.id.switch_fb_app);
        swFbReels = findViewById(R.id.switch_fb_reels);

        btnSave = findViewById(R.id.btn_save);

        // 2. Load Saved Data
        loadSavedData();

        applySwitchLogic(swYtApp, etYtApp);
        applySwitchLogic(swYtShorts, etYtShorts);
        applySwitchLogic(swIgApp, etIgApp);
        applySwitchLogic(swIgShorts, etIgShorts);
        applySwitchLogic(swFbApp, etFbApp);
        applySwitchLogic(swFbReels, etFbReels);

        // 3. Save Logic
        btnSave.setOnClickListener(v -> saveLimits());
    }

    private void saveLimits() {
        SharedPreferences prefs = getSharedPreferences("FocusLockSettings", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        // Save Time Limits
        editor.putInt("limit_yt_app", parseInput(etYtApp));
        editor.putInt("limit_yt_shorts", parseInput(etYtShorts));
        editor.putInt("limit_ig_app", parseInput(etIgApp));
        editor.putInt("limit_ig_shorts", parseInput(etIgShorts));

        // Save Switch States (Boolean)
        editor.putBoolean("enable_yt_app", swYtApp.isChecked());
        editor.putBoolean("enable_yt_shorts", swYtShorts.isChecked());
        editor.putBoolean("enable_ig_app", swIgApp.isChecked());
        editor.putBoolean("enable_ig_shorts", swIgShorts.isChecked());

        editor.putInt("limit_fb_app", parseInput(etFbApp));
        editor.putInt("limit_fb_reels", parseInput(etFbReels));
        editor.putBoolean("enable_fb_app", swFbApp.isChecked());
        editor.putBoolean("enable_fb_reels", swFbReels.isChecked());

        editor.apply();

        // Redirect logic (Same as before)
        if (prefs.contains("master_password")) {
            startActivity(new Intent(MainActivity.this, DashboardActivity.class));
        } else {
            startActivity(new Intent(MainActivity.this, PasswordActivity.class));
        }
        finish();
    }

    private void loadSavedData() {
        SharedPreferences prefs = getSharedPreferences("FocusLockSettings", MODE_PRIVATE);

        // Load Integers
        etYtApp.setText(String.valueOf(prefs.getInt("limit_yt_app", 0)));
        etYtShorts.setText(String.valueOf(prefs.getInt("limit_yt_shorts", 0)));
        etIgApp.setText(String.valueOf(prefs.getInt("limit_ig_app", 0)));
        etIgShorts.setText(String.valueOf(prefs.getInt("limit_ig_shorts", 0)));

        // Load Switches (Default to true if not found)
        swYtApp.setChecked(prefs.getBoolean("enable_yt_app", true));
        swYtShorts.setChecked(prefs.getBoolean("enable_yt_shorts", true));
        swIgApp.setChecked(prefs.getBoolean("enable_ig_app", true));
        swIgShorts.setChecked(prefs.getBoolean("enable_ig_shorts", true));


        etFbApp.setText(String.valueOf(prefs.getInt("limit_fb_app", 0)));
        etFbReels.setText(String.valueOf(prefs.getInt("limit_fb_reels", 0)));
        swFbApp.setChecked(prefs.getBoolean("enable_fb_app", true));
        swFbReels.setChecked(prefs.getBoolean("enable_fb_reels", true));
    }

    // Helper to convert Text to Integer safely
    private int parseInput(EditText editText) {
        String text = editText.getText().toString();
        if (text.isEmpty()) return 0; // If empty, assume 0 minutes
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void applySwitchLogic(Switch toggleSwitch, EditText linkedInput) {
        // Initial state update based on loaded data
        updateInputVisuals(toggleSwitch.isChecked(), linkedInput);

        // Listen for changes
        toggleSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                updateInputVisuals(isChecked, linkedInput)
        );
    }

    private void updateInputVisuals(boolean isChecked, EditText input) {
        if (isChecked) {
            input.setEnabled(true);
            input.setAlpha(1.0f);
            input.setPaintFlags(input.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
        } else {
            input.setEnabled(false);
            input.setAlpha(0.4f); // Dimmed look
            input.setPaintFlags(input.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG); // Cross out
        }
    }
}