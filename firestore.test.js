const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_worker_1";
const BOB_UID = "bob_worker_2";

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

function validMonthConfigPayload(uid, monthKey = "2026-12", created = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    monthKey,
    baseSalary: 19200,
    employeeName: "মাজেদুল ইসলাম",
    designation: "সিনিয়র অপারেটর",
    otRate: 107,
    jhukiRate: 35,
    nightRate: 180,
    tiffinRate: 60,
    bonusRate: 850,
    lunchRate: 700,
    createdAt: created,
    updatedAt: created,
  };
}

function validEntryPayload(uid, created = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    monthKey: "2026-12",
    date: "2026-12-11",
    dayName: "শুক্রবার",
    otHours: 3.5,
    otAmount: 375,
    jhukiAmount: 35,
    nightAmount: 180,
    tiffinAmount: 60,
    bonusAmount: 0,
    lunchAmount: 0,
    note: "সন্ধ্যা ওভারটাইম",
    createdAt: created,
    updatedAt: created,
  };
}

test("Unauthenticated user: cannot read or write monthConfigs or overtimeEntries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("monthConfigs").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("overtimeEntries").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("monthConfigs")
      .doc("2026-12")
      .set(validMonthConfigPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("overtimeEntries")
      .doc("entry_1")
      .set(validEntryPayload(ALICE_UID))
  );
});

test("Authenticated owner: valid Kotlin monthConfig create, partial update, and query succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("monthConfigs")
    .doc("2026-12");

  await assertSucceeds(docRef.set(validMonthConfigPayload(ALICE_UID)));

  await assertSucceeds(
    docRef.update({
      baseSalary: 20500,
      employeeName: "মোঃ মাজেদুল ইসলাম",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Filtered query matching Kotlin repository
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("monthConfigs")
      .where("monthKey", "==", "2026-12")
      .get()
  );
});

test("Authenticated owner: valid Kotlin overtimeEntry create (with integer & fractional hours), update, delete, and month filter succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const colRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("overtimeEntries");

  await assertSucceeds(colRef.doc("entry_1").set(validEntryPayload(ALICE_UID)));

  const wholeHourEntry = { ...validEntryPayload(ALICE_UID), otHours: 4, otAmount: 428 };
  delete wholeHourEntry.note; // Matches Kotlin .filterValues { it != null }
  await assertSucceeds(colRef.doc("entry_2").set(wholeHourEntry));

  await assertSucceeds(
    colRef.doc("entry_1").update({
      otHours: 4.0,
      otAmount: 428,
      bonusAmount: 850,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(colRef.where("monthKey", "==", "2026-12").get());
  await assertSucceeds(colRef.doc("entry_2").delete());
});

test("Cross-user isolation: Bob cannot read, list, update, or delete Alice's records", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("monthConfigs")
      .doc("2026-12")
      .set(validMonthConfigPayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("overtimeEntries")
      .doc("entry_1")
      .set(validEntryPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("monthConfigs")
      .doc("2026-12")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("overtimeEntries")
      .where("monthKey", "==", "2026-12")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("overtimeEntries")
      .doc("entry_1")
      .update({ otAmount: 9999, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("overtimeEntries")
      .doc("entry_1")
      .delete()
  );
});

test("Validation bounds: reject @DocumentId id field, immutable createdAt/userId mutation, future timestamps, and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const colRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("overtimeEntries");

  await assertSucceeds(colRef.doc("entry_1").set(validEntryPayload(ALICE_UID)));

  // Reject @DocumentId "id" key in body
  await assertFails(
    colRef.doc("entry_bad_id").set({
      ...validEntryPayload(ALICE_UID),
      id: "entry_bad_id",
    })
  );

  // Reject ghost field
  await assertFails(
    colRef.doc("entry_ghost").set({
      ...validEntryPayload(ALICE_UID),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    colRef.doc("entry_future").set({
      ...validEntryPayload(ALICE_UID),
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject createdAt mutation on update
  await assertFails(
    colRef.doc("entry_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject negative/excessive otHours
  await assertFails(
    colRef.doc("entry_bad_hours").set({
      ...validEntryPayload(ALICE_UID),
      otHours: 30,
    })
  );
});
