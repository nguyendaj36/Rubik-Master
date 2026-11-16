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
const DB_ID = "ai-studio-android-rubikmas-33b0d839-2bac-482c-9c6f-cc4694885654";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCubePayload(uid, overrides = {}) {
  return {
    userId: uid,
    name: "Test Cube 3x3",
    puzzleId: "cube_3x3",
    dimension: 3,
    stateString: "UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB",
    source: "manual",
    solutionMoves: "R U R' U'",
    solveMode: "fast",
    metric: "HTM",
    moveCount: 4,
    isFavorite: false,
    isVerified: true,
    createdAt: new Date(),
    updatedAt: new Date(),
    ...overrides,
  };
}

function validSolveRecordPayload(uid, overrides = {}) {
  return {
    userId: uid,
    puzzleId: "cube_3x3",
    dimension: 3,
    scramble: "R U2 F' L D B2",
    durationMs: 14250,
    inspectionUsedMs: 3200,
    mode: "timer",
    difficulty: "free",
    penalty: "none",
    completed: true,
    isFavorite: false,
    createdAt: new Date(),
    updatedAt: new Date(),
    ...overrides,
  };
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

test("Unauthenticated user cannot read or write saved_cubes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore(DB_ID);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saved_cubes").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_cubes").doc("cube1").set(validCubePayload(ALICE_UID))
  );
});

test("Owner can create, list, update favorite, and delete saved_cubes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore(DB_ID);
  const cubeRef = aliceDb.collection("users").doc(ALICE_UID).collection("saved_cubes").doc("cube_1");
  await assertSucceeds(cubeRef.set(validCubePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saved_cubes").get());
  await assertSucceeds(cubeRef.update({ isFavorite: true, updatedAt: new Date() }));
  await assertSucceeds(cubeRef.delete());
});

test("Cross-user access is denied on saved_cubes and solve_records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore(DB_ID);
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore(DB_ID);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_cubes").doc("cube_1").set(validCubePayload(ALICE_UID))
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_cubes").doc("cube_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_cubes").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("solve_records").doc("rec_1").set(validSolveRecordPayload(BOB_UID))
  );
});

test("Ghost field injection and userId spoofing are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore(DB_ID);
  const cubeRef = aliceDb.collection("users").doc(ALICE_UID).collection("saved_cubes").doc("cube_ghost");

  await assertFails(cubeRef.set(validCubePayload(ALICE_UID, { isAdmin: true })));
  await assertFails(cubeRef.set(validCubePayload(BOB_UID)));
});

test("Owner can create and update solve_records, learning_progress, and preferences", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore(DB_ID);
  const recRef = aliceDb.collection("users").doc(ALICE_UID).collection("solve_records").doc("rec_1");
  await assertSucceeds(recRef.set(validSolveRecordPayload(ALICE_UID)));
  await assertSucceeds(recRef.update({ penalty: "plus2", isFavorite: true, updatedAt: new Date() }));

  const progRef = aliceDb.collection("users").doc(ALICE_UID).collection("learning_progress").doc("lesson_1");
  await assertSucceeds(progRef.set({
    userId: ALICE_UID,
    lessonId: "lesson_1",
    completed: true,
    practiceCount: 3,
    bestQuizScore: 100,
    createdAt: new Date(),
    updatedAt: new Date(),
  }));

  const prefRef = aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("settings");
  await assertSucceeds(prefRef.set({
    userId: ALICE_UID,
    syncEnabled: true,
    inspectionSeconds: 15,
    preferredMetric: "HTM",
    targetTimeMs: 20000,
    createdAt: new Date(),
    updatedAt: new Date(),
  }));
});
