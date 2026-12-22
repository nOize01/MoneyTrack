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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated user cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/transactions`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/profile/settings`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/savingsAccounts`).doc("acc_1").set({
      localId: 1,
      name: "BCA",
      category: "REKENING",
      accountNumber: "123456",
      balance: 100000,
      note: "",
      updatedAtMillis: Date.now(),
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Cross-user isolation blocks reading and mutating another user's records", async () => {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${BOB_UID}/profile/settings`).set({
      userId: BOB_UID,
      userName: "Bob",
      userEmail: "bob@example.com",
      monthlyBudget: 4000000,
      themeMode: "LIGHT",
      paymentPreference: "AUTO",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection(`users/${BOB_UID}/transactions`).doc("tx_1").set({
      localId: 1,
      title: "Kopi",
      amount: 25000,
      type: "EXPENSE",
      category: "MAKANAN",
      paymentMethod: "CASH",
      timestamp: Date.now(),
      note: "",
      autoCategorized: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.doc(`users/${BOB_UID}/profile/settings`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/transactions`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/transactions`).doc("tx_1").delete());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/profile/settings`).update({
      monthlyBudget: 1,
      updatedAt: pastDate(1000),
    })
  );
});

test("Owner can create, update, and reject invalid fields on profile settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings`).set({
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@gmail.com",
      monthlyBudget: 5000000,
      themeMode: "DARK",
      paymentPreference: "AUTO",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings`).update({
      monthlyBudget: 6500000,
      themeMode: "LIGHT",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt cannot change
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings`).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings`).update({
      monthlyBudget: 7000000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Extra field rejected on update
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings`).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );
});

test("Owner transactions CRUD, optional savingsAccountId, list query, and extra id rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Create without optional savingsAccountId
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_1").set({
      localId: 1,
      title: "Makan siang",
      amount: 20000,
      type: "EXPENSE",
      category: "MAKANAN",
      paymentMethod: "CASH",
      timestamp: Date.now(),
      note: "Warung",
      autoCategorized: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create with optional savingsAccountId
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_2").set({
      localId: 2,
      title: "Gaji",
      amount: 5000000,
      type: "INCOME",
      category: "GAJI",
      paymentMethod: "TRANSFER",
      timestamp: Date.now(),
      note: "",
      autoCategorized: true,
      savingsAccountId: 100,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_3").set({
      id: "tx_3",
      localId: 3,
      title: "Bad",
      amount: 1000,
      type: "EXPENSE",
      category: "MAKANAN",
      paymentMethod: "CASH",
      timestamp: Date.now(),
      note: "",
      autoCategorized: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject oversized title
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_4").set({
      localId: 4,
      title: "x".repeat(121),
      amount: 1000,
      type: "EXPENSE",
      category: "MAKANAN",
      paymentMethod: "CASH",
      timestamp: Date.now(),
      note: "",
      autoCategorized: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).orderBy("timestamp", "desc").get()
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_1").update({
      title: "Makan malam",
      amount: 35000,
      updatedAt: pastDate(500),
    })
  );

  // Delete allowed
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_1").delete()
  );
});

test("Owner savingsAccounts and billItems CRUD and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/savingsAccounts`).doc("acc_100").set({
      localId: 100,
      name: "BCA",
      category: "REKENING",
      accountNumber: "1263 1251 78",
      balance: 680000,
      note: "",
      updatedAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Negative balance allowed when spending exceeds balance
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/savingsAccounts`).doc("acc_100").update({
      balance: -20000,
      updatedAtMillis: Date.now(),
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/savingsAccounts`).orderBy("updatedAtMillis", "desc").get()
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/billItems`).doc("bill_10").set({
      localId: 10,
      title: "Internet Rumah",
      kind: "TAGIHAN_BULANAN",
      amount: 350000,
      dueDayOfMonth: 20,
      dueDateText: "20 tiap bulan",
      counterparty: "ISP",
      paid: false,
      note: "",
      updatedAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/billItems`).doc("bill_10").update({
      paid: true,
      updatedAtMillis: Date.now(),
      updatedAt: pastDate(500),
    })
  );

  // PIUTANG item allowed
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/billItems`).doc("bill_piutang").set({
      localId: 12,
      title: "Pinjaman Teman",
      kind: "PIUTANG",
      amount: 500000,
      dueDayOfMonth: 15,
      dueDateText: "15 Jan 2027",
      counterparty: "Budi",
      paid: false,
      note: "",
      updatedAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid dueDayOfMonth rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/billItems`).doc("bill_11").set({
      localId: 11,
      title: "Invalid",
      kind: "HUTANG",
      amount: 10000,
      dueDayOfMonth: 32,
      dueDateText: "",
      counterparty: "",
      paid: false,
      note: "",
      updatedAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/billItems`).get()
  );
});

test("Empty user subcollection list query succeeds without undefined property error", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/transactions`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/savingsAccounts`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/billItems`).get());
});
