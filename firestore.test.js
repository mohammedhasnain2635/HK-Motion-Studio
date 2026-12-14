const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hk_123";
const BOB_UID = "bob_hk_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated users cannot read or write profiles, backups, or catalog", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Hacker",
      preferredLanguage: "en",
      linkedProviders: ["google.com"],
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projectBackups")
      .get()
  );
  await assertFails(
    unauthDb.collection("studioCatalog").where("published", "==", true).get()
  );
});

test("Owner can create, update, and delete own UserProfile; shadow fields & cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Hasnain Creator",
      phoneNumber: "+919876543210",
      preferredLanguage: "hi",
      linkedProviders: ["phone"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update preserving createdAt & uid
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "HK Studio Creator",
      preferredLanguage: "ur",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Future User",
      preferredLanguage: "en",
      linkedProviders: ["google.com"],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/update/delete denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Owner can list, create, update, and delete projectBackups; cross-user & invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Listing empty subcollection works cleanly without existing() NPE
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projectBackups")
      .get()
  );

  // Valid create payload (no @DocumentId `id` field inside body)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projectBackups")
      .doc("proj_101")
      .set({
        userId: ALICE_UID,
        localProjectId: "proj_101",
        title: "Mumbai Vlog Cut",
        aspectRatio: "9:16",
        durationMs: 14500,
        clipCount: 3,
        timelineSnapshotJson: "{\"clips\":[]}",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Reject extra @DocumentId 'id' field in write body
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projectBackups")
      .doc("proj_102")
      .set({
        id: "proj_102",
        userId: ALICE_UID,
        localProjectId: "proj_102",
        title: "Bad Payload",
        aspectRatio: "16:9",
        durationMs: 5000,
        clipCount: 1,
        timelineSnapshotJson: "{}",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projectBackups")
      .doc("proj_101")
      .update({
        title: "Mumbai Vlog Final",
        durationMs: 16000,
        clipCount: 4,
        timelineSnapshotJson: "{\"clips\":[1]}",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Cross-user list/read/write denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projectBackups")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projectBackups")
      .doc("proj_101")
      .get()
  );
});

test("Authenticated users can read published studioCatalog with filter; writes & unfiltered queries denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("studioCatalog").doc("tpl_reel").set({
      category: "template",
      title: "Cinematic Reel 9:16",
      subtitle: "24 FPS • Crisp Cuts",
      published: true,
    });
    await ctx.firestore().collection("studioCatalog").doc("tpl_draft").set({
      category: "template",
      title: "Internal Draft",
      published: false,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("studioCatalog").where("published", "==", true).get()
  );
  await assertFails(aliceDb.collection("studioCatalog").get());
  await assertFails(
    aliceDb.collection("studioCatalog").doc("tpl_draft").get()
  );
  await assertFails(
    aliceDb.collection("studioCatalog").doc("tpl_new").set({
      category: "template",
      title: "Injected",
      published: true,
    })
  );
});
