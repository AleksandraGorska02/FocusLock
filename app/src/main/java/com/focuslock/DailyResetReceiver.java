package com.focuslock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

public class DailyResetReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d("FocusLock", "Daily reset triggered! Resetting all timers to 0.");

        SharedPreferences prefs = context.getSharedPreferences("FocusLockSettings", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        // 1. Reset Instagram
        editor.putInt("used_ig_app", 0);
        editor.putInt("used_ig_shorts", 0);
        editor.putInt("used_ig_app_seconds", 0);
        editor.putInt("used_ig_shorts_seconds", 0);

        // 2. Reset Facebook
        editor.putInt("used_fb_app", 0);
        editor.putInt("used_fb_reels", 0);
        editor.putInt("used_fb_app_seconds", 0);
        editor.putInt("used_fb_reels_seconds", 0);

        // 3. Reset YouTube
        editor.putInt("used_yt_app", 0);
        editor.putInt("used_yt_shorts", 0);
        editor.putInt("used_yt_app_seconds", 0);
        editor.putInt("used_yt_shorts_seconds", 0);

        editor.apply();
    }
}