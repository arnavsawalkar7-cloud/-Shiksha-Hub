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

function validProfile(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Arnav Sawalkar",
    email: "arnav@example.com",
    studentClass: "Class 10",
    schoolName: "National Public School",
    dailyGoalMinutes: 120,
    totalStudyMinutes: 0,
    completedTasksCount: 0,
    xpPoints: 0,
    streakDays: 0,
    lastStudyDate: "",
    unlockedBadges: [],
    darkModeEnabled: false,
    remindersEnabled: true,
    profileCompleted: true,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("leaderboard").where("publicVisible", "==", true).get()
  );
});

test("User profile: owner create, partial update, cross-user & ghost-field denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Arnav S.",
      xpPoints: 150,
      unlockedBadges: ["first_focus"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" })
  );

  // Immutable email/createdAt & ghost field blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      email: "spoof@example.com",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Notes & Tasks subcollections: owner CRUD and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      title: "Newton's Laws",
      content: "F = ma and action-reaction pairs.",
      subject: "Science",
      pinned: true,
      colorIndex: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notes").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Solve Quadratic Equations",
      subject: "Mathematics",
      priority: "HIGH",
      scope: "DAILY",
      dueDateMillis: Date.now() + 86400000,
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Extra @DocumentId `id` field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_2").set({
      id: "task_2",
      userId: ALICE_UID,
      title: "Bad ID",
      subject: "Science",
      priority: "LOW",
      scope: "WEEKLY",
      dueDateMillis: Date.now(),
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Study sessions, subject goals, and game scores", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studySessions").doc("sess_1").set({
      userId: ALICE_UID,
      subject: "Mathematics",
      durationMinutes: 25,
      mode: "POMODORO",
      dateKey: "2026-11-26",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Immutable session update rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("studySessions").doc("sess_1").update({
      durationMinutes: 200,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjectGoals").doc("goal_1").set({
      userId: ALICE_UID,
      subject: "Science",
      targetMinutes: 45,
      completedMinutes: 25,
      dateKey: "2026-11-26",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gameScores").doc("score_1").set({
      userId: ALICE_UID,
      gameType: "MATH",
      difficulty: "MEDIUM",
      score: 450,
      xpEarned: 60,
      correctCount: 9,
      totalQuestions: 10,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Leaderboard: filtered public query succeeds; unfiltered query & cross-user write fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Arnav Sawalkar",
      studentClass: "Class 10",
      xpPoints: 500,
      level: 3,
      gamesPlayed: 5,
      streakDays: 4,
      publicVisible: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matching rule succeeds
  await assertSucceeds(
    bobDb.collection("leaderboard").where("publicVisible", "==", true).get()
  );

  // Unfiltered list query rejected
  await assertFails(bobDb.collection("leaderboard").get());

  // Cross-user leaderboard overwrite rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({ xpPoints: 0 })
  );
});
