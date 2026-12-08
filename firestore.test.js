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

test("User profile starts at 0 Sparks with onboardingComplete=false and 4-step group setup awards 50 Sparks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(2000);

  const batch = aliceDb.batch();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  const publicRef = userRef.collection("public").doc("profile");
  const trustRef = aliceDb.collection("trustHistory").doc(`${ALICE_UID}_welcome_INITIAL_VERIFIED`);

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
    onboardingComplete: false,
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

  await assertSucceeds(batch.commit());

  // Complete 4-step onboarding (+50 Sparks)
  const onboardBatch = aliceDb.batch();
  const now = pastDate(500);
  onboardBatch.update(userRef, {
    onboardingComplete: true,
    sparksBalance: 50,
    updatedAt: now,
  });
  onboardBatch.set(aliceDb.collection("sparksTransactions").doc(`${ALICE_UID}_welcome_WELCOME_ACTIVITY`), {
    userId: ALICE_UID,
    amount: 50,
    type: "EARN",
    reason: "WELCOME_ACTIVITY",
    description: "Completed Google Group onboarding verification",
    referenceId: "welcome",
    createdAt: now,
  });
  onboardBatch.set(aliceDb.collection("notifications").doc("welcome_1"), {
    userId: ALICE_UID,
    type: "SPARKS_EARNED",
    title: "Sparks Earned",
    body: "You earned 50 Sparks for completing Google Group verification!",
    sparksAmount: 50,
    readFlag: false,
    createdAt: now,
  });
  await assertSucceeds(onboardBatch.commit());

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

  // Valid NOT_LISTED app creation with listingPlan & testedByUids
  await assertSucceeds(
    aliceDb.collection("apps").doc("app_draft").set({
      ownerId: ALICE_UID,
      appName: "DraftApp",
      developerName: "Alice",
      packageName: "com.alice.draftapp",
      playStoreUrl: "https://play.google.com/store/apps/details?id=com.alice.draftapp",
      description: "",
      category: "Tools",
      testingInstructions: "",
      requiresTestLogin: true,
      testLoginEmail: "tester@alice.dev",
      testLoginPassword: "secret123",
      playConsoleSetupCompleted: true,
      listingPlan: "FREE",
      targetTesters: 12,
      testedByUids: [],
      status: "NOT_LISTED",
      volunteersCount: 0,
      testingActivityCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot get Alice's non-listed app
  await assertFails(bobDb.collection("apps").doc("app_draft").get());
  // Alice CAN list her own apps (including NOT_LISTED)
  await assertSucceeds(aliceDb.collection("apps").where("ownerId", "==", ALICE_UID).get());
  // Unfiltered apps list must fail
  await assertFails(bobDb.collection("apps").get());

  // Alice lists her app in Quick Apps (LISTED, Free 7-day plan)
  const listedNow = pastDate(500);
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
      listingPlan: "FREE",
      targetTesters: 12,
      status: "LISTED",
      listedAt: listedNow,
      expiresAt: futureDate(7 * 24 * 60 * 60 * 1000),
      updatedAt: listedNow,
    })
  );

  // Now Bob can query listed apps (Quick Apps parity) and duplicate package check
  await assertSucceeds(bobDb.collection("apps").where("status", "in", ["LISTED", "PUBLISHED"]).get());
  await assertSucceeds(
    bobDb.collection("apps")
      .where("status", "==", "LISTED")
      .where("packageName", "==", "com.alice.draftapp")
      .get()
  );

  // Bob can record himself as a Quick Apps tester via testedByUids & counters
  await assertSucceeds(
    bobDb.collection("apps").doc("app_draft").update({
      testedByUids: [BOB_UID],
      volunteersCount: 1,
      testingActivityCount: 1,
      updatedAt: pastDate(200),
    })
  );

  // Bob cannot edit app metadata or delete Alice's app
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

test("Testing Pack batch creation, 16-developer activation, mutual app install, and check-in flow", async () => {
  await seedUser(ALICE_UID, "Alice Dev");
  await seedUser(BOB_UID, "Bob Tester");
  await seedPublishedApp("app_1", ALICE_UID);

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);
  const packId = "pack_1";

  // 1. Alice runs createTestingPack / queue group batch
  const createBatch = aliceDb.batch();
  createBatch.set(aliceDb.collection("testingPacks").doc(packId), {
    creatorId: ALICE_UID,
    appId: "app_1",
    appName: "FocusPulse",
    appCategory: "Productivity",
    appPackageName: "com.alicestudio.focuspulse",
    playStoreUrl: "https://play.google.com/store/apps/details?id=com.alicestudio.focuspulse",
    testingInstructions: "Open timer, start a 25-minute focus sprint, and test notification toggle.",
    title: "Pack #PACK1001",
    targetTesters: 16,
    joinedCount: 1,
    durationDays: 14,
    entryCostSparks: 80,
    status: "WAITING_FOR_MEMBERS",
    memberUids: [ALICE_UID],
    totalCheckIns: 0,
    testingStartsAt: futureDate(86400000),
    createdAt: ts,
    updatedAt: ts,
  });
  createBatch.set(aliceDb.collection("packMembers").doc(`${packId}_${ALICE_UID}`), {
    packId,
    userId: ALICE_UID,
    displayName: "Alice Dev",
    avatarUrl: "",
    appId: "app_1",
    appName: "FocusPulse",
    developerName: "Alice Studio",
    appIconBase64: "",
    playStoreUrl: "https://play.google.com/store/apps/details?id=com.alicestudio.focuspulse",
    installedAppIds: [],
    role: "CREATOR",
    status: "ACTIVE",
    checkInsCompleted: 0,
    agreementAccepted: true,
    joinedAt: ts,
    updatedAt: ts,
  });
  createBatch.set(aliceDb.collection("chatRooms").doc(packId), {
    packId,
    title: "Pack #PACK1001",
    memberUids: [ALICE_UID],
    lastMessageText: "Testing Group opened for FocusPulse.",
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
    body: "Waiting for 15 more developers.",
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

  // 3. Seed 14 more members (total 15), then Bob joins as the 16th tester and activates the 14-day period!
  const fifteenMembers = [
    ALICE_UID, "u2", "u3", "u4", "u5", "u6", "u7", "u8",
    "u9", "u10", "u11", "u12", "u13", "u14", "u15"
  ];
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("testingPacks").doc(packId).update({
      memberUids: fifteenMembers,
      joinedCount: 15,
      updatedAt: pastDate(3000),
    });
    await db.collection("chatRooms").doc(packId).update({
      memberUids: fifteenMembers,
      updatedAt: pastDate(3000),
    });
  });

  const sixteenMembers = [...fifteenMembers, BOB_UID];
  const joinNow = pastDate(1000);
  const fourteenDaysLater = new Date(Date.now() + 14 * 24 * 60 * 60 * 1000);

  const joinBatch = bobDb.batch();
  joinBatch.update(bobDb.collection("testingPacks").doc(packId), {
    memberUids: sixteenMembers,
    joinedCount: 16,
    status: "ACTIVE",
    testingStartsAt: futureDate(86400000),
    startDate: joinNow,
    endDate: fourteenDaysLater,
    updatedAt: joinNow,
  });
  joinBatch.set(bobDb.collection("packMembers").doc(`${packId}_${BOB_UID}`), {
    packId,
    userId: BOB_UID,
    displayName: "Bob Tester",
    avatarUrl: "",
    appId: "app_1",
    appName: "BobApp",
    developerName: "Bob Studio",
    appIconBase64: "",
    playStoreUrl: "https://play.google.com/store/apps/details?id=com.bob.app",
    installedAppIds: [],
    role: "TESTER",
    status: "ACTIVE",
    checkInsCompleted: 0,
    agreementAccepted: true,
    joinedAt: joinNow,
    updatedAt: joinNow,
  });
  joinBatch.update(bobDb.collection("chatRooms").doc(packId), {
    memberUids: sixteenMembers,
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

  // 3b. Bob records mutual install on app_1
  await assertSucceeds(
    bobDb.collection("packMembers").doc(`${packId}_${BOB_UID}`).update({
      installedAppIds: ["app_1"],
      updatedAt: pastDate(700),
    })
  );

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

test("Admin unlimited coins, 220-coin listing, 3-step installVerifications, uninstall penalty, and 15-day group kick rules", async () => {
  const ADMIN_UID = "admin_uid_001";
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "mrjaat88750@gmail.com" }).firestore();
  const ts = pastDate(5000);

  // Admin can initialize at 999,999,999 Coins
  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      displayName: "Admin User",
      email: "mrjaat88750@gmail.com",
      avatarUrl: "",
      bio: "Community Admin",
      ageConfirmed18Plus: true,
      privacyConsentAccepted: true,
      sparksBalance: 999999999,
      trustScore: 50,
      trustLevel: "NEWCOMER",
      packsJoinedCount: 0,
      completedPacksCount: 0,
      totalCheckInsCount: 0,
      notificationsEnabled: true,
      onboardingComplete: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular user Bob starts with 220 Coins via seed and tests Alice's Home app
  await seedUser(ALICE_UID, "Alice Dev");
  await seedUser(BOB_UID, "Bob Tester");
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).update({ sparksBalance: 220 });
  });
  await seedPublishedApp("app_home_1", ALICE_UID);

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(1000);

  // Bob completes 3-step Home Screen verification (+20 Coins)
  const verifyBatch = bobDb.batch();
  verifyBatch.set(bobDb.collection("installVerifications").doc(`app_home_1_${BOB_UID}`), {
    appId: "app_home_1",
    appName: "FocusPulse",
    packageName: "com.alicestudio.focuspulse",
    appOwnerId: ALICE_UID,
    testerUid: BOB_UID,
    testerName: "Bob Tester",
    source: "HOME",
    packId: "",
    step1Installed: true,
    step2Active40s: true,
    step3ReviewConfirmed: true,
    coinsAwarded: 20,
    status: "VERIFIED",
    verifiedAt: now,
    windowEndsAt: futureDate(14 * 24 * 60 * 60 * 1000),
    createdAt: now,
    updatedAt: now,
  });
  verifyBatch.update(bobDb.collection("apps").doc("app_home_1"), {
    testedByUids: [BOB_UID],
    volunteersCount: 1,
    testingActivityCount: 1,
    updatedAt: now,
  });
  verifyBatch.update(bobDb.collection("users").doc(BOB_UID), {
    sparksBalance: 240,
    updatedAt: now,
  });
  verifyBatch.set(bobDb.collection("sparksTransactions").doc(`${BOB_UID}_home_test_app_home_1_APP_INSTALL_TEST`), {
    userId: BOB_UID,
    amount: 20,
    type: "EARN",
    reason: "APP_INSTALL_TEST",
    description: "Tested & reviewed FocusPulse on Home Screen",
    referenceId: "home_test_app_home_1",
    createdAt: now,
  });
  await assertSucceeds(verifyBatch.commit());

  // Bob lists his own app for 220 Coins on Home Screen
  const bobAppRef = bobDb.collection("apps").doc("app_bob_1");
  await assertSucceeds(
    bobAppRef.set({
      ownerId: BOB_UID,
      appName: "BobNote",
      developerName: "Bob Studio",
      packageName: "com.bob.bobnote",
      playStoreUrl: "https://play.google.com/store/apps/details?id=com.bob.bobnote",
      description: "Clean note app for Android testers.",
      category: "Tools",
      testingInstructions: "Create a note and pin it.",
      listingPlan: "FREE",
      targetTesters: 12,
      testedByUids: [],
      status: "LISTED",
      volunteersCount: 0,
      testingActivityCount: 0,
      listedAt: now,
      expiresAt: futureDate(14 * 24 * 60 * 60 * 1000),
      createdAt: now,
      updatedAt: now,
    })
  );
  const spendBatch = bobDb.batch();
  spendBatch.update(bobDb.collection("users").doc(BOB_UID), {
    sparksBalance: 20,
    updatedAt: pastDate(500),
  });
  spendBatch.set(bobDb.collection("sparksTransactions").doc(`${BOB_UID}_list_app_bob_1_QUICK_APP_LISTING`), {
    userId: BOB_UID,
    amount: -220,
    type: "SPEND",
    reason: "QUICK_APP_LISTING",
    description: "Listed BobNote on Home Screen for 12 testers / 14 days",
    referenceId: "list_app_bob_1",
    createdAt: pastDate(500),
  });
  await assertSucceeds(spendBatch.commit());

  // Bob uninstalls app_home_1 early -> penalty (-20 Coins), UNINSTALLED_EARLY, warning on Bob's user + app
  const penaltyNow = pastDate(200);
  const penaltyBatch = bobDb.batch();
  penaltyBatch.update(bobDb.collection("installVerifications").doc(`app_home_1_${BOB_UID}`), {
    status: "UNINSTALLED_EARLY",
    uninstalledDetectedAt: penaltyNow,
    updatedAt: penaltyNow,
  });
  penaltyBatch.update(bobDb.collection("apps").doc("app_home_1"), {
    testedByUids: [],
    volunteersCount: 0,
    updatedAt: penaltyNow,
  });
  penaltyBatch.update(bobDb.collection("users").doc(BOB_UID), {
    sparksBalance: 0,
    uninstallWarningsCount: 1,
    earlyUninstallWarningActive: true,
    warningMessage: "You uninstalled FocusPulse before 14 days. Reinstall within 24 hours to avoid delisting.",
    warningDeadlineAt: futureDate(24 * 60 * 60 * 1000),
    updatedAt: penaltyNow,
  });
  penaltyBatch.update(bobAppRef, {
    warningBannerMessage: "Warning: You uninstalled a Home Screen app before 14 days. Reinstall within 24h.",
    warningIssuedAt: penaltyNow,
    updatedAt: penaltyNow,
  });
  penaltyBatch.set(bobDb.collection("sparksTransactions").doc(`${BOB_UID}_penalty_app_home_1_UNINSTALL_PENALTY`), {
    userId: BOB_UID,
    amount: -20,
    type: "SPEND",
    reason: "UNINSTALL_PENALTY",
    description: "Early uninstall penalty for FocusPulse",
    referenceId: "penalty_app_home_1",
    createdAt: penaltyNow,
  });
  penaltyBatch.set(bobDb.collection("notifications").doc("warn_bob_1"), {
    userId: BOB_UID,
    type: "UNINSTALL_WARNING",
    title: "Early Uninstall Warning",
    body: "You uninstalled FocusPulse before 14 days. -20 Coins deducted.",
    relatedId: "app_home_1",
    readFlag: false,
    createdAt: penaltyNow,
  });
  await assertSucceeds(penaltyBatch.commit());

  // 15-day Testing Group + Day 15 check-in + KICKED + GROUP_KICK_VIOLATION notification
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("testingPacks").doc("pack_15").set({
      creatorId: ALICE_UID,
      appId: "app_home_1",
      appName: "FocusPulse",
      appCategory: "Productivity",
      appPackageName: "com.alicestudio.focuspulse",
      playStoreUrl: "https://play.google.com/store/apps/details?id=com.alicestudio.focuspulse",
      testingInstructions: "Test daily.",
      title: "15-Day Group",
      targetTesters: 16,
      joinedCount: 2,
      durationDays: 15,
      entryCostSparks: 80,
      status: "ACTIVE",
      memberUids: [ALICE_UID, BOB_UID],
      totalCheckIns: 0,
      startDate: ts,
      endDate: futureDate(15 * 24 * 60 * 60 * 1000),
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("packMembers").doc(`pack_15_${BOB_UID}`).set({
      packId: "pack_15",
      userId: BOB_UID,
      displayName: "Bob Tester",
      appId: "app_bob_1",
      appName: "BobNote",
      installedAppIds: ["app_home_1"],
      role: "TESTER",
      status: "ACTIVE",
      checkInsCompleted: 14,
      agreementAccepted: true,
      joinedAt: ts,
      updatedAt: ts,
    });
    await db.collection("chatRooms").doc("pack_15").set({
      packId: "pack_15",
      title: "15-Day Group",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Day 15 check-in allowed by rules
  await assertSucceeds(
    bobDb.collection("dailyCheckIns").doc(`pack_15_${BOB_UID}_day15`).set({
      packId: "pack_15",
      appId: "app_home_1",
      userId: BOB_UID,
      dayNumber: 15,
      voluntaryParticipationConfirmed: true,
      functionalityNotes: "Day 15 final regression test complete.",
      usabilityFeedback: "Smooth experience across all 15 days.",
      createdAt: pastDate(100),
    })
  );

  // Kick self on violation & send GROUP_KICK_VIOLATION alert to peer owner
  const kickNow = pastDate(50);
  const kickBatch = bobDb.batch();
  kickBatch.update(bobDb.collection("packMembers").doc(`pack_15_${BOB_UID}`), {
    status: "KICKED",
    installedAppIds: [],
    updatedAt: kickNow,
  });
  kickBatch.update(bobDb.collection("testingPacks").doc("pack_15"), {
    memberUids: [ALICE_UID],
    joinedCount: 1,
    updatedAt: kickNow,
  });
  kickBatch.update(bobDb.collection("chatRooms").doc("pack_15"), {
    memberUids: [ALICE_UID],
    updatedAt: kickNow,
  });
  kickBatch.set(bobDb.collection("notifications").doc("kick_alice_1"), {
    userId: ALICE_UID,
    type: "GROUP_KICK_VIOLATION",
    title: "Member Removed From Group",
    body: "Bob Tester uninstalled your app 'FocusPulse' before 15 days and was removed from the group.",
    relatedId: "pack_15",
    readFlag: false,
    createdAt: kickNow,
  });
  await assertSucceeds(kickBatch.commit());
});

test("Config appStats, Early-Bird 300 bonus, 30s check, REMOVED group penalties, and Verified Clean Developer badge", async () => {
  await seedUser(BOB_UID, "Bob Tester");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(2000);

  // 1. config/appStats create & +1 increment allowed, +2 denied
  const statsRef = aliceDb.collection("config").doc("appStats");
  await assertSucceeds(
    statsRef.set({
      totalUsers: 1,
      totalListedApps: 0,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    statsRef.update({
      totalUsers: 2,
      totalListedApps: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    statsRef.update({
      totalUsers: 5,
      totalListedApps: 1,
      updatedAt: pastDate(500),
    })
  );

  // 2. Early-Bird user creation with 300 Free Coins & verifiedCleanDeveloper
  const earlyBatch = aliceDb.batch();
  earlyBatch.set(aliceDb.collection("users").doc(ALICE_UID), {
    userId: ALICE_UID,
    displayName: "Alice Early",
    email: "alice@example.com",
    avatarUrl: "",
    bio: "Early bird builder",
    ageConfirmed18Plus: true,
    privacyConsentAccepted: true,
    sparksBalance: 300,
    trustScore: 50,
    trustLevel: "NEWCOMER",
    packsJoinedCount: 0,
    completedPacksCount: 0,
    totalCheckInsCount: 0,
    notificationsEnabled: true,
    onboardingComplete: false,
    verifiedCleanDeveloper: false,
    createdAt: ts,
    updatedAt: ts,
  });
  earlyBatch.set(aliceDb.collection("sparksTransactions").doc(`${ALICE_UID}_early_bird_signup_EARLY_BIRD_BONUS`), {
    userId: ALICE_UID,
    amount: 300,
    type: "EARN",
    reason: "EARLY_BIRD_BONUS",
    description: "First 500 Users Early-Bird Bonus (+300 Free Coins)",
    referenceId: "early_bird_signup",
    createdAt: ts,
  });
  await assertSucceeds(earlyBatch.commit());

  // 3. Home verification with step2Active30s + ownerVerifiedClean badge
  await seedPublishedApp("app_clean_1", BOB_UID);
  await assertSucceeds(
    aliceDb.collection("installVerifications").doc(`app_clean_1_${ALICE_UID}`).set({
      appId: "app_clean_1",
      appName: "FocusPulse",
      packageName: "com.alicestudio.focuspulse",
      appOwnerId: BOB_UID,
      testerUid: ALICE_UID,
      testerName: "Alice Early",
      source: "HOME",
      packId: "",
      step1Installed: true,
      step2Active40s: true,
      step2Active30s: true,
      step3ReviewConfirmed: true,
      coinsAwarded: 20,
      status: "VERIFIED",
      verifiedAt: pastDate(800),
      windowEndsAt: futureDate(14 * 24 * 60 * 60 * 1000),
      createdAt: pastDate(800),
      updatedAt: pastDate(800),
    })
  );

  // Clean developer badge updates allowed
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      verifiedCleanDeveloper: true,
      updatedAt: pastDate(400),
    })
  );
  await assertSucceeds(
    bobDb.collection("apps").doc("app_clean_1").update({
      ownerVerifiedClean: true,
      updatedAt: pastDate(400),
    })
  );

  // 4. 14-day Group completion reward (+100), missed day (-20), early leave (-100), uninstall (-100 & REMOVED)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("testingPacks").doc("pack_14").set({
      creatorId: BOB_UID,
      appId: "app_clean_1",
      appName: "FocusPulse",
      appCategory: "Productivity",
      appPackageName: "com.alicestudio.focuspulse",
      playStoreUrl: "https://play.google.com/store/apps/details?id=com.alicestudio.focuspulse",
      testingInstructions: "Test daily for 14 days.",
      title: "14-Day Group",
      targetTesters: 16,
      joinedCount: 2,
      durationDays: 14,
      entryCostSparks: 80,
      status: "ACTIVE",
      memberUids: [BOB_UID, ALICE_UID],
      totalCheckIns: 10,
      startDate: pastDate(13 * 24 * 60 * 60 * 1000),
      endDate: futureDate(24 * 60 * 60 * 1000),
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("packMembers").doc(`pack_14_${ALICE_UID}`).set({
      packId: "pack_14",
      userId: ALICE_UID,
      displayName: "Alice Early",
      appId: "app_clean_1",
      appName: "FocusPulse",
      installedAppIds: ["app_clean_1"],
      role: "TESTER",
      status: "ACTIVE",
      checkInsCompleted: 13,
      agreementAccepted: true,
      joinedAt: ts,
      updatedAt: ts,
    });
    await db.collection("chatRooms").doc("pack_14").set({
      packId: "pack_14",
      title: "14-Day Group",
      memberUids: [BOB_UID, ALICE_UID],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Group transactions
  const now = pastDate(200);
  await assertSucceeds(
    aliceDb.collection("sparksTransactions").doc(`${ALICE_UID}_pack_14_day14_GROUP_COMPLETE_BONUS`).set({
      userId: ALICE_UID,
      amount: 100,
      type: "EARN",
      reason: "GROUP_COMPLETE_BONUS",
      description: "Completed 14-day Group mutual testing",
      referenceId: "pack_14_day14",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("sparksTransactions").doc(`${ALICE_UID}_miss_pack_14_day2_DAILY_MISSED_PENALTY`).set({
      userId: ALICE_UID,
      amount: -20,
      type: "SPEND",
      reason: "DAILY_MISSED_PENALTY",
      description: "Missed Day 2 group check-in",
      referenceId: "miss_pack_14_day2",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("sparksTransactions").doc(`${ALICE_UID}_leave_pack_14_LEFT_EARLY_PENALTY`).set({
      userId: ALICE_UID,
      amount: -100,
      type: "SPEND",
      reason: "LEFT_EARLY_PENALTY",
      description: "Left active testing group before Day 14",
      referenceId: "leave_pack_14",
      createdAt: now,
    })
  );

  // Removal with REMOVED status + GROUP_UNINSTALL_PENALTY
  const removeBatch = aliceDb.batch();
  removeBatch.update(aliceDb.collection("packMembers").doc(`pack_14_${ALICE_UID}`), {
    status: "REMOVED",
    installedAppIds: [],
    updatedAt: now,
  });
  removeBatch.update(aliceDb.collection("testingPacks").doc("pack_14"), {
    memberUids: [BOB_UID],
    joinedCount: 1,
    updatedAt: now,
  });
  removeBatch.update(aliceDb.collection("chatRooms").doc("pack_14"), {
    memberUids: [BOB_UID],
    updatedAt: now,
  });
  removeBatch.set(aliceDb.collection("sparksTransactions").doc(`${ALICE_UID}_group_uninstall_pack_14_GROUP_UNINSTALL_PENALTY`), {
    userId: ALICE_UID,
    amount: -100,
    type: "SPEND",
    reason: "GROUP_UNINSTALL_PENALTY",
    description: "Uninstalled group peer app before 14 days",
    referenceId: "group_uninstall_pack_14",
    createdAt: now,
  });
  await assertSucceeds(removeBatch.commit());
});

test("ReviewHashes anti-duplicate rules and iconUrl/10KB WebP cap enforce zero-storage policy", async () => {
  await seedUser(ALICE_UID, "Alice Dev");
  await seedUser(BOB_UID, "Bob Tester");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(1000);
  const sampleHash = "a".repeat(64);

  // Valid iconUrl + small WebP icon succeeds; oversized (>10,000 chars) iconBase64 fails
  await assertSucceeds(
    aliceDb.collection("apps").doc("app_icon_url").set({
      ownerId: ALICE_UID,
      appName: "IconUrlApp",
      developerName: "Alice",
      packageName: "com.alice.iconurl",
      playStoreUrl: "https://play.google.com/store/apps/details?id=com.alice.iconurl",
      description: "App using Play Store iconUrl.",
      category: "Tools",
      testingInstructions: "",
      iconBase64: "",
      iconUrl: "https://play-lh.googleusercontent.com/test_icon_512=s512",
      status: "LISTED",
      volunteersCount: 0,
      testingActivityCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("apps").doc("app_icon_oversized").set({
      ownerId: ALICE_UID,
      appName: "HugeIconApp",
      developerName: "Alice",
      packageName: "com.alice.hugeicon",
      playStoreUrl: "https://play.google.com/store/apps/details?id=com.alice.hugeicon",
      description: "Should fail 10KB limit.",
      category: "Tools",
      testingInstructions: "",
      iconBase64: "x".repeat(12000),
      status: "LISTED",
      volunteersCount: 0,
      testingActivityCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // ReviewHashes create succeeds for valid 64-hex hash, rejects list/update/delete/invalid-hash
  await assertSucceeds(
    bobDb.collection("reviewHashes").doc(sampleHash).set({
      userId: BOB_UID,
      appId: "app_icon_url",
      appName: "IconUrlApp",
      createdAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("reviewHashes").doc(sampleHash).get());
  await assertFails(bobDb.collection("reviewHashes").get());
  await assertFails(bobDb.collection("reviewHashes").doc(sampleHash).update({ appName: "Tampered" }));
  await assertFails(bobDb.collection("reviewHashes").doc(sampleHash).delete());
  await assertFails(
    aliceDb.collection("reviewHashes").doc("not_sha256").set({
      userId: ALICE_UID,
      appId: "app_icon_url",
      appName: "IconUrlApp",
      createdAt: ts,
    })
  );
});



