package com.focuslock.blockers;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import com.focuslock.BaseBlocker;

public class InstagramBlocker extends BaseBlocker {

    private boolean isAppActive = false;
    private boolean isReelsActive = false;

    // MEMORY: Remembers the last tab we were on.
    private boolean inReelsTab = false;

    // Helper class to store our absolute truths
    private class IGState {
        boolean isHomeSelected = false;
        boolean isReelsSelected = false;
        boolean isImmersiveReels = false; // Tracks the fullscreen viewer
    }

    public InstagramBlocker(AccessibilityService service) {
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

        // 2. If we see Instagram activity, analyze the screen
        if (packageName.equals("com.instagram.android")) {
            isAppActive = true;
            checkForReels();
        }
        // 3. ONLY turn off the timer if a completely DIFFERENT app opens
        else if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            isAppActive = false;
            isReelsActive = false;
            inReelsTab = false; // Reset memory when leaving IG
        }
    }

    private void checkForReels() {
        AccessibilityNodeInfo root = service.getRootInActiveWindow();
        if (root == null) return;

        IGState state = new IGState();
        scanTree(root, state);

        // MEMORY & OVERRIDE LOGIC:
        if (state.isImmersiveReels) {
            inReelsTab = true; // FORCE Reels mode if the fullscreen viewer is open
        } else if (state.isHomeSelected) {
            inReelsTab = false;
        } else if (state.isReelsSelected) {
            inReelsTab = true;
        }

        isReelsActive = inReelsTab;
    }

    // This scans the screen looking for navigation buttons AND fullscreen icons
    private void scanTree(AccessibilityNodeInfo node, IGState state) {
        if (node == null) return;

        if (node.isVisibleToUser()) {
            CharSequence contentDescSeq = node.getContentDescription();
            if (contentDescSeq != null) {
                String desc = contentDescSeq.toString().toLowerCase();

                // 1. Check for Active Navigation Tabs
                if (node.isClickable() && node.isSelected()) {
                    if (desc.equals("home")) {
                        state.isHomeSelected = true;
                    } else if (desc.equals("reels")) {
                        state.isReelsSelected = true;
                    }
                }

                // 2. Check for Immersive Reels Viewer Overrides
                // "create a reel" is the top-right camera icon.
                // "audio" is the bottom-right music icon.
                // These unique tags do NOT exist on normal Home feed posts.
                if (desc.equals("create a reel") || desc.equals("audio")) {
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
                incrementTime("used_ig_shorts");
            } else {
                incrementTime("used_ig_app");
            }

            // Check Config Rules
            boolean appBlocked = checkBlockingRules("enable_ig_app", "used_ig_app", "limit_ig_app", false);

            if (!appBlocked && isReelsActive) {
                boolean reelsBlocked = checkBlockingRules("enable_ig_shorts", "used_ig_shorts", "limit_ig_shorts", true);

                // Reset flags if blocked to prevent getting stuck
                if (reelsBlocked) {
                    isReelsActive = false;
                    inReelsTab = false;
                }
            }
        }
    }
}