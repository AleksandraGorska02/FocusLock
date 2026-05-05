package com.focuslock.blockers;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import com.focuslock.BaseBlocker;

public class FacebookBlocker extends BaseBlocker {

    private boolean isAppActive = false;
    private boolean isReelsActive = false;

    // MEMORY: Remembers the last tab we were on.
    private boolean inReelsTab = false;

    // Helper class to store our absolute truths
    private class FBState {
        boolean isHomeSelected = false;
        boolean isReelsSelected = false;
        boolean isImmersiveReels = false; // Tracks fullscreen videos
    }

    public FacebookBlocker(AccessibilityService service) {
        super(service);
    }

    @Override
    public void onEvent(AccessibilityEvent event) {
        if (event.getPackageName() == null) return;
        String packageName = event.getPackageName().toString();

        // 1. IGNORE system noise
        if (packageName.equals("com.android.systemui") ||
                packageName.contains("keyboard") ||
                packageName.contains("inputmethod")) {
            return;
        }

        // 2. If we see Facebook activity, analyze the screen
        if (packageName.equals("com.facebook.katana")) {
            isAppActive = true;
            checkForReels();
        }
        // 3. ONLY turn off the timer if a completely DIFFERENT app opens
        else if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            isAppActive = false;
            isReelsActive = false;
            inReelsTab = false; // Reset memory when leaving FB
        }
    }

    private void checkForReels() {
        AccessibilityNodeInfo root = service.getRootInActiveWindow();
        if (root == null) return;

        FBState state = new FBState();
        scanTree(root, state);

        // MEMORY & OVERRIDE LOGIC:
        if (state.isImmersiveReels) {
            inReelsTab = true; // FORCE Reels mode if the fullscreen viewer is open
        } else if (state.isHomeSelected) {
            inReelsTab = false; // User is explicitly on the Home feed
        } else if (state.isReelsSelected) {
            inReelsTab = true;  // User is explicitly on the Reels tab
        }

        isReelsActive = inReelsTab;
    }

    // This scans the screen looking for Facebook's exact navigation buttons
    private void scanTree(AccessibilityNodeInfo node, FBState state) {
        if (node == null) return;

        if (node.isVisibleToUser()) {
            CharSequence contentDescSeq = node.getContentDescription();
            if (contentDescSeq != null) {
                String desc = contentDescSeq.toString().toLowerCase();

                // 1. Check for Active Navigation Tabs
                // We use .contains("tab") to ensure we are looking at the bottom menu
                if (node.isClickable() && node.isSelected()) {
                    if (desc.contains("home") && desc.contains("tab")) {
                        state.isHomeSelected = true;
                    } else if (desc.contains("reels") && desc.contains("tab")) {
                        state.isReelsSelected = true;
                    }
                }

                // 2. Check for Immersive Viewer Overrides (Fullscreen video)
                // These are specific tags Facebook puts on the screen only when a Reel is open
                if (desc.equals("create reel") ||
                        desc.equals("navigate to your reels profile") ||
                        desc.equals("tap to show video controls") ||
                        desc.equals("reels tab details")) {
                    state.isImmersiveReels = true;
                }
            }
        }

        // Keep digging recursively
        for (int i = 0; i < node.getChildCount(); i++) {
            scanTree(node.getChild(i), state);
        }
    }

    @Override
    public void onSecondTick() {
        if (isAppActive) {
            if (isReelsActive) {
                incrementTime("used_fb_reels");
            } else {
                incrementTime("used_fb_app");
            }

            // Check Config Rules
            boolean appBlocked = checkBlockingRules("enable_fb_app", "used_fb_app", "limit_fb_app", false);

            if (!appBlocked && isReelsActive) {
                boolean reelsBlocked = checkBlockingRules("enable_fb_reels", "used_fb_reels", "limit_fb_reels", true);

                // Reset flags if blocked to prevent getting stuck
                if (reelsBlocked) {
                    isReelsActive = false;
                    inReelsTab = false;
                }
            }
        }
    }
}