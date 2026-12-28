# BatteryGuard (Android Starter Project)

A lightweight Kotlin + Jetpack Compose Android app to monitor battery stats and quickly spot/manage apps contributing to battery drain.

## Build the APK in the Cloud (No Computer Required)
This project includes a ready-to-use GitHub Actions workflow (`.github/workflows/build-apk.yml`) that compiles the APK on GitHub's servers so you can download it straight to your phone.

1. Create a free account at **github.com** and tap **New repository** (e.g. `BatteryGuard`).
2. Upload the extracted files from this folder (including the `.github` folder) into the repository.
3. Open the **Actions** tab in your repository and tap **Build Android APK** → **Run workflow** (it also runs automatically on every push to `main`).
4. When the green checkmark appears (usually 3–5 minutes), tap the completed run and download **BatteryGuard-debug-apk** under **Artifacts**.
5. Unzip the downloaded artifact on your phone and tap `app-debug.apk` to install (allow "Install unknown apps" if prompted).

## What It Does
- Live battery level, charging status, power source, temperature (°C), voltage (V), and battery health via `BatteryManager`.
- Quick shortcuts to system **Battery Saver**, **Display Settings**, and **Apps list** so you can restrict background activity.
- Lists the most active apps over the last 24 hours via `UsageStatsManager` (with direct **Manage** links to each app's settings page).

## Important Android Limitation
Standard Android apps cannot force-kill other apps or silently toggle system power modes—those are restricted by the OS for security and stability. BatteryGuard gives you visibility and one-tap jumps to the exact Android settings that actually stop drain.

## How to Run in Android Studio (Optional)
1. Extract this ZIP archive.
2. Open the `BatteryGuard` folder in **Android Studio** (Ladybug or newer recommended).
3. Wait for Gradle sync to finish (Android Studio will prompt if you need to download SDK 35).
4. Run on an Android 8.0+ (API 26+) device or emulator.
5. Tap **Open Usage Access**, enable it for BatteryGuard, and return to the app to view app usage.
