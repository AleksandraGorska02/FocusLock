package com.focuslock;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class DailyResetReceiverTest {

    private Context mockContext;
    private SharedPreferences mockPrefs;
    private SharedPreferences.Editor mockEditor;
    private Intent mockIntent;
    private DailyResetReceiver receiver;

    @Before
    public void setUp() {
        mockContext = mock(Context.class);
        mockPrefs = mock(SharedPreferences.class);
        mockEditor = mock(SharedPreferences.Editor.class);
        mockIntent = mock(Intent.class);

        // Tell the mock context to return our fake SharedPreferences
        when(mockContext.getSharedPreferences("FocusLockSettings", Context.MODE_PRIVATE)).thenReturn(mockPrefs);

        // Tell the fake SharedPreferences to return our fake Editor
        when(mockPrefs.edit()).thenReturn(mockEditor);

        // Ensure the editor chaining works without crashing
        when(mockEditor.putInt(anyString(), anyInt())).thenReturn(mockEditor);

        receiver = new DailyResetReceiver();
    }

    @Test
    public void testOnReceive_ResetsAllAppTimersToZero() {
        // 1. Manually trigger the broadcast receiver
        receiver.onReceive(mockContext, mockIntent);

        // 2. Verify Instagram was reset
        verify(mockEditor).putInt("used_ig_app", 0);
        verify(mockEditor).putInt("used_ig_shorts", 0);

        // 3. Verify Facebook was reset
        verify(mockEditor).putInt("used_fb_app", 0);
        verify(mockEditor).putInt("used_fb_reels", 0);

        // 4. Verify YouTube was reset
        verify(mockEditor).putInt("used_yt_app", 0);
        verify(mockEditor).putInt("used_yt_shorts", 0);

        // 5. Verify the changes were saved
        verify(mockEditor).apply();
    }
}