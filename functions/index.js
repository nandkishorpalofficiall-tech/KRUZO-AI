/**
 * Optional hardened Cloud Function backend for Kruzo AI.
 * Enforces:
 *  - Verified Firebase Auth login
 *  - Firebase App Check token verification (enforceAppCheck: true)
 *  - Live remote control config from /app_config/public
 *  - Per-user daily quota + per-minute burst rate limit inside /server_usage (Admin SDK only)
 *  - Strict input validation and size limits
 *  - Server-side secret GEMINI_API_KEY (never shipped to client)
 *
 * Deploy manually via `firebase deploy --only functions` (requires Firebase Blaze plan).
 */
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const admin = require("firebase-admin");

admin.initializeApp();

const GEMINI_API_KEY = defineSecret("GEMINI_API_KEY");
const DATABASE_ID = "ai-studio-android-kruzoai-19dcc16e-4119-425a-b067-bdee13526e01";
const ADMIN_EMAIL = "nandkishor.palofficiall@gmail.com";
const DEFAULT_DAILY_LIMIT = 50;
const DEFAULT_MAX_PROMPT = 4000;
const BURST_LIMIT_PER_MIN = 10;
const DEFAULT_INSTRUCTION =
  "You are a friendly voice assistant. Speak naturally like a real person on a phone call. Use short sentences and contractions, vary intonation, add small pauses. Never read out markdown, bullet points, emojis or symbols. Never sound robotic or formal.";

function utcDateKey() {
  return new Date().toISOString().slice(0, 10);
}

function utcMinuteBucket() {
  return Math.floor(Date.now() / 60000);
}

function isVerifiedAdmin(auth) {
  return (
    Boolean(auth?.token?.email_verified) &&
    String(auth?.token?.email || "").toLowerCase() === ADMIN_EMAIL
  );
}

function getDb() {
  const db = admin.firestore();
  db.settings({ databaseId: DATABASE_ID });
  return db;
}

exports.askAssistant = onCall(
  {
    secrets: [GEMINI_API_KEY],
    enforceAppCheck: true,
    region: "asia-southeast1",
    maxInstances: 10,
    timeoutSeconds: 30,
  },
  async (request) => {
    // 1. Require authenticated user
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Please sign in first.");
    }

    const db = getDb();

    // 2. Load live remote control config (safe defaults if document missing)
    const cfgSnap = await db.collection("app_config").doc("public").get();
    const cfg = cfgSnap.exists ? cfgSnap.data() : {};

    if (cfg.maintenanceMode === true && !isVerifiedAdmin(request.auth)) {
      throw new HttpsError(
        "unavailable",
        cfg.maintenanceMessage || "Kruzo AI is undergoing maintenance."
      );
    }
    if (cfg.cloudAiEnabled === false) {
      throw new HttpsError("unavailable", "Cloud AI is temporarily disabled.");
    }

    const dailyLimit = Math.min(Math.max(Number(cfg.dailyAiLimit) || DEFAULT_DAILY_LIMIT, 1), 500);
    const maxPromptLen = Math.min(Math.max(Number(cfg.maxPromptLength) || DEFAULT_MAX_PROMPT, 100), 6000);
    const systemInstruction =
      typeof cfg.assistantInstructions === "string" && cfg.assistantInstructions.length >= 20
        ? cfg.assistantInstructions.slice(0, 2000)
        : DEFAULT_INSTRUCTION;

    // 3. Validate input type and size (never log raw prompt)
    if (typeof request.data?.prompt !== "string") {
      throw new HttpsError("invalid-argument", "Prompt must be text.");
    }
    const prompt = request.data.prompt.trim();
    if (prompt.length < 1 || prompt.length > maxPromptLen) {
      throw new HttpsError(
        "invalid-argument",
        `Prompt must be between 1 and ${maxPromptLen} characters.`
      );
    }

    // 4. Enforce per-user daily quota AND per-minute burst limit atomically
    const uid = request.auth.uid;
    const dateKey = utcDateKey();
    const minBucket = utcMinuteBucket();
    const usageRef = db.collection("server_usage").doc(`${uid}_${dateKey}`);

    await db.runTransaction(async (tx) => {
      const snap = await tx.get(usageRef);
      const data = snap.exists ? snap.data() : {};
      const currentDaily = Number(data.count || 0);
      const lastBucket = Number(data.minuteBucket || 0);
      const currentBurst = lastBucket === minBucket ? Number(data.minuteCount || 0) : 0;

      if (currentBurst >= BURST_LIMIT_PER_MIN) {
        throw new HttpsError(
          "resource-exhausted",
          "Too many requests right now. Please wait a minute and try again."
        );
      }
      if (currentDaily >= dailyLimit) {
        throw new HttpsError(
          "resource-exhausted",
          `You've used all ${dailyLimit} AI requests for today (UTC).`
        );
      }

      tx.set(
        usageRef,
        {
          userId: uid,
          dateKey,
          count: currentDaily + 1,
          minuteBucket: minBucket,
          minuteCount: currentBurst + 1,
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
    });

    // 5. Call Gemini exclusively from the backend with server-side secret
    const apiKey = GEMINI_API_KEY.value();
    const url = `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(apiKey)}`;
    const resp = await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        systemInstruction: { parts: [{ text: systemInstruction }] },
        contents: [{ parts: [{ text: prompt }] }],
      }),
    });

    if (!resp.ok) {
      throw new HttpsError("internal", `AI provider returned status ${resp.status}.`);
    }
    const json = await resp.json();
    const text = json?.candidates?.[0]?.content?.parts?.[0]?.text || "";
    return { text };
  }
);
