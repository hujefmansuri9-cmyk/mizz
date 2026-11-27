# GrayScroll — On-Device Reel Limiter & Grayscale Digital Wellbeing Platform

GrayScroll helps you break infinite short-form video loops by tracking reel/short swipes **strictly on-device**, warning you at 80%, switching your Android screen to **black & white (grayscale)** at 100% (or during scheduled Study/Sleep focus modes), and syncing only daily aggregate totals with a dark-mode React Web Dashboard.

---

## Architecture Overview

1. **Android App (`grayscroll-android/`)** — Kotlin + Jetpack Compose (`minSdk 26`, `targetSdk 35`):
   - **On-device Reel Detection**: `ReelAccessibilityService` + `ReelSwipeDetector` detect vertical swipes in Instagram Reels, YouTube Shorts, Facebook Reels, and Snapchat Spotlight with 1-second debouncing (`1 swipe = 1 reel`). Screen text and video frames are never stored or uploaded.
   - **Local Storage**: Room (`GrayScrollDatabase`) stores daily counts per app and scheduled focus windows; Jetpack DataStore (`PreferencesRepository`) stores limits, unlock flags, pairing tokens, and salted SHA-256 Trusted-Person PIN hashes.
   - **Grayscale Enforcement**:
     - **Primary**: Flips Android's native Monochrome color correction via `Settings.Secure` (`accessibility_display_daltonizer_enabled = 1`, `accessibility_display_daltonizer = 0`) using `WRITE_SECURE_SETTINGS` (granted once via ADB).
     - **Fallback**: Displays a non-touch-blocking gray tint overlay (`SYSTEM_ALERT_WINDOW`) when inside reel apps if ADB permission is not granted.
   - **Persistence & Recovery**: `TrackingForegroundService`, `MidnightResetWorker`, `CloudSyncWorker`, and `BootReceiver` restore protection after reboots and automatically restore normal color at midnight (or after passing an Unlock Challenge: 30s wait, typed phrase, or Trusted-Person PIN).

2. **Backend API (`grayscroll-backend/`)** — Node.js + Express:
   - Google Sign-In verification (`google-auth-library`) with instant local Google Demo Mode when `GOOGLE_CLIENT_ID` is unset.
   - One-time 6-character Android pairing (`POST /api/sync/pair`), privacy-preserving daily aggregate sync (`POST /api/sync/daily`), remote limit/schedule sync (`GET /api/sync/config`), Friends Challenge invite leaderboard, Streaks & Achievements engine, and Weekly AI Coach (`GEMINI_API_KEY` with deterministic offline analyzer fallback).

3. **Web Dashboard & Capacitor Android Wrapper (`grayscroll-web/`)** — React + Vite + Tailwind CSS:
   - Responsive dark UI with reactive SVG Brain Mascot.
   - Pages: **Stats** (daily/weekly/monthly charts + Weekly AI Coach), **Set Limits** (global, per-app, focus schedules), **Permissions & ADB** (native Capacitor onboarding), **Streaks & Badges**, **Friends Leaderboard** (invite links), and **Settings** (Android pairing code + ADB command reference).
   - Also packaged with Capacitor + custom `GrayScrollNative` Kotlin plugin in `grayscroll-web/android/` (see [CAPACITOR_ANDROID_GUIDE.md](file:///c:/Users/hujef/OneDrive/Desktop/mizz/grayscroll-web/CAPACITOR_ANDROID_GUIDE.md)).

---

## Full Folder Structure

```text
mizz/
├── README.md
├── grayscroll-android/
│   ├── build.gradle.kts
│   ├── gradle.properties
│   ├── settings.gradle.kts
│   ├── gradle/libs.versions.toml
│   └── app/
│       ├── build.gradle.kts
│       ├── proguard-rules.pro
│       └── src/
│           ├── main/
│           │   ├── AndroidManifest.xml
│           │   ├── res/
│           │   │   ├── drawable/ic_brain_launcher.xml
│           │   │   ├── values/strings.xml
│           │   │   ├── values/themes.xml
│           │   │   └── xml/accessibility_service_config.xml
│           │   └── java/com/grayscroll/app/
│           │       ├── GrayScrollApp.kt
│           │       ├── MainActivity.kt
│           │       ├── data/
│           │       │   ├── local/
│           │       │   │   ├── DailyReelCountEntity.kt
│           │       │   │   ├── FocusScheduleEntity.kt
│           │       │   │   ├── GrayScrollDatabase.kt
│           │       │   │   ├── PreferencesRepository.kt
│           │       │   │   ├── ReelApp.kt
│           │       │   │   └── ReelCountDao.kt
│           │       │   ├── remote/GrayScrollApi.kt
│           │       │   └── repository/GrayScrollRepository.kt
│           │       ├── receiver/BootReceiver.kt
│           │       ├── service/
│           │       │   ├── GrayscaleController.kt
│           │       │   ├── NotificationHelper.kt
│           │       │   ├── PermissionChecker.kt
│           │       │   ├── ReelAccessibilityService.kt
│           │       │   ├── ReelSwipeDetector.kt
│           │       │   └── TrackingForegroundService.kt
│           │       ├── worker/GrayScrollWorkers.kt
│           │       └── ui/
│           │           ├── MainViewModel.kt
│           │           ├── components/
│           │           │   ├── BrainMascot.kt
│           │           │   └── UsageCharts.kt
│           │           ├── screens/
│           │           │   ├── HomeScreen.kt
│           │           │   ├── LimitReachedActivity.kt
│           │           │   ├── LimitsScreen.kt
│           │           │   ├── OnboardingScreen.kt
│           │           │   ├── SetupAndSettingsScreen.kt
│           │           │   └── UnlockChallengeDialog.kt
│           │           └── theme/Theme.kt
│           └── test/java/com/grayscroll/app/
│               └── ReelSwipeDetectorTest.kt
├── grayscroll-backend/
│   ├── .env.example
│   ├── package.json
│   ├── src/
│   │   ├── app.js
│   │   ├── db.js
│   │   ├── server.js
│   │   ├── middleware/auth.js
│   │   ├── routes/
│   │   │   ├── auth.js
│   │   │   ├── dashboard.js
│   │   │   └── sync.js
│   │   └── services/statsAndAi.js
│   └── tests/api.test.js
└── grayscroll-web/
    ├── index.html
    ├── package.json
    ├── postcss.config.js
    ├── tailwind.config.js
    ├── vite.config.js
    └── src/
        ├── App.jsx
        ├── index.css
        ├── main.jsx
        ├── api/client.js
        ├── components/
        │   ├── BrainMascot.jsx
        │   └── UsageCharts.jsx
        └── pages/
            ├── LeaderboardPage.jsx
            ├── LimitsPage.jsx
            ├── LoginPage.jsx
            ├── SettingsPage.jsx
            ├── StatsPage.jsx
            └── StreaksPage.jsx
```

---

## Android Permissions Explained

| Permission | Android Setting / API | Why GrayScroll Uses It |
|---|---|---|
| `BIND_ACCESSIBILITY_SERVICE` | Accessibility Settings | Counts vertical swipes inside Instagram Reels, YouTube Shorts, Facebook Reels, and Snapchat Spotlight strictly in memory on-device. Never records, logs, or uploads screen content. |
| `PACKAGE_USAGE_STATS` | Usage Access Settings | Verifies the active foreground app so the fallback gray overlay turns off immediately when you exit a reel app. |
| `POST_NOTIFICATIONS` | App Notifications (Android 13+) | Shows the persistent foreground tracker status, the gentle 80% warning, and the 100% limit-reached alert. |
| `WRITE_SECURE_SETTINGS` | Granted once via ADB | Enables GrayScroll to toggle Android's native system monochrome filter (`accessibility_display_daltonizer_enabled` and `accessibility_display_daltonizer`). |
| `SYSTEM_ALERT_WINDOW` | Display Over Other Apps | Fallback mechanism: displays a muted gray scrim over reel apps if `WRITE_SECURE_SETTINGS` has not been granted via ADB. |
| `FOREGROUND_SERVICE` / `SPECIAL_USE` | Automatic | Keeps reel counting, focus-mode schedules, and midnight color restoration reliable in the background. |
| `RECEIVE_BOOT_COMPLETED` | Automatic | Restores tracking, WorkManager schedules, and active grayscale state after a phone reboot. |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Automatic | Uploads only daily aggregate reel totals per app and downloads limits/focus schedules from your paired Web Dashboard. |

---

## ADB Setup Instructions (Primary System Grayscale)

1. On your Android phone, open **Settings → About phone** and tap **Build number** 7 times to enable Developer Options.
2. Open **Settings → System → Developer options** and enable **USB debugging** (and on Xiaomi/MIUI/HyperOS devices, also enable *USB debugging (Security settings)*).
3. Connect your phone via USB (or launch an Android Emulator) and verify connection:
   ```bash
   adb devices
   ```
4. Install/run GrayScroll from Android Studio, then grant `WRITE_SECURE_SETTINGS` once:
   ```bash
   adb shell pm grant com.grayscroll.app android.permission.WRITE_SECURE_SETTINGS
   ```
5. In GrayScroll on your phone, open the **Setup** tab and tap **Verify** and **Test ON / OFF** to confirm system-wide Monochrome toggles immediately.

> **Revoking / resetting manually via ADB:**
> ```bash
> adb shell settings put secure accessibility_display_daltonizer_enabled 0
> ```

---

## How to Run Each Part

### 1. Backend API (`grayscroll-backend`)
```bash
cd grayscroll-backend
npm install
# Optional: copy .env.example to .env and set GOOGLE_CLIENT_ID / GEMINI_API_KEY
npm run dev
```
Runs on `http://localhost:4000`. Run integration tests:
```bash
npm test
```

### 2. Web Dashboard (`grayscroll-web`)
```bash
cd grayscroll-web
npm install
npm run dev
```
Open `http://localhost:5173`. Vite proxies `/api` requests to `http://localhost:4000`.

### 3. Android App (`grayscroll-android`)
1. Open `grayscroll-android/` in **Android Studio** (Ladybug or newer, JDK 17).
2. Let Gradle sync dependencies, then click **Run** on an Android 8.0+ (API 26+) device or emulator.
3. Run Android unit tests in Android Studio or via Gradle:
   ```bash
   ./gradlew testDebugUnitTest
   ```
4. To pair the Android app with your local backend:
   - Sign in on `http://localhost:5173` → **Settings** → **Generate Pairing Code**.
   - On Android → **Setup** tab → enter backend URL (`http://10.0.2.2:4000` on emulator, or `http://<your-PC-LAN-IP>:4000` on physical phone) and the pairing code → tap **Pair & Sync**.

---

## Testing Checklist

- [ ] **Onboarding**: Confirm Accessibility, Usage Access, Notifications, and Overlay statuses update dynamically when returning from Android Settings (`onResume`).
- [ ] **Reel Debouncing**: Open Instagram Reels / YouTube Shorts (or use **Setup → +1 IG Reel / +1 YT Short** on emulator) and verify fast multi-callback flings count as 1 reel per swipe.
- [ ] **80% Warning**: Set global limit to `10`; at reel `8`, confirm the 80% gentle notification fires once per day.
- [ ] **100% Limit & Grayscale**: At reel `10`, confirm `LimitReachedActivity` opens and system Monochrome (or fallback gray overlay if ADB permission isn't granted) turns on.
- [ ] **Unlock Challenges**: Test all 3 unlock methods (30-second countdown wait, exact phrase `"I choose to scroll mindfully"`, and Trusted-Person PIN) and verify normal colors restore until midnight.
- [ ] **Focus Schedules**: Enable a custom Focus Mode covering the current clock time and confirm grayscale enforces within ~20 seconds.
- [ ] **Midnight & Reboot Recovery**: Reboot device/emulator while limit is crossed and verify `BootReceiver` re-applies grayscale and restarts `TrackingForegroundService`.
- [ ] **Web Sync & Leaderboard**: Update the daily limit on the Web Dashboard, trigger **Sync Now** on Android, and confirm the Android limit updates and daily totals appear on Stats & Leaderboard.
