# PaceLog — Native Android Project (Kotlin + Jetpack Compose + Room)

An ultra-lightweight, 100% offline personal fitness journal built with Kotlin, Jetpack Compose, and Room SQLite.

## Zero Unnecessary Permissions & Battery Efficiency
- No `INTERNET` permission
- No location/GPS tracking
- No background services, ads, or analytics SDKs
- R8 shrinking & resource shrinking enabled in `release` builds for minimal APK size

## Building the APK via GitHub Actions
1. Push the contents of `android-project/` to your GitHub repository (authenticate with `git` using your local credential helper or SSH key — never store tokens in files).
2. For signed release builds, optionally add these **GitHub Actions Secrets** in your repository settings:
   - `ANDROID_KEYSTORE_BASE64`
   - `ANDROID_KEYSTORE_PASSWORD`
   - `ANDROID_KEY_ALIAS`
   - `ANDROID_KEY_PASSWORD`
3. Open **Actions → Build PaceLog Android APK** in GitHub to download `PaceLog-Debug-APK` and `PaceLog-Release-APK` build artifacts.

## Installing the APK on Android
1. Download the APK (`app-debug.apk` or signed `app-release.apk`) to your Android phone.
2. Tap the `.apk` file in your phone's **Files** app.
3. If prompted, enable **Install unknown apps** for your browser or file manager, then tap **Install**.
