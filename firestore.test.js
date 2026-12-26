const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Alp",
    protonChecklistDone: false,
    colabReady: true,
    voicePitch: 1.0,
    voiceRate: 1.0,
    voicePreset: "NORMAL",
    lockScreenReady: false,
    autoSpeak: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSnippet(uid, ts) {
  return {
    userId: uid,
    title: "FastAPI Sunucu",
    language: "Python",
    kind: "SERVER",
    prompt: "Basit FastAPI sunucusu",
    code: "from fastapi import FastAPI\napp = FastAPI()",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validService(uid, ts) {
  return {
    userId: uid,
    name: "Nginx Reverse Proxy",
    category: "ROUTER",
    endpointOrValue: "https://localhost:8443",
    notes: "Yerel geliştirme yönlendiricisi",
    enabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any user path", async () => {
  const ts = new Date(Date.now() - 1000);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.doc(`users/${ALICE_UID}`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}`).set(validProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/snippets`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/services`).get());
});

test("Owner can create, read, update profile and rejects ghost/invalid fields", async () => {
  const ts = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.doc(`users/${ALICE_UID}`);

  await assertSucceeds(profileRef.set(validProfile(ALICE_UID, ts)));
  await assertSucceeds(profileRef.get());
  await assertSucceeds(
    profileRef.update({
      voicePitch: 1.35,
      voicePreset: "DEEP",
      updatedAt: later,
    })
  );

  // Ghost field rejected
  await assertFails(profileRef.update({ isAdmin: true, updatedAt: later }));
  // Immutable createdAt mutation rejected
  await assertFails(profileRef.update({ createdAt: later, updatedAt: later }));
  // Out of bounds voicePitch rejected
  await assertFails(profileRef.update({ voicePitch: 5.0, updatedAt: later }));
  // Future timestamp rejected
  await assertFails(profileRef.update({ autoSpeak: false, updatedAt: new Date(Date.now() + 60000) }));
});

test("Owner can CRUD snippets and services while cross-user access is denied", async () => {
  const ts = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const snippetRef = aliceDb.doc(`users/${ALICE_UID}/snippets/snip_1`);
  const serviceRef = aliceDb.doc(`users/${ALICE_UID}/services/svc_1`);

  await assertSucceeds(snippetRef.set(validSnippet(ALICE_UID, ts)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/snippets`).get());
  await assertSucceeds(snippetRef.update({ title: "Güncel Sunucu", updatedAt: later }));
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/snippets/snip_bad_id`).set({
      id: "snip_bad_id",
      ...validSnippet(ALICE_UID, ts),
    })
  );

  await assertSucceeds(serviceRef.set(validService(ALICE_UID, ts)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/services`).get());
  await assertSucceeds(serviceRef.update({ enabled: false, updatedAt: later }));

  // Bob cannot read, list, update, or delete Alice's records
  await assertFails(bobDb.doc(`users/${ALICE_UID}`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/snippets/snip_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/snippets`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/snippets/snip_1`).update({ title: "Hacked", updatedAt: later }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/services/svc_1`).delete());

  // Owner can delete
  await assertSucceeds(snippetRef.delete());
  await assertSucceeds(serviceRef.delete());
});
