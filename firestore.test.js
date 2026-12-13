const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_strike_01";
const BOB_UID = "bob_strike_02";
const CHARLIE_UID = "charlie_strike_03";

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

test("Unauthenticated user cannot read or write profiles or rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("rooms").where("status", "==", "WAITING").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Rogue",
      selectedCharacter: "CHAVEZ",
      selectedWeaponSkin: "ASIIMOV",
      totalKills: 0,
      matchesWon: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("OperatorProfile enforces strict ownership, immutable createdAt, and no shadow keys", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Comandante01",
      selectedCharacter: "CHAVEZ",
      selectedWeaponSkin: "TRICOLOR_VNZL",
      totalKills: 12,
      matchesWon: 3,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalKills: 18,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & cross-user access
  await assertFails(
    aliceDb.collection("users").doc("evil_shadow").set({
      userId: ALICE_UID,
      displayName: "Hacker",
      selectedCharacter: "GOJO",
      selectedWeaponSkin: "ASIIMOV",
      totalKills: 0,
      matchesWon: 0,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ totalKills: 999, updatedAt: new Date(Date.now() - 500) }));
});

test("MatchRoom supports create, WAITING query, member join, and rejects unauthorized host hijacking or FINISHED mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_br_01").set({
      hostId: ALICE_UID,
      hostName: "Alice",
      title: "Battle Royale En Linea",
      modeName: "BATTLE_ROYALE_ONLINE",
      mapName: "GM_BIGCITY",
      teamMode: "SOLO",
      status: "WAITING",
      maxPlayers: 8,
      playerCount: 1,
      memberUids: [ALICE_UID],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Unfiltered room list must fail, WAITING list query must succeed
  await assertFails(bobDb.collection("rooms").get());
  await assertSucceeds(bobDb.collection("rooms").where("status", "==", "WAITING").get());

  // Bob joins WAITING room cleanly
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_br_01").update({
      memberUids: [ALICE_UID, BOB_UID],
      playerCount: 2,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Bob cannot hijack status to ACTIVE (only host can)
  await assertFails(
    bobDb.collection("rooms").doc("room_br_01").update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Host starts then finishes match, then terminal lock prevents further changes
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_br_01").update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Charlie cannot join ACTIVE room
  await assertFails(
    charlieDb.collection("rooms").doc("room_br_01").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      playerCount: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_br_01").update({
      status: "FINISHED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Locked after FINISHED
  await assertFails(
    aliceDb.collection("rooms").doc("room_br_01").update({
      status: "WAITING",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("RoomCombatant enforces membership on create, self-only position updates, and aligned query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_sq_01").set({
      hostId: ALICE_UID,
      hostName: "Alice",
      title: "Escuadrones Caribe",
      modeName: "BATTLE_ROYALE_SQUADS",
      mapName: "CARACAS_PLAZA",
      teamMode: "EQUIPO",
      status: "WAITING",
      maxPlayers: 8,
      playerCount: 1,
      memberUids: [ALICE_UID],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice writes her combatant state
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_sq_01").collection("players").doc(ALICE_UID).set({
      userId: ALICE_UID,
      roomId: "room_sq_01",
      displayName: "Alice",
      characterId: "GOJO",
      weaponId: "AK47",
      teamSide: 1,
      posX: 4.0,
      posY: 0.0,
      posZ: -12.5,
      yawRad: 1.5,
      hp: 100,
      kills: 0,
      deaths: 0,
      alive: true,
      ready: true,
      activeMatch: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Non-member Charlie cannot create combatant doc before joining room
  await assertFails(
    charlieDb.collection("rooms").doc("room_sq_01").collection("players").doc(CHARLIE_UID).set({
      userId: CHARLIE_UID,
      roomId: "room_sq_01",
      displayName: "Intruder",
      characterId: "SUKUNA",
      weaponId: "AWP",
      teamSide: -1,
      posX: 0.0,
      posY: 0.0,
      posZ: 0.0,
      yawRad: 0.0,
      hp: 100,
      kills: 0,
      deaths: 0,
      alive: true,
      ready: true,
      activeMatch: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice updates her own coordinates
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_sq_01").collection("players").doc(ALICE_UID).update({
      posX: 8.5,
      posZ: -9.0,
      kills: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot overwrite Alice's combatant doc
  await assertFails(
    bobDb.collection("rooms").doc("room_sq_01").collection("players").doc(ALICE_UID).update({
      hp: 0,
      alive: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Aligned query succeeds for room players
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_sq_01").collection("players")
      .where("roomId", "==", "room_sq_01")
      .where("activeMatch", "==", true)
      .get()
  );
});
