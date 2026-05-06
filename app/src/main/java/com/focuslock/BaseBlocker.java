package com.focuslock;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

public abstract class BaseBlocker {

    public AccessibilityService service;
    public Context context;

    // ANTI-SPAM VARIABLES
    private long lastBlockTime = 0;
    private long lastToastTime = 0;

    public BaseBlocker(AccessibilityService service) {
        this.service = service;
        this.context = service.getApplicationContext();
    }

    public abstract void onEvent(AccessibilityEvent event);
    public abstract void onSecondTick();

    protected void incrementTime(String key) {
        SharedPreferences prefs = context.getSharedPreferences("FocusLockSettings", Context.MODE_PRIVATE);
        int currentSeconds = prefs.getInt(key + "_seconds", 0);
        currentSeconds++;

        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(key + "_seconds", currentSeconds);
        editor.putInt(key, currentSeconds / 60);
        editor.apply();
    }

    // CHANGED: Returns TRUE if we actually blocked something
    public boolean checkBlockingRules(String enableKey, String usedKey, String limitKey, boolean isSubFeature) {
        // 1. Cooldown Check: Don't block again if we just blocked 2 seconds ago
        if (System.currentTimeMillis() - lastBlockTime < 2000) {
            return false;
        }

        SharedPreferences prefs = context.getSharedPreferences("FocusLockSettings", Context.MODE_PRIVATE);

        if (prefs.getBoolean(enableKey, true)) {
            int used = prefs.getInt(usedKey, 0);
            int limit = prefs.getInt(limitKey, 0);

            if (limit > 0 && used >= limit) {
                Log.d("Blocker", "Blocking " + usedKey);

                // Perform Action
                service.performGlobalAction(isSubFeature ? AccessibilityService.GLOBAL_ACTION_BACK : AccessibilityService.GLOBAL_ACTION_HOME);

                // Update Timestamps
                lastBlockTime = System.currentTimeMillis();
                showToast("Limit Reached!");

                return true; // Tell the child class "We triggered a block!"
            }
        }
        return false;
    }

    public void showToast(String message) {
        // Anti-Spam: Only show toast every 5 seconds
        Log.d("TOAST", "showToast:1 ");
        if (SystemClock.elapsedRealtime() - lastToastTime < 5000) return;

        lastToastTime = SystemClock.elapsedRealtime();
        new Handler(Looper.getMainLooper()).post(() ->

                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        );
        Log.d("TOAST", "showToast:1 ");
    }
}