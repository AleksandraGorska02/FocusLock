package com.focuslock;

import android.accessibilityservice.AccessibilityService;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;

// Import your blockers
import com.focuslock.blockers.FacebookBlocker;
import com.focuslock.blockers.InstagramBlocker;
import com.focuslock.blockers.YouTubeBlocker;

import java.util.Calendar;
// import com.focuslock.blockers.InstagramBlocker; // Add this when you create it

public class BlockerService extends AccessibilityService {

    private FacebookBlocker fbBlocker;
    private YouTubeBlocker ytBlocker;
    // private InstagramBlocker igBlocker;
    private InstagramBlocker igBlocker;

    private Handler timerHandler = new Handler(Looper.getMainLooper());
    private Runnable timerRunnable;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();

        // 1. Initialize the logic classes
        fbBlocker = new FacebookBlocker(this);
        ytBlocker = new YouTubeBlocker(this);
        igBlocker = new InstagramBlocker(this);
        // igBlocker = new InstagramBlocker(this);

        // 2. Start Service Stuff
        startForegroundNotification();
        startTimer();
        scheduleDailyReset();
    }
    private void scheduleDailyReset() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, DailyResetReceiver.class);

        // FLAG_IMMUTABLE is required for Android 12+ (API 31+)
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Set the calendar to exactly 3:00 AM
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(System.currentTimeMillis());
        calendar.set(Calendar.HOUR_OF_DAY, 3);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        // If it's already past 3:00 AM today, schedule it for 3:00 AM tomorrow
        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }

        Log.d("FocusLock", "Scheduling daily reset for: " + calendar.getTime().toString());

        // Set an inexact repeating alarm (Android will optimize this to save battery)
        // It will fire around 3:00 AM every single day.
        alarmManager.setRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY, // Repeat every 24 hours
                pendingIntent
        );
    }
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Filter noise first
        if (event.getPackageName() != null) {
            String pkg = event.getPackageName().toString();
            if (pkg.equals("com.android.systemui") || pkg.contains("keyboard")) return;
        }

        // Pass event to all blockers
        if (fbBlocker != null) fbBlocker.onEvent(event);
        if (ytBlocker != null) ytBlocker.onEvent(event);
        if (igBlocker != null) igBlocker.onEvent(event);
        // if (igBlocker != null) igBlocker.onEvent(event);
    }

    private void startTimer() {
        timerRunnable = new Runnable() {
            @Override
            public void run() {
                // Run the timer logic for all blockers
                if (fbBlocker != null) fbBlocker.onSecondTick();
                if (ytBlocker != null) ytBlocker.onSecondTick();
                if (igBlocker != null) igBlocker.onSecondTick();

                timerHandler.postDelayed(this, 1000);
            }
        };
        timerHandler.post(timerRunnable);
    }

    private void startForegroundNotification() {
        String CHANNEL_ID = "focus_lock_channel";
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "FocusLock", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);

        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("FocusLock Active")
                .setContentText("Monitoring usage...")
                .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                .build();

        // FIX FOR ANDROID 14+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, notification);
        }
    }

    @Override
    public void onInterrupt() {}
}