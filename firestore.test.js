const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_123";
const BOB = "bob_uid_456";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any Eternal AI collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).collection("memories").get());
  await assertFails(db.collection("users").doc(ALICE).collection("companions").get());
  await assertFails(db.collection("users").doc(ALICE).collection("messages").get());
  await assertFails(db.collection("users").doc(ALICE).collection("familyRooms").get());
});

test("Owner can create and partially update profile, memory, companion, message, and room", async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore();
  const ts = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.collection("users").doc(ALICE).set({
      userId: ALICE,
      displayName: "Alice",
      reducedMotion: false,
      renderQuality: "CINEMATIC",
      voiceOutputEnabled: true,
      aiDisclosureAccepted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("memories").doc("mem_1").set({
      userId: ALICE,
      title: "Kyoto Lantern Evening",
      content: "Walking under cedar lanterns near the river.",
      category: "STORY",
      yearLabel: "2024",
      tags: ["travel", "family"],
      approvedForAi: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("memories").doc("mem_1").update({
      approvedForAi: false,
      updatedAt: later,
    })
  );

  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("companions").doc("comp_aria").set({
      userId: ALICE,
      name: "Aria",
      avatarKey: "aria",
      relationLabel: "AI Companion",
      speakingStyle: "Warm, reflective, articulate",
      bioNote: "An empathetic digital companion.",
      kind: "COMPANION",
      warmth: 86,
      humor: 68,
      analytical: 74,
      empathy: 92,
      expressiveness: 80,
      adaptability: 84,
      memoryRecall: 88,
      relationshipDepth: 78,
      consentVerified: true,
      consentStatement: "AI-generated companion authorized by account owner.",
      voicePermission: true,
      avatarPermission: true,
      revoked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("messages").doc("msg_1").set({
      userId: ALICE,
      companionId: "comp_aria",
      role: "user",
      text: "Hello Aria, tell me what you remember about Kyoto.",
      usedMemoriesCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("familyRooms").doc("room_1").set({
      userId: ALICE,
      name: "Sunday Sanctuary",
      description: "Evening reflection space",
      participantNames: ["Alice", "Maya"],
      activeCompanionName: "Aria",
      sharedMemoryTitle: "Kyoto Lantern Evening",
      tvModeReady: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(db.collection("users").doc(ALICE).collection("memories").get());
  await assertSucceeds(db.collection("users").doc(ALICE).collection("companions").get());
  await assertSucceeds(db.collection("users").doc(ALICE).collection("messages").get());
  await assertSucceeds(db.collection("users").doc(ALICE).collection("familyRooms").get());
});

test("Cross-user access, extra id field, future timestamps, and immutable field mutation fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("memories").doc("mem_1").set({
      userId: ALICE,
      title: "Private Note",
      content: "Only Alice should read this.",
      category: "STORY",
      yearLabel: "2025",
      tags: [],
      approvedForAi: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE).collection("memories").doc("mem_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("memories").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE).collection("memories").doc("mem_1").update({
      title: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Extra @DocumentId 'id' field denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("memories").doc("mem_bad").set({
      id: "mem_bad",
      userId: ALICE,
      title: "Bad Payload",
      content: "Should fail.",
      category: "STORY",
      yearLabel: "2025",
      tags: [],
      approvedForAi: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Future timestamp denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("memories").doc("mem_future").set({
      userId: ALICE,
      title: "Future",
      content: "Tampered clock.",
      category: "STORY",
      yearLabel: "2025",
      tags: [],
      approvedForAi: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );

  // Immutable createdAt change denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("memories").doc("mem_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can manage custom avatar companion, voiceModels, and consentRecords while others are denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("companions").doc("comp_custom").set({
      userId: ALICE,
      name: "Elena",
      avatarKey: "custom",
      genderPresentation: "FEMALE",
      relationLabel: "Personal Companion",
      speakingStyle: "Warm and calm",
      bioNote: "User-generated custom digital human.",
      kind: "COMPANION",
      warmth: 84,
      humor: 65,
      analytical: 74,
      empathy: 88,
      expressiveness: 80,
      adaptability: 82,
      memoryRecall: 86,
      relationshipDepth: 79,
      consentVerified: true,
      consentStatement: "Authorized likeness with transparent AI disclosure.",
      voicePermission: true,
      avatarPermission: true,
      generationStatus: "GENERATED",
      lightingPreset: "COSMIC_CYAN",
      backgroundPreset: "Deep Cosmos",
      referencePhotoCount: 2,
      referenceVideoSelected: false,
      revoked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("voiceModels").doc("voice_1").set({
      userId: ALICE,
      name: "Elena Voice",
      subjectRelation: "Self",
      provider: "NONE",
      status: "PROVIDER_REQUIRED",
      statusDetail: "Awaiting ELEVENLABS_API_KEY configuration.",
      durationMs: 18000,
      sampleFormat: "audio/mp4",
      accentNotes: "Warm mid-register",
      toneAnalysis: "Balanced pacing and clarity.",
      emotionStyle: "Natural",
      multilingualHint: "English",
      consentVerified: true,
      consentStatement: "Explicit voice authorization granted.",
      revoked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("consentRecords").doc("consent_1").set({
      userId: ALICE,
      targetType: "VOICE_MODEL",
      targetId: "voice_1",
      targetName: "Elena Voice",
      statement: "Explicit voice authorization granted.",
      status: "GRANTED",
      aiDisclosureAccepted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE).collection("voiceModels").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("consentRecords").get());

  // Invalid voice provider denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("voiceModels").doc("voice_bad").set({
      userId: ALICE,
      name: "Fake",
      subjectRelation: "Self",
      provider: "MOCK_PROVIDER",
      status: "CLONED",
      statusDetail: "Fake",
      durationMs: 5000,
      sampleFormat: "audio/mp4",
      accentNotes: "",
      toneAnalysis: "",
      emotionStyle: "Natural",
      multilingualHint: "English",
      consentVerified: true,
      consentStatement: "Test",
      revoked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

