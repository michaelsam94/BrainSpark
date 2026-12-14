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

test("Unauthenticated user cannot read or write any BrainSpark collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("habits").doc("h1").set({
      userId: ALICE_UID,
      title: "Hydration",
      metricType: "HYDRATION",
      unit: "ml",
      dailyTarget: 2000,
      stepAmount: 250,
      currentStreak: 0,
      sortOrder: 0,
      active: true,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("UserProfile: owner can create and update stats; rejects ghost fields, id field, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      dailyFocusGoalMinutes: 5,
      totalSessions: 0,
      bestMemoryScore: 0,
      bestReactionMs: 0,
      bestDualScore: 0,
      currentFocusStreak: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update of scores + lastFocusDate succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalSessions: 1,
      bestMemoryScore: 1450,
      currentFocusStreak: 1,
      lastFocusDate: "2026-12-14",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot mutate createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or write Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("MicroHabits & HabitLogs: owner CRUD, list queries, and strict schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create habit (without @DocumentId "id" field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_water").set({
      userId: ALICE_UID,
      title: "Hydration",
      metricType: "HYDRATION",
      unit: "ml",
      dailyTarget: 2000,
      stepAmount: 250,
      currentStreak: 0,
      sortOrder: 0,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject creating habit with forbidden "id" key
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_bad").set({
      id: "habit_bad",
      userId: ALICE_UID,
      title: "Steps",
      metricType: "STEPS",
      unit: "steps",
      dailyTarget: 8000,
      stepAmount: 1000,
      currentStreak: 0,
      sortOrder: 1,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List subcollection succeeds for owner, fails for other user
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habits").get());

  // Create & update daily habit log
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("habitLogs")
      .doc("habit_water_2026-12-14")
      .set({
        userId: ALICE_UID,
        habitId: "habit_water",
        dateKey: "2026-12-14",
        progressValue: 250,
        targetValue: 2000,
        completed: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("habitLogs")
      .doc("habit_water_2026-12-14")
      .update({
        progressValue: 2000,
        completed: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Cannot mutate habitId or dateKey in existing log
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("habitLogs")
      .doc("habit_water_2026-12-14")
      .update({
        habitId: "other_habit",
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("FocusSessions: owner can log immutable sessions and list them; updates and future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("focusSessions").doc("sess_1").set({
      userId: ALICE_UID,
      gameType: "REACTION_SPEED",
      score: 920,
      accuracyPercent: 95,
      durationSeconds: 180,
      avgReactionMs: 245,
      maxLevel: 4,
      dateKey: "2026-12-14",
      createdAt: created,
    })
  );

  // Immutable session cannot be updated
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("focusSessions").doc("sess_1").update({
      score: 99999,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("focusSessions").doc("sess_2").set({
      userId: ALICE_UID,
      gameType: "MEMORY_GRID",
      score: 500,
      accuracyPercent: 80,
      durationSeconds: 180,
      avgReactionMs: 0,
      maxLevel: 5,
      dateKey: "2026-12-14",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // List matches repository query
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("focusSessions")
      .orderBy("createdAt", "desc")
      .limit(30)
      .get()
  );

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("focusSessions").get());
});
