import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test, before, after, beforeEach } from 'node:test';
import {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} from '@firebase/rules-unit-testing';

const PROJECT_ID = 'gen-lang-client-0676848431';
const DB_ID = 'ai-studio-android-kruzoai-19dcc16e-4119-425a-b067-bdee13526e01';
const ADMIN_EMAIL = 'nandkishor.palofficiall@gmail.com';

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: '127.0.0.1',
      port: 8085,
      rules: readFileSync('firestore.rules', 'utf8'),
    },
  });
});

after(async () => {
  await testEnv?.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

function pastTimestamp() {
  return new Date(Date.now() - 1000);
}

function validProfile(uid) {
  return {
    userId: uid,
    displayName: 'Alex Rivera',
    email: 'alex@example.com',
    preferredVoice: 'Kore',
    saveHistoryEnabled: false,
    termsAccepted: true,
    voiceConsentAccepted: true,
    ageConfirmed: true,
    ageBracket: '18+',
    consentVersion: '2026-12-22',
    createdAt: pastTimestamp(),
    updatedAt: pastTimestamp(),
  };
}

function validAppConfig(adminUid, overrides = {}) {
  return {
    welcomeTitle: 'HELLO & WELCOME',
    welcomeSubtitle: 'Sign in to chat with Kruzo AI.',
    announcementEnabled: true,
    announcementBanner: 'New update live!',
    termsUrl: 'https://example.com/terms',
    privacyUrl: 'https://example.com/privacy',
    availableVoices: ['Kore', 'Puck', 'Zephyr'],
    defaultVoice: 'Kore',
    assistantInstructions: 'You are a friendly voice assistant. Speak naturally and concisely.',
    cloudAiEnabled: true,
    voiceEnabled: true,
    creativeStudioEnabled: true,
    neuralLensEnabled: true,
    byokModeEnabled: true,
    maintenanceMode: false,
    maintenanceMessage: 'Back shortly.',
    minAppVersionCode: 1,
    dailyAiLimit: 50,
    maxPromptLength: 4000,
    updatedAt: pastTimestamp(),
    updatedBy: adminUid,
    ...overrides,
  };
}

test('signed-out users cannot read public config or user profiles', async () => {
  const db = testEnv.unauthenticatedContext().firestore(DB_ID);
  await assertFails(db.collection('app_config').doc('public').get());
  await assertFails(db.collection('users').doc('alice').get());
  await assertFails(db.collection('users').doc('alice').set(validProfile('alice')));
});

test('non-admin signed-in user can read app_config/public but cannot modify it', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore(DB_ID).collection('app_config').doc('public').set(validAppConfig('admin-uid'));
  });
  const aliceDb = testEnv.authenticatedContext('alice', {
    email: 'alice@example.com',
    email_verified: true,
  }).firestore(DB_ID);

  await assertSucceeds(aliceDb.collection('app_config').doc('public').get());
  await assertFails(aliceDb.collection('app_config').get());
  await assertFails(aliceDb.collection('app_config').doc('public').set(validAppConfig('alice')));
  await assertFails(aliceDb.collection('app_config').doc('public').update({ maintenanceMode: true }));
  await assertFails(aliceDb.collection('app_config').doc('public').delete());
});

test('unverified spoofed admin email cannot write app_config/public', async () => {
  const spoofDb = testEnv.authenticatedContext('spoof', {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore(DB_ID);

  await assertFails(spoofDb.collection('app_config').doc('public').set(validAppConfig('spoof')));
});

test('verified admin can publish valid config and is blocked on unsafe URLs', async () => {
  const adminDb = testEnv.authenticatedContext('admin-uid', {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore(DB_ID);

  await assertSucceeds(adminDb.collection('app_config').doc('public').set(validAppConfig('admin-uid')));
  await assertFails(
    adminDb.collection('app_config').doc('public').set(
      validAppConfig('admin-uid', { privacyUrl: 'http://insecure.example.com' })
    )
  );
  await assertFails(
    adminDb.collection('app_config').doc('public').set(
      validAppConfig('admin-uid', { termsUrl: 'javascript:alert(1)' })
    )
  );
  await assertFails(
    adminDb.collection('app_config').doc('public').set(
      validAppConfig('admin-uid', { defaultVoice: 'Aoede', availableVoices: ['Kore'] })
    )
  );
});

test('cross-user read/write on profiles and transcripts is denied', async () => {
  const aliceDb = testEnv.authenticatedContext('alice').firestore(DB_ID);
  const bobDb = testEnv.authenticatedContext('bob').firestore(DB_ID);

  await assertSucceeds(aliceDb.collection('users').doc('alice').set(validProfile('alice')));
  await assertFails(bobDb.collection('users').doc('alice').get());
  await assertFails(
    bobDb.collection('users').doc('alice').collection('transcripts').doc('t1').set({
      userId: 'alice',
      role: 'user',
      text: 'Hello',
      createdAt: pastTimestamp(),
    })
  );
});

test('daily usage counter enforces +1 increment and remote dailyAiLimit cap', async () => {
  const aliceDb = testEnv.authenticatedContext('alice').firestore(DB_ID);
  const ref = aliceDb.collection('users').doc('alice').collection('usage').doc('2026-12-22');
  await assertSucceeds(ref.set({
    userId: 'alice',
    dateKey: '2026-12-22',
    count: 1,
    createdAt: pastTimestamp(),
    updatedAt: pastTimestamp(),
  }));
  await assertSucceeds(ref.update({ count: 2, updatedAt: pastTimestamp() }));
  await assertFails(ref.update({ count: 5, updatedAt: pastTimestamp() }));

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore(DB_ID).collection('users').doc('alice').collection('usage').doc('2026-12-23').set({
      userId: 'alice',
      dateKey: '2026-12-23',
      count: 50,
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    });
  });
  await assertFails(
    aliceDb.collection('users').doc('alice').collection('usage').doc('2026-12-23').update({
      count: 51,
      updatedAt: pastTimestamp(),
    })
  );
});

test('problem reports isolate users and allow verified admin triage', async () => {
  const aliceDb = testEnv.authenticatedContext('alice').firestore(DB_ID);
  const bobDb = testEnv.authenticatedContext('bob').firestore(DB_ID);
  const adminDb = testEnv.authenticatedContext('admin-uid', {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore(DB_ID);

  await assertSucceeds(aliceDb.collection('problem_reports').doc('r1').set({
    userId: 'alice',
    category: 'Harmful / Inappropriate AI',
    message: 'Testing report workflow.',
    appVersion: '1.0',
    status: 'open',
    createdAt: pastTimestamp(),
  }));
  await assertSucceeds(aliceDb.collection('problem_reports').where('userId', '==', 'alice').get());
  await assertFails(bobDb.collection('problem_reports').get());
  await assertFails(bobDb.collection('problem_reports').doc('r1').get());
  await assertFails(aliceDb.collection('problem_reports').doc('r1').update({ status: 'resolved' }));

  await assertSucceeds(adminDb.collection('problem_reports').get());
  await assertSucceeds(adminDb.collection('problem_reports').doc('r1').update({ status: 'resolved' }));
});

test('server_usage and email OTP collections are blocked for all client callers including admin', async () => {
  const anonDb = testEnv.unauthenticatedContext().firestore(DB_ID);
  const aliceDb = testEnv.authenticatedContext('alice', {
    email: 'alice@example.com',
    email_verified: true,
  }).firestore(DB_ID);
  const adminDb = testEnv.authenticatedContext('admin-uid', {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore(DB_ID);

  await assertFails(adminDb.collection('server_usage').doc('u1_2026-12-22').get());
  await assertFails(adminDb.collection('server_usage').doc('u1_2026-12-22').set({ count: 1 }));

  for (const db of [anonDb, aliceDb, adminDb]) {
    await assertFails(db.collection('email_otps').doc('hash1').get());
    await assertFails(db.collection('email_otps').doc('hash1').set({ otpHash: 'x' }));
    await assertFails(db.collection('email_otp_limits').doc('e_hash1').get());
    await assertFails(db.collection('email_otp_limits').doc('e_hash1').set({ hourCount: 0 }));
  }
});
