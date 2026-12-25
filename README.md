# Unpublished

A lightweight native Android utility (Kotlin + Jetpack Compose) that lists your custom / sideloaded / ADB-installed apps and lets you share their `.apk` files along with clear Android install instructions.

## Download

- **[Download Unpublished-v1.0.0.apk (Latest Release)](https://github.com/Matthew-B549/unpublished/releases/latest/download/Unpublished-v1.0.0.apk)**
- [View all releases](https://github.com/Matthew-B549/unpublished/releases)

## Features

- **Auto-detects custom apps** — Separates Dev / ADB and sideloaded apps from Google Play Store, manufacturer stores, and system apps using `PackageManager.getInstallSourceInfo()`.
- **Send File + Install Instructions** — Exports a cleanly named APK (`AppName-v1.0.apk`) via `FileProvider` and opens Android's Share Sheet with step-by-step sideloading instructions attached (and copied to clipboard as a fallback).
- **Local Wi-Fi QR Share** — Starts a temporary on-device HTTP server and displays a QR code. Scanning opens a mobile-friendly download page with the app icon, version, size, one-tap **Download APK** button, and install instructions — avoiding messaging apps that block `.apk` attachments.
- **Pick `.apk` files** — Select uninstalled `.apk` files directly from device storage.
- **Pin, Hide, & Customize** — Pin favorite apps, hide clutter, customize the install instructions template, or share **Unpublished** itself.

## Build & Install

```powershell
# Build debug APK and run unit tests
.\gradlew.bat testDebugUnitTest assembleDebug

# Install on a connected Android device
adb install -r app\build\outputs\apk\debug\app-debug.apk
```
