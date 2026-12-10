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

test("Unauthenticated user cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("routineBlocks").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("routineBlocks").doc("b1").set({
      userId: ALICE_UID,
      title: "Morning Coffee",
      timeSlot: "07:30",
      durationMinutes: 20,
      category: "MORNING",
      sortOrder: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create and update UserProfile; rejects ghost fields and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      targetLanguage: "Spanish",
      proficiencyLevel: "Beginner",
      dailyGoalMinutes: 15,
      xpPoints: 0,
      streakDays: 1,
      streakGoalDays: 7,
      tasksCompletedToday: 0,
      streakFreezes: 1,
      lastActiveDate: "2026-12-08",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed (including streakGoalDays, streakDays, streakFreezes, tasksCompletedToday)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      targetLanguage: "Japanese",
      xpPoints: 50,
      streakDays: 2,
      streakGoalDays: 14,
      tasksCompletedToday: 1,
      streakFreezes: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-range streakGoalDays
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakGoalDays: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xpPoints: 100,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject cross-user access
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("RoutineBlocks: owner CRUD works, @DocumentId id key rejected, cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routineBlocks").doc("r1").set({
      userId: ALICE_UID,
      title: "Espresso & Vocab",
      timeSlot: "07:30",
      durationMinutes: 15,
      category: "MORNING",
      linkedTopic: "Cafe ordering",
      lastCompletedDate: "",
      sortOrder: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Toggle completion date
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routineBlocks").doc("r1").update({
      lastCompletedDate: "2026-12-08",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List query on empty/populated subcollection succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routineBlocks").get()
  );

  // Reject redundant id key
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("routineBlocks").doc("r2").set({
      id: "r2",
      userId: ALICE_UID,
      title: "Bad Id Field",
      timeSlot: "08:00",
      durationMinutes: 15,
      category: "FOCUS",
      sortOrder: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("routineBlocks").get());
});

test("CalendarEvents, VocabCards, and NightStories validate schemas and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // CalendarEvent
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calendarEvents").doc("e1").set({
      userId: ALICE_UID,
      title: "Spanish Speaking Drill",
      dateIso: "2026-12-08",
      timeSlot: "18:30",
      durationMinutes: 20,
      eventType: "LANGUAGE",
      notes: "Focus on cafe roleplay",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calendarEvents").doc("e1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // VocabCard
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vocabCards").doc("v1").set({
      userId: ALICE_UID,
      language: "Spanish",
      term: "El madrugador",
      phonetic: "el mah-droo-gah-DOR",
      translation: "Early riser",
      exampleSentence: "Hoy fui un madrugador para estudiar.",
      exampleTranslation: "Today I was an early riser to study.",
      contextTag: "Morning",
      masteryLevel: 1,
      reviewCount: 1,
      lastReviewedDate: "2026-12-08",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vocabCards").doc("v1").update({
      masteryLevel: 3,
      reviewCount: 2,
      lastReviewedDate: "2026-12-08",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // NightStory
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("nightStories").doc("s1").set({
      userId: ALICE_UID,
      dateIso: "2026-12-08",
      language: "Spanish",
      title: "La Noche Tranquila",
      storyText: "El madrugador termino su rutina bajo las estrellas.",
      translationText: "The early riser finished their routine under the stars.",
      usedWords: ["El madrugador"],
      createdAt: created,
      updatedAt: created,
    })
  );
  // NightStory updates are immutable (blocked)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("nightStories").doc("s1").update({
      title: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
