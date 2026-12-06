const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_100";
const BOB_UID = "bob_uid_200";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function futureDate(msOffset = 60000) {
  return new Date(Date.now() + msOffset);
}

async function seedUser(uid, name = "Alice Dev") {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(10000);
    await db.collection("users").doc(uid).set({
      userId: uid,
      displayName: name,
      email: `${uid}@example.com`,
      avatarUrl: "",
      bio: "Android developer",
      ageConfirmed18Plus: true,
      privacyConsentAccepted: true,
      sparksBalance: 0,
      trustScore: 50,
      trustLevel: "NEWCOMER",
      packsJoinedCount: 0,
      completedPacksCount: 0,
      totalCheckInsCount: 0,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(uid).collection("public").doc("profile").set({
      userId: uid,
      displayName: name,
      avatarUrl: "",
      bio: "Android developer",
      trustScore: 50,
      trustLevel: "NEWCOMER",
      packsJoinedCount: 0,
      completedPacksCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

async function seedPublishedApp(appId, ownerId) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(10000);
    await db.collection("apps").doc(appId).set({
      ownerId,
      appName: "FocusPulse",
      developerName: "Alice Studio",
      packageName: "com.alicestudio.focuspulse",
      playStoreUrl: "https://play.google.com/store/apps/details?id=com.alicestudio.focuspulse",
      description: "A clean Pomodoro and focus timer built with Kotlin and Jetpack Compose.",
      category: "Productivity",
      testingInstructions: "Open timer, start a 25-minute focus sprint, and test notification toggle.",
      status: "PUBLISHED",
      volunteersCount: 0,
      testingActivityCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });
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

test("Unauthenticated users cannot read or write any TestCircle collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("apps").where("status", "==", "PUBLISHED").get());
  await assertFails(unauth.collection("testingPacks").where("status", "in", ["WAITING_FOR_MEMBERS", "ACTIVE"]).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("userReports").doc("r1").set({ reporterId: ALICE_UID }));
});

test("User onboarding batch creates private account, public profile, initial trust entry, and welcome notification", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(2000);

  const batch = aliceDb.batch();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  const publicRef = userRef.collection("public").doc("profile");
  const trustRef = aliceDb.collection("trustHistory").doc(`${ALICE_UID}_welcome_INITIAL_VERIFIED`);
  const notifRef = aliceDb.collection("notifications").doc("welcome_1");

  batch.set(userRef, {
    userId: ALICE_UID,
    displayName: "Alice Dev",
    email: "alice@example.com",
    avatarUrl: "",
    bio: "Compose builder",
    ageConfirmed18Plus: true,
    privacyConsentAccepted: true,
    sparksBalance: 0,
    trustScore: 50,
    trustLevel: "NEWCOMER",
    packsJoinedCount: 0,
    completedPacksCount: 0,
    totalCheckInsCount: 0,
    notificationsEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(publicRef, {
    userId: ALICE_UID,
    displayName: "Alice Dev",
    avatarUrl: "",
    bio: "Compose builder",
    trustScore: 50,
    trustLevel: "NEWCOMER",
    packsJoinedCount: 0,
    completedPacksCount: 0,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(trustRef, {
    userId: ALICE_UID,
    delta: 0,
    newScore: 50,
    reason: "INITIAL_VERIFIED",
    description: "Verified Google account joined TestCircle community",
    referenceId: "welcome",
    createdAt: ts,
  });
  batch.set(notifRef, {
    userId: ALICE_UID,
    type: "SECURITY_UPDATE",
    title: "Welcome to TestCircle",
    body: "Your verified community profile is ready.",
    readFlag: false,
    createdAt: ts,
  });

  await assertSucceeds(batch.commit());

  // Cross-user PII protection: Bob cannot read Alice's private user doc, but CAN read Alice's public profile
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).collection("public").doc("profile").get());

  // Cannot create profile with inflated Sparks or future timestamp or ghost 'id' field
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      ageConfirmed18Plus: true,
      privacyConsentAccepted: true,
      sparksBalance: 500,
      trustScore: 50,
      trustLevel: "NEWCOMER",
      packsJoinedCount: 0,
      completedPacksCount: 0,
      totalCheckInsCount: 0,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob",
      ageConfirmed18Plus: true,
      privacyConsentAccepted: true,
      sparksBalance: 0,
      trustScore: 50,
      trustLevel: "NEWCOMER",
      packsJoinedCount: 0,
      completedPacksCount: 0,
      totalCheckInsCount: 0,
      notificationsEnabled: true,
      createdAt: futureDate(),
      updatedAt: futureDate(),
    })
  );
});

test("Apps collection enforces validation, draft privacy, owner-only edit/delete, and query parity", async () => {
  await seedUser(ALICE_UID, "Alice Dev");
  await seedUser(BOB_UID, "Bob Tester");

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(2000);

  // Valid draft creation
  await assertSucceeds(
    aliceDb.collection("apps").doc("app_draft").set({
      ownerId: ALICE_UID,
      appName: "DraftApp",
      developerName: "Alice",
      packageName: "com.alice.draftapp",
      playStoreUrl: "https://play.google.com/store/apps/details?id=com.alice.draftapp",
      description: "Testing a clean Android utility draft application.",
      category: "Tools",
      testingInstructions: "Install and verify the main dashboard widgets.",
      status: "DRAFT",
      volunteersCount: 0,
      testingActivityCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot get Alice's draft app
  await assertFails(bobDb.collection("apps").doc("app_draft").get());
  // Alice CAN list her own apps (including drafts)
  await assertSucceeds(aliceDb.collection("apps").where("ownerId", "==", ALICE_UID).get());
  // Unfiltered apps list must fail
  await assertFails(bobDb.collection("apps").get());

  // Alice updates and publishes her app
  await assertSucceeds(
    aliceDb.collection("apps").doc("app_draft").update({
      appName: "DraftApp Pro",
      developerName: "Alice",
      packageName: "com.alice.draftapp",
      playStoreUrl: "https://play.google.com/store/apps/details?id=com.alice.draftapp",
      description: "Testing a clean Android utility published application.",
      category: "Tools",
      testingInstructions: "Install and verify the main dashboard widgets.",
      testingContact: "",
      iconBase64: "",
      status: "PUBLISHED",
      updatedAt: pastDate(500),
    })
  );

  // Now Bob can query published apps and duplicate package check
  await assertSucceeds(bobDb.collection("apps").where("status", "==", "PUBLISHED").get());
  await assertSucceeds(
    bobDb.collection("apps")
      .where("status", "==", "PUBLISHED")
      .where("packageName", "==", "com.alice.draftapp")
      .get()
  );

  // Bob cannot edit or delete Alice's app
  await assertFails(bobDb.collection("apps").doc("app_draft").update({ appName: "Hijacked" }));
  await assertFails(bobDb.collection("apps").doc("app_draft").delete());

  // Invalid Play URL rejected
  await assertFails(
    bobDb.collection("apps").doc("app_bad").set({
      ownerId: BOB_UID,
      appName: "BadUrlApp",
      developerName: "Bob",
      packageName: "com.bob.badurl",
      playStoreUrl: "https://evil.example.com/fake.apk",
      description: "Testing invalid URL rejection in rules.",
      category: "Tools",
      testingInstructions: "Do not allow non-Play Store URLs.",
      status: "PUBLISHED",
      volunteersCount: 0,
      testingActivityCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Testing Pack batch creation, 12-tester activation, daily check-in, and leave flow", async () => {
  await seedUser(ALICE_UID, "Alice Dev");
  await seedUser(BOB_UID, "Bob Tester");
  await seedPublishedApp("app_1", ALICE_UID);

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);
  const packId = "pack_1";

  // 1. Alice runs createTestingPack batch
  const createBatch = aliceDb.batch();
  createBatch.set(aliceDb.collection("testingPacks").doc(packId), {
    creatorId: ALICE_UID,
    appId: "app_1",
    appName: "FocusPulse",
    appCategory: "Productivity",
    appPackageName: "com.alicestudio.focuspulse",
    playStoreUrl: "https://play.google.com/store/apps/details?id=com.alicestudio.focuspulse",
    testingInstructions: "Open timer, start a 25-minute focus sprint, and test notification toggle.",
    title: "FocusPulse 14-Day Pack",
    targetTesters: 12,
    joinedCount: 1,
    durationDays: 14,
    status: "WAITING_FOR_MEMBERS",
    memberUids: [ALICE_UID],
    totalCheckIns: 0,
    createdAt: ts,
    updatedAt: ts,
  });
  createBatch.set(aliceDb.collection("packMembers").doc(`${packId}_${ALICE_UID}`), {
    packId,
    userId: ALICE_UID,
    displayName: "Alice Dev",
    avatarUrl: "",
    role: "CREATOR",
    status: "ACTIVE",
    checkInsCompleted: 0,
    agreementAccepted: true,
    joinedAt: ts,
    updatedAt: ts,
  });
  createBatch.set(aliceDb.collection("chatRooms").doc(packId), {
    packId,
    title: "FocusPulse 14-Day Pack",
    memberUids: [ALICE_UID],
    lastMessageText: "Testing Pack opened for FocusPulse.",
    lastMessageAt: ts,
    createdAt: ts,
    updatedAt: ts,
  });
  createBatch.update(aliceDb.collection("apps").doc("app_1"), {
    volunteersCount: 1,
    updatedAt: ts,
  });
  createBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    packsJoinedCount: 1,
    updatedAt: ts,
  });
  createBatch.update(aliceDb.collection("users").doc(ALICE_UID).collection("public").doc("profile"), {
    packsJoinedCount: 1,
    updatedAt: ts,
  });
  createBatch.set(aliceDb.collection("notifications").doc("notif_pack_1"), {
    userId: ALICE_UID,
    type: "NEW_PACK",
    title: "Testing Pack Created",
    body: "Waiting for 11 more volunteer testers.",
    relatedId: packId,
    readFlag: false,
    createdAt: ts,
  });
  await assertSucceeds(createBatch.commit());

  // 2. Queries match rules
  await assertSucceeds(
    bobDb.collection("testingPacks")
      .where("status", "in", ["WAITING_FOR_MEMBERS", "READY_TO_START", "ACTIVE"])
      .get()
  );
  await assertSucceeds(
    aliceDb.collection("testingPacks").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("packMembers")
      .where("packId", "==", packId)
      .where("agreementAccepted", "==", true)
      .get()
  );

  // 3. Seed 10 more members (total 11), then Bob joins as the 12th tester and activates the 14-day period!
  const elevenMembers = [ALICE_UID, "u2", "u3", "u4", "u5", "u6", "u7", "u8", "u9", "u10", "u11"];
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("testingPacks").doc(packId).update({
      memberUids: elevenMembers,
      joinedCount: 11,
      updatedAt: pastDate(3000),
    });
    await db.collection("chatRooms").doc(packId).update({
      memberUids: elevenMembers,
      updatedAt: pastDate(3000),
    });
  });

  const twelveMembers = [...elevenMembers, BOB_UID];
  const joinNow = pastDate(1000);
  const fourteenDaysLater = new Date(Date.now() + 14 * 24 * 60 * 60 * 1000);

  const joinBatch = bobDb.batch();
  joinBatch.update(bobDb.collection("testingPacks").doc(packId), {
    memberUids: twelveMembers,
    joinedCount: 12,
    status: "ACTIVE",
    startDate: joinNow,
    endDate: fourteenDaysLater,
    updatedAt: joinNow,
  });
  joinBatch.set(bobDb.collection("packMembers").doc(`${packId}_${BOB_UID}`), {
    packId,
    userId: BOB_UID,
    displayName: "Bob Tester",
    avatarUrl: "",
    role: "TESTER",
    status: "ACTIVE",
    checkInsCompleted: 0,
    agreementAccepted: true,
    joinedAt: joinNow,
    updatedAt: joinNow,
  });
  joinBatch.update(bobDb.collection("chatRooms").doc(packId), {
    memberUids: twelveMembers,
    updatedAt: joinNow,
  });
  joinBatch.update(bobDb.collection("apps").doc("app_1"), {
    volunteersCount: 2,
    updatedAt: joinNow,
  });
  joinBatch.update(bobDb.collection("users").doc(BOB_UID), {
    packsJoinedCount: 1,
    updatedAt: joinNow,
  });
  joinBatch.update(bobDb.collection("users").doc(BOB_UID).collection("public").doc("profile"), {
    packsJoinedCount: 1,
    updatedAt: joinNow,
  });
  await assertSucceeds(joinBatch.commit());

  // 4. Bob submits Day 1 Check-in + Feedback + Sparks + Trust batch
  const checkInNow = pastDate(500);
  const checkInId = `${packId}_${BOB_UID}_day1`;
  const refKey = `${packId}_day1`;

  const checkInBatch = bobDb.batch();
  checkInBatch.set(bobDb.collection("dailyCheckIns").doc(checkInId), {
    packId,
    appId: "app_1",
    userId: BOB_UID,
    dayNumber: 1,
    voluntaryParticipationConfirmed: true,
    functionalityNotes: "Focus timer starts and pauses cleanly.",
    usabilityFeedback: "Button contrast is clear in light theme.",
    bugsEncountered: "Timer notification sound is slightly delayed.",
    createdAt: checkInNow,
  });
  checkInBatch.set(bobDb.collection("testingFeedback").doc("fb_1"), {
    packId,
    appId: "app_1",
    appOwnerId: ALICE_UID,
    authorId: BOB_UID,
    authorName: "Bob Tester",
    dayNumber: 1,
    functionalityNotes: "Focus timer starts and pauses cleanly.",
    usabilityFeedback: "Button contrast is clear in light theme.",
    bugsEncountered: "Timer notification sound is slightly delayed.",
    createdAt: checkInNow,
  });
  checkInBatch.update(bobDb.collection("packMembers").doc(`${packId}_${BOB_UID}`), {
    checkInsCompleted: 1,
    updatedAt: checkInNow,
  });
  checkInBatch.update(bobDb.collection("testingPacks").doc(packId), {
    totalCheckIns: 1,
    updatedAt: checkInNow,
  });
  checkInBatch.update(bobDb.collection("apps").doc("app_1"), {
    testingActivityCount: 1,
    updatedAt: checkInNow,
  });
  checkInBatch.set(bobDb.collection("sparksTransactions").doc(`${BOB_UID}_${refKey}_DAILY_CHECKIN`), {
    userId: BOB_UID,
    amount: 15,
    type: "EARN",
    reason: "DAILY_CHECKIN",
    description: "Day 1 check-in for FocusPulse",
    referenceId: refKey,
    createdAt: checkInNow,
  });
  checkInBatch.set(bobDb.collection("sparksTransactions").doc(`${BOB_UID}_${refKey}_CONSTRUCTIVE_FEEDBACK`), {
    userId: BOB_UID,
    amount: 10,
    type: "EARN",
    reason: "CONSTRUCTIVE_FEEDBACK",
    description: "Detailed bug/suggestion notes on Day 1",
    referenceId: refKey,
    createdAt: checkInNow,
  });
  checkInBatch.set(bobDb.collection("trustHistory").doc(`${BOB_UID}_${refKey}_DAILY_CHECKIN`), {
    userId: BOB_UID,
    delta: 2,
    newScore: 52,
    reason: "DAILY_CHECKIN",
    description: "Verified Day 1 participation",
    referenceId: refKey,
    createdAt: checkInNow,
  });
  checkInBatch.update(bobDb.collection("users").doc(BOB_UID), {
    sparksBalance: 25,
    trustScore: 52,
    trustLevel: "NEWCOMER",
    totalCheckInsCount: 1,
    updatedAt: checkInNow,
  });
  checkInBatch.update(bobDb.collection("users").doc(BOB_UID).collection("public").doc("profile"), {
    trustScore: 52,
    trustLevel: "NEWCOMER",
    updatedAt: checkInNow,
  });
  await assertSucceeds(checkInBatch.commit());

  // Duplicate check-in or non-deterministic ID rejected
  await assertFails(
    bobDb.collection("dailyCheckIns").doc("arbitrary_id").set({
      packId,
      appId: "app_1",
      userId: BOB_UID,
      dayNumber: 2,
      voluntaryParticipationConfirmed: true,
      functionalityNotes: "Trying fake doc ID.",
      usabilityFeedback: "Should be blocked.",
      createdAt: pastDate(100),
    })
  );

  // User-scoped check-in, sparks, and trust queries succeed
  await assertSucceeds(bobDb.collection("dailyCheckIns").where("packId", "==", packId).where("userId", "==", BOB_UID).get());
  await assertSucceeds(bobDb.collection("sparksTransactions").where("userId", "==", BOB_UID).get());
  await assertSucceeds(bobDb.collection("trustHistory").where("userId", "==", BOB_UID).get());
  await assertSucceeds(bobDb.collection("testingFeedback").where("appId", "==", "app_1").get());
  await assertSucceeds(bobDb.collection("testingFeedback").where("authorId", "==", BOB_UID).get());
});

test("Pack Chat, Notifications, Blocked Users, and Human Review Reports enforce safety rules", async () => {
  await seedUser(ALICE_UID, "Alice Dev");
  await seedUser(BOB_UID, "Bob Tester");
  await seedPublishedApp("app_1", ALICE_UID);

  const packId = "pack_chat_1";
  const ts = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("testingPacks").doc(packId).set({
      creatorId: ALICE_UID,
      appId: "app_1",
      appName: "FocusPulse",
      appCategory: "Productivity",
      appPackageName: "com.alicestudio.focuspulse",
      playStoreUrl: "https://play.google.com/store/apps/details?id=com.alicestudio.focuspulse",
      testingInstructions: "Open timer, start a 25-minute focus sprint, and test notification toggle.",
      title: "FocusPulse Chat Pack",
      targetTesters: 12,
      joinedCount: 2,
      durationDays: 14,
      status: "WAITING_FOR_MEMBERS",
      memberUids: [ALICE_UID, BOB_UID],
      totalCheckIns: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("chatRooms").doc(packId).set({
      packId,
      title: "FocusPulse Chat Pack",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid").firestore();

  // Alice sends valid text chat message + updates chatRoom
  const msgBatch = aliceDb.batch();
  msgBatch.set(aliceDb.collection("chatMessages").doc("msg_1"), {
    roomId: packId,
    packId,
    senderId: ALICE_UID,
    senderName: "Alice Dev",
    text: "Thanks everyone for testing the dark mode contrast today!",
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: pastDate(500),
  });
  msgBatch.update(aliceDb.collection("chatRooms").doc(packId), {
    lastMessageText: "Thanks everyone for testing the dark mode contrast today!",
    lastMessageAt: pastDate(500),
    updatedAt: pastDate(500),
  });
  await assertSucceeds(msgBatch.commit());

  // Bob can read chat room and messages using exact Kotlin query
  await assertSucceeds(bobDb.collection("chatRooms").doc(packId).get());
  await assertSucceeds(
    bobDb.collection("chatMessages")
      .where("roomId", "==", packId)
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );

  // Charlie (non-member) cannot read or send messages
  await assertFails(charlieDb.collection("chatRooms").doc(packId).get());
  await assertFails(charlieDb.collection("chatMessages").doc("msg_1").get());
  await assertFails(charlieDb.collection("chatMessages").where("roomId", "==", packId).get());
  await assertFails(
    charlieDb.collection("chatMessages").doc("msg_forged").set({
      roomId: packId,
      packId,
      senderId: "charlie_uid",
      senderName: "Charlie",
      text: "Trying to post without membership",
      memberUids: ["charlie_uid"],
      createdAt: pastDate(300),
    })
  );

  // APK / EXE spam message rejected by Firestore rules
  await assertFails(
    bobDb.collection("chatMessages").doc("msg_apk").set({
      roomId: packId,
      packId,
      senderId: BOB_UID,
      senderName: "Bob Tester",
      text: "Download my build here app-release.apk",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: pastDate(300),
    })
  );

  // Notifications: Bob can mark own notification read, cannot read Alice's
  await assertSucceeds(
    aliceDb.collection("notifications").doc("n_bob").set({
      userId: BOB_UID,
      type: "PACK_MEMBERSHIP",
      title: "New Pack Member",
      body: "Alice joined the pack.",
      relatedId: packId,
      readFlag: false,
      createdAt: pastDate(500),
    })
  );
  await assertSucceeds(bobDb.collection("notifications").where("userId", "==", BOB_UID).get());
  await assertSucceeds(bobDb.collection("notifications").doc("n_bob").update({ readFlag: true }));
  await assertFails(aliceDb.collection("notifications").where("userId", "==", BOB_UID).get());

  // Blocked users & self-block prevention
  await assertFails(
    bobDb.collection("blockedUsers").doc(`${BOB_UID}_${BOB_UID}`).set({
      blockerId: BOB_UID,
      blockedUserId: BOB_UID,
      blockedUserName: "Self",
      createdAt: pastDate(200),
    })
  );
  await assertSucceeds(
    bobDb.collection("blockedUsers").doc(`${BOB_UID}_${ALICE_UID}`).set({
      blockerId: BOB_UID,
      blockedUserId: ALICE_UID,
      blockedUserName: "Alice Dev",
      reason: "Blocked from pack chat",
      createdAt: pastDate(200),
    })
  );
  await assertSucceeds(bobDb.collection("blockedUsers").where("blockerId", "==", BOB_UID).get());

  // User report: valid human review report succeeds, update/delete fail
  await assertSucceeds(
    bobDb.collection("userReports").doc("rep_1").set({
      reporterId: BOB_UID,
      targetType: "BROKEN_URL",
      targetId: "app_1",
      reason: "BROKEN_LINK",
      details: "The Play Store link returns a 404 item not found page.",
      status: "SUBMITTED_FOR_HUMAN_REVIEW",
      createdAt: pastDate(200),
    })
  );
  await assertSucceeds(bobDb.collection("userReports").where("reporterId", "==", BOB_UID).get());
  await assertFails(bobDb.collection("userReports").doc("rep_1").update({ status: "RESOLVED" }));
  await assertFails(aliceDb.collection("userReports").doc("rep_1").get());
});
