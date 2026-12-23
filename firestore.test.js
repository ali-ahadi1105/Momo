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

function baseProfile(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Maya",
    goals: ["focus", "habits"],
    xp: 0,
    level: 1,
    streakDays: 0,
    waterCups: 0,
    waterGoalCups: 8,
    waterDateKey: "2026-12-23",
    currentMood: "CALM",
    equippedAccessory: "SPROUT",
    blooms: 1,
    lastActiveDateKey: "2026-12-23",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write user profile or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(baseProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
});

test("Owner can create and partially update profile; cross-user and extra keys are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(baseProfile(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Maya K",
      waterGoalCups: 10,
      waterCups: 3,
      xp: 30,
      streakDays: 2,
      lastActiveDateKey: "2026-12-24",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({
    waterCups: 8,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Shadow field denied
  await assertFails(aliceDb.collection("users").doc(BOB_UID).set({
    ...baseProfile(BOB_UID),
    isAdmin: true,
  }));

  // Immutable createdAt mutation denied
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Habits CRUD and isolation match Kotlin repository payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").set({
      userId: ALICE_UID,
      title: "Morning shoulder stretch",
      subtitle: "5 min · Morning",
      iconKey: "STRETCH",
      completedDateKey: "",
      streakCount: 0,
      xpReward: 15,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").update({
      completedDateKey: "2026-12-23",
      streakCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_2").set({
      id: "habit_2",
      userId: ALICE_UID,
      title: "Invalid",
      subtitle: "5 min",
      iconKey: "EYE",
      completedDateKey: "",
      streakCount: 0,
      xpReward: 15,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habits").get());
});

test("Tasks, FocusSessions, and ChatMessages enforce schema and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Draft Q3 roadmap",
      durationMinutes: 25,
      category: "FOCUS",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("focusSessions").doc("sess_1").set({
      userId: ALICE_UID,
      taskTitle: "Draft Q3 roadmap",
      mode: "POMODORO",
      durationMinutes: 25,
      ambientSound: "Rainy Cafe",
      xpEarned: 25,
      dateKey: "2026-12-23",
      dayOfWeek: 3,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Focus sessions are immutable after creation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("focusSessions").doc("sess_1").update({
      durationMinutes: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Chat message with suggestedTasks array of maps
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_1").set({
      userId: ALICE_UID,
      sender: "MOMO",
      text: "Here is a gentle 3-block plan.",
      suggestedTasks: [{ title: "Deep focus block", durationMinutes: 25, category: "FOCUS" }],
      planAdded: "NO",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_1").update({
      planAdded: "YES",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
