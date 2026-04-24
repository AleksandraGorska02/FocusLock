package com.focuslock.blockers;

import android.accessibilityservice.AccessibilityService;
import android.os.Build;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import com.focuslock.BaseBlocker;
import java.util.List;

public class FacebookBlocker extends BaseBlocker {

    private boolean isAppActive = false;
    private boolean isReelsActive = false;

    public FacebookBlocker(AccessibilityService service) {
        super(service);
    }

    @Override
    public void onEvent(AccessibilityEvent event) {
        if (event.getPackageName() == null) return;
        String packageName = event.getPackageName().toString();

        if (packageName.equals("com.facebook.katana")) {
            isAppActive = true;
            checkForReels();
        } else {
            // Only turn off if we switch to a completely different app
            // (Optional: You can add logic here to ignore keyboard/systemui)
            isAppActive = false;
            isReelsActive = false;
        }
    }

    private void checkForReels() {
        AccessibilityNodeInfo root = service.getRootInActiveWindow();
        if (root == null) return;

        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText("Reels");
        for (AccessibilityNodeInfo node : nodes) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                if (node.isSelected() || node.isHeading()) {
                    isReelsActive = true;
                    return;
                }
            }
        }
        isReelsActive = false;
    }

    @Override
    public void onSecondTick() {
        if (isAppActive) {
            if (isReelsActive) {
                incrementTime("used_fb_reels");
            } else {
                incrementTime("used_fb_app");
            }

            boolean appBlocked = checkBlockingRules("enable_fb_app", "used_fb_app", "limit_fb_app", false);

            if (!appBlocked && isReelsActive) {
                boolean reelsBlocked = checkBlockingRules("enable_fb_reels", "used_fb_reels", "limit_fb_reels", true);

                // CRITICAL FIX
                if (reelsBlocked) {
                    isReelsActive = false;
                }
            }
        }
    }
}