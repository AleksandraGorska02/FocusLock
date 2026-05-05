### **1. Core Blocking Capabilities**

- **Granular Content Filtering:**

    - **Short-Form Detection:** The app must detect when a user navigates to specific "Shorts" or "Reels" tabs within YouTube, Instagram, and Facebook using Accessibility Services (Android) or Screen Time API (iOS).

    - **Immediate Interruption:** Upon detecting a restricted view (e.g., the URL or UI element for `youtube.com/shorts/`), the app must immediately overlay a blocking screen or programmatically trigger a "Back" action to return the user to the main feed.

- **App-Level Blocking:**

    - **Full Lockout:** The app must offer a toggle to block the entire application (e.g., block the Instagram app completely, not just Reels).

    - **Hybrid Mode:** Users must be able to mix rules (e.g., allow YouTube Main Feed but block YouTube Shorts).


### **2. Time Management & Scheduling**

- **Time Budgeting (Daily Limits):**

    - **Usage Tracking:** The app must track the cumulative time spent in specific apps or specific sections (Shorts/Reels).

    - **Time Expiry:** Once the user-defined limit (e.g., 20 minutes) is reached, access must be revoked immediately for the remainder of the day.

- **Scheduled "Focus Mode":**

    - **Fixed Windows:** Users can define specific time slots (e.g., 08:00–09:00) where access is strictly prohibited regardless of remaining daily allowance.

    - **Recurring Schedules:** Support for different schedules on weekdays vs. weekends.


### **3. Security & Anti-Tamper (The "Lockbox" Features)**
- **Custom App Password (The Key):**

    - Upon first launch, the user sets a specific password (alphanumeric or complex PIN).

    - This password is hashed and stored securely in Android’s `EncryptedSharedPreferences`. It is completely separate from the phone's lock screen PIN


- **Strict Password Enforcement:**

    - **Master Password:** A high-security password (or PIN) is required to access the app's settings, change limits, or unlock a blocked session.

    - **No "Easy" Extension:** The blocking overlay must _not_ offer a "Give me 15 more minutes" button unless the user enters the Master Password.

- **Kill-Switch Prevention:**

    - **Foreground Service:** The app must run a persistent foreground service to prevent the operating system or task killers from terminating the blocking logic.

    - **Boot Persistence:** The app must automatically launch and activate its blocking services immediately upon phone restart.


### **4. User Interface (UI)**

- **Configuration Dashboard:**

    - A clean interface to toggle blocking ON/OFF for each platform (YouTube, FB, IG).

    - Input fields to set daily time limits (in minutes) and blocked time windows.

- **Blocking Overlay:**

    - A full-screen, non-dismissible overlay that appears when content is blocked.

    - Display text explaining why the content is blocked (e.g., "Daily Limit Reached" or "Scheduled Focus Time").

    - A discreet "Unlock" button that triggers the Master Password prompt.


### **5. Technical Permissions (Android Focused)**

- **Accessibility Service:**

    - Required to "read" the screen content (to distinguish between a normal YouTube video and a YouTube Short) and to perform navigation actions (like pressing "Back" automatically).

- **Display Over Other Apps:**

    - Required to draw the blocking screen on top of Instagram/YouTube/Facebook.

- **Usage Access:**

    - Required to accurately track how long an app has been open.


---

