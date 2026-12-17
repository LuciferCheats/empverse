const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_ceo_123";
const BOB_UID = "bob_rival_456";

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

function buildProfilePayload(uid, now) {
  return {
    userId: uid,
    ceoName: "Alex Mercer",
    companyName: "Mercer Holdings",
    level: 1,
    xp: 0,
    reputation: 15,
    cash: 25000.0,
    gold: 50,
    netWorth: 25000.0,
    hqLevel: 1,
    activeCityId: "dubai",
    loanBalance: 0.0,
    unlockedCities: ["dubai"],
    unlockedAchievements: [],
    ownedLuxuryIds: [],
    ownedPropertyIds: [],
    createdAt: now,
    updatedAt: now,
  };
}

function buildBusinessPayload(uid, now) {
  return {
    userId: uid,
    name: "Marina Express Mart",
    industry: "RETAIL",
    typeId: "convenience_store",
    cityId: "dubai",
    plotId: "plot_marina_1",
    level: 1,
    priceMultiplier: 1.0,
    inventory: 100,
    maxInventory: 120,
    customerSatisfaction: 82,
    productivity: 1.0,
    purchasePrice: 8000.0,
    valuation: 8000.0,
    revenuePerHour: 1450.0,
    expensePerHour: 520.0,
    open24Hours: false,
    createdAt: now,
    updatedAt: now,
  };
}

function buildEmployeePayload(uid, now) {
  return {
    userId: uid,
    name: "Layla Al-Mansoor",
    role: "SALES_EXECUTIVE",
    businessId: "biz_1",
    salaryPerHour: 85.0,
    skill: 72,
    productivity: 76,
    experience: 40,
    performance: 80,
    satisfaction: 88,
    level: 1,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write profiles or businesses", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("businesses").get()
  );
});

test("Authenticated owner can create and partially update profile without @DocumentId id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cash: 31500.0,
      netWorth: 39500.0,
      xp: 120,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read or mutate Alice's empire", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, now))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("businesses").doc("biz_1").set(
      buildBusinessPayload(ALICE_UID, now)
    )
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("businesses").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("businesses").doc("biz_1").update({
      level: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Businesses, employees, and immutable transactions validate types and constraints", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("businesses").doc("biz_1").set(
      buildBusinessPayload(ALICE_UID, now)
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").set(
      buildEmployeePayload(ALICE_UID, now)
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      title: "Opened Marina Express Mart",
      category: "EXPANSION",
      amount: 8000.0,
      income: false,
      cityId: "dubai",
      createdAt: now,
    })
  );

  // Transactions are immutable (update must fail)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amount: 999999.0,
    })
  );

  // Future timestamp tampering must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").set({
      userId: ALICE_UID,
      title: "Tampered Future TX",
      category: "REVENUE",
      amount: 100000.0,
      income: true,
      cityId: "dubai",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // List queries on user-scoped subcollections succeed even when empty or populated
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("businesses").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
});
