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

test("Unauthenticated users cannot read or write any FluentAI data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("chatMessages").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("grammarChecks").doc("g1").set({
      originalText: "She go to school",
      correctedText: "She goes to school.",
      explanation: "Third person singular needs goes.",
      mistakesCount: 1,
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Alice cannot read or modify Bob's data", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      totalSessions: 2,
      grammarCorrections: 1,
      vocabularyLearned: 3,
      speakingSessions: 1,
      interviewSessions: 1,
      chatMessages: 4,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(BOB_UID).collection("interviewSessions").doc("i1").set({
      jobRole: "Java Developer",
      question: "What is JVM?",
      sampleAnswer: "JVM runs Java bytecode.",
      explanation: "Platform independence.",
      createdAt: now,
      updatedAt: now,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("users").doc(BOB_UID).get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("interviewSessions").get());
  await assertFails(
    alice.collection("users").doc(BOB_UID).collection("interviewSessions").doc("i1").update({
      userAnswer: "Spoofed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, update, and list profile and practice records with valid schemas", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // UserProfile create & partial update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      totalSessions: 0,
      grammarCorrections: 0,
      vocabularyLearned: 0,
      speakingSessions: 0,
      interviewSessions: 0,
      chatMessages: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      totalSessions: 1,
      grammarCorrections: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject immutable createdAt tamper & ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("chatMessages").doc("cFuture").set({
      sender: "USER",
      text: "Hello",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Valid Chat, Grammar, Speaking
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("chatMessages").doc("c1").set({
      sender: "USER",
      text: "Hello coach",
      createdAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("grammarChecks").doc("g1").set({
      originalText: "I goes home",
      correctedText: "I go home.",
      explanation: "Use base verb with I.",
      mistakesCount: 1,
      createdAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("speakingSessions").doc("s1").set({
      topic: "My Daily Routine",
      transcript: "I wake up at seven every morning.",
      feedback: "Great sentence structure!",
      score: 92,
      createdAt: created,
    })
  );

  // Interview create & practice answer update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("interviewSessions").doc("int1").set({
      jobRole: "Python Developer",
      question: "What is a decorator in Python?",
      sampleAnswer: "A function that wraps another function to extend behavior.",
      explanation: "Shows functional programming knowledge.",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("interviewSessions").doc("int1").update({
      userAnswer: "It modifies a function without changing its source code.",
      aiFeedback: "Clear and accurate explanation!",
      score: 88,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Daily vocab create (5 words) & mark learned update
  const dateKey = "2026-12-23";
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("dailyVocab").doc(dateKey).set({
      dateKey,
      words: [
        { word: "Confident", teluguMeaning: "ఆత్మవిశ్వాసం", example: "She feels confident." },
        { word: "Fluent", teluguMeaning: "ధారాళంగా", example: "He is fluent in English." },
        { word: "Improve", teluguMeaning: "మెరుగుపరుచు", example: "Practice daily to improve." },
        { word: "Prepare", teluguMeaning: "సిద్ధం", example: "Prepare for your interview." },
        { word: "Clarity", teluguMeaning: "స్పష్టత", example: "Speak with clarity." },
      ],
      learnedWords: [],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("dailyVocab").doc(dateKey).update({
      learnedWords: ["Confident"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Activity log create & update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("activityLogs").doc(dateKey).set({
      dateKey,
      sessionsCount: 1,
      grammarCount: 1,
      speakingCount: 0,
      vocabCount: 1,
      interviewCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("activityLogs").get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("dailyVocab").get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("chatMessages").get());
});

test("Rejects extra @DocumentId field 'id' and invalid vocab word counts", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("grammarChecks").doc("bad1").set({
      id: "bad1",
      originalText: "She go",
      correctedText: "She goes",
      explanation: "Singular subject.",
      mistakesCount: 1,
      createdAt: created,
    })
  );

  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("dailyVocab").doc("2026-12-24").set({
      dateKey: "2026-12-24",
      words: [{ word: "OnlyOne", teluguMeaning: "ఒకటే", example: "Only one word." }],
      learnedWords: [],
      createdAt: created,
      updatedAt: created,
    })
  );
});
