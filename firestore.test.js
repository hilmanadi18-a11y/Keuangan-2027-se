const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("Unauthenticated user cannot read or write any user finance collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      tanggal: "2026-12-10",
      jenis: "Pengeluaran",
      kategori: "Kebutuhan Pokok",
      sub: "Makan & Minum Harian",
      keterangan: "Makan siang",
      metode: "QRIS / E-Wallet",
      nominal: 50000,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can manage settings, transactions, budgets, goals, and archives", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Settings create + update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      activeMonth: "Dec-2026",
      seeded: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeMonth: "Jan-2027",
      startDate: "2027-01-01",
      customLabels: { header_title: "Keuangan Pribadi 2027", tab_dashboard: "Ringkas" },
      customTips: ["Tips 1", "Tips 2"],
      customMethods: ["Transfer Bank", "QRIS"],
      customMonths: ["Bonus-2027"],
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      customLabels: "not-a-map",
      updatedAt: updated,
    })
  );

  // Transaction create + partial update + list
  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1");
  await assertSucceeds(
    txRef.set({
      userId: ALICE_UID,
      tanggal: "2026-12-01",
      jenis: "Pemasukan",
      kategori: "Gaji / Pemasukan Utama",
      sub: "Gaji Bulanan",
      keterangan: "Gaji bulan Desember 2026",
      metode: "Transfer Bank",
      nominal: 4500000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    txRef.update({
      nominal: 5000000,
      keterangan: "Gaji bulan Desember (revisi)",
      updatedAt: updated,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Reject ghost field & future timestamp & @DocumentId 'id' inside body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad_id").set({
      id: "tx_bad_id",
      userId: ALICE_UID,
      tanggal: "2026-12-02",
      jenis: "Pengeluaran",
      kategori: "Kebutuhan Pokok",
      sub: "Makan & Minum Harian",
      keterangan: "Test ID field",
      metode: "Tunai (Cash)",
      nominal: 10000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_future").set({
      userId: ALICE_UID,
      tanggal: "2026-12-02",
      jenis: "Pengeluaran",
      kategori: "Kebutuhan Pokok",
      sub: "Makan & Minum Harian",
      keterangan: "Future timestamp",
      metode: "Tunai (Cash)",
      nominal: 10000,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    txRef.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Budget create + update
  const budgetRef = aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("kebutuhan_pokok");
  await assertSucceeds(
    budgetRef.set({
      userId: ALICE_UID,
      kategori: "Kebutuhan Pokok",
      target: 3000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    budgetRef.update({
      target: 3500000,
      updatedAt: updated,
    })
  );

  // Goal create + update + reject below minimum
  const goalRef = aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("g_1");
  await assertSucceeds(
    goalRef.set({
      userId: ALICE_UID,
      nama: "Dana Darurat",
      keyword: "Dana Darurat",
      target: 18000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("g_bad").set({
      userId: ALICE_UID,
      nama: "Terlalu kecil",
      keyword: "Kecil",
      target: 500,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Archive create + subcollection entries
  const arcRef = aliceDb.collection("users").doc(ALICE_UID).collection("archives").doc("arc_1");
  await assertSucceeds(
    arcRef.set({
      userId: ALICE_UID,
      name: "Catatan Dec-2026",
      activeMonth: "Dec-2026",
      transactionCount: 1,
      goalCount: 1,
      totalPemasukan: 5000000,
      totalPengeluaran: 0,
      totalTabungan: 0,
      budgets: { kebutuhan_pokok: 3500000 },
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    arcRef.collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      tanggal: "2026-12-01",
      jenis: "Pemasukan",
      kategori: "Gaji / Pemasukan Utama",
      sub: "Gaji Bulanan",
      keterangan: "Gaji bulan Desember",
      metode: "Transfer Bank",
      nominal: 5000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(arcRef.collection("transactions").get());
  await assertSucceeds(arcRef.collection("goals").doc("g_1").set({
    userId: ALICE_UID,
    nama: "Dana Darurat",
    keyword: "Dana Darurat",
    target: 18000000,
    createdAt: created,
    updatedAt: created,
  }));
});

test("Cross-user access is strictly denied across all paths", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      activeMonth: "Dec-2026",
      seeded: true,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("transactions").doc("tx_bob").set({
      userId: BOB_UID,
      tanggal: "2026-12-05",
      jenis: "Pengeluaran",
      kategori: "Kebutuhan Pokok",
      sub: "Makan & Minum Harian",
      keterangan: "Belanja Bob",
      metode: "QRIS / E-Wallet",
      nominal: 100000,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("archives").doc("arc_bob").set({
      userId: BOB_UID,
      name: "Arsip Bob",
      activeMonth: "Dec-2026",
      transactionCount: 1,
      goalCount: 0,
      totalPemasukan: 0,
      totalPengeluaran: 100000,
      totalTabungan: 0,
      budgets: {},
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("transactions").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("transactions").doc("tx_bob").delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("archives").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("archives").doc("arc_bob").collection("transactions").get());
  await assertFails(aliceDb.collection("users").get());
});
