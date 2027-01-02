const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_1";
const ADMIN_EMAIL = "sodiumnabd@gmail.com";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";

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

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function unverifiedAdminSpoofCtx() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

test("Unauthenticated users cannot read or write EduWorld collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("courses").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("questions").get());
});

test("User profiles are private to owner and admin; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Student",
      email: "alice@example.com",
      completedLessonIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertSucceeds(adminCtx().firestore().collection("users").get());

  // Partial update preserves createdAt and updates activeCourseId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeCourseId: "course_sci",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin can author full nested curriculum; students and spoofed email cannot", async () => {
  const admDb = adminCtx().firestore();
  const spoofDb = unverifiedAdminSpoofCtx().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const coursePayload = {
    title: "Class 10 Science",
    category: "Science",
    description: "Complete Physics, Chemistry, and Biology track.",
    orderIndex: 0,
    isPaid: true,
    priceLabel: "$9.99",
    playProductId: "eduworld_science_10",
    bannerKey: "science",
    subjectCount: 1,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(spoofDb.collection("courses").doc("course_sci").set(coursePayload));
  await assertFails(aliceDb.collection("courses").doc("course_sci").set(coursePayload));
  await assertSucceeds(admDb.collection("courses").doc("course_sci").set(coursePayload));
  await assertSucceeds(admDb.collection("courses").doc("course_sci").update({ orderIndex: 2, updatedAt: new Date(Date.now() - 500) }));

  // Nested subject -> subSubject -> chapter -> lesson -> exam
  await assertSucceeds(
    admDb.collection("courses").doc("course_sci").collection("subjects").doc("subj_phy").set({
      courseId: "course_sci",
      title: "Physics",
      description: "Core principles of motion, light, and electricity.",
      iconKey: "science",
      orderIndex: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics").set({
      courseId: "course_sci",
      subjectId: "subj_phy",
      title: "Optics",
      summary: "Reflection and refraction of light.",
      orderIndex: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1").set({
      courseId: "course_sci",
      subjectId: "subj_phy",
      subSubjectId: "sub_optics",
      chapterNumber: 1,
      title: "Light Reflection",
      overview: "Laws of reflection and spherical mirrors.",
      term: "HALF_YEARLY",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_2").set({
      courseId: "course_sci",
      subjectId: "subj_phy",
      subSubjectId: "sub_optics",
      chapterNumber: 2,
      title: "Refraction & Lenses",
      overview: "Snell's law and lens formula.",
      term: "ANNUAL",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    admDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_bad").set({
      courseId: "course_sci",
      subjectId: "subj_phy",
      subSubjectId: "sub_optics",
      chapterNumber: 3,
      title: "Invalid Term Chapter",
      overview: "Should fail validation.",
      term: "SUMMER",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1/lessons/les_1").set({
      courseId: "course_sci",
      subjectId: "subj_phy",
      subSubjectId: "sub_optics",
      chapterId: "ch_1",
      term: "HALF_YEARLY",
      title: "Laws of Reflection",
      durationMinutes: 18,
      videoUrl: "https://example.com/lesson1.mp4",
      links: [
        { id: "lnk_1", title: "Lecture Video", url: "https://example.com/lesson1.mp4", type: "VIDEO" },
        { id: "lnk_2", title: "Formula Sheet PDF", url: "https://example.com/sheet.pdf", type: "PDF" },
      ],
      notePoints: [
        "Angle of incidence equals angle of reflection.",
        "Mirror formula: 1/f = 1/v + 1/u",
      ],
      summary: "Mirror ray diagrams and focal length.",
      notesText: "Angle of incidence equals angle of reflection.",
      orderIndex: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1/exams/ex_1").set({
      courseId: "course_sci",
      subjectId: "subj_phy",
      subSubjectId: "sub_optics",
      chapterId: "ch_1",
      term: "HALF_YEARLY",
      title: "Optics Quick Check",
      description: "Practice MCQs for Half-Yearly.",
      durationMinutes: 10,
      questions: [
        {
          prompt: "Angle of incidence equals?",
          options: ["Angle of reflection", "90 deg", "0 deg", "Refractive index"],
          correctIndex: 0,
          explanation: "First law of reflection.",
        },
      ],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin-only chapterQna
  await assertFails(
    aliceDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1/chapterQna/cq_1").set({
      courseId: "course_sci",
      subjectId: "subj_phy",
      subSubjectId: "sub_optics",
      chapterId: "ch_1",
      term: "HALF_YEARLY",
      question: "Unauthorized question?",
      answer: "Should fail.",
      orderIndex: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1/chapterQna/cq_1").set({
      courseId: "course_sci",
      subjectId: "subj_phy",
      subSubjectId: "sub_optics",
      chapterId: "ch_1",
      term: "HALF_YEARLY",
      question: "What is the first law of reflection?",
      answer: "The angle of incidence equals the angle of reflection.",
      orderIndex: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1/subChapters/sc_1").set({
      courseId: "course_sci",
      subjectId: "subj_phy",
      subSubjectId: "sub_optics",
      chapterId: "ch_1",
      term: "HALF_YEARLY",
      title: "Plane Mirrors",
      overview: "Basics of plane mirror reflection.",
      orderIndex: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1/subChapters/sc_bad").set({
      courseId: "course_sci",
      subjectId: "subj_phy",
      subSubjectId: "sub_optics",
      chapterId: "ch_1",
      term: "HALF_YEARLY",
      title: "Unauthorized Sub-Chapter",
      overview: "Should fail.",
      orderIndex: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1/lessons/les_1").update({
      subChapterId: "sc_1",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    admDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1/exams/ex_1").update({
      subChapterId: "sc_1",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    admDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1/chapterQna/cq_1").update({
      subChapterId: "sc_1",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Student can read all catalog items, subChapters & admin-authored chapterQna
  await assertSucceeds(aliceDb.collection("courses").get());
  await assertSucceeds(aliceDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1/subChapters/sc_1").get());
  await assertSucceeds(aliceDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1/lessons/les_1").get());
  await assertSucceeds(aliceDb.doc("courses/course_sci/subjects/subj_phy/subSubjects/sub_optics/chapters/ch_1/chapterQna/cq_1").get());
});

test("Enrollments & exam attempts strictly enforce ownership & filtered queries", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("courses").doc("course_sci").set({
      title: "Class 10 Science",
      category: "Science",
      description: "Desc",
      instructor: "Prof",
      bannerKey: "science",
      subjectCount: 0,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("enrollments").doc(`${ALICE_UID}_course_sci`).set({
      userId: ALICE_UID,
      courseId: "course_sci",
      courseTitle: "Class 10 Science",
      purchaseToken: "tok_sample_123",
      playProductId: "eduworld_science_10",
      pricePaidLabel: "$9.99",
      enrolledAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("enrollments").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("enrollments").get());
  await assertFails(bobDb.collection("enrollments").doc(`${ALICE_UID}_course_sci`).get());

  await assertSucceeds(
    aliceDb.collection("examAttempts").doc("att_1").set({
      userId: ALICE_UID,
      examId: "ex_1",
      examTitle: "Optics Quick Check",
      courseId: "course_sci",
      subjectId: "subj_phy",
      subSubjectId: "sub_optics",
      chapterId: "ch_1",
      term: "HALF_YEARLY",
      score: 4,
      totalQuestions: 5,
      submittedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("examAttempts").doc("att_bad").set({
      userId: ALICE_UID,
      examId: "ex_1",
      examTitle: "Optics Quick Check",
      courseId: "course_sci",
      subjectId: "subj_phy",
      subSubjectId: "sub_optics",
      chapterId: "ch_1",
      term: "HALF_YEARLY",
      score: 6,
      totalQuestions: 5,
      submittedAt: now,
    })
  );
});

test("Q&A allows students to ask and admin to post verified answer", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const admDb = adminCtx().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("questions").doc("q_1").set({
      userId: ALICE_UID,
      courseId: "course_sci",
      courseTitle: "Class 10 Science",
      chapterId: "ch_1",
      chapterTitle: "Light Reflection",
      term: "HALF_YEARLY",
      title: "Why do concave mirrors invert images?",
      body: "Can someone explain when real vs virtual images form?",
      answeredByAdmin: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot spoof admin answer
  await assertFails(
    bobDb.collection("questions").doc("q_1").update({
      answerText: "Fake answer",
      answeredByAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can reply without responder name and later clear reply
  await assertSucceeds(
    admDb.collection("questions").doc("q_1").update({
      answerText: "Beyond the focal point, reflected rays converge to form an inverted real image.",
      answeredByAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    admDb.collection("questions").doc("q_1").update({
      answerText: "",
      answeredByAdmin: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
