# Kruzo AI Email OTP Backend (Moved to Cloudflare Worker)

Email OTP login has been moved to **`/worker.js`** at the project root so it runs completely on the **free Cloudflare Workers + Workers KV** tier (no Firebase Blaze plan required).

`functions/index.js` is no longer used for Email OTP. It only remains as an optional template if you later decide to deploy server-side Gemini proxy functions on a Firebase Blaze plan.

See `/worker.js` for all required bindings and secrets:
- KV binding: `OTP_STORE`
- Optional Rate Limiting binding: `LIMITER`
- Secrets: `RESEND_API_KEY`, `OTP_FROM_EMAIL`, `OTP_SECRET`, `FIREBASE_SERVICE_ACCOUNT_JSON`
- Optional variables: `FIREBASE_PROJECT_NUMBER`, `ALLOWED_ORIGIN`
