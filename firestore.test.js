const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validUserProfile(uid) {
  const ts = pastTimestamp(5000);
  return {
    userId: uid,
    displayName: "Alex Sharma",
    email: "alex@example.com",
    defaultCity: "Bengaluru",
    preferredLanguage: "English",
    verificationStatus: "NOT_SUBMITTED",
    onboardingCompleted: false,
    novaVoiceReplies: true,
    novaAutoNavigate: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validBooking(uid) {
  const ts = pastTimestamp(5000);
  return {
    userId: uid,
    bookingRef: "DRV-2026-001",
    vehicleId: "tesla_model_3",
    vehicleName: "Tesla Model 3",
    vehicleBrand: "Tesla",
    vehicleCategory: "Electric",
    bookingType: "WITHIN_CITY",
    packageType: "DAILY",
    tripMode: "ROUND_TRIP",
    pickupLocation: "Bengaluru - Indiranagar Hub",
    returnLocation: "Bengaluru - Indiranagar Hub",
    pickupDateLabel: "Apr 25, Thu · 10:00 AM",
    returnDateLabel: "Apr 28, Sun · 10:00 AM",
    durationHours: 72,
    includedKm: 450,
    baseFarePaise: 749700,
    addonsPaise: 0,
    taxPaise: 134946,
    depositPaise: 500000,
    totalPaise: 1384646,
    paymentMethod: "TEST_UPI",
    paymentStatus: "PAID_TEST",
    status: "CONFIRMED",
    inspectionCompleted: false,
    odometerReading: 12400,
    fuelOrBatteryPct: 92,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write any user profile, booking, wishlist, or reminder", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookings").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reminders").get());
});

test("User profile: owner create, partial update, verification submit succeed; ghost fields and cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      onboardingCompleted: true,
      defaultCity: "Mysuru",
      updatedAt: pastTimestamp(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verificationStatus: "PENDING",
      licenseNumber: "KA0120210045678",
      licenseExpiry: "2032-08-15",
      phone: "+91 98450 12345",
      updatedAt: pastTimestamp(500),
    })
  );

  // Reject ghost field shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTimestamp(200),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTimestamp(100),
      updatedAt: pastTimestamp(100),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastTimestamp(100),
    })
  );
});

test("Bookings: create, list, extend, inspect, cancel succeed; terminal lock and cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const bookingRef = aliceDb.collection("users").doc(ALICE_UID).collection("bookings").doc("bk_001");

  await assertSucceeds(bookingRef.set(validBooking(ALICE_UID)));

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookings")
      .doc("bk_002")
      .set({ ...validBooking(ALICE_UID), id: "bk_002" })
  );

  // Owner list query succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookings").get()
  );

  // Extend booking succeeds
  await assertSucceeds(
    bookingRef.update({
      returnDateLabel: "Apr 29, Mon · 10:00 AM",
      durationHours: 96,
      includedKm: 600,
      baseFarePaise: 999600,
      taxPaise: 179928,
      totalPaise: 1679528,
      updatedAt: pastTimestamp(1500),
    })
  );

  // Digital vehicle inspection update succeeds
  await assertSucceeds(
    bookingRef.update({
      inspectionCompleted: true,
      inspectionNotes: "Clean metallic body, zero scratches.",
      odometerReading: 12405,
      fuelOrBatteryPct: 95,
      status: "ACTIVE",
      updatedAt: pastTimestamp(1000),
    })
  );

  // Cross-user cannot read or cancel
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookings").doc("bk_001").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookings").get()
  );

  // Cancel booking transitions to terminal state
  await assertSucceeds(
    bookingRef.update({
      status: "CANCELLED",
      paymentStatus: "REFUNDED",
      updatedAt: pastTimestamp(500),
    })
  );

  // Terminal state locking: cannot modify cancelled booking
  await assertFails(
    bookingRef.update({
      status: "ACTIVE",
      updatedAt: pastTimestamp(100),
    })
  );
});

test("Wishlist & Reminders: owner CRUD succeeds; future timestamp and cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const wishRef = aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("tesla_model_3");
  await assertSucceeds(
    wishRef.set({
      userId: ALICE_UID,
      vehicleId: "tesla_model_3",
      vehicleName: "Tesla Model 3",
      dailyRatePaise: 249900,
      createdAt: pastTimestamp(2000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
  await assertSucceeds(wishRef.delete());

  const remRef = aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_001");
  await assertSucceeds(
    remRef.set({
      userId: ALICE_UID,
      title: "Return Tesla Model 3 in 2 hours",
      scheduledLabel: "Apr 28, 08:00 AM",
      relatedBookingId: "bk_001",
      completed: false,
      createdAt: pastTimestamp(2000),
      updatedAt: pastTimestamp(2000),
    })
  );
  await assertSucceeds(
    remRef.update({
      completed: true,
      updatedAt: pastTimestamp(500),
    })
  );
  // Tampered future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_future").set({
      userId: ALICE_UID,
      title: "Future tampered",
      scheduledLabel: "Tomorrow",
      completed: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_001").delete());
  await assertSucceeds(remRef.delete());
});
