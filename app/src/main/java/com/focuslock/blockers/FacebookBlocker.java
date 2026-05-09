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
        boolean isImmersiveReels = false; // Tracks fullscreen videos AND reels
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

           if (state.isImmersiveReels) {
            inReelsTab = true;
        }
        else if (state.isReelsSelected) {
            inReelsTab = true;
        }
        else if (state.isHomeSelected) {
            inReelsTab = false;
        }

        isReelsActive = inReelsTab;
    }
    private void scanTree(AccessibilityNodeInfo node, FBState state) {
        if (node == null) return;

        // Facebook ONLY loads a "SeekBar" when a video is clicked and opened in full screen.
        // It never appears on the normal scrolling main page.
        if (node.getClassName() != null && node.getClassName().toString().contains("SeekBar")) {
            state.isImmersiveReels = true;
        }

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

                // Active Tabs Check
                if (node.isSelected()) {
                    if (trimmedDesc.contains("home") || trimmedDesc.contains("główna") || trimmedDesc.contains("aktualności")) {
                        state.isHomeSelected = true;
                    } else if (trimmedDesc.contains("reels") || trimmedDesc.contains("rolki") ||
                            trimmedDesc.contains("video") || trimmedDesc.contains("wideo") ||
                            trimmedDesc.contains("watch")) {
                        state.isReelsSelected = true;
                    }
                }

                // Home Feed Noise Filter
                boolean isHomeFeedNoise = trimmedDesc.contains("proponowane") ||
                        trimmedDesc.contains("suggested") ||
                        trimmedDesc.contains("krótkie filmy");

                if (!isHomeFeedNoise) {

                    if (trimmedDesc.contains("utwórz rolkę") || trimmedDesc.contains("create reel") ||
                            trimmedDesc.contains("elementy sterujące") || trimmedDesc.contains("video controls") ||
                            trimmedDesc.contains("przesuń w górę") || trimmedDesc.contains("swipe up") ||
                            trimmedDesc.contains("oś czasu wideo") || trimmedDesc.contains("video timeline") ||
                            trimmedDesc.contains("rolka użytkownika") || trimmedDesc.contains("reel by") ||
                            trimmedDesc.contains("audio użyte w") || trimmedDesc.contains("audio used in") ||
                            trimmedDesc.contains("ustawienia wideo") || trimmedDesc.contains("video settings") ||


                            // We use .equals("zapisz") so it doesn't accidentally trigger
                            // if someone types the word "zapisz" in a normal post description.
                            trimmedDesc.equals("zapisz") || trimmedDesc.equals("save") ||
                            trimmedDesc.contains("zapisz rolkę") || trimmedDesc.contains("save reel") ||
                            trimmedDesc.contains("remiks") || trimmedDesc.contains("remix") ||
                            trimmedDesc.contains("oryginalny dźwięk") || trimmedDesc.contains("original audio") ||
                            trimmedDesc.contains("kliknij dwukrotnie") || trimmedDesc.contains("double tap")) {

                        state.isImmersiveReels = true;
                    }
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