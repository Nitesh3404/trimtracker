# TrimTrack — Android APK Build & Sideload Guide

TrimTrack is already a **native Kotlin + Jetpack Compose Android application** (no Capacitor or WebView wrapper is required). Everything — UI, fonts, icons, Grooming Clock logo, Room SQLite database, DataStore preferences, and all 23 supported languages — is bundled directly inside the APK.

## Configured Application Details

| Field | Value |
| --- | --- |
| App Name | `TrimTrack` |
| Package Name (`applicationId`) | `com.trimtrack.app` |
| Namespace (internal R/source package) | `com.example` |
| Version Name | `1.0.0` |
| Version Code | `1` |
| Minimum SDK | `26` (Android 8.0 Oreo) |
| Target / Compile SDK | `37` |
| Orientation | Portrait (`android:screenOrientation="portrait"`) |
| Keyboard Mode | `adjustResize` |
| Launcher Icon | Custom adaptive Grooming Clock icon (`#13392A` / `#C9A66B` / `#FAF8F2`) |
| Splash Screen | Deep Forest Green (`#12372A`) animated Grooming Clock splash screen |

## Permissions & Device Capabilities

- **Included (install-time, no prompt):** `INTERNET`, `ACCESS_NETWORK_STATE`.
- **Photo Selection:** Uses the zero-permission Android Photo Picker (`ActivityResultContracts.PickVisualMedia`), so no broad storage/media permissions are required.
- **Back Navigation:** Handled natively via `BackHandler` across auth screens and role-based tab shells.
- **Persistent Login & Data:** Stored locally via DataStore Preferences and Room SQLite.
- **Camera / GPS / Push Notifications:** Not wired to runtime APIs in the current local-first build, so dangerous permissions (`CAMERA`, `ACCESS_FINE_LOCATION`, `POST_NOTIFICATIONS`) are intentionally omitted until you connect live camera capture, GPS search, or Firebase Cloud Messaging (FCM).

## Demo Accounts (Local Room Database)

All accounts below are pre-seeded on first launch with password **`demo123`**:

- **Customer:** `rahul@trimtrack.in`
- **Barber / Salon Owner:** `vikram@trimtrack.in`
- **Admin:** `admin@trimtrack.in`

> **Note:** OTP sign-in, Google demo sign-in, WhatsApp/SMS/push reminders, and UPI/Razorpay checkout run in **local simulation mode** on this build. See the *Backend & Live Services* section below to connect production backends.

## 1. Install the Debug APK Immediately (Sideloading)

1. From AI Studio, download/export the debug APK (built from `./gradlew :app:assembleDebug` at `app/build/outputs/apk/debug/app-debug.apk`). Rename it to `TrimTrack-v1.0.0-debug.apk` if desired.
2. Copy the `.apk` file to your Android 8.0+ phone.
3. Tap the `.apk` file to install it. When prompted, allow **"Install unknown apps"** for your file manager or browser.
4. Launch **TrimTrack** from your home screen. No Google Play Store account is required.

## 2. Build the Debug & Signed Release APK Locally (Android Studio or CLI)

### Prerequisites
- Android Studio (latest stable) with JDK 11+ (or JDK 17)
- Android SDK Platform 37

### Option A: Command Line (Debug APK)
```bash
./gradlew :app:assembleDebug
cp app/build/outputs/apk/debug/app-debug.apk TrimTrack-v1.0.0-debug.apk
```

### Option B: Command Line (Signed Release APK — Your Own Key)
1. Generate your private signing keystore (keep this file and passwords safe and **never commit them to git**):
```bash
keytool -genkeypair -v -keystore my-upload-key.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```
2. Export the signing environment variables matching `app/build.gradle.kts`:
```bash
export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
export STORE_PASSWORD="YOUR_STORE_PASSWORD"
export KEY_PASSWORD="YOUR_KEY_PASSWORD"
```
3. Build the signed release APK:
```bash
./gradlew :app:assembleRelease
cp app/build/outputs/apk/release/app-release.apk TrimTrack-v1.0.0-release.apk
```

### Option C: Android Studio GUI
1. Export/unzip the project and open the root folder in Android Studio.
2. Wait for Gradle Sync to finish.
3. Select **Build > Generate Signed App Bundle / APK > APK**.
4. Choose your `.jks` keystore, alias (`upload`), and passwords, select the **release** build variant, and click **Create**.

## 3. Backend & Live Services (Optional Production Upgrade)

This APK runs completely offline using local Room SQLite without exposing any secrets inside the APK. When you are ready to sync real customers and barbers across multiple phones:

- Add your backend API keys/credentials in **AI Studio Secrets** (injected at build time via `.env` / `BuildConfig`) — never hardcode secrets in Kotlin files or commit `.env`.
- Replace simulated flows with your chosen live services:
  - Cloud DB & real-time sync (e.g., Firebase Firestore or Supabase PostgreSQL + RLS)
  - Auth (Google Sign-In via Credential Manager + SMS OTP provider)
  - Payments (Razorpay server-verified checkout)
  - Messaging & Push (WhatsApp Business Cloud API + FCM + `POST_NOTIFICATIONS` runtime prompt)
  - Live GPS nearby salons (`play-services-location` + `ACCESS_FINE_LOCATION` runtime prompt)
