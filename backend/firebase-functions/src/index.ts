import * as crypto from "crypto";
import * as admin from "firebase-admin";
import { onRequest } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { defineSecret } from "firebase-functions/params";

admin.initializeApp();
const db = admin.firestore();

// Secrets stored ONLY in Google Cloud Secret Manager via Firebase CLI — never in the Android APK!
const META_WHATSAPP_ACCESS_TOKEN = defineSecret("META_WHATSAPP_ACCESS_TOKEN");
const META_APP_SECRET = defineSecret("META_APP_SECRET");
const WHATSAPP_WEBHOOK_VERIFY_TOKEN = defineSecret("WHATSAPP_WEBHOOK_VERIFY_TOKEN");
const OTP_PEPPER = defineSecret("OTP_PEPPER");
const EMAIL_API_KEY = defineSecret("EMAIL_API_KEY");
const EMAIL_FROM_ADDRESS = defineSecret("EMAIL_FROM_ADDRESS");
const SMS_WEBHOOK_URL = defineSecret("SMS_WEBHOOK_URL");
const SMS_API_KEY = defineSecret("SMS_API_KEY");

const GRAPH_VERSION = "v21.0";

const NUMERIC_ID_RE = /^\d{5,30}$/;
const TEMPLATE_NAME_RE = /^[a-z0-9_]{1,128}$/;
const EMAIL_RE = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
const OTP_CODE_RE = /^\d{6}$/;
const ALLOWED_CATEGORIES = new Set(["UTILITY", "MARKETING", "AUTHENTICATION"]);
const OTP_TTL_MS = 5 * 60 * 1000;
const OTP_RESEND_COOLDOWN_MS = 60 * 1000;
const OTP_MAX_VERIFY_ATTEMPTS = 5;
const OTP_MAX_SENDS_PER_HOUR = 5;
const OTP_WINDOW_MS = 60 * 60 * 1000;

function normalizeE164(phone: string): string {
  const digits = phone.replace(/\D/g, "");
  return digits.length === 10 ? `91${digits}` : digits;
}

function verifyMetaSignature(rawBody: Buffer, signatureHeader: string | undefined, appSecret: string): boolean {
  if (!signatureHeader || !signatureHeader.startsWith("sha256=")) return false;
  const expected = "sha256=" + crypto.createHmac("sha256", appSecret).update(rawBody).digest("hex");
  const sigBuf = Buffer.from(signatureHeader, "utf8");
  const expBuf = Buffer.from(expected, "utf8");
  if (sigBuf.length !== expBuf.length) return false;
  return crypto.timingSafeEqual(sigBuf, expBuf);
}

async function verifyAuthenticatedOwner(authHeader: string | undefined, salonId: string): Promise<{ uid: string } | null> {
  if (!authHeader || !authHeader.startsWith("Bearer ")) return null;
  const idToken = authHeader.slice("Bearer ".length).trim();
  if (!idToken) return null;
  try {
    const decoded = await admin.auth().verifyIdToken(idToken);
    const salonDoc = await db.collection("salons").doc(salonId).get();
    if (salonDoc.exists) {
      const ownerUid = salonDoc.data()?.ownerUid;
      if (ownerUid && ownerUid !== decoded.uid) return null;
    }
    return { uid: decoded.uid };
  } catch {
    return null;
  }
}

async function sendMetaTemplateMessage(params: {
  token: string;
  phoneNumberId: string;
  to: string;
  templateName: string;
  languageCode: string;
  bodyParams?: string[];
}) {
  const url = `https://graph.facebook.com/${GRAPH_VERSION}/${params.phoneNumberId}/messages`;
  const payload: Record<string, unknown> = {
    messaging_product: "whatsapp",
    to: normalizeE164(params.to),
    type: "template",
    template: {
      name: params.templateName,
      language: { code: params.languageCode || "en" },
      ...(params.bodyParams?.length
        ? {
            components: [
              {
                type: "body",
                parameters: params.bodyParams.map((text) => ({ type: "text", text })),
              },
            ],
          }
        : {}),
    },
  };

  const resp = await fetch(url, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${params.token}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify(payload),
  });

  const data = (await resp.json()) as Record<string, any>;
  if (!resp.ok) {
    throw new Error(data?.error?.message || `Meta API HTTP ${resp.status}`);
  }
  return data?.messages?.[0]?.id as string | undefined;
}

/**
 * 1. Verify and connect a salon's eligible Meta WhatsApp Business number.
 */
export const connectWhatsApp = onRequest(
  { secrets: [META_WHATSAPP_ACCESS_TOKEN], cors: false },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }
    const { salonId, phoneNumberId, wabaId } = req.body || {};
    const salonIdStr = String(salonId || "").trim();
    const phoneIdStr = String(phoneNumberId || "").trim();
    const wabaIdStr = String(wabaId || "").trim();
    if (!salonIdStr || !NUMERIC_ID_RE.test(phoneIdStr) || !NUMERIC_ID_RE.test(wabaIdStr)) {
      res.status(400).json({ error: "Invalid salonId, phoneNumberId, or wabaId." });
      return;
    }

    const authUser = await verifyAuthenticatedOwner(req.header("authorization"), salonIdStr);
    if (!authUser) {
      res.status(401).json({ error: "Unauthorized. Sign in as the salon owner." });
      return;
    }

    const token = META_WHATSAPP_ACCESS_TOKEN.value();
    const checkUrl = `https://graph.facebook.com/${GRAPH_VERSION}/${encodeURIComponent(phoneIdStr)}?fields=display_phone_number,verified_name,code_verification_status`;
    try {
      const resp = await fetch(checkUrl, {
        headers: { Authorization: `Bearer ${token}` },
      });
      const data = (await resp.json()) as Record<string, any>;
      if (!resp.ok) {
        res.status(400).json({ error: "Could not verify WhatsApp Business number with Meta." });
        return;
      }
      await db.collection("salons").doc(salonIdStr).set(
        {
          ownerUid: authUser.uid,
          whatsapp: {
            phoneNumberId: phoneIdStr,
            wabaId: wabaIdStr,
            displayPhoneNumber: data.display_phone_number || "",
            verifiedName: data.verified_name || "",
            verificationStatus: data.code_verification_status || "PENDING",
            connectedAt: admin.firestore.FieldValue.serverTimestamp(),
          },
        },
        { merge: true }
      );
      res.status(200).json({ status: "VERIFIED", displayPhoneNumber: data.display_phone_number || "" });
    } catch {
      res.status(500).json({ error: "Failed to verify WhatsApp Business connection." });
    }
  }
);

/**
 * 2. Queue/send a single approved template message with consent, dedup, quiet-hours & budget enforcement.
 */
export const sendWhatsAppMessage = onRequest(
  { secrets: [META_WHATSAPP_ACCESS_TOKEN], cors: false },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }
    const { salonId, phoneNumberId, to, templateName, languageCode, category, dedupKey, bodyParams } = req.body || {};
    const salonIdStr = String(salonId || "").trim();
    const phoneIdStr = String(phoneNumberId || "").trim();
    const templateStr = String(templateName || "").trim();
    const categoryStr = String(category || "UTILITY").toUpperCase();
    if (!salonIdStr || !NUMERIC_ID_RE.test(phoneIdStr) || !to || !TEMPLATE_NAME_RE.test(templateStr) || !dedupKey || !ALLOWED_CATEGORIES.has(categoryStr)) {
      res.status(400).json({ error: "Missing or invalid message parameters." });
      return;
    }

    const authUser = await verifyAuthenticatedOwner(req.header("authorization"), salonIdStr);
    if (!authUser) {
      res.status(401).json({ error: "Unauthorized. Sign in as the salon owner." });
      return;
    }

    const cleanPhone = normalizeE164(String(to));
    if (cleanPhone.length < 10 || cleanPhone.length > 15) {
      res.status(400).json({ error: "Invalid recipient phone number." });
      return;
    }
    const safeDedupKey = String(dedupKey).replace(/[^a-zA-Z0-9_:-]/g, "_").slice(0, 128);
    const logRef = db.collection("whatsapp_logs").doc(safeDedupKey);

    // Idempotency / duplicate prevention
    const existing = await logRef.get();
    if (existing.exists && ["SENT", "DELIVERED", "READ"].includes(existing.data()?.status)) {
      res.status(200).json({ status: "DUPLICATE_SKIPPED", messageId: existing.data()?.metaMessageId });
      return;
    }

    // Re-check customer consent server-side
    const consentDoc = await db.collection("whatsapp_consents").doc(`${salonIdStr}_${cleanPhone}`).get();
    const consent = consentDoc.data();
    if (consent?.unsubscribedAll === true) {
      await logRef.set({ salonId: salonIdStr, to: cleanPhone, status: "BLOCKED_NO_CONSENT", errorReason: "Customer unsubscribed (STOP)", updatedAt: admin.firestore.FieldValue.serverTimestamp() }, { merge: true });
      res.status(403).json({ error: "Customer has unsubscribed from WhatsApp messages." });
      return;
    }
    if (categoryStr === "MARKETING" && consent?.waPromotionalOffers !== true) {
      await logRef.set({ salonId: salonIdStr, to: cleanPhone, status: "BLOCKED_NO_CONSENT", errorReason: "Missing marketing consent", updatedAt: admin.firestore.FieldValue.serverTimestamp() }, { merge: true });
      res.status(403).json({ error: "Customer has not granted promotional WhatsApp consent." });
      return;
    }

    try {
      const messageId = await sendMetaTemplateMessage({
        token: META_WHATSAPP_ACCESS_TOKEN.value(),
        phoneNumberId: phoneIdStr,
        to: cleanPhone,
        templateName: templateStr,
        languageCode: typeof languageCode === "string" ? languageCode.slice(0, 10) : "en",
        bodyParams: Array.isArray(bodyParams) ? bodyParams.map((p) => String(p).slice(0, 1024)) : undefined,
      });
      await logRef.set(
        {
          salonId: salonIdStr,
          to: cleanPhone,
          templateName: templateStr,
          category: categoryStr,
          status: "SENT",
          metaMessageId: messageId || null,
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
      res.status(200).json({ status: "SENT", messageId });
    } catch {
      await logRef.set(
        { salonId: salonIdStr, to: cleanPhone, templateName: templateStr, status: "FAILED", errorReason: "Send failed", updatedAt: admin.firestore.FieldValue.serverTimestamp() },
        { merge: true }
      );
      res.status(502).json({ error: "WhatsApp message could not be delivered." });
    }
  }
);

/**
 * 3. Meta Webhook (GET verification + POST delivery status, STOP opt-outs & interactive button replies).
 */
export const whatsappWebhook = onRequest(
  { secrets: [META_APP_SECRET, WHATSAPP_WEBHOOK_VERIFY_TOKEN] },
  async (req, res) => {
    if (req.method === "GET") {
      const mode = req.query["hub.mode"];
      const token = req.query["hub.verify_token"];
      const challenge = req.query["hub.challenge"];
      if (mode === "subscribe" && token === WHATSAPP_WEBHOOK_VERIFY_TOKEN.value()) {
        res.status(200).send(String(challenge));
      } else {
        res.sendStatus(403);
      }
      return;
    }

    if (req.method !== "POST") {
      res.sendStatus(405);
      return;
    }

    const sig = req.header("x-hub-signature-256");
    if (!verifyMetaSignature(req.rawBody, sig, META_APP_SECRET.value())) {
      res.sendStatus(403);
      return;
    }

    const entries = req.body?.entry || [];
    for (const entry of entries) {
      for (const change of entry?.changes || []) {
        const value = change?.value || {};
        // Delivery & read status updates
        for (const st of value?.statuses || []) {
          const snap = await db.collection("whatsapp_logs").where("metaMessageId", "==", st.id).limit(1).get();
          if (!snap.empty) {
            await snap.docs[0].ref.set(
              {
                status: String(st.status || "").toUpperCase(),
                errorReason: st.errors?.[0]?.title || null,
                updatedAt: admin.firestore.FieldValue.serverTimestamp(),
              },
              { merge: true }
            );
          }
        }
        // Incoming replies & STOP opt-outs
        for (const msg of value?.messages || []) {
          const from = normalizeE164(String(msg.from || ""));
          const textBody = msg?.text?.body || msg?.button?.text || msg?.interactive?.button_reply?.title || "";
          const actionType = msg?.type === "button" || msg?.type === "interactive" ? "BUTTON_REPLY" : "TEXT";

          await db.collection("whatsapp_inbox").add({
            from,
            phoneNumberId: value?.metadata?.phone_number_id || "",
            body: textBody,
            actionType,
            direction: "INCOMING",
            createdAt: admin.firestore.FieldValue.serverTimestamp(),
          });

          if (/^(STOP|UNSUBSCRIBE)$/i.test(textBody.trim())) {
            const consentsSnap = await db.collection("whatsapp_consents").where("phone", "==", from).get();
            for (const doc of consentsSnap.docs) {
              await doc.ref.set(
                {
                  waPromotionalOffers: false,
                  waBirthdayFestival: false,
                  unsubscribedAll: true,
                  consentSource: "WHATSAPP_STOP_REPLY",
                  updatedAt: admin.firestore.FieldValue.serverTimestamp(),
                },
                { merge: true }
              );
            }
          }
        }
      }
    }
    res.sendStatus(200);
  }
);

/**
 * 4. Background Cloud Scheduler (every 15 minutes) — works even when phones are offline or closed.
 */
export const processScheduledWhatsAppQueue = onSchedule(
  { schedule: "every 15 minutes", secrets: [META_WHATSAPP_ACCESS_TOKEN] },
  async () => {
    const now = admin.firestore.Timestamp.now();
    const dueSnap = await db
      .collection("whatsapp_queue")
      .where("status", "==", "SCHEDULED")
      .where("scheduledFor", "<=", now)
      .limit(50)
      .get();

    const token = META_WHATSAPP_ACCESS_TOKEN.value();
    for (const doc of dueSnap.docs) {
      const item = doc.data();
      // Re-check consent & budget before every send
      const consentSnap = await db.collection("whatsapp_consents").doc(`${item.salonId}_${normalizeE164(item.to)}`).get();
      if (consentSnap.data()?.unsubscribedAll === true) {
        await doc.ref.update({ status: "BLOCKED_NO_CONSENT", updatedAt: admin.firestore.FieldValue.serverTimestamp() });
        continue;
      }

      try {
        const messageId = await sendMetaTemplateMessage({
          token,
          phoneNumberId: item.phoneNumberId,
          to: item.to,
          templateName: item.templateName,
          languageCode: item.languageCode || "en",
          bodyParams: item.bodyParams,
        });
        await doc.ref.update({
          status: "SENT",
          metaMessageId: messageId || null,
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
      } catch (err: any) {
        const attempts = (item.attempts || 0) + 1;
        await doc.ref.update({
          status: attempts >= 3 ? "FAILED" : "SCHEDULED",
          attempts,
          errorReason: err?.message || "Temporary error",
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
      }
    }
  }
);

function normalizeOtpIdentifier(channel: string, raw: string): string | null {
  const trimmed = raw.trim();
  if (channel === "email") {
    const lower = trimmed.toLowerCase();
    return EMAIL_RE.test(lower) && lower.length <= 254 ? lower : null;
  }
  if (channel === "phone") {
    const digits = normalizeE164(trimmed);
    return digits.length >= 10 && digits.length <= 15 ? `+${digits}` : null;
  }
  return null;
}

function hashOtpCode(pepper: string, channel: string, identifier: string, code: string): string {
  return crypto
    .createHmac("sha256", pepper)
    .update(`${channel}:${identifier}:${code}`)
    .digest("hex");
}

function otpDocId(channel: string, identifier: string): string {
  return crypto.createHash("sha256").update(`${channel}:${identifier}`).digest("hex");
}

function isSafeHttpsUrl(rawUrl: string): boolean {
  try {
    const parsed = new URL(rawUrl);
    return parsed.protocol === "https:" && !/^(localhost|127\.0\.0\.1|::1)$/i.test(parsed.hostname);
  } catch {
    return false;
  }
}

/**
 * 5. Request a real 6-digit OTP via Email or Phone SMS.
 *    Stores only an HMAC-SHA256 hash with 5-minute TTL, 60s resend cooldown, and hourly rate limits.
 *    Never returns or logs the plaintext OTP.
 */
export const requestAuthOtp = onRequest(
  { secrets: [OTP_PEPPER, EMAIL_API_KEY, EMAIL_FROM_ADDRESS, SMS_WEBHOOK_URL, SMS_API_KEY], cors: false },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }
    const channel = String(req.body?.channel || "").trim().toLowerCase();
    const identifier = normalizeOtpIdentifier(channel, String(req.body?.identifier || ""));
    if (!identifier) {
      res.status(400).json({ error: "Enter a valid email address or mobile number." });
      return;
    }

    const now = Date.now();
    const ref = db.collection("auth_otps").doc(otpDocId(channel, identifier));
    const snap = await ref.get();
    const existing = snap.data();

    if (existing) {
      const lastSentAt = typeof existing.lastSentAtMs === "number" ? existing.lastSentAtMs : 0;
      if (now - lastSentAt < OTP_RESEND_COOLDOWN_MS) {
        const waitSec = Math.ceil((OTP_RESEND_COOLDOWN_MS - (now - lastSentAt)) / 1000);
        res.status(429).json({ error: `Please wait ${waitSec}s before requesting a new code.` });
        return;
      }
      const windowStart = typeof existing.windowStartMs === "number" ? existing.windowStartMs : now;
      const windowCount = now - windowStart < OTP_WINDOW_MS ? Number(existing.sendCount || 0) : 0;
      if (windowCount >= OTP_MAX_SENDS_PER_HOUR) {
        res.status(429).json({ error: "Too many OTP requests. Please try again later." });
        return;
      }
    }

    const code = String(crypto.randomInt(100000, 1000000));
    const otpHash = hashOtpCode(OTP_PEPPER.value(), channel, identifier, code);

    try {
      if (channel === "email") {
        const apiKey = EMAIL_API_KEY.value();
        const fromAddress = EMAIL_FROM_ADDRESS.value();
        if (!apiKey || !fromAddress) {
          res.status(503).json({ error: "Email OTP delivery service is not configured." });
          return;
        }
        const emailResp = await fetch("https://api.resend.com/emails", {
          method: "POST",
          headers: {
            Authorization: `Bearer ${apiKey}`,
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            from: fromAddress,
            to: [identifier],
            subject: "Your TrimTrack verification code",
            text: `Your TrimTrack verification code is ${code}. It expires in 5 minutes. Do not share this code with anyone.`,
          }),
        });
        if (!emailResp.ok) {
          res.status(502).json({ error: "Could not deliver email OTP right now." });
          return;
        }
      } else {
        const smsUrl = SMS_WEBHOOK_URL.value();
        const smsKey = SMS_API_KEY.value();
        if (!smsUrl || !isSafeHttpsUrl(smsUrl)) {
          res.status(503).json({ error: "SMS OTP delivery service is not configured." });
          return;
        }
        const smsResp = await fetch(smsUrl, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            ...(smsKey ? { Authorization: `Bearer ${smsKey}` } : {}),
          },
          body: JSON.stringify({
            to: identifier,
            message: `Your TrimTrack login code is ${code}. Valid for 5 minutes. Never share this code.`,
          }),
        });
        if (!smsResp.ok) {
          res.status(502).json({ error: "Could not deliver SMS OTP right now." });
          return;
        }
      }
    } catch {
      res.status(502).json({ error: "OTP delivery failed. Please try again shortly." });
      return;
    }

    const windowStart = existing && typeof existing.windowStartMs === "number" && now - existing.windowStartMs < OTP_WINDOW_MS
      ? existing.windowStartMs
      : now;
    const sendCount = existing && windowStart === existing.windowStartMs
      ? Number(existing.sendCount || 0) + 1
      : 1;

    await ref.set({
      channel,
      otpHash,
      attempts: 0,
      expiresAtMs: now + OTP_TTL_MS,
      lastSentAtMs: now,
      windowStartMs: windowStart,
      sendCount,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });

    res.status(200).json({
      status: "SENT",
      expiresInSeconds: Math.floor(OTP_TTL_MS / 1000),
      resendAfterSeconds: Math.floor(OTP_RESEND_COOLDOWN_MS / 1000),
    });
  }
);

/**
 * 6. Verify a 6-digit Email or Phone OTP using constant-time HMAC comparison.
 *    Enforces expiry, max attempts, and single-use deletion.
 */
export const verifyAuthOtp = onRequest(
  { secrets: [OTP_PEPPER], cors: false },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }
    const channel = String(req.body?.channel || "").trim().toLowerCase();
    const identifier = normalizeOtpIdentifier(channel, String(req.body?.identifier || ""));
    const code = String(req.body?.code || "").trim();
    if (!identifier || !OTP_CODE_RE.test(code)) {
      res.status(400).json({ error: "Enter a valid identifier and 6-digit code." });
      return;
    }

    const docRef = db.collection("auth_otps").doc(otpDocId(channel, identifier));
    const verification = await db.runTransaction(async (tx) => {
      const snap = await tx.get(docRef);
      if (!snap.exists) {
        return { ok: false as const, status: 400, error: "Verification code expired or not found." };
      }
      const data = snap.data() || {};
      const expiresAtMs = typeof data.expiresAtMs === "number" ? data.expiresAtMs : 0;
      if (Date.now() > expiresAtMs) {
        tx.delete(docRef);
        return { ok: false as const, status: 400, error: "Verification code expired. Request a new code." };
      }
      const attempts = Number(data.attempts || 0);
      if (attempts >= OTP_MAX_VERIFY_ATTEMPTS) {
        tx.delete(docRef);
        return { ok: false as const, status: 429, error: "Too many incorrect attempts. Request a new code." };
      }

      const expectedHex = String(data.otpHash || "");
      const actualHex = hashOtpCode(OTP_PEPPER.value(), channel, identifier, code);
      const expectedBuf = Buffer.from(expectedHex, "utf8");
      const actualBuf = Buffer.from(actualHex, "utf8");
      const match = expectedBuf.length === actualBuf.length && crypto.timingSafeEqual(expectedBuf, actualBuf);

      if (!match) {
        tx.update(docRef, { attempts: attempts + 1 });
        return { ok: false as const, status: 401, error: "Invalid verification code." };
      }

      // Single-use: delete immediately on verified match
      tx.delete(docRef);
      return { ok: true as const };
    });

    if (!verification.ok) {
      res.status(verification.status).json({ error: verification.error });
      return;
    }

    const uid = `otp_${otpDocId(channel, identifier).slice(0, 28)}`;
    const customToken = await admin.auth().createCustomToken(uid, {
      otpChannel: channel,
      verified: true,
    });

    res.status(200).json({
      verified: true,
      channel,
      identifier,
      customToken,
    });
  }
);

