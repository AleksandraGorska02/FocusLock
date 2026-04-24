package com.focuslock.blockers;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import com.focuslock.BaseBlocker;
import java.util.List;

public class InstagramBlocker extends BaseBlocker {

    private boolean isAppActive = false;
    private boolean isReelsActive = false;

    public InstagramBlocker(AccessibilityService service) {
        super(service);
    }

    @Override
    public void onEvent(AccessibilityEvent event) {
        if (event.getPackageName() == null) return;
        String packageName = event.getPackageName().toString();

        if (packageName.equals("com.instagram.android")) {
            isAppActive = true;
            checkForReels();
        } else {
            isAppActive = false;
            isReelsActive = false;
        }
    }

    private void checkForReels() {
        AccessibilityNodeInfo root = service.getRootInActiveWindow();
        if (root == null) return;

        // Instagram Logic:
        // 1. Search for "Reels" text (Bottom Tab usually has contentDescription="Reels")
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText("Reels");

        boolean found = false;
        for (AccessibilityNodeInfo node : nodes) {
            // If the Reels tab is selected, or we are in a Reels view container
            if (node.isSelected() || node.getClassName().toString().contains("Reels")) {
                found = true;
                break;
            }
        }
        isReelsActive = found;
    }

    @Override
    public void onSecondTick() {
        if (isAppActive) {
            if (isReelsActive) {
                incrementTime("used_ig_reels");
            } else {
                incrementTime("used_ig_app");
            }

            // Check Config Rules
            checkBlockingRules("enable_ig_app", "used_ig_app", "limit_ig_app", false);
            checkBlockingRules("enable_ig_reels", "used_ig_reels", "limit_ig_reels", true);
        }
    }
}