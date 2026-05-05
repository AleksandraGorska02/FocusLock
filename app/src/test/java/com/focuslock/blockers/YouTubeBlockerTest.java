package com.focuslock.blockers;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.accessibility.AccessibilityNodeInfo;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class YouTubeBlockerTest {

    private YouTubeBlocker blocker;

    @Before
    public void setUp() {
        // Mock the blocker so it doesn't require a real Android device to run
        blocker = Mockito.mock(YouTubeBlocker.class, Mockito.CALLS_REAL_METHODS);
        blocker.service = mock(AccessibilityService.class);
    }

    private boolean getIsShortsActive() throws Exception {
        Field field = YouTubeBlocker.class.getDeclaredField("isShortsActive");
        field.setAccessible(true);
        return field.getBoolean(blocker);
    }

    private void invokeCheckForShorts() throws Exception {
        Method method = YouTubeBlocker.class.getDeclaredMethod("checkForShorts");
        method.setAccessible(true);
        method.invoke(blocker);
    }

    @Test
    public void testCheckForShorts_DetectsActiveShortsTab() throws Exception {
        // 1. Mock the UI Root Node
        AccessibilityNodeInfo root = mock(AccessibilityNodeInfo.class);
        when(blocker.service.getRootInActiveWindow()).thenReturn(root);

        // 2. Create a mock node representing the Shorts tab button
        AccessibilityNodeInfo shortsNode = mock(AccessibilityNodeInfo.class);
        when(shortsNode.isSelected()).thenReturn(true); // Simulate that the user is ON the Shorts tab

        // 3. Tell the root node to return our fake Shorts node when the code searches for "Shorts"
        List<AccessibilityNodeInfo> mockNodes = new ArrayList<>();
        mockNodes.add(shortsNode);
        when(root.findAccessibilityNodeInfosByText("Shorts")).thenReturn(mockNodes);

        // 4. Run the method via reflection
        invokeCheckForShorts();

        // 5. Assert that the blocker correctly flagged Shorts as active
        assertTrue("Should detect Shorts when the Shorts node is selected", getIsShortsActive());
    }

    @Test
    public void testCheckForShorts_IgnoresInactiveShortsTab() throws Exception {
        // 1. Mock the UI Root Node
        AccessibilityNodeInfo root = mock(AccessibilityNodeInfo.class);
        when(blocker.service.getRootInActiveWindow()).thenReturn(root);

        // 2. Create a mock node representing the Shorts tab button
        AccessibilityNodeInfo shortsNode = mock(AccessibilityNodeInfo.class);
        when(shortsNode.isSelected()).thenReturn(false); // Simulate that the Shorts tab is visible, but NOT selected

        // 3. Return the inactive node
        List<AccessibilityNodeInfo> mockNodes = new ArrayList<>();
        mockNodes.add(shortsNode);
        when(root.findAccessibilityNodeInfosByText("Shorts")).thenReturn(mockNodes);

        // 4. Run the method
        invokeCheckForShorts();

        // 5. Assert that the blocker knows we are just in the regular YouTube app
        assertFalse("Should NOT detect Shorts when the Shorts node is unselected", getIsShortsActive());
    }

    @Test
    public void testCheckBlockingRules_TriggersBlockWhenYouTubeLimitReached() {
        // 1. Mock Context and Prefs
        Context mockContext = mock(Context.class);
        SharedPreferences mockPrefs = mock(SharedPreferences.class);
        when(mockContext.getSharedPreferences("FocusLockSettings", Context.MODE_PRIVATE)).thenReturn(mockPrefs);

        // 2. Setup the "Limit Reached" scenario (User hit 60 mins out of 60 mins)
        when(mockPrefs.getBoolean("enable_yt_app", true)).thenReturn(true);
        when(mockPrefs.getInt("used_yt_app", 0)).thenReturn(60);
        when(mockPrefs.getInt("limit_yt_app", 0)).thenReturn(60);

        blocker.context = mockContext;

        // Prevent Toast crashes during headless unit testing
        doNothing().when(blocker).showToast(anyString());

        // 3. Execute the limit check
        boolean didBlock = blocker.checkBlockingRules("enable_yt_app", "used_yt_app", "limit_yt_app", false);

        // 4. Verify the block triggered and kicked the user to the Home Screen
        assertTrue("Should return true because YouTube limit is reached", didBlock);
        verify(blocker.service, times(1)).performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
    }
}