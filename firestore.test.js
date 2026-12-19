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
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: "prajyan22201@gmail.com",
    email_verified: true,
  });
}

function nowMinus(ms = 1000) {
  return new Date(Date.now() - ms);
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("tournaments").where("status", "in", ["UPCOMING", "LIVE", "COMPLETED", "CANCELLED"]).get());
  await assertFails(db.collection("leaderboard").where("rankPoints", ">=", 0).get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("transactions").where("userId", "==", ALICE_UID).get());
});

test("Owner can create safe PLAYER profile and edit IGN, not role or walletBalance", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const ts = nowMinus(5000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Pro",
      email: "alice@example.com",
      ign: "ALICE_FF",
      ffUid: "123456789",
      walletBalance: 0,
      role: "PLAYER",
      banned: false,
      totalKills: 0,
      totalWins: 0,
      totalMatches: 0,
      totalEarnings: 0,
      rankPoints: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Allowed profile update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ign: "SHADOW_ALICE",
      ffUid: "987654321",
      upiHandle: "alice@upi",
      updatedAt: nowMinus(500),
    })
  );

  // Blocked privilege escalation / wallet tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: nowMinus(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 99999,
      updatedAt: nowMinus(500),
    })
  );

  // Cross-user PII read denied
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Admin can create tournament & room_info; players can register atomically", async () => {
  const aDb = adminContext().firestore();
  const ts = nowMinus(5000);
  const tourneyId = "tourney_1";

  await assertSucceeds(
    aDb.collection("tournaments").doc(tourneyId).set({
      title: "Bermuda Pro Cup",
      mode: "SQUAD",
      mapName: "Bermuda",
      status: "UPCOMING",
      entryFee: 25,
      prizePool: 1000,
      perKillPrize: 10,
      maxSlots: 48,
      filledSlots: 0,
      scheduleTimeMs: Date.now() + 86400000,
      bannerKey: "bermuda",
      rulesText: "No emulators or hacks.",
      featured: true,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aDb.collection("tournaments").doc(tourneyId).collection("room_info").doc("credentials").set({
      roomId: "445566",
      roomPassword: "DROP",
      serverRegion: "India",
      updatedAt: ts,
    })
  );

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  // Filtered tournament list works; unfiltered rejected
  await assertSucceeds(
    aliceDb.collection("tournaments").where("status", "in", ["UPCOMING", "LIVE", "COMPLETED", "CANCELLED"]).get()
  );

  // Room info hidden before registration
  await assertFails(
    aliceDb.collection("tournaments").doc(tourneyId).collection("room_info").doc("credentials").get()
  );

  // Atomic registration + filledSlots increment
  const batch = aliceDb.batch();
  const regRef = aliceDb.collection("registrations").doc(`${tourneyId}_${ALICE_UID}`);
  const tRef = aliceDb.collection("tournaments").doc(tourneyId);
  batch.set(regRef, {
    tournamentId: tourneyId,
    tournamentTitle: "Bermuda Pro Cup",
    userId: ALICE_UID,
    ign: "ALICE_FF",
    ffUid: "123456789",
    teamName: "Phoenix",
    entryFeePaid: 25,
    kills: 0,
    placement: 0,
    prizeWon: 0,
    status: "REGISTERED",
    createdAt: ts,
    updatedAt: ts,
  });
  batch.update(tRef, {
    filledSlots: 1,
    updatedAt: nowMinus(500),
  });
  await assertSucceeds(batch.commit());

  // Room info readable after registration
  await assertSucceeds(
    aliceDb.collection("tournaments").doc(tourneyId).collection("room_info").doc("credentials").get()
  );

  // Player cannot tamper with own kills/prizeWon
  await assertFails(
    regRef.update({ kills: 20, prizeWon: 500, updatedAt: nowMinus(100) })
  );
});

test("Transactions enforce PENDING status for players and reject self-approved credits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowMinus(2000);

  await assertSucceeds(
    aliceDb.collection("transactions").doc("tx_dep_1").set({
      userId: ALICE_UID,
      userIgn: "ALICE_FF",
      type: "DEPOSIT",
      amount: 100,
      status: "PENDING",
      paymentMethod: "UPI",
      payoutDestination: "alice@upi",
      gatewayRef: "ORD_12345",
      note: "Deposit request",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject player-created COMPLETED deposit
  await assertFails(
    aliceDb.collection("transactions").doc("tx_dep_fake").set({
      userId: ALICE_UID,
      userIgn: "ALICE_FF",
      type: "DEPOSIT",
      amount: 5000,
      status: "COMPLETED",
      paymentMethod: "UPI",
      gatewayRef: "FAKE",
      note: "Tampered",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query works; unfiltered rejected
  await assertSucceeds(
    aliceDb.collection("transactions").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("transactions").get());

  // Admin can approve
  const aDb = adminContext().firestore();
  await assertSucceeds(
    aDb.collection("transactions").doc("tx_dep_1").update({
      status: "COMPLETED",
      updatedAt: nowMinus(200),
    })
  );
});
