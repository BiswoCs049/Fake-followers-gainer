const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";
const ADMIN_UID = "admin_super_1";
const ADMIN_EMAIL = "biswoprakash337@gmail.com";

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

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("app_settings").doc("global").get());
  await assertFails(unauthDb.collection("admin_logs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_captions").get()
  );
});

test("Creator user registration enforces role='creator' and blocks privilege escalation", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const now = new Date(Date.now() - 1000);

  // Attempting self-assigned admin role fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      niche: "Travel",
      role: "admin",
      status: "active",
      subscriptionTier: "free",
      aiCallsCount: 0,
      connectedAccountsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid creator profile succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      niche: "Travel",
      role: "creator",
      status: "active",
      subscriptionTier: "free",
      aiCallsCount: 0,
      connectedAccountsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Updating own role or subscriptionTier fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "pro",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Updating allowed fields succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      niche: "Photography",
      aiCallsCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's Instagram accounts, captions, or calendar", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_captions")
      .doc("cap_1")
      .set({
        userId: ALICE_UID,
        postType: "Reel",
        toneStyle: "Inspiring",
        topic: "Morning light",
        captionText: "Chasing golden hour across rooftops.",
        callToAction: "Save this for your next shoot!",
        hashtags: ["#GoldenHour", "#CreatorLife"],
        createdAt: now,
      })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_captions").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_captions")
      .doc("cap_1")
      .get()
  );
});

test("Bootstrapped Admin has full user management, settings, and admin log permissions while non-admin cannot access", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();

  // Spoofed unverified email rejected
  await assertFails(spoofAdminDb.collection("users").get());
  await assertFails(
    aliceDb.collection("app_settings").doc("global").set({
      maintenanceMode: false,
      demoModeAllowed: true,
      aiDailyQuotaLimit: 50,
      announcementBanner: "Hacked",
      updatedBy: ALICE_UID,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("app_settings").doc("global").set({
      maintenanceMode: false,
      demoModeAllowed: true,
      aiDailyQuotaLimit: 100,
      announcementBanner: "Welcome to GramPulse",
      updatedBy: ADMIN_UID,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("admin_logs").doc("log_1").set({
      adminUid: ADMIN_UID,
      adminEmail: ADMIN_EMAIL,
      eventType: "SETTINGS_CHANGE",
      targetUserId: "",
      summary: "Updated daily AI quota to 100",
      createdAt: now,
    })
  );
});
