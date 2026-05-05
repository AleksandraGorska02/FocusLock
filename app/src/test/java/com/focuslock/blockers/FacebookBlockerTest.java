package com.focuslock.blockers;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.accessibility.AccessibilityNodeInfo;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class FacebookBlockerTest {

    private FacebookBlocker blocker;

    @Before
    public void setUp() {
        blocker = Mockito.mock(FacebookBlocker.class, Mockito.CALLS_REAL_METHODS);
    }

    private AccessibilityNodeInfo createMockNode(String desc, boolean isVisible, boolean isClickable, boolean isSelected) {
        AccessibilityNodeInfo node = mock(AccessibilityNodeInfo.class);
        when(node.getContentDescription()).thenReturn(desc);
        when(node.isVisibleToUser()).thenReturn(isVisible);
        when(node.isClickable()).thenReturn(isClickable);
        when(node.isSelected()).thenReturn(isSelected);
        when(node.getChildCount()).thenReturn(0);
        return node;
    }

    private Object createFBState() throws Exception {
        Constructor<?> constructor = blocker.getClass().getDeclaredClasses()[0].getDeclaredConstructor(FacebookBlocker.class);
        constructor.setAccessible(true);
        return constructor.newInstance(blocker);
    }

    private boolean getFBStateField(Object state, String fieldName) throws Exception {

        Field field = state.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.getBoolean(state);
    }

    @Test
    public void testScanTree_DetectsActiveHomeTab() throws Exception {

        Object state = createFBState();

        AccessibilityNodeInfo root = createMockNode("root", true, false, false);
        AccessibilityNodeInfo homeTab = createMockNode("home, tab 1 of 5", true, true, true); // Home is selected
        AccessibilityNodeInfo reelsTab = createMockNode("reels, tab 2 of 5, 1 new", true, true, false); // Reels is unselected

        when(root.getChildCount()).thenReturn(2);
        when(root.getChild(0)).thenReturn(homeTab);
        when(root.getChild(1)).thenReturn(reelsTab);

        // 3. Run the scanner
        Method scanTreeMethod = FacebookBlocker.class.getDeclaredMethod("scanTree", AccessibilityNodeInfo.class, state.getClass());
        scanTreeMethod.setAccessible(true);
        scanTreeMethod.invoke(blocker, root, state);

        // 4. Extract results
        boolean isHomeSelected = getFBStateField(state, "isHomeSelected");
        boolean isReelsSelected = getFBStateField(state, "isReelsSelected");

        // 5. Assert the results
        assertTrue("Home should be detected as selected", isHomeSelected);
        assertFalse("Reels should NOT be selected", isReelsSelected);
    }

    @Test
    public void testScanTree_DetectsImmersiveReelsOverride() throws Exception {
        // 1. Build the Fake FB State
        Object state = createFBState();

        // 2. Build a fake UI tree simulating clicking a video from the Home feed
        AccessibilityNodeInfo root = createMockNode("root", true, false, false);
        AccessibilityNodeInfo immersiveVideoControl = createMockNode("tap to show video controls", true, false, false);

        when(root.getChildCount()).thenReturn(1);
        when(root.getChild(0)).thenReturn(immersiveVideoControl);

        // 3. Run the scanner
        Method scanTreeMethod = FacebookBlocker.class.getDeclaredMethod("scanTree", AccessibilityNodeInfo.class, state.getClass());
        scanTreeMethod.setAccessible(true);
        scanTreeMethod.invoke(blocker, root, state);

        // 4. Extract result
        boolean isImmersiveReels = getFBStateField(state, "isImmersiveReels");

        // 5. Assert
        assertTrue("Should detect fullscreen Reels mode via override text", isImmersiveReels);
    }

    @Test
    public void testCheckBlockingRules_TriggersBlockWhenFacebookLimitReached() {
        // 1. Mock Android Context and SharedPreferences
        Context mockContext = mock(Context.class);
        SharedPreferences mockPrefs = mock(SharedPreferences.class);

        when(mockContext.getSharedPreferences("FocusLockSettings", Context.MODE_PRIVATE)).thenReturn(mockPrefs);

        // 2. Pretend the user used 45 mins, and the limit is 45 mins
        when(mockPrefs.getBoolean("enable_fb_app", true)).thenReturn(true);
        when(mockPrefs.getInt("used_fb_app", 0)).thenReturn(45);
        when(mockPrefs.getInt("limit_fb_app", 0)).thenReturn(45);

        blocker.context = mockContext;
        blocker.service = mock(AccessibilityService.class);

        // Prevent Android Log/Toast crashes during tests
        doNothing().when(blocker).showToast(anyString());

        // 3. Check the rule
        boolean didBlock = blocker.checkBlockingRules("enable_fb_app", "used_fb_app", "limit_fb_app", false);

        // 4. Assert
        assertTrue("Should return true because Facebook limit is reached", didBlock);
        verify(blocker.service, times(1)).performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
    }
}