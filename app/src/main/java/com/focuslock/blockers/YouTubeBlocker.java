package com.focuslock.blockers;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import com.focuslock.BaseBlocker;

public class YouTubeBlocker extends BaseBlocker {

    private boolean isAppActive = false;
    private boolean isShortsActive = false;

    private boolean inShortsTab = false;

    private class YTState {
        boolean isHomeSelected = false;
        boolean isShortsSelected = false;
        boolean isImmersiveShorts = false;
    }

    public YouTubeBlocker(AccessibilityService service) {
        super(service);
    }

    @Override
    public void onEvent(AccessibilityEvent event) {
        if (event.getPackageName() == null) return;
        String packageName = event.getPackageName().toString();

        if (packageName.equals("com.android.systemui") ||
                packageName.contains("keyboard") ||
                packageName.contains("inputmethod")) {
            return;
        }


        if (packageName.equals("com.google.android.youtube")) {
            isAppActive = true;
            checkForShorts();
        }
         else if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            isAppActive = false;
            isShortsActive = false;
            inShortsTab = false;
        }
    }

    private void checkForShorts() {
        AccessibilityNodeInfo root = service.getRootInActiveWindow();
        if (root == null) return;

        YTState state = new YTState();
        scanTree(root, state);

         if (state.isImmersiveShorts) {
            inShortsTab = true;
        }
         else if (state.isShortsSelected) {
            inShortsTab = true;
        }
        else if (state.isHomeSelected) {
            inShortsTab = false;
        }

        isShortsActive = inShortsTab;
    }
    private void scanTree(AccessibilityNodeInfo node, YTState state) {
        if (node == null) return;

        if (node.isVisibleToUser()) {
            StringBuilder textToAnalyze = new StringBuilder();

            if (node.getContentDescription() != null) {
                textToAnalyze.append(node.getContentDescription().toString().toLowerCase()).append(" ");
            }
            if (node.getText() != null) {
                textToAnalyze.append(node.getText().toString().toLowerCase()).append(" ");
            }

            String trimmedDesc = textToAnalyze.toString().trim();

            if (!trimmedDesc.isEmpty()) {

                if (node.isClickable() && node.isSelected()) {
                    if (trimmedDesc.equals("home") || trimmedDesc.equals("główna") ||
                            trimmedDesc.equals("subscriptions") || trimmedDesc.equals("subskrypcje")) {
                        state.isHomeSelected = true;
                    } else if (trimmedDesc.equals("shorts")) {
                        state.isShortsSelected = true;
                    }
                }

                boolean isHomeFeedNoise = trimmedDesc.contains("półka") ||
                        trimmedDesc.contains("shelf") ||
                        trimmedDesc.contains("polecane") ||
                        trimmedDesc.contains("suggested");

                if (!isHomeFeedNoise) {

                    if (trimmedDesc.contains("film short") ||
                            trimmedDesc.contains("this short") ||
                            trimmedDesc.contains("podoba mi się ten film") ||
                            trimmedDesc.contains("like this short") ||
                            trimmedDesc.contains("komentarze do filmu") ||
                            trimmedDesc.contains("comments for this short") ||
                            trimmedDesc.contains("użyj tego dźwięku") ||
                            trimmedDesc.contains("use this sound")) {

                        state.isImmersiveShorts = true;
                    }
                }
            }
        }


        for (int i = 0; i < node.getChildCount(); i++) {
            scanTree(node.getChild(i), state);
        }
    }
    @Override
    public void onSecondTick() {
        if (isAppActive) {
            if (isShortsActive) {
                incrementTime("used_yt_shorts");
            } else {
                incrementTime("used_yt_app");
            }

            boolean appBlocked = checkBlockingRules("enable_yt_app", "used_yt_app", "limit_yt_app", false);

            if (!appBlocked && isShortsActive) {

                boolean shortsBlocked = checkBlockingRules("enable_yt_shorts", "used_yt_shorts", "limit_yt_shorts", true);

                 if (shortsBlocked) {
                    isShortsActive = false;
                    inShortsTab = false;
                }
            }
        }
    }
}