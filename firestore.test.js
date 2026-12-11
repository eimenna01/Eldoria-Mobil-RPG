const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_eldoria_1";
const BOB_UID = "bob_eldoria_2";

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

test("Unauthenticated user cannot read or write accounts, heroes, or inventory", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("heroes").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("inventory").get()
  );
});

test("Authenticated owner can create and update PlayerAccount, HeroCharacter, and InventoryItem", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alden",
      guildName: "Gümüş Mühür",
      totalGold: 250,
      bossesSlain: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("heroes").doc("hero_1").set({
      userId: ALICE_UID,
      name: "Kaelen",
      heroClass: "KNIGHT",
      subclass: "Kutsal Muhafız",
      level: 1,
      xp: 0,
      gold: 100,
      weaponTier: 0,
      armorTier: 0,
      runeSlot: "NONE",
      currentZone: "VALENGRAD",
      kills: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("heroes").doc("hero_1").update({
      level: 2,
      xp: 120,
      gold: 350,
      weaponTier: 1,
      kills: 8,
      currentZone: "WHISPER_WOODS",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("item_1").set({
      userId: ALICE_UID,
      heroId: "hero_1",
      name: "Valengrad Uzun Kılıcı",
      slot: "WEAPON",
      rarity: "RARE",
      classRestriction: "KNIGHT",
      plusLevel: 1,
      powerBonus: 38,
      quantity: 1,
      equipped: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("item_1").update({
      plusLevel: 2,
      powerBonus: 46,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("heroes").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").get()
  );
});

test("Rejects cross-user access, @DocumentId leakage, immutable changes, and invalid enums/future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("heroes").doc("hero_1").set({
      userId: ALICE_UID,
      name: "Kaelen",
      heroClass: "MAGE",
      subclass: "Alev Üstadı",
      level: 1,
      xp: 0,
      gold: 100,
      weaponTier: 0,
      armorTier: 0,
      runeSlot: "FIRE",
      currentZone: "VALENGRAD",
      kills: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cross-user read & write denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("heroes").doc("hero_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("heroes").doc("hero_1").update({
      gold: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable heroClass change denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("heroes").doc("hero_1").update({
      heroClass: "KNIGHT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // @DocumentId `id` key rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("heroes").doc("hero_bad").set({
      id: "hero_bad",
      userId: ALICE_UID,
      name: "BadHero",
      heroClass: "SHADOW",
      subclass: "Gölge Bıçağı",
      level: 1,
      xp: 0,
      gold: 0,
      weaponTier: 0,
      armorTier: 0,
      runeSlot: "NONE",
      currentZone: "VALENGRAD",
      kills: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("heroes").doc("hero_future").set({
      userId: ALICE_UID,
      name: "FutureHero",
      heroClass: "PRIEST",
      subclass: "Işık Rahibi",
      level: 1,
      xp: 0,
      gold: 0,
      weaponTier: 0,
      armorTier: 0,
      runeSlot: "HOLY",
      currentZone: "VALENGRAD",
      kills: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
