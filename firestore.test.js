const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_hemant";
const ADMIN_EMAIL = "Hemant1188para@gmail.com";
const STUDENT_UID = "student_123";
const OTHER_STUDENT_UID = "student_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validLessonPayload(authorId = ADMIN_UID) {
  const now = new Date(Date.now() - 10000);
  return {
    trackId: "basic",
    subjectId: "science",
    title: "Motion and Force",
    description: "NCERT Class 9 chapter summary and key laws.",
    contentType: "video",
    resourceUrl: "https://example.com/lessons/motion.mp4",
    published: true,
    authorId,
    createdAt: now,
    updatedAt: now,
  };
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

test("Unauthenticated user cannot read or write lessons or progress", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("lessons").where("published", "==", true).get());
  await assertFails(unauthDb.collection("lessons").doc("lesson_1").set(validLessonPayload()));
  await assertFails(
    unauthDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("progress")
      .doc("lesson_1")
      .set({ completed: true, updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Admin with verified email can publish, update, and delete lessons", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    adminDb.collection("lessons").doc("lesson_1").set(validLessonPayload(ADMIN_UID))
  );

  await assertSucceeds(
    adminDb.collection("lessons").doc("lesson_1").update({
      title: "Motion and Laws of Force",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(adminDb.collection("lessons").doc("lesson_1").delete());
});

test("Email spoofing with email_verified=false is rejected for admin writes", async () => {
  const spoofedDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofedDb.collection("lessons").doc("lesson_1").set(validLessonPayload("spoof_uid"))
  );
});

test("Students can read published lessons via filtered query but cannot create, edit, or delete lessons", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("lessons").doc("lesson_1").set(validLessonPayload(ADMIN_UID));
    await ctx
      .firestore()
      .collection("lessons")
      .doc("draft_1")
      .set({ ...validLessonPayload(ADMIN_UID), published: false });
  });

  const studentDb = testEnv
    .authenticatedContext(STUDENT_UID, {
      email: "student@example.com",
      email_verified: true,
    })
    .firestore();

  // Filtered query matching Kotlin repository succeeds
  await assertSucceeds(studentDb.collection("lessons").where("published", "==", true).get());
  await assertSucceeds(studentDb.collection("lessons").doc("lesson_1").get());

  // Draft and unfiltered query rejected
  await assertFails(studentDb.collection("lessons").doc("draft_1").get());
  await assertFails(studentDb.collection("lessons").get());

  // All mutations by students rejected
  await assertFails(
    studentDb.collection("lessons").doc("lesson_2").set(validLessonPayload(STUDENT_UID))
  );
  await assertFails(
    studentDb.collection("lessons").doc("lesson_1").update({
      title: "Hacked Title",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(studentDb.collection("lessons").doc("lesson_1").delete());
  await assertFails(
    studentDb.collection("admins").doc(STUDENT_UID).set({ role: "admin" })
  );
});

test("Admin cannot inject cleartext http, javascript, phishing, SSRF URLs, blank titles, or shadow fields", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertFails(
    adminDb
      .collection("lessons")
      .doc("bad_js_url")
      .set({ ...validLessonPayload(ADMIN_UID), resourceUrl: "javascript:alert(1)" })
  );

  await assertFails(
    adminDb
      .collection("lessons")
      .doc("bad_http_url")
      .set({ ...validLessonPayload(ADMIN_UID), resourceUrl: "http://example.com/motion.mp4" })
  );

  await assertFails(
    adminDb
      .collection("lessons")
      .doc("bad_phishing_url")
      .set({ ...validLessonPayload(ADMIN_UID), resourceUrl: "https://google.com@evil.com/x.mp4" })
  );

  await assertFails(
    adminDb
      .collection("lessons")
      .doc("bad_ssrf_url")
      .set({ ...validLessonPayload(ADMIN_UID), resourceUrl: "https://169.254.169.254/latest" })
  );

  await assertFails(
    adminDb
      .collection("lessons")
      .doc("blank_title")
      .set({ ...validLessonPayload(ADMIN_UID), title: "   " })
  );

  await assertFails(
    adminDb
      .collection("lessons")
      .doc("missing_video_url")
      .set({ ...validLessonPayload(ADMIN_UID), contentType: "video", resourceUrl: "" })
  );

  await assertFails(
    adminDb
      .collection("lessons")
      .doc("shadow_field")
      .set({ ...validLessonPayload(ADMIN_UID), isVerified: true })
  );

  await assertSucceeds(
    adminDb.collection("lessons").doc("lesson_1").set(validLessonPayload(ADMIN_UID))
  );
  await assertFails(
    adminDb.collection("lessons").doc("lesson_1").update({
      authorId: "someone_else",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Students can manage only their own progress subcollection", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_STUDENT_UID).firestore();

  await assertSucceeds(
    studentDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("progress")
      .doc("lesson_1")
      .set({ completed: true, updatedAt: new Date(Date.now() - 1000) })
  );

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("progress").get()
  );

  await assertFails(
    otherDb.collection("users").doc(STUDENT_UID).collection("progress").get()
  );
  await assertFails(
    otherDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("progress")
      .doc("lesson_1")
      .set({ completed: false, updatedAt: new Date(Date.now() - 1000) })
  );
});
