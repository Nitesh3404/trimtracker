# TrimTrack iOS & Live OTP Setup Guide

## 1. Native iOS SwiftUI App (`ios/`)
TrimTrack includes a complete native **SwiftUI** app (`com.trimtrack.app`, iOS 16+) matching the Android app's Grooming Clock branding, Light/Dark themes, RTL layout toggle, mandatory login gate, Email/Phone OTP authentication, Keychain session storage, Complete File Protection, Privacy Manifest (`PrivacyInfo.xcprivacy`), and in-app permanent account deletion.

### Open in Xcode (macOS)
1. Install XcodeGen: `brew install xcodegen`
2. Run inside `ios/`:
   ```bash
   xcodegen generate
   open TrimTrack.xcodeproj
   ```
3. Set your Apple Developer **Team** under **Signing & Capabilities**.
4. To enable live Email & Phone OTP, set `OTP_BACKEND_BASE_URL` in `ios/TrimTrack/Info.plist` to your deployed HTTPS Firebase Functions base URL (never embed API keys or SMS tokens in the app bundle).
5. Build & archive for TestFlight / App Store Connect.

### Build Without a Mac (GitHub Actions)
Push to `main` or manually run the **Build TrimTrack iOS** workflow (`.github/workflows/build-ios.yml`) to generate and compile the iOS Simulator build on GitHub's `macos-15` runner.

## 2. Live Email & Phone OTP Backend (`backend/firebase-functions/`)
Both Android and iOS share the same hardened HTTPS endpoints (`requestAuthOtp` and `verifyAuthOtp`):
- 6-digit codes generated with `crypto.randomInt` (CSPRNG)
- Stored strictly as HMAC-SHA256 hashes with 5-minute TTL and single-use deletion
- 60-second resend cooldown, max 5 sends/hour, max 5 verify attempts
- Constant-time comparison (`crypto.timingSafeEqual`)

Configure secrets in Google Cloud Secret Manager via Firebase CLI (never inside the mobile apps):
```bash
firebase functions:secrets:set OTP_PEPPER
firebase functions:secrets:set EMAIL_API_KEY
firebase functions:secrets:set EMAIL_FROM_ADDRESS
firebase functions:secrets:set SMS_WEBHOOK_URL
firebase functions:secrets:set SMS_API_KEY
firebase deploy --only functions
```
Then set `OTP_BACKEND_BASE_URL` in **AI Studio Secrets** (Android) and `ios/TrimTrack/Info.plist` (iOS).
