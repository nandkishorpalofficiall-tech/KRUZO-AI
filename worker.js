/**
 * Kruzo AI — Secure Email OTP Backend (Cloudflare Worker + Workers KV)
 * Free-tier compatible (no Node.js, no Firebase Blaze plan, no external packages).
 *
 * Paste this entire file into your Cloudflare Workers dashboard editor.
 *
 * Required Bindings & Secrets:
 *   - KV Namespace binding:  OTP_STORE
 *   - Optional Rate Limiter: LIMITER (Cloudflare Rate Limiting binding, keyed by CF-Connecting-IP)
 *   - Secret:                RESEND_API_KEY
 *   - Variable/Secret:       OTP_FROM_EMAIL  (e.g. "Kruzo AI <login@yourdomain.com>" or Resend verified sender)
 *   - Secret:                OTP_SECRET      (long random string, 32+ chars, used for HMAC-SHA256)
 *   - Secret (for Firebase): FIREBASE_SERVICE_ACCOUNT_JSON
 *       (JSON downloaded from Firebase Console -> Project Settings -> Service accounts -> Generate new private key.
 *        Used strictly via Web Crypto RS256 to mint a genuine Firebase Custom Token so Android can call
 *        Firebase.auth.signInWithCustomToken(...) on the Spark/free plan.)
 *
 * Optional Variable:
 *   - Variable: ALLOWED_ORIGIN (defaults to "" -> no wildcard CORS on auth endpoints; set to your web origin if needed)
 *   - Variable: FIREBASE_PROJECT_NUMBER (if set, verifies incoming X-Firebase-AppCheck JWT against Google JWKS)
 */

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
const OTP_REGEX = /^\d{6}$/;
const MAX_BODY_BYTES = 4096;
const OTP_TTL_SECONDS = 300; // 5 minutes
const COOLDOWN_TTL_SECONDS = 60; // 1 minute per email
const DAILY_CAP_PER_EMAIL = 5;
const MAX_VERIFY_ATTEMPTS = 5;
const DAY_TTL_SECONDS = 86400; // 24 hours

const encoder = new TextEncoder();

// Simple in-isolate cache for Google App Check JWKS (1 hour TTL)
let cachedAppCheckJwks = null;
let cachedAppCheckJwksAt = 0;

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";
    const corsHeaders = buildCorsHeaders(request, env);

    // 1. Handle CORS preflight
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders });
    }

    // 2. Simple health endpoint
    if (request.method === "GET" && path === "/") {
      return jsonResponse({ ok: true, service: "kruzo-email-otp" }, 200, corsHeaders);
    }

    if (request.method !== "POST") {
      return jsonResponse({ ok: false, error: "Method not allowed." }, 405, corsHeaders);
    }

    if (path !== "/sendEmailOtp" && path !== "/verifyEmailOtp") {
      return jsonResponse({ ok: false, error: "Endpoint not found." }, 404, corsHeaders);
    }

    // 3. Optional Cloudflare Rate Limiting binding (keyed by client IP)
    if (env.LIMITER && typeof env.LIMITER.limit === "function") {
      const ipKey = request.headers.get("CF-Connecting-IP") || "unknown";
      try {
        const outcome = await env.LIMITER.limit({ key: `ip:${ipKey}` });
        if (!outcome || !outcome.success) {
          return jsonResponse(
            { ok: false, error: "Too many requests from your network. Please wait and try again." },
            429,
            corsHeaders
          );
        }
      } catch {
        // Do not leak internal binding errors
        return jsonResponse({ ok: false, error: "Rate limit check unavailable." }, 503, corsHeaders);
      }
    }

    // 4. Optional Firebase App Check JWT verification (when FIREBASE_PROJECT_NUMBER is configured)
    if (env.FIREBASE_PROJECT_NUMBER) {
      const appCheckOk = await verifyAppCheckJwt(
        request.headers.get("X-Firebase-AppCheck") || "",
        String(env.FIREBASE_PROJECT_NUMBER).trim()
      );
      if (!appCheckOk) {
        return jsonResponse({ ok: false, error: "App verification failed." }, 401, corsHeaders);
      }
    }

    // 5. Verify required KV binding & secrets exist
    if (!env.OTP_STORE || !env.OTP_SECRET) {
      return jsonResponse(
        { ok: false, error: "Server is missing OTP_STORE KV binding or OTP_SECRET." },
        500,
        corsHeaders
      );
    }

    // 6. Safely read & validate JSON body with strict size cap
    const bodyResult = await readBoundedJson(request);
    if (!bodyResult.ok) {
      return jsonResponse({ ok: false, error: bodyResult.error }, bodyResult.status, corsHeaders);
    }

    if (path === "/sendEmailOtp") {
      return handleSendEmailOtp(bodyResult.data, env, corsHeaders);
    }
    return handleVerifyEmailOtp(bodyResult.data, env, corsHeaders);
  },
};

async function handleSendEmailOtp(body, env, corsHeaders) {
  if (!env.RESEND_API_KEY || !env.OTP_FROM_EMAIL) {
    return jsonResponse(
      { ok: false, error: "Server is missing RESEND_API_KEY or OTP_FROM_EMAIL." },
      500,
      corsHeaders
    );
  }

  const email = normalizeEmail(body?.email);
  if (!isValidEmail(email)) {
    return jsonResponse({ ok: false, error: "Enter a valid email address." }, 400, corsHeaders);
  }

  // Per-email 60s cooldown check (prevents email bombing)
  const cooldownKey = `cooldown:${email}`;
  const activeCooldown = await env.OTP_STORE.get(cooldownKey);
  if (activeCooldown !== null) {
    return jsonResponse(
      { ok: false, error: "Please wait 60 seconds before requesting another OTP." },
      429,
      corsHeaders
    );
  }

  // Daily cap per email (5 OTPs per UTC day)
  const dateKey = new Date().toISOString().slice(0, 10);
  const countKey = `count:${email}:${dateKey}`;
  const rawCount = await env.OTP_STORE.get(countKey);
  const currentCount = rawCount ? Number.parseInt(rawCount, 10) : 0;
  if (Number.isFinite(currentCount) && currentCount >= DAILY_CAP_PER_EMAIL) {
    return jsonResponse(
      { ok: false, error: "Daily OTP limit reached for this email (5 per day). Try again tomorrow." },
      429,
      corsHeaders
    );
  }

  // Generate unbiased 6-digit OTP using CSPRNG
  const otpCode = generateSixDigitOtp();
  const hash = await hmacSha256Hex(env.OTP_SECRET, `${email}:${otpCode}`);
  const otpKey = `otp:${email}`;

  // Store cooldown, incremented daily count, and hashed OTP (plaintext is NEVER stored or returned)
  await env.OTP_STORE.put(cooldownKey, "1", { expirationTtl: COOLDOWN_TTL_SECONDS });
  await env.OTP_STORE.put(countKey, String((Number.isFinite(currentCount) ? currentCount : 0) + 1), {
    expirationTtl: DAY_TTL_SECONDS,
  });
  await env.OTP_STORE.put(
    otpKey,
    JSON.stringify({ hash, attempts: 0 }),
    { expirationTtl: OTP_TTL_SECONDS }
  );

  // Send email through Resend REST API
  try {
    const emailResp = await fetch("https://api.resend.com/emails", {
      method: "POST",
      headers: {
        Authorization: `Bearer ${env.RESEND_API_KEY}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        from: env.OTP_FROM_EMAIL,
        to: [email],
        subject: "Your Kruzo AI Login Code",
        text: `Your Kruzo AI verification code is ${otpCode}. It expires in 5 minutes. If you did not request this code, ignore this email.`,
        html:
          `<div style="font-family:sans-serif;max-width:440px;margin:0 auto;padding:24px;background:#15172b;color:#f3f5ff;border-radius:14px;">` +
          `<h2 style="margin:0 0 8px;color:#ffffff;">Kruzo AI Login Code</h2>` +
          `<p style="margin:0 0 18px;color:#b3bbd9;font-size:14px;">Enter this 6-digit code in the app to sign in:</p>` +
          `<div style="font-size:32px;font-weight:700;letter-spacing:8px;text-align:center;padding:16px;background:#232746;color:#6ae2ff;border-radius:10px;">${otpCode}</div>` +
          `<p style="margin:18px 0 0;color:#8f98ba;font-size:12px;">Expires in 5 minutes. Never share this code with anyone.</p>` +
          `</div>`,
      }),
    });

    if (!emailResp.ok) {
      // Remove unused OTP and cooldown so user can retry cleanly after a delivery error
      await env.OTP_STORE.delete(otpKey);
      await env.OTP_STORE.delete(cooldownKey);
      return jsonResponse(
        { ok: false, error: "Could not send verification email right now. Please try again." },
        502,
        corsHeaders
      );
    }
  } catch {
    await env.OTP_STORE.delete(otpKey);
    await env.OTP_STORE.delete(cooldownKey);
    return jsonResponse(
      { ok: false, error: "Email delivery service is temporarily unreachable." },
      502,
      corsHeaders
    );
  }

  return jsonResponse(
    {
      ok: true,
      cooldownSeconds: COOLDOWN_TTL_SECONDS,
      expiresInSeconds: OTP_TTL_SECONDS,
    },
    200,
    corsHeaders
  );
}

async function handleVerifyEmailOtp(body, env, corsHeaders) {
  const email = normalizeEmail(body?.email);
  const code = typeof body?.code === "string" ? body.code.trim() : "";

  if (!isValidEmail(email) || !OTP_REGEX.test(code)) {
    return jsonResponse(
      { ok: false, error: "Enter a valid email and 6-digit OTP code." },
      400,
      corsHeaders
    );
  }

  const otpKey = `otp:${email}`;
  const rawRecord = await env.OTP_STORE.get(otpKey);
  if (!rawRecord) {
    return jsonResponse(
      { ok: false, error: "Invalid or expired OTP code. Please request a new one." },
      401,
      corsHeaders
    );
  }

  let record;
  try {
    record = JSON.parse(rawRecord);
  } catch {
    await env.OTP_STORE.delete(otpKey);
    return jsonResponse(
      { ok: false, error: "Invalid OTP state. Please request a new code." },
      401,
      corsHeaders
    );
  }

  const storedHash = typeof record?.hash === "string" ? record.hash : "";
  const attempts = Number.isInteger(record?.attempts) ? record.attempts : 0;

  if (!storedHash || attempts >= MAX_VERIFY_ATTEMPTS) {
    await env.OTP_STORE.delete(otpKey);
    return jsonResponse(
      { ok: false, error: "Too many incorrect attempts. Please request a new OTP." },
      429,
      corsHeaders
    );
  }

  const candidateHash = await hmacSha256Hex(env.OTP_SECRET, `${email}:${code}`);
  if (!constantTimeEqualHex(candidateHash, storedHash)) {
    const nextAttempts = attempts + 1;
    if (nextAttempts >= MAX_VERIFY_ATTEMPTS) {
      await env.OTP_STORE.delete(otpKey);
      return jsonResponse(
        { ok: false, error: "Too many incorrect attempts. Please request a new OTP." },
        401,
        corsHeaders
      );
    }
    await env.OTP_STORE.put(
      otpKey,
      JSON.stringify({ hash: storedHash, attempts: nextAttempts }),
      { expirationTtl: OTP_TTL_SECONDS }
    );
    return jsonResponse(
      { ok: false, error: `Incorrect code. ${MAX_VERIFY_ATTEMPTS - nextAttempts} attempt(s) left.` },
      401,
      corsHeaders
    );
  }

  // Single-use: delete OTP immediately before issuing auth token
  await env.OTP_STORE.delete(otpKey);

  // Mint a genuine Firebase Auth Custom Token (RS256 JWT) so Android signs in with email_verified: true
  if (!env.FIREBASE_SERVICE_ACCOUNT_JSON) {
    return jsonResponse(
      {
        ok: false,
        error: "OTP verified, but server is missing FIREBASE_SERVICE_ACCOUNT_JSON to complete sign-in.",
      },
      500,
      corsHeaders
    );
  }

  try {
    const customToken = await createFirebaseCustomToken(email, env.FIREBASE_SERVICE_ACCOUNT_JSON);
    return jsonResponse({ ok: true, customToken }, 200, corsHeaders);
  } catch {
    return jsonResponse(
      { ok: false, error: "Could not create Firebase sign-in token. Check FIREBASE_SERVICE_ACCOUNT_JSON." },
      500,
      corsHeaders
    );
  }
}

// ---------- Helpers (Web APIs Only) ----------

function buildCorsHeaders(request, env) {
  const origin = request.headers.get("Origin") || "";
  const allowed = String(env.ALLOWED_ORIGIN || "").trim();
  const headers = {
    "Access-Control-Allow-Methods": "POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, X-Firebase-AppCheck",
    "Access-Control-Max-Age": "600",
    "Cache-Control": "no-store",
    "X-Content-Type-Options": "nosniff",
  };
  if (allowed && origin === allowed) {
    headers["Access-Control-Allow-Origin"] = allowed;
    headers["Vary"] = "Origin";
  }
  return headers;
}

function jsonResponse(payload, status, extraHeaders = {}) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      ...extraHeaders,
    },
  });
}

async function readBoundedJson(request) {
  const contentType = request.headers.get("Content-Type") || "";
  if (!contentType.toLowerCase().includes("application/json")) {
    return { ok: false, status: 415, error: "Content-Type must be application/json." };
  }
  const declaredLen = Number(request.headers.get("Content-Length") || 0);
  if (declaredLen > MAX_BODY_BYTES) {
    return { ok: false, status: 413, error: "Request body too large." };
  }
  let text;
  try {
    text = await request.text();
  } catch {
    return { ok: false, status: 400, error: "Could not read request body." };
  }
  if (text.length === 0 || text.length > MAX_BODY_BYTES) {
    return { ok: false, status: 400, error: "Invalid request payload size." };
  }
  try {
    const parsed = JSON.parse(text);
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
      return { ok: false, status: 400, error: "JSON payload must be an object." };
    }
    return { ok: true, data: parsed };
  } catch {
    return { ok: false, status: 400, error: "Malformed JSON body." };
  }
}

function normalizeEmail(raw) {
  return typeof raw === "string" ? raw.trim().toLowerCase() : "";
}

function isValidEmail(email) {
  return email.length >= 5 && email.length <= 254 && EMAIL_REGEX.test(email);
}

/** Rejection sampling avoids modulo bias across the 000000..999999 range. */
function generateSixDigitOtp() {
  const range = 900000;
  const maxUnbiased = Math.floor(0x100000000 / range) * range;
  const buf = new Uint32Array(1);
  let value;
  do {
    crypto.getRandomValues(buf);
    value = buf[0];
  } while (value >= maxUnbiased);
  return String(100000 + (value % range));
}

async function hmacSha256Hex(secret, message) {
  const key = await crypto.subtle.importKey(
    "raw",
    encoder.encode(String(secret)),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const sig = await crypto.subtle.sign("HMAC", key, encoder.encode(String(message)));
  return bytesToHex(new Uint8Array(sig));
}

async function sha256Hex(message) {
  const digest = await crypto.subtle.digest("SHA-256", encoder.encode(String(message)));
  return bytesToHex(new Uint8Array(digest));
}

function constantTimeEqualHex(a, b) {
  if (typeof a !== "string" || typeof b !== "string") return false;
  if (a.length === 0 || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i += 1) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function bytesToHex(bytes) {
  let out = "";
  for (let i = 0; i < bytes.length; i += 1) {
    out += bytes[i].toString(16).padStart(2, "0");
  }
  return out;
}

function base64UrlEncodeBytes(bytes) {
  let binary = "";
  for (let i = 0; i < bytes.length; i += 1) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function base64UrlEncodeJson(obj) {
  return base64UrlEncodeBytes(encoder.encode(JSON.stringify(obj)));
}

function base64UrlDecodeBytes(b64u) {
  const padded = b64u.replace(/-/g, "+").replace(/_/g, "/").padEnd(Math.ceil(b64u.length / 4) * 4, "=");
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

function pemToArrayBuffer(pem) {
  const stripped = pem
    .replace(/-----BEGIN PRIVATE KEY-----/g, "")
    .replace(/-----END PRIVATE KEY-----/g, "")
    .replace(/\s+/g, "");
  const binary = atob(stripped);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes.buffer;
}

/**
 * Mints a genuine Firebase Auth Custom Token (RS256 JWT) using pure Web Crypto.
 * Keeps UID deterministic per verified email so Firestore /users/{uid} data persists across logins.
 */
async function createFirebaseCustomToken(email, serviceAccountJsonRaw) {
  const sa = JSON.parse(serviceAccountJsonRaw);
  const clientEmail = sa?.client_email;
  const privateKeyPem = sa?.private_key;
  if (!clientEmail || !privateKeyPem) {
    throw new Error("Invalid service account JSON.");
  }

  const privateKey = await crypto.subtle.importKey(
    "pkcs8",
    pemToArrayBuffer(privateKeyPem),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );

  const emailHash = await sha256Hex(`uid:${email}`);
  const uid = `email_${emailHash.slice(0, 32)}`;
  const nowSec = Math.floor(Date.now() / 1000);

  const header = base64UrlEncodeJson({ alg: "RS256", typ: "JWT" });
  const payload = base64UrlEncodeJson({
    iss: clientEmail,
    sub: clientEmail,
    aud: "https://identitytoolkit.googleapis.com/google.identity.identitytoolkit.v1.IdentityToolkit",
    iat: nowSec,
    exp: nowSec + 3600,
    uid,
    claims: {
      email,
      email_verified: true,
    },
  });

  const signingInput = `${header}.${payload}`;
  const sigBuf = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    privateKey,
    encoder.encode(signingInput)
  );
  const signature = base64UrlEncodeBytes(new Uint8Array(sigBuf));
  return `${signingInput}.${signature}`;
}

/** Verifies Firebase App Check token against Google's public JWKS using Web Crypto. */
async function verifyAppCheckJwt(token, projectNumber) {
  try {
    const parts = token.split(".");
    if (parts.length !== 3) return false;

    const header = JSON.parse(new TextDecoder().decode(base64UrlDecodeBytes(parts[0])));
    const payload = JSON.parse(new TextDecoder().decode(base64UrlDecodeBytes(parts[1])));
    const nowSec = Math.floor(Date.now() / 1000);

    if (header?.alg !== "RS256" || !header?.kid) return false;
    if (payload?.iss !== `https://firebaseappcheck.googleapis.com/${projectNumber}`) return false;
    if (!Array.isArray(payload?.aud) || !payload.aud.includes(`projects/${projectNumber}`)) return false;
    if (typeof payload?.exp !== "number" || payload.exp <= nowSec) return false;
    if (typeof payload?.iat !== "number" || payload.iat > nowSec + 60) return false;

    if (!cachedAppCheckJwks || Date.now() - cachedAppCheckJwksAt > 3600_000) {
      const resp = await fetch("https://firebaseappcheck.googleapis.com/v1/jwks");
      if (!resp.ok) return false;
      const data = await resp.json();
      if (!Array.isArray(data?.keys)) return false;
      cachedAppCheckJwks = data.keys;
      cachedAppCheckJwksAt = Date.now();
    }

    const jwk = cachedAppCheckJwks.find((k) => k.kid === header.kid);
    if (!jwk) return false;

    const pubKey = await crypto.subtle.importKey(
      "jwk",
      jwk,
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["verify"]
    );
    const sigBytes = base64UrlDecodeBytes(parts[2]);
    const signedBytes = encoder.encode(`${parts[0]}.${parts[1]}`);
    return await crypto.subtle.verify("RSASSA-PKCS1-v1_5", pubKey, sigBytes, signedBytes);
  } catch {
    return false;
  }
}
