const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_1";
const BOB_UID = "bob_customer_2";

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

function buildSavedDesignPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    designId: "rose_silk_gown",
    designTitle: "Rose Champagne Silk Gown",
    category: "EVENING_GOWNS",
    fabricChoice: "Pure Mulberry Silk",
    neckline: "Off-Shoulder Sweetheart",
    sleeveStyle: "Draped Cap Sleeve",
    notes: "Add concealed back zipper",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function buildAppointmentPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    appointmentType: "NEW_STITCHING",
    designId: "rose_silk_gown",
    designTitle: "Rose Champagne Silk Gown",
    customizationSummary: "Pure Mulberry Silk • Off-Shoulder Sweetheart • Draped Cap Sleeve",
    measurementProfileId: "prof_1",
    measurementProfileName: "My Regular Fit",
    scheduledDate: "2026-12-20",
    timeSlot: "11:30 AM",
    status: "CONFIRMED",
    notes: "Bringing matching dupatta",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function buildMeasurementProfilePayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    profileName: "My Regular Fit",
    unit: "INCHES",
    bust: 36.5,
    underbust: 30.0,
    waist: 29.5,
    hip: 39.0,
    shoulder: 14.5,
    armhole: 16.5,
    sleeveLength: 18.0,
    bicep: 12.5,
    blouseLength: 14.5,
    dressLength: 52.0,
    frontNeckDepth: 6.5,
    backNeckDepth: 8.5,
    inseam: 29.0,
    fitPreference: "REGULAR",
    notes: "Leave 1 inch margin inside",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated user: cannot read or write any customer collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/savedDesigns`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/appointments`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/measurementProfiles`).get());

  await assertFails(
    unauthDb
      .collection(`users/${ALICE_UID}/appointments`)
      .doc("appt_1")
      .set(buildAppointmentPayload(ALICE_UID))
  );
});

test("Saved designs: owner create, partial update, delete succeed; cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/savedDesigns`)
      .doc("rose_silk_gown")
      .set(buildSavedDesignPayload(ALICE_UID))
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/savedDesigns`).get());

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/savedDesigns`).doc("rose_silk_gown").update({
      fabricChoice: "Georgette Crepe",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/savedDesigns`).get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/savedDesigns`).doc("rose_silk_gown").get()
  );

  // Reject @DocumentId 'id' field or ghost fields
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/savedDesigns`)
      .doc("bad_design")
      .set(buildSavedDesignPayload(ALICE_UID, { id: "bad_design" }))
  );
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/savedDesigns`)
      .doc("ghost_design")
      .set(buildSavedDesignPayload(ALICE_UID, { isVerified: true }))
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/savedDesigns`).doc("rose_silk_gown").delete()
  );
});

test("Appointments: owner booking, reschedule, cancel, and terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid create
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/appointments`)
      .doc("appt_1")
      .set(buildAppointmentPayload(ALICE_UID))
  );

  // Must start as CONFIRMED
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/appointments`)
      .doc("appt_bad_status")
      .set(buildAppointmentPayload(ALICE_UID, { status: "COMPLETED" }))
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/appointments`)
      .doc("appt_future")
      .set(
        buildAppointmentPayload(ALICE_UID, {
          createdAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Valid reschedule
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/appointments`).doc("appt_1").update({
      scheduledDate: "2026-12-22",
      timeSlot: "4:00 PM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user update denied
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/appointments`).doc("appt_1").update({
      timeSlot: "10:00 AM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cancel appointment
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/appointments`).doc("appt_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state locking: cannot modify after CANCELLED
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/appointments`).doc("appt_1").update({
      scheduledDate: "2026-12-25",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Measurement profiles: numeric bounds, optional notes, and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Create without optional notes
  const noNotes = buildMeasurementProfilePayload(ALICE_UID);
  delete noNotes.notes;
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/measurementProfiles`).doc("prof_1").set(noNotes)
  );

  // Update measurements
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/measurementProfiles`).doc("prof_1").update({
      bust: 37,
      waist: 30.0,
      notes: "Added 0.5 in ease",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid negative measurement rejected
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/measurementProfiles`)
      .doc("prof_bad")
      .set(buildMeasurementProfilePayload(ALICE_UID, { bust: -2 }))
  );

  // Immutable createdAt cannot be modified
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/measurementProfiles`).doc("prof_1").update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Bob cannot read Alice's measurements
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/measurementProfiles`).doc("prof_1").get()
  );
});
