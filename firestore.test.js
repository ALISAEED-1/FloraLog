const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_gardener_1";
const BOB_UID = "bob_gardener_2";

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

function buildValidPlant(uid, ts) {
  return {
    userId: uid,
    localId: 1,
    name: "Monstera Deliciosa",
    species: "Swiss Cheese Plant",
    location: "Living Room",
    sunlight: "Bright Indirect",
    wateringDays: 7,
    lastWateredDaysAgo: 2,
    notes: "Wipe broad leaves weekly.",
    favorite: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildValidCareLog(uid, ts) {
  return {
    userId: uid,
    localId: 10,
    plantName: "Monstera Deliciosa",
    actionType: "Watered",
    note: "Deep soak completed.",
    timestampText: "Dec 15 • 09:00 AM",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write plants or care_logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("plants").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("plants")
      .doc("plant_1")
      .set(buildValidPlant(ALICE_UID, now))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("care_logs")
      .doc("log_10")
      .set(buildValidCareLog(ALICE_UID, now))
  );
});

test("Authenticated owner can create, read, list, update, and delete own plants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const plantRef = aliceDb.collection("users").doc(ALICE_UID).collection("plants").doc("plant_1");

  await assertSucceeds(plantRef.set(buildValidPlant(ALICE_UID, created)));
  await assertSucceeds(plantRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("plants").get());

  // Partial update preserving immutable userId and createdAt
  await assertSucceeds(
    plantRef.update({
      lastWateredDaysAgo: 0,
      favorite: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    plantRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    plantRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(plantRef.delete());
});

test("Authenticated owner can create, list, and update own care_logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("care_logs").doc("log_10");

  await assertSucceeds(logRef.set(buildValidCareLog(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("care_logs").get());
  await assertSucceeds(
    logRef.update({
      note: "Updated watering note",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Alice cannot read, list, write, or delete Bob's data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("plants")
      .doc("plant_9")
      .set(buildValidPlant(BOB_UID, created));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobPlantRef = aliceDb.collection("users").doc(BOB_UID).collection("plants").doc("plant_9");

  await assertFails(bobPlantRef.get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("plants").get());
  await assertFails(bobPlantRef.update({ name: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobPlantRef.delete());
});

test("Validation rejects spoofed userId, future timestamp, and invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const future = new Date(Date.now() + 60000);

  // Spoofed userId inside Alice's path
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("plants")
      .doc("plant_spoof")
      .set(buildValidPlant(BOB_UID, now))
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("plants")
      .doc("plant_future")
      .set(buildValidPlant(ALICE_UID, future))
  );

  // Invalid wateringDays <= 0 rejected
  const invalidPlant = buildValidPlant(ALICE_UID, now);
  invalidPlant.wateringDays = 0;
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("plants")
      .doc("plant_bad_days")
      .set(invalidPlant)
  );
});
