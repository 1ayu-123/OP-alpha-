const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const USER_A = "user_alpha_123";
const USER_B = "user_beta_456";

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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

function validUserProfile(uid) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    callsign: "AGENT ALPHA",
    totalXp: 260,
    characterClass: "STRATEGIST",
    themeMode: "RAW_TACTICAL",
    streakDays: 3,
    soundEnabled: true,
    lastActiveDay: "2026-12-25",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validChapter() {
  const ts = pastDate(10000);
  return {
    subjectCode: "ALGEBRA",
    chapterNumber: 1,
    title: "Linear Equations in Two Variables",
    topics: "Simultaneous equations, Cramer rule, graphical method",
    status: "IN_PROGRESS",
    priorityWeight: 3,
    notes: "Check determinant signs carefully.",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSession() {
  return {
    modeCode: "RECON-25",
    subjectCode: "SCIENCE_1",
    chapterTitle: "Gravitation",
    durationMinutes: 25,
    debriefNote: "Revised Kepler laws and numericals.",
    completedAtMillis: 1766640000000,
    createdAt: pastDate(5000),
  };
}

function validScheduleBlock() {
  const ts = pastDate(10000);
  return {
    hourIndex: 5,
    timeLabel: "05:00 - 06:00",
    missionTitle: "Morning Recon & Formula Drill",
    subjectTag: "ALGEBRA",
    executed: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validStickyNote() {
  const ts = pastDate(10000);
  return {
    zone: "RED_ALERT",
    subjectCode: "GEOMETRY",
    title: "Cyclic Quadrilateral Theorem",
    body: "Re-derive opposite angles sum = 180.",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validStrategyItem() {
  const ts = pastDate(10000);
  return {
    category: "Science",
    ruleTitle: "Physical States in Equations",
    ruleDetail: "Always write (s), (l), (g), (aq) with balanced equations.",
    checked: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRadarTrack() {
  const ts = pastDate(10000);
  return {
    callsign: "TRK-01",
    title: "Pythagoras Theorem Proof",
    subjectCode: "GEOMETRY",
    threatLevel: "HIGH",
    angleDeg: 88.5,
    notes: "Practice similarity step.",
    pingCount: 1,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("unauthenticated requests are strictly denied", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(USER_A).get());
  await assertFails(db.collection("users").doc(USER_A).set(validUserProfile(USER_A)));
  await assertFails(db.collection("users").doc(USER_A).collection("syllabus").get());
  await assertFails(db.collection("users").doc(USER_A).collection("stickyNotes").get());
});

test("owner can create, read, update, delete profile; cross-user and invalid mutations denied", async () => {
  const dbA = testEnv.authenticatedContext(USER_A).firestore();
  const dbB = testEnv.authenticatedContext(USER_B).firestore();
  const refA = dbA.collection("users").doc(USER_A);

  await assertSucceeds(refA.set(validUserProfile(USER_A)));
  await assertSucceeds(refA.get());
  await assertSucceeds(
    refA.update({
      totalXp: 350,
      themeMode: "SPACE_MISSION",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user denied
  await assertFails(dbB.collection("users").doc(USER_A).get());
  await assertFails(
    dbB.collection("users").doc(USER_A).update({
      totalXp: 999,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(dbB.collection("users").doc(USER_A).delete());

  // Cannot list /users
  await assertFails(dbA.collection("users").get());

  // Immutable userId and createdAt
  await assertFails(refA.update({ userId: USER_B, updatedAt: pastDate(500) }));
  await assertFails(refA.update({ createdAt: pastDate(1000), updatedAt: pastDate(500) }));

  // Invalid enum, future timestamp, unexpected key
  await assertFails(refA.update({ themeMode: "INVALID_MODE", updatedAt: pastDate(500) }));
  await assertFails(refA.update({ totalXp: 400, updatedAt: futureDate() }));
  await assertFails(refA.update({ isAdmin: true, updatedAt: pastDate(500) }));

  await assertSucceeds(refA.delete());
});

test("syllabus subcollection CRUD, queries, and cross-user isolation", async () => {
  const dbA = testEnv.authenticatedContext(USER_A).firestore();
  const dbB = testEnv.authenticatedContext(USER_B).firestore();
  const chapRef = dbA.collection("users").doc(USER_A).collection("syllabus").doc("ALGEBRA_1");

  await assertSucceeds(chapRef.set(validChapter()));
  await assertSucceeds(chapRef.get());
  await assertSucceeds(dbA.collection("users").doc(USER_A).collection("syllabus").get());
  await assertSucceeds(
    chapRef.update({
      status: "MASTERED",
      notes: "Cleared PYQs",
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(dbB.collection("users").doc(USER_A).collection("syllabus").doc("ALGEBRA_1").get());
  await assertFails(dbB.collection("users").doc(USER_A).collection("syllabus").get());
  await assertFails(
    dbB.collection("users").doc(USER_A).collection("syllabus").doc("ALGEBRA_1").update({
      status: "UNEXPLORED",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(chapRef.update({ status: "INVALID", updatedAt: pastDate(500) }));
  await assertFails(chapRef.update({ subjectCode: "GEOMETRY", updatedAt: pastDate(500) }));

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    dbA.collection("users").doc(USER_A).collection("syllabus").doc("ALGEBRA_2").set({
      ...validChapter(),
      id: "ALGEBRA_2",
      chapterNumber: 2,
    })
  );

  await assertSucceeds(chapRef.delete());
});

test("focusSessions are append-only and owner-scoped", async () => {
  const dbA = testEnv.authenticatedContext(USER_A).firestore();
  const dbB = testEnv.authenticatedContext(USER_B).firestore();
  const sessRef = dbA.collection("users").doc(USER_A).collection("focusSessions").doc("sess_100");

  await assertSucceeds(sessRef.set(validSession()));
  await assertSucceeds(dbA.collection("users").doc(USER_A).collection("focusSessions").get());
  await assertFails(sessRef.update({ durationMinutes: 90 }));
  await assertFails(dbB.collection("users").doc(USER_A).collection("focusSessions").doc("sess_100").get());
  await assertFails(
    dbA.collection("users").doc(USER_A).collection("focusSessions").doc("sess_bad").set({
      ...validSession(),
      durationMinutes: 0,
    })
  );
  await assertSucceeds(sessRef.delete());
});

test("scheduleBlocks, stickyNotes, strategyItems, and radarTracks validate cleanly", async () => {
  const dbA = testEnv.authenticatedContext(USER_A).firestore();
  const dbB = testEnv.authenticatedContext(USER_B).firestore();

  const blkRef = dbA.collection("users").doc(USER_A).collection("scheduleBlocks").doc("hour_5");
  await assertSucceeds(blkRef.set(validScheduleBlock()));
  await assertSucceeds(blkRef.update({ executed: true, updatedAt: pastDate(1000) }));
  await assertFails(blkRef.update({ hourIndex: 6, updatedAt: pastDate(500) }));

  const noteRef = dbA.collection("users").doc(USER_A).collection("stickyNotes").doc("note_1");
  await assertSucceeds(noteRef.set(validStickyNote()));
  await assertSucceeds(noteRef.update({ zone: "GREEN_CLEARED", updatedAt: pastDate(1000) }));
  await assertFails(dbB.collection("users").doc(USER_A).collection("stickyNotes").get());

  const stratRef = dbA.collection("users").doc(USER_A).collection("strategyItems").doc("strat_1");
  await assertSucceeds(stratRef.set(validStrategyItem()));
  await assertSucceeds(stratRef.update({ checked: true, updatedAt: pastDate(1000) }));

  const trkRef = dbA.collection("users").doc(USER_A).collection("radarTracks").doc("trk_1");
  await assertSucceeds(trkRef.set(validRadarTrack()));
  await assertSucceeds(
    trkRef.update({
      pingCount: 2,
      threatLevel: "CRITICAL",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(trkRef.update({ angleDeg: 400, updatedAt: pastDate(500) }));
});
