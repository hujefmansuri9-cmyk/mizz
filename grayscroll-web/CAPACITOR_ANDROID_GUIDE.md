# GrayScroll Capacitor Android Build, Signing & Maintenance Guide

## 1. Build & Run on a Real Phone

From `grayscroll-web/`:

```bash
# 1. Install Capacitor dependencies
npm install

# 2. Build the React/Vite production bundle (outputs to dist/)
npm run build

# 3. Sync web assets & native Android configuration
npx cap sync android
```

### Run via Android Studio (Recommended)
```bash
npx cap open android
```
1. Enable **Developer Options** and **USB Debugging** on your Android phone (Android 8.0+ / API 26+).
2. Connect via USB and accept the RSA fingerprint prompt.
3. Click **Run** in Android Studio.

### Or Run Directly from CLI
```bash
npx cap run android
```

### Grant Primary System Monochrome (ADB One-Time Setup)
```bash
adb shell pm grant com.grayscroll.app android.permission.WRITE_SECURE_SETTINGS
```
*(If testing on Xiaomi/MIUI/HyperOS, also enable **USB debugging (Security settings)** in Developer Options before running `pm grant`.)*

---

## 2. Generate a Signed APK / AAB (Release Build)

1. Generate a release keystore (run once, store safely outside git):
   ```bash
   keytool -genkey -v -keystore grayscroll-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias grayscroll
   ```
2. Add signing credentials in `grayscroll-web/android/app/build.gradle` (or `keystore.properties`):
   ```groovy
   android {
       signingConfigs {
           release {
               storeFile file("../../grayscroll-release.jks")
               storePassword "YOUR_STORE_PASSWORD"
               keyAlias "grayscroll"
               keyPassword "YOUR_KEY_PASSWORD"
           }
       }
       buildTypes {
           release {
               signingConfig signingConfigs.release
               minifyEnabled true
               proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
           }
       }
   }
   ```
3. Build the signed artifacts from `grayscroll-web/android/`:
   ```bash
   # Signed APK (for sideloading / direct distribution)
   ./gradlew assembleRelease

   # Signed Android App Bundle (for Google Play Console)
   ./gradlew bundleRelease
   ```
   Outputs:
   - APK: `grayscroll-web/android/app/build/outputs/apk/release/app-release.apk`
   - AAB: `grayscroll-web/android/app/build/outputs/bundle/release/app-release.aab`

---

## 3. Testing Checklist

- [ ] **Web Browser Fallback**: Run `npm run dev` and open `http://localhost:5173`. Verify `Capacitor.isNativePlatform()` is `false` and `localStorage` fallback works without errors.
- [ ] **Capacitor Native Bridge**: On Android, open **Permissions & ADB** tab and tap `+1 IG Reel` / `+1 YT Short`; verify `getTodayCount()` and `getCountsByApp()` update immediately on **Stats**.
- [ ] **Onboarding & Permissions**: On fresh install, confirm Onboarding launches and guides through Accessibility Service, Usage Access, Notifications, Overlay, and ADB command.
- [ ] **80% Warning & 100% Grayscale + `onLimitReached`**: Set limit to `5`, simulate or swipe 4 reels (verify 80% notification), then swipe reel 5 (verify 100% notification, `onLimitReached` opens Unlock Challenge modal, and screen turns monochrome).
- [ ] **Unlock Challenge**: Test 30-second countdown, typed phrase (`I choose to scroll mindfully`), and Trusted-Person PIN; verify `removeGrayscale()` restores color until midnight.
- [ ] **Fallback Overlay**: Revoke ADB permission (`adb shell pm revoke com.grayscroll.app android.permission.WRITE_SECURE_SETTINGS`), grant Display Over Other Apps, cross limit, and verify gray overlay appears over Instagram/YouTube and disappears when returning home.
- [ ] **Reboot Persistence**: Reboot device while grayscale is active and verify `BootReceiver` restarts `TrackingForegroundService` and re-applies monochrome.
- [ ] **Backend Sync**: Start `grayscroll-backend`, set Backend URL in **Settings** (`http://10.0.2.2:4000` on emulator, `http://<PC-LAN-IP>:4000` on real phone), sign in, and confirm daily totals sync.

---

## 4. What to Do If Instagram (or YouTube/Facebook/Snapchat) Updates Break Reel Detection

Short-form video apps periodically rename internal RecyclerView / ViewPager view IDs. Because all detection hints are isolated in **`ReelApp.kt`** and **`ReelAccessibilityService.kt`**, you do not need to touch the UI or database:

1. **Inspect Live View IDs with `uiautomatorviewer` / Android Studio Layout Inspector / `adb`**:
   Open Instagram Reels on a connected phone and dump the accessibility hierarchy:
   ```bash
   adb shell uiautomator dump /sdcard/window_dump.xml
   adb pull /sdcard/window_dump.xml
   ```
   Search `window_dump.xml` for `resource-id` and `content-desc` values on the active Reels pager (e.g., `com.instagram.android:id/...`).
2. **Update Hints in `ReelApp.kt`**:
   Add the new substring(s) to `INSTAGRAM.feedViewIdHints` or `INSTAGRAM.feedTextHints` in:
   `grayscroll-web/android/app/src/main/java/com/grayscroll/app/ReelApp.kt`
3. **Check Scroll Event Class/Index Behavior**:
   If an app switches from `ViewPager2` to a custom Compose pager where `fromIndex`/`toIndex` are `-1`, verify `event.scrollDeltaY` in Logcat and adjust the vertical delta threshold (`180` px) in `ReelSwipeDetector.kt`.
4. **Rebuild & Re-sync**:
   Run `npx cap sync android` and push the updated APK—your Room/SQLite counts and web limits remain intact.
