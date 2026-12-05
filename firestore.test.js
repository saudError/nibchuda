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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp() {
  return new Date(Date.now() - 2000);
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

test("Unauthenticated user: denied on all user paths", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("assessments").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth",
      knownLanguageCode: "hi",
      targetLanguageCode: "en",
      preferredAccentId: "en-US",
      learningGoal: "daily_conversation",
      dailyMinutes: 15,
      tutorMood: "FRIENDLY_COACH",
      onboardingCompleted: true,
      xp: 0,
      streakDays: 0,
      lastPracticeDate: "",
      sessionsCount: 0,
      createdAt: pastTimestamp(),
      updatedAt: pastTimestamp(),
    })
  );
});

test("User profile: create, partial update, cross-user denial, ghost field & future timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTimestamp();

  // Valid create matching Kotlin UserProfile payload (no @DocumentId id key)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      knownLanguageCode: "hi",
      targetLanguageCode: "en",
      preferredAccentId: "en-US",
      learningGoal: "daily_conversation",
      dailyMinutes: 20,
      tutorMood: "FRIENDLY_COACH",
      onboardingCompleted: true,
      xp: 0,
      streakDays: 0,
      lastPracticeDate: "",
      sessionsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      targetLanguageCode: "ko",
      preferredAccentId: "ko-KR",
      xp: 120,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      xp: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 200,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Language profile & Speaking assessment: null vs measured pronunciationScore and queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTimestamp();

  // Language profile create & update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("languageProfiles")
      .doc("en")
      .set({
        userId: ALICE_UID,
        languageCode: "en",
        preferredAccentId: "en-US",
        learningGoal: "daily_conversation",
        estimatedLevel: "A2",
        lastAssessmentScore: 68,
        hasCompletedAssessment: true,
        activeCourseId: "course_1",
        completedLessonsCount: 0,
        totalLessonsCount: 12,
        xpInLanguage: 50,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Assessment without pronunciationScore (text-only mode: key omitted)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("assessments")
      .doc("assess_text_1")
      .set({
        userId: ALICE_UID,
        targetLanguageCode: "en",
        knownLanguageCode: "hi",
        accentId: "en-US",
        overallScore: 65,
        estimatedLevel: "A2",
        grammarScore: 60,
        vocabularyScore: 70,
        fluencyScore: 65,
        audioUsed: false,
        strengths: ["Clear basic sentences"],
        weaknesses: ["Past tense verbs"],
        recommendedDailyMinutes: 20,
        recommendedLearningGoal: "daily_conversation",
        recommendedCourseDuration: 24,
        learningTopics: ["Everyday Greetings", "Shopping"],
        assessmentSummary: "Solid A2 foundation.",
        rawJson: "{\"overall_score\":65}",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Assessment with pronunciationScore (audio mode)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("assessments")
      .doc("assess_audio_2")
      .set({
        userId: ALICE_UID,
        targetLanguageCode: "ko",
        knownLanguageCode: "hi",
        accentId: "ko-KR",
        overallScore: 74,
        estimatedLevel: "B1",
        grammarScore: 72,
        vocabularyScore: 76,
        fluencyScore: 73,
        pronunciationScore: 75,
        audioUsed: true,
        strengths: ["Good intonation"],
        weaknesses: ["Honorific endings"],
        recommendedDailyMinutes: 25,
        recommendedLearningGoal: "accent_training",
        recommendedCourseDuration: 19,
        learningTopics: ["Seoul Pronunciation"],
        assessmentSummary: "Strong B1 conversational start.",
        rawJson: "{\"overall_score\":74}",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Assessments are immutable on update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("assessments")
      .doc("assess_text_1")
      .update({ overallScore: 99, updatedAt: now })
  );

  // Owner list queries succeed (including empty subcollections)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("assessments").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("assessments")
      .where("targetLanguageCode", "==", "en")
      .get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vocabulary").get()
  );

  // Cross-user list query fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("assessments").get()
  );
});

test("Courses, lessons, tutorSessions, vocabulary, grammarWeaknesses CRUD parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastTimestamp();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("courses")
      .doc("course_1")
      .set({
        userId: ALICE_UID,
        targetLanguageCode: "en",
        accentId: "en-US",
        goalId: "daily_conversation",
        title: "Daily English Roadmap",
        subtitle: "Estimated time to reach your goal",
        cefrLevel: "A2",
        estimatedDurationDays: 24,
        dailyMinutes: 20,
        totalLessons: 8,
        completedLessons: 0,
        focusSkills: ["Fluency", "Past Tense"],
        status: "active",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lessons")
      .doc("lesson_1")
      .set({
        userId: ALICE_UID,
        courseId: "course_1",
        targetLanguageCode: "en",
        dayNumber: 1,
        orderIndex: 0,
        title: "Coffee Shop Small Talk",
        topic: "Ordering politely",
        objective: "Practice casual greetings and ordering drinks",
        keyPhrases: ["Could I get a coffee?", "How's your day going?"],
        grammarFocus: "Polite requests",
        estimatedMinutes: 15,
        completed: false,
        xpReward: 40,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lessons")
      .doc("lesson_1")
      .update({
        completed: true,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tutorSessions")
      .doc("sess_1")
      .set({
        userId: ALICE_UID,
        targetLanguageCode: "en",
        knownLanguageCode: "hi",
        accentId: "en-US",
        sessionMode: "LESSON_PRACTICE",
        topic: "Ordering politely",
        audioUsed: false,
        overallPerformance: "Good conversational pace",
        mistakes: ["I want coffee give me"],
        correctedSentences: ["Could I please have a coffee?"],
        newVocabulary: ["beverage - drink"],
        nextSuggestion: "Practice polite modal verbs",
        xpEarned: 35,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabulary")
      .doc("word_1")
      .set({
        userId: ALICE_UID,
        targetLanguageCode: "en",
        word: "Appreciate",
        phonetic: "uh-PREE-shee-ayt",
        meaning: "To be grateful for something",
        exampleSentence: "I really appreciate your help.",
        mastered: false,
        reviewCount: 1,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabulary")
      .doc("word_1")
      .update({
        mastered: true,
        reviewCount: 2,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("grammarWeaknesses")
      .doc("weak_1")
      .set({
        userId: ALICE_UID,
        targetLanguageCode: "en",
        topic: "Polite Requests",
        explanation: "Use Could I / Would you instead of direct imperatives.",
        exampleMistake: "Give me water",
        exampleCorrection: "Could I have some water?",
        resolved: false,
        createdAt: now,
        updatedAt: now,
      })
  );
});
