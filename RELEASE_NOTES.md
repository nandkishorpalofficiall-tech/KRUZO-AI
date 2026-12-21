# Kruzo AI — Google Play Release Checklist

## 1. Replace Remaining Legal Placeholders Before Publishing
Update these values with your real business details in:
- `app/src/main/java/com/example/legal/PrivacyPolicyContent.kt`
- `app/src/main/java/com/example/legal/TermsOfServiceContent.kt`
- `app/src/main/java/com/example/firebase/UserDataModels.kt`

Placeholders still intentionally left blank so no fake data is shipped:
- `[COMPANY_NAME]`
- `[CONTACT_EMAIL]`
- `[MAILING_ADDRESS]`
- `[GOVERNING_LAW]` *(e.g. `the laws of India`)*
- `[MINIMUM_AGE]` *(choose `18` or `13` to match Play Console target audience and local law)*
- `[PRIVACY_POLICY_URL]` *(must be a live public `https://` page)*
- `[ACCOUNT_DELETION_URL]` *(must be a live public `https://` page per Google Play Data Safety policy)*

> Note: If you pick `18` as your minimum age, update `CloudAssistantConstants.AGE_BRACKETS` in `UserDataModels.kt` from `listOf("13+", "18+")` to `listOf("18+")` so the sign-up gate matches your policy strictly.

## 2. Firebase Console Setup (Release)
1. **Release Signing SHA-1 & SHA-256:** Add your Google Play App Signing SHA-1 and SHA-256 fingerprints to Firebase Project `gen-lang-client-0676848431` → Android app `com.aistudio.kruzoai.vqxkzm`, then re-download `app/google-services.json`.
2. **Firebase App Check:** Verify reCAPTCHA Enterprise / Play Integrity provider is linked to your Android app and `recaptcha_site_key` in `app/src/main/res/values/firebase_applet_config.xml` matches your release key.
3. **Optional Email/Password Auth:** Only Google Sign-In via Credential Manager is enabled in client code. If you want Email/Password + Forgot Password later, enable it in Firebase Console → Authentication → Sign-in method.
4. **Optional Tamper-Proof Server Quota:** See `functions/index.js` and `functions/README.md` if you want to move the 50/day UTC cap and Gemini call into a Firebase Cloud Function.

## 3. Security & Play Policy Verification
- `android:usesCleartextTraffic="false"` (HTTPS-only)
- `android:allowBackup="false"`
- Zero `READ_EXTERNAL_STORAGE` / `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` permissions (uses Android Photo Picker & scoped `MediaStore` saves)
- `FileProvider` scoped strictly to `share_cards/` and `kruzo_media/` inside `cacheDir`
- Zero `JEE` references anywhere in `app/src/`
- R8/ProGuard keep rules configured in `app/proguard-rules.pro`

## 4. Emulator Rules Test (Run Locally with Node.js)
```bash
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

## 5. Google Play Console Data Safety Form
- Declare collected data: Name, Email, User ID, optional profile photo, optional opt-in text transcripts, crash/bug reports submitted by user.
- Confirm: No raw audio stored on servers, no ads, no data selling, data encrypted in transit, account & data deletion available both in-app and via `[ACCOUNT_DELETION_URL]`.
