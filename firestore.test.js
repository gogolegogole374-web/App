const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_123";
const BOB_UID = "bob_creator_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validConceptPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    topic: "Why 90% of AI Agents Fail in Production",
    niche: "Tech & AI",
    platform: "YouTube Long",
    tone: "Contrarian",
    status: "IDEA",
    notes: "Shoot B-roll on desk setup",
    viralScore: 88,
    selectedHook: "Stop building AI wrappers like it's 2023.",
    selectedTitle: "I Built 12 AI Agents — Only 1 Worked",
    hooks: [
      {
        category: "Contrarian Take",
        spokenLine: "Stop building AI wrappers like it's 2023.",
        visualCue: "Close-up snap cut to terminal error screen",
        retentionScore: 91,
      },
    ],
    titles: [
      {
        title: "I Built 12 AI Agents — Only 1 Worked",
        ctrTrigger: "Curiosity + Specificity",
        predictedCtr: 92,
      },
    ],
    thumbnailConcepts: [
      {
        conceptName: "Broken Robot Desk",
        composition: "Creator left, glowing red error terminal right",
        overlayText: "11 FAILED",
        colorHexes: ["#FF3B5C", "#14121B", "#FFB020"],
        eyeTrackTip: "High-contrast red arrow pointing to single green check",
      },
    ],
    scriptOutline: "0:00 Hook -> 0:20 Problem -> 2:00 Architecture -> 6:00 Payoff",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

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

test("Unauthenticated user cannot read or write concepts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/concepts`).get());
  await assertFails(
    unauthDb
      .collection(`users/${ALICE_UID}/concepts`)
      .doc("concept_1")
      .set(validConceptPayload(ALICE_UID))
  );
});

test("Owner can create, list, update status/notes, and delete concept", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection(`users/${ALICE_UID}/concepts`);

  await assertSucceeds(col.doc("concept_1").set(validConceptPayload(ALICE_UID)));
  await assertSucceeds(col.get());

  await assertSucceeds(
    col.doc("concept_1").update({
      status: "SCRIPTING",
      notes: "Drafting intro beat sheet",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(col.doc("concept_1").delete());
});

test("Cross-user access is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection(`users/${BOB_UID}/concepts`)
      .doc("bob_concept")
      .set(validConceptPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/concepts`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/concepts`).doc("bob_concept").get());
  await assertFails(
    aliceDb.collection(`users/${BOB_UID}/concepts`).doc("bob_concept").update({
      status: "PUBLISHED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Rejects shadow ghost fields, @DocumentId id field, invalid status, future timestamps, and immutable field tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection(`users/${ALICE_UID}/concepts`);

  // Ghost field rejected
  await assertFails(
    col.doc("ghost_1").set(validConceptPayload(ALICE_UID, { isAdminVerified: true }))
  );

  // @DocumentId `id` key rejected
  await assertFails(
    col.doc("id_field_1").set(validConceptPayload(ALICE_UID, { id: "id_field_1" }))
  );

  // Invalid status rejected
  await assertFails(
    col.doc("bad_status").set(validConceptPayload(ALICE_UID, { status: "ARCHIVED" }))
  );

  // Tampered future timestamp rejected
  await assertFails(
    col
      .doc("future_ts")
      .set(validConceptPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Create valid doc, then try tampering createdAt or userId
  await assertSucceeds(col.doc("concept_ok").set(validConceptPayload(ALICE_UID)));
  await assertFails(
    col.doc("concept_ok").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    col.doc("concept_ok").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
