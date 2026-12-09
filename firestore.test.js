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
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "mdsahedulislam.2468@gmail.com";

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

function pastDate(msOffset = 1000) {
  return new Date(Date.now() - msOffset);
}

test("Unauthenticated user: denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("announcements").get());
  await assertFails(unauth.collection("system_errors").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("posts").get()
  );
});

test("User profile: owner create/update works; role escalation & cross-user read blocked", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  // Self-assigned ADMIN role must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "ADMIN",
      plan: "FREE",
      suspended: false,
      preferredLanguage: "EN",
      themeMode: "SYSTEM",
      timezone: "Asia/Dhaka",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid USER profile create succeeds (no @DocumentId id field)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "USER",
      plan: "FREE",
      suspended: false,
      preferredLanguage: "EN",
      themeMode: "SYSTEM",
      timezone: "Asia/Dhaka",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner updates language and theme safely
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "BN",
      themeMode: "DARK",
      updatedAt: pastDate(500),
    })
  );

  // Owner cannot escalate role or suspend self
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot read Alice's PII or list users
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());
});

test("Posts, Social Accounts, Logs & Notifications: owner CRUD and isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("social_accounts").doc("acc_yt").set({
      userId: ALICE_UID,
      platform: "YOUTUBE",
      accountHandle: "@alicecreates",
      displayName: "Alice Creates",
      connectionMode: "OAUTH_PENDING_REVIEW",
      grantedScopes: ["https://www.googleapis.com/auth/youtube.upload"],
      tokenExpiresAtMillis: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").set({
      userId: ALICE_UID,
      title: "Launch Teaser",
      caption: "Big release tomorrow!",
      description: "Full walkthrough on our channel.",
      hashtags: ["#PIKO", "#Launch"],
      platforms: ["YOUTUBE", "INSTAGRAM"],
      mediaType: "VIDEO",
      status: "SCHEDULED",
      recurrence: "NONE",
      timezone: "Asia/Dhaka",
      scheduledAtMillis: Date.now() + 3600000,
      retryCount: 0,
      aiGenerated: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or mutate Alice's posts
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").update({
      title: "Hijack",
      updatedAt: pastDate(500),
    })
  );

  // Terminal state lock: once PUBLISHED, non-admin cannot overwrite
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").update({
      status: "PUBLISHED",
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").update({
      caption: "Tampered after publish",
      updatedAt: pastDate(200),
    })
  );

  // Notification read flag update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").set({
      userId: ALICE_UID,
      type: "SCHEDULE_REMINDER",
      title: "Upcoming Post",
      message: "Scheduled in 15 minutes",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").update({
      read: true,
      updatedAt: pastDate(200),
    })
  );
});

test("Admin security: verified admin allowed; unverified email spoof rejected", async () => {
  const spoofedAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  const verifiedAdmin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const now = pastDate(2000);

  // Spoofed email without email_verified == true must fail
  await assertFails(
    spoofedAdmin.collection("announcements").doc("ann_1").set({
      authorId: "spoof_uid",
      title: "Spoof",
      body: "Fake notice",
      severity: "WARNING",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified admin succeeds
  await assertSucceeds(
    verifiedAdmin.collection("announcements").doc("ann_1").set({
      authorId: ADMIN_UID,
      title: "Meta App Review Update",
      body: "Instagram Content Publishing API scopes updated.",
      severity: "INFO",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user can query only their own system_errors
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    alice.collection("system_errors").doc("err_1").set({
      userId: ALICE_UID,
      platform: "TIKTOK",
      code: "OAUTH_NOT_VERIFIED",
      message: "TikTok Content Posting API requires approved developer credentials.",
      createdAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("system_errors").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(alice.collection("system_errors").get());
  await assertSucceeds(verifiedAdmin.collection("system_errors").get());
});
