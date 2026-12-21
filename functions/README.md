# Optional Server-Side Quota & Gemini Proxy

Your Android app currently calls **Firebase AI Logic** directly (protected by App Check and zero client API keys) and tracks daily usage inside `/users/{userId}/usage/{dateKey}` (`<= 50/day`).

If you later want **tamper-proof server-side enforcement** so deleting/recreating an account or resetting client-writable usage docs cannot reset the daily quota:

1. Initialize Node dependencies in `functions/`:
   ```bash
   cd functions && npm init -y && npm install firebase-functions firebase-admin
   ```
2. Store your Gemini API key securely in Firebase Functions Secrets:
   ```bash
   firebase functions:secrets:set GEMINI_API_KEY
   ```
3. Add a deny-all rule in `firestore.rules` for `/server_usage/{docId}` so only the Admin SDK in Cloud Functions can read/write it.
4. Deploy:
   ```bash
   firebase deploy --only functions
   ```
5. Switch `CloudVoiceAssistantRepository.kt` to invoke `Firebase.functions("asia-southeast1").getHttpsCallable("askAssistant")`.
