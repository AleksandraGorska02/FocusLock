package com.focuslock.blockers;

import android.view.accessibility.AccessibilityNodeInfo;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;
import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.SharedPreferences;


public class InstagramBlockerTest {

    private InstagramBlocker blocker;

    @Before
    public void setUp() {
        blocker = Mockito.mock(InstagramBlocker.class, Mockito.CALLS_REAL_METHODS);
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

    @Test
    public void testScanTree_DetectsActiveHomeTab() throws Exception {
        // 1. Build the Fake State
        InstagramBlocker.IGState state = blocker.new IGState();

        // 2. Build a fake UI tree mimicking the Home Tab being active
        AccessibilityNodeInfo root = createMockNode("root", true, false, false);
        AccessibilityNodeInfo homeTab = createMockNode("home", true, true, true); // Home is selected
        AccessibilityNodeInfo reelsTab = createMockNode("reels", true, true, false); // Reels is visible but NOT selected

        // Attach children (Mocking the UI tree structure)
        when(root.getChildCount()).thenReturn(2);
        when(root.getChild(0)).thenReturn(homeTab);
        when(root.getChild(1)).thenReturn(reelsTab);

        // 3. Run the scanner
        blocker.scanTree(root, state);

        // 4. Assert the results: It should know Home is selected, and Reels is not.
        assertTrue("Home should be detected as selected", state.isHomeSelected);
        assertFalse("Reels should NOT be selected", state.isReelsSelected);
    }

    @Test
    public void testScanTree_IgnoresInvisibleBackgroundTabs() throws Exception {
        // 1. Build the Fake State
        InstagramBlocker.IGState state = blocker.new IGState();

        // 2. Build a fake UI tree where the Reels tab is selected but INVISIBLE
        // (This tests our fix for the background container bug!)
        AccessibilityNodeInfo invisibleReelsTab = createMockNode("reels", false, false, true);

        // 3. Run the scanner
        blocker.scanTree(invisibleReelsTab, state);

        // 4. Assert: Because it is invisible to the user, the scanner should ignore it
        assertFalse("Should ignore invisible reels tab", state.isReelsSelected);
    }

    @Test
    public void testCheckBlockingRules_TriggersBlockWhenLimitReached() {
        // 1. Mock Android Context and SharedPreferences
        Context mockContext = mock(Context.class);
        SharedPreferences mockPrefs = mock(SharedPreferences.class);

        when(mockContext.getSharedPreferences("FocusLockSettings", Context.MODE_PRIVATE)).thenReturn(mockPrefs);

        // 2. Pretend the user enabled the block, used 30 mins, and the limit is 30 mins
        when(mockPrefs.getBoolean("enable_ig_app", true)).thenReturn(true);
        when(mockPrefs.getInt("used_ig_app", 0)).thenReturn(30);
        when(mockPrefs.getInt("limit_ig_app", 0)).thenReturn(30);

        blocker.context = mockContext; // Inject mock context
        blocker.service = mock(AccessibilityService.class); // Inject mock service

        // 3. Check the rule
        boolean didBlock = blocker.checkBlockingRules("enable_ig_app", "used_ig_app", "limit_ig_app", false);

        // 4. Assert
        assertTrue("Should return true because limit is reached", didBlock);

        // Verify that the accessibility service actually fired the HOME action
        verify(blocker.service, times(1)).performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
    }
}