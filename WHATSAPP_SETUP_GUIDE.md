# TrimTrack — Official Meta WhatsApp Business Cloud API Setup Guide

TrimTrack never stores Meta Access Tokens, App Secrets, or Webhook Verify Tokens inside the Android APK. All automated messaging runs securely through your **Firebase Cloud Functions** backend (`backend/firebase-functions/`).

Until connected, the app displays honestly:
> **"WhatsApp Business is not connected. Complete setup to enable automatic messaging."**

## 1. Create Meta Business Account & WhatsApp App
1. Go to [developers.facebook.com](https://developers.facebook.com) and create a **Business** app.
2. Add the **WhatsApp** product to the app.
3. Under **Meta Business Suite → Business Settings**, verify your business identity and assign an eligible business phone number (must not be actively registered on standard WhatsApp / WhatsApp Business mobile app).

## 2. Collect Your IDs & System User Token
From **WhatsApp → API Setup**:
- Copy your **Phone Number ID** (non-secret — enter in TrimTrack → Engagement → WhatsApp Settings).
- Copy your **WhatsApp Business Account ID (WABA ID)** (non-secret — enter in TrimTrack → Engagement → WhatsApp Settings).
- Create a **Permanent System User Access Token** in **Business Settings → System Users** with `whatsapp_business_messaging` and `whatsapp_business_management` permissions.
- Copy your **App Secret** from **App Settings → Basic**.
- Choose a random **Webhook Verify Token** string.

## 3. Deploy Firebase Cloud Functions Backend
```bash
cd backend/firebase-functions
npm install

# Store all secrets in Google Cloud Secret Manager (NEVER in the APK or git!)
firebase functions:secrets:set META_WHATSAPP_ACCESS_TOKEN
firebase functions:secrets:set META_APP_SECRET
firebase functions:secrets:set WHATSAPP_WEBHOOK_VERIFY_TOKEN

npm run deploy
```
Copy the deployed HTTPS base URL (e.g., `https://us-central1-<your-project>.cloudfunctions.net`) and paste it into **TrimTrack → Engagement → WhatsApp Settings**.

## 4. Configure Meta Webhook Verification
In **Meta App → WhatsApp → Configuration → Webhook**:
- **Callback URL:** `https://us-central1-<your-project>.cloudfunctions.net/whatsappWebhook`
- **Verify Token:** The exact value stored in `WHATSAPP_WEBHOOK_VERIFY_TOKEN`
- Click **Verify and Save**, then subscribe to **`messages`** (covers delivery/read statuses, interactive buttons, and incoming `STOP` replies).

## 5. Submit & Approve Message Templates
In **WhatsApp Manager → Message Templates**, create and get approval for templates matching the keys in TrimTrack:
- `haircut_reminder_due` (`UTILITY`)
- `appointment_confirmed` (`UTILITY`)
- `appointment_reminder_24h` (`UTILITY`)
- `appointment_completed_receipt` (`UTILITY`)
- `promo_offer_campaign` (`MARKETING`)
- `winback_inactive` (`MARKETING`)
- `birthday_greeting` (`MARKETING`)
- `business_announcement` (`UTILITY`)

## 6. Cloud Scheduler & Billing Controls
- `processScheduledWhatsAppQueue` automatically provisions a **Cloud Scheduler** job running **every 15 minutes** (requires Firebase Blaze plan).
- Enable billing alerts in Google Cloud Console and Meta WhatsApp Manager.
- Configure each salon's **Monthly Budget (₹)**, **Max Campaign Recipients**, **Max Messages/Week/Customer**, and **Quiet Hours** inside TrimTrack's WhatsApp Settings.
- **Note:** Official Meta WhatsApp Business API messaging incurs per-conversation charges based on category (`UTILITY` vs `MARKETING`) and recipient country.

## 7. Test Safely Before Live Rollout
1. Add authorized test phone numbers under **Meta → WhatsApp → API Setup → To**.
2. Tap **Verify & Connect** inside TrimTrack → Customer Engagement → WhatsApp Settings.
3. Use the **Test** button in the Campaigns tab to verify delivery, read receipts, and `STOP` opt-out webhooks before enabling live customer campaigns.
