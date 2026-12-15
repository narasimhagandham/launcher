# N Launcher

**N Launcher** is a Pixel-inspired **Material 3 Expressive** Android home screen replacement built with Jetpack Compose, tuned for **Moto G05 (Android 15 · 90Hz)** and compatible with Android 7.0+ (API 24+).

## Features

### Pixel Home Screen & Material 3 Design
* **Live Wallpaper & Material You (Monet):** Transparent wallpaper window with dynamic Material 3 color extraction, AMOLED black option, custom icon shapes (`Circle`, `Squircle`, `Rounded square`, `Teardrop`, `Pebble`), and **Themed Icons** support.
* **At a Glance:** Displays date, live local weather (Open-Meteo, no API key required), upcoming calendar events, next alarm, charging status, and connected Bluetooth audio.
* **Bottom Google Search Bar:** Pixel-style bottom search pill below the Dock with multicolor **G** logo, **Voice Search**, and **Google Lens** shortcuts. Tap the pill for **N Universal Search** (apps, instant math calculator, unit converter, device settings jumps, web search) or launch Google App directly.
* **Dock & Smart Suggestions:** Configurable 4- or 5-icon Dock with pinned favorites and automatic smart app suggestions.
* **Folders & App Widgets:** Merge icons into Pixel-style 2×2 preview folders (with editable titles and aggregated notification counts) and host real Android `AppWidget`s via `AppWidgetHost`.

### Real-Time App Notification Counts
* **Numeric Notification Badges (`1`..`99+`):** Powered by `NotificationListenerService` with accurate group-summary deduplication so unread counts never double-count.
* **Badge Styles:** Choose between **Notification Count**, **Pixel Dot**, or **Off**.
* **Notification Previews:** Long-press any app icon to read its active notifications, open them directly, or clear them alongside Android App Shortcuts.

### Pixel App Drawer & Gestures
* **Swipe Up Drawer:** Smooth vertical drawer with top search bar, Suggested Apps strip, Personal/Work profile tabs, optional Categorized mode, A–Z fast scroller rail, and Android 15 **"Show long app names"** (2-line labels) toggle.
* **Hidden Apps Vault:** Hide apps from Home & Drawer and unlock them with Moto G05 fingerprint/device credentials (`BiometricPrompt`).
* **Gestures:** Swipe down anywhere to expand the notification shade, double-tap empty space to lock the screen (preserving fingerprint unlock via optional Accessibility service).
* **Full Settings & JSON Backup:** Customize grid size, badges, search bar, At a Glance, theme, gestures, and export/import your full layout & preferences as JSON.

## Build

1. Open `D:\simha\launcher` in Android Studio (JDK 17+), or push to GitHub to trigger the automated `.github/workflows/build.yml` APK build.
2. Command line:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
3. On your Moto G05:
   * Install the APK and set **N Launcher** as your **Default Home app**.
   * Open **N Launcher Settings → Permissions & Setup** to grant **Notification Access** (for live notification counts on app icons), **Double-Tap Lock** accessibility (optional), and **Calendar / Location** (for At a Glance).
