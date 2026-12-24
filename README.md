# LUMA Launcher

**Tagline:** *Less Clutter. More Control.*

A minimalist, privacy-first, ad-free Android HOME launcher built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore Preferences**, **Android PackageManager / LauncherApps**, and native **Android AppWidgetHost**.

## Key Features

- **Legitimate Android HOME Launcher**: Registered with `ACTION_MAIN`, `CATEGORY_HOME`, and `CATEGORY_DEFAULT` intent filters and `RoleManager.ROLE_HOME` prompt.
- **Minimalist & Widget-Rich Modes**: Switch cleanly between a calm Niagara-style vertical stream and a rounded One UI-style widget home screen.
- **Real Installed App Discovery & Launching**: Uses `LauncherApps` / `PackageManager` with a live `BroadcastReceiver` for installs/updates/removals and LRU bitmap icon caching.
- **App Drawer**: Toggle between vertical alphabetical list and configurable grid (3–6 columns), with haptic A–Z fast scroller, favourites, locally tracked recent apps, custom folders, and hidden apps.
- **Native Widget System (`AppWidgetHost`)**: Host real third-party and system Android widgets with bind & configure ActivityResult flows, resize height, reorder, move between pages, and remove — alongside LUMA's built-in live Clock, Month Calendar, Battery, Media Controls, and Offline Weather Note widgets.
- **Configurable Gestures**: Swipe up, swipe down, horizontal widget page, and optional double-tap to lock screen via a minimal, content-blind `AccessibilityService` (`GLOBAL_ACTION_LOCK_SCREEN`, API 28+).
- **Offline Universal Search**: Local search across apps, dynamic/manifest app shortcuts (when set as default launcher), folders, and LUMA settings. Recent searches are stored strictly on-device.
- **Customisation Centre**: Home screen, App Drawer, Appearance (Dark / Light / System, Dynamic Colours, Wallpaper Accent, Fonts, Wallpaper Dimming), Icon Packs (ADW/Nova/Apex `appfilter.xml`), Gestures, Animations (Minimal / Balanced / Expressive), Widgets, Hidden Apps, and local JSON Backup & Restore (SAF).
- **6-Step Onboarding**: Welcome, focus overview, theme selection, layout mode, optional gestures, and Set as Default Launcher.
- **Responsive Design**: Adaptive single-column layout on phones and balanced two-pane layout on tablets/landscape (`>= 680dp`).

## Privacy Guarantees

- **Zero `INTERNET` permission** — verified offline in `AndroidManifest.xml`.
- **Zero ads, analytics SDKs, telemetry, or forced accounts.**
- All preferences, folders, favourites, hidden apps, and search history remain local.

## Build Commands

### Debug APK
```bash
gradle assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

Install onto a connected device:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Unit Tests
```bash
gradle testDebugUnitTest
```

### Building a Signed Release APK

1. Generate a release keystore (keep it safe and out of version control):
   ```bash
   keytool -genkeypair -v -keystore luma-release.jks \
     -keyalg RSA -keysize 2048 -validity 10000 -alias luma
   ```

2. Create `keystore.properties` in the project root (do **not** commit this file):
   ```properties
   storeFile=/path/to/luma-release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=luma
   keyPassword=YOUR_KEY_PASSWORD
   ```

3. Add a `signingConfigs` block to `app/build.gradle.kts` inside `android { ... }`:
   ```kotlin
   signingConfigs {
       create("release") {
           val props = java.util.Properties()
           val file = rootProject.file("keystore.properties")
           if (file.exists()) {
               file.inputStream().use(props::load)
               storeFile = file(props.getProperty("storeFile"))
               storePassword = props.getProperty("storePassword")
               keyAlias = props.getProperty("keyAlias")
               keyPassword = props.getProperty("keyPassword")
           }
       }
   }
   ```
   and inside `buildTypes { release { ... } }` add:
   ```kotlin
   signingConfig = signingConfigs.getByName("release")
   ```

4. Build the minified, resource-shrunk signed release APK:
   ```bash
   gradle assembleRelease
   ```
   Output: `app/build/outputs/apk/release/app-release.apk`
