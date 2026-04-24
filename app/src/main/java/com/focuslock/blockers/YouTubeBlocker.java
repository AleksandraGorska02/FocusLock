package com.focuslock.blockers;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import com.focuslock.BaseBlocker;
import java.util.List;

public class YouTubeBlocker extends BaseBlocker {

    private boolean isAppActive = false;
    private boolean isShortsActive = false;

    public YouTubeBlocker(AccessibilityService service) {
        super(service);
    }

    @Override
    public void onEvent(AccessibilityEvent event) {
        if (event.getPackageName() == null) return;
        String packageName = event.getPackageName().toString();

        if (packageName.equals("com.google.android.youtube")) {
            isAppActive = true;
            checkForShorts();
        } else {
            isAppActive = false;
            isShortsActive = false;
        }
    }

    private void checkForShorts() {
        AccessibilityNodeInfo root = service.getRootInActiveWindow();
        if (root == null) return;

        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText("Shorts");
        for (AccessibilityNodeInfo node : nodes) {
            if (node.isSelected()) {
                isShortsActive = true;
                return;
            }
        }
        isShortsActive = false;
    }

    @Override
    public void onSecondTick() {
        if (isAppActive) {
            if (isShortsActive) {
                incrementTime("used_yt_shorts");
            } else {
                incrementTime("used_yt_app");
            }

            // CHECK LIMITS
            // If the app is blocked, we don't need to check shorts
            boolean appBlocked = checkBlockingRules("enable_yt_app", "used_yt_app", "limit_yt_app", false);

            if (!appBlocked && isShortsActive) {
                boolean shortsBlocked = checkBlockingRules("enable_yt_shorts", "used_yt_shorts", "limit_yt_shorts", true);

                // CRITICAL FIX: If we just pressed BACK, force the flag off immediately.
                // This prevents the next second from pressing BACK again before the screen updates.
                if (shortsBlocked) {
                    isShortsActive = false;
                }
            }
        }
    }
}