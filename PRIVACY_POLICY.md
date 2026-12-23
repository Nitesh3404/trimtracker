# Privacy Policy for TrimTrack

**Effective Date:** December 23, 2026  
**Application Name:** TrimTrack (`com.trimtrack.app` on Android & iOS)

TrimTrack is built with privacy and data minimization first. Sign-in is required before using the app. We collect only the minimum information required to authenticate your account and provide salon booking, haircut reminders, and customer management features.

## 1. Information We Collect
- **Account & OTP verification details (required to sign in):** Name, email address, and mobile number. Passwords are protected using salted cryptographic hashing (`PBKDF2-HMAC-SHA256`), and one-time verification codes (OTPs) are stored on the backend strictly as short-lived salted HMAC hashes that expire in 5 minutes and are deleted immediately after use.
- **Salon booking details:** Chosen services, preferred haircut frequency, appointment dates/times, and optional notes you enter.
- **Optional information (never required):** Area/location text you type manually, birthday (`DD/MM`) only if you choose to receive birthday greetings, and photos you explicitly pick through the system Photo Picker.

## 2. Permissions We Do NOT Request
TrimTrack does **not** request access to:
- GPS or background location
- Contacts
- Camera or microphone
- Device storage, full photo library, or call logs
- SMS inbox

The app only uses standard network access (`INTERNET` / `ACCESS_NETWORK_STATE` on Android) for OTP verification and optional WhatsApp Business messaging.

## 3. Where Your Data Is Stored
- By default, TrimTrack profile and salon records are stored **locally on your device** in protected private storage (iOS Keychain / Complete File Protection; Android private storage with auto-backups disabled).
- When using Email or Phone OTP login, only your email or mobile number and verification code are transmitted over encrypted HTTPS to your configured backend. OTP codes are never logged or returned by the server.
- If a salon owner connects their own official Meta WhatsApp Business backend, only the fields required to deliver approved messages (recipient phone number, template name, message parameters, and consent status) are transmitted over HTTPS.
- All API tokens, SMTP/SMS keys, and OTP peppers are stored exclusively on the backend server—never inside the Android APK or iOS app bundle.

## 4. Messaging Consent & Opt-Out
- Promotional, birthday, and festival WhatsApp messages are **OFF by default** and are only sent after explicit opt-in.
- You may toggle individual message categories off anytime under **Profile → Communication & WhatsApp Consent**, tap **STOP / Opt Out**, or reply `STOP` on WhatsApp.

## 5. No Ads, Trackers, or Data Selling
- TrimTrack does not display third-party ads, does not use behavioral tracking SDKs, and does not sell or rent personal data to third parties.

## 6. Data Retention & Account Deletion
- You can permanently delete your account and all associated personal data directly inside the app:
  - **Customers:** Open **Profile → Privacy & Account → Delete My Account & Data**.
  - **Salon Owners / Barbers:** Open **Profile → Settings → Delete My Account & Salon Data**.
- Once confirmed, your user account, appointments, reminders, payment receipts, preferences, and WhatsApp consent/message logs stored on the device are permanently erased.

## 7. Contact
For privacy questions or data requests, contact the salon or app publisher at the support email listed on the Google Play Store page.
