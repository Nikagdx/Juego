const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_001";
const PLAYER_UID = "player_123";
const OTHER_UID = "player_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function baseProfile(uid, role = "PLAYER", badges = []) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "CyberPilot",
    gamerTag: "PILOT_" + uid.slice(-3),
    playerCode: "CC-" + uid.slice(-4).toUpperCase(),
    role,
    badges,
    coins: 500,
    diamonds: 50,
    selectedCharacterId: "KAIRO",
    selectedWeaponId: "cyber_ar",
    ownedSkins: ["default_cyber"],
    ownedEmotes: ["wave_neon"],
    suspended: false,
    kills: 0,
    wins: 0,
    matchesPlayed: 0,
    createdAt: now,
    updatedAt: now,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write profiles or audit logs", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(PLAYER_UID).get());
  await assertFails(unauth.collection("admin_audit_logs").get());
  await assertFails(unauth.collection("users").doc(PLAYER_UID).set(baseProfile(PLAYER_UID)));
});

test("Player can create safe PLAYER profile but cannot self-assign badges, roles, or extra diamonds", async () => {
  const playerDb = testEnv.authenticatedContext(PLAYER_UID, { email: "user@example.com", email_verified: true }).firestore();
  await assertSucceeds(playerDb.collection("users").doc(PLAYER_UID).set(baseProfile(PLAYER_UID)));
  await assertFails(playerDb.collection("users").doc(OTHER_UID).set(baseProfile(OTHER_UID, "OWNER", ["VERIFIED"])));
  await assertFails(playerDb.collection("users").doc(PLAYER_UID).update({ badges: ["VERIFIED"], updatedAt: new Date(Date.now() - 500) }));
  await assertFails(playerDb.collection("users").doc(PLAYER_UID).update({ diamonds: 99999, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(playerDb.collection("users").doc(PLAYER_UID).update({ role: "ADMIN", updatedAt: new Date(Date.now() - 500) }));
});

test("Player can update loadout and stats only; cross-user read/write blocked", async () => {
  const playerDb = testEnv.authenticatedContext(PLAYER_UID, { email: "user@example.com", email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, { email: "other@example.com", email_verified: true }).firestore();
  await assertSucceeds(playerDb.collection("users").doc(PLAYER_UID).set(baseProfile(PLAYER_UID)));
  await assertSucceeds(
    playerDb.collection("users").doc(PLAYER_UID).update({
      selectedCharacterId: "VOLT",
      selectedWeaponId: "neon_sniper",
      selectedPetId: "pet_kitsune",
      selectedTitleId: "title_rookie",
      selectedFrameId: "frame_neon_cyan",
      showcaseSkins: ["default_cyber"],
      kills: 4,
      wins: 1,
      matchesPlayed: 1,
      weaponKillsMap: { cyber_ar: 4 },
      characterWinsMap: { VOLT: 1 },
      mapsPlayed: ["NEON_CITY"],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(playerDb.collection("users").doc(PLAYER_UID).update({ ownedPets: ["pet_kitsune", "pet_wolf"], updatedAt: new Date(Date.now() - 500) }));
  await assertFails(playerDb.collection("users").doc(PLAYER_UID).update({ tournamentsWon: 10, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(otherDb.collection("users").doc(PLAYER_UID).get());
  await assertFails(otherDb.collection("users").doc(PLAYER_UID).update({ selectedCharacterId: "NOVA", updatedAt: new Date(Date.now() - 500) }));
});

test("Verified OWNER can manage badges, diamonds, events, reward codes, and immutable audit logs", async () => {
  const playerDb = testEnv.authenticatedContext(PLAYER_UID, { email: "user@example.com", email_verified: true }).firestore();
  await assertSucceeds(playerDb.collection("users").doc(PLAYER_UID).set(baseProfile(PLAYER_UID)));

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: "itachigdx@gmail.com", email_verified: true }).firestore();
  await assertSucceeds(
    ownerDb.collection("users").doc(PLAYER_UID).update({
      badges: ["VERIFIED", "CREATOR"],
      diamonds: 550,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    ownerDb.collection("admin_audit_logs").doc("log_1").set({
      actorUid: OWNER_UID,
      actorName: "Owner",
      actorRole: "OWNER",
      action: "UPDATE_BADGES",
      targetUid: PLAYER_UID,
      targetName: "CyberPilot",
      details: "Granted VERIFIED, CREATOR",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    ownerDb.collection("admin_audit_logs").doc("log_1").update({ details: "tampered" })
  );
  await assertFails(ownerDb.collection("admin_audit_logs").doc("log_1").delete());

  // Unverified spoofed email must be rejected
  const spoofDb = testEnv.authenticatedContext("spoof_999", { email: "itachigdx@gmail.com", email_verified: false }).firestore();
  await assertFails(spoofDb.collection("users").doc(PLAYER_UID).get());
  await assertFails(spoofDb.collection("admin_audit_logs").get());
});

test("Events query enforces active == true for normal players", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: "itachigdx@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    ownerDb.collection("events").doc("ev_1").set({
      title: "Temporada Neón 01",
      subtitle: "Duelos 1v1 y 2v2 activos",
      bannerColorHex: "#00E5FF",
      active: true,
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  const playerDb = testEnv.authenticatedContext(PLAYER_UID, { email: "user@example.com", email_verified: true }).firestore();
  await assertSucceeds(playerDb.collection("events").where("active", "==", true).get());
  await assertFails(playerDb.collection("events").get());
});

test("Player can spin Luck Royale once, save progress/exclusions, and log transaction without minting or opening rules", async () => {
  const playerDb = testEnv.authenticatedContext(PLAYER_UID, { email: "user@example.com", email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, { email: "other@example.com", email_verified: true }).firestore();
  await assertSucceeds(playerDb.collection("users").doc(PLAYER_UID).set(baseProfile(PLAYER_UID)));

  // Save exclusions without touching currencies
  await assertSucceeds(
    playerDb.collection("users").doc(PLAYER_UID).update({
      royaleExcludedByBanner: { royale_magic_aegis: ["rp_coins_500", "rp_tokens_15"] },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid spin: spends 29 diamonds (50 -> 21) AND wins 500 bonus coins (500 -> 1000) + emote + won ID
  await assertSucceeds(
    playerDb.collection("users").doc(PLAYER_UID).update({
      diamonds: 21,
      coins: 1000,
      royaleWonIds: ["rp_coins_500", "rp_emote_win"],
      ownedEmotes: ["wave_neon", "victory_blade"],
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Valid transaction creation with userId == uid
  await assertSucceeds(
    playerDb.collection("users").doc(PLAYER_UID).collection("transactions").doc("tx_spin_1").set({
      userId: PLAYER_UID,
      type: "ROYALE_SPIN",
      description: "Luck Royale",
      coinsDelta: 500,
      diamondsDelta: -29,
      createdAt: new Date(Date.now() - 300),
    })
  );

  // Invalid transaction missing userId or wrong userId must fail
  await assertFails(
    playerDb.collection("users").doc(PLAYER_UID).collection("transactions").doc("tx_bad").set({
      type: "ROYALE_SPIN",
      description: "Missing userId",
      coinsDelta: 0,
      diamondsDelta: -29,
      createdAt: new Date(Date.now() - 300),
    })
  );

  // Cannot mint diamonds or add owned items without spending diamonds
  await assertFails(
    playerDb.collection("users").doc(PLAYER_UID).update({
      diamonds: 100,
      royaleWonIds: ["rp_aegis_rifle"],
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    playerDb.collection("users").doc(PLAYER_UID).update({
      diamonds: 21,
      coins: 1000,
      ownedPets: ["pet_kitsune", "pet_wolf"],
      royaleWonIds: ["rp_pet_shadow"],
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Another user cannot spin or mutate player's Luck Royale
  await assertFails(
    otherDb.collection("users").doc(PLAYER_UID).update({
      diamonds: 0,
      royaleWonIds: ["rp_aegis_rifle"],
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

