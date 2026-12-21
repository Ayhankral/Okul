const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_secim698";
const TEACHER_UID = "teacher_1";
const STUDENT_UID = "student_1";
const OTHER_STUDENT_UID = "student_2";
const PARENT_UID = "parent_1";
const UNLINKED_PARENT_UID = "parent_unlinked";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: "secim698@gmail.com",
    email_verified: true,
  }).firestore();
}

function nowPast() {
  return new Date(Date.now() - 2000);
}

test("Unauthenticated users cannot read or write protected collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(STUDENT_UID).get());
  await assertFails(db.collection("grades").where("studentUid", "==", STUDENT_UID).get());
  await assertFails(db.collection("audit_logs").get());
});

test("Email spoofing with unverified secim698 email is rejected for admin access", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "secim698@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("audit_logs").get());
  await assertFails(spoofDb.collection("users").get());
});

test("Normal user cannot self-assign SUPER_ADMIN role or bypass teacher approval", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, {
    email: "ogrenci@okul.test",
    email_verified: true,
  }).firestore();
  const ts = nowPast();

  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      firstName: "Ali",
      lastName: "Yılmaz",
      fullName: "Ali Yılmaz",
      username: "secim698",
      email: "ogrenci@okul.test",
      role: "SUPER_ADMIN",
      accountStatus: "ACTIVE",
      termsAccepted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      firstName: "Veli",
      lastName: "Kaya",
      fullName: "Veli Kaya",
      username: "teacher_fake",
      email: "ogretmen@okul.test",
      role: "TEACHER",
      accountStatus: "ACTIVE",
      termsAccepted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      firstName: "Ali",
      lastName: "Yılmaz",
      fullName: "Ali Yılmaz",
      username: "ali_yilmaz",
      email: "ogrenci@okul.test",
      role: "STUDENT",
      accountStatus: "ACTIVE",
      termsAccepted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Shadow fields and immutable createdAt tampering are rejected", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const ts = nowPast();

  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).set({
      id: STUDENT_UID,
      userId: STUDENT_UID,
      firstName: "Ali",
      lastName: "Yılmaz",
      fullName: "Ali Yılmaz",
      username: "ali_yilmaz",
      email: "ali@okul.test",
      role: "STUDENT",
      accountStatus: "ACTIVE",
      termsAccepted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      firstName: "Ali",
      lastName: "Yılmaz",
      fullName: "Ali Yılmaz",
      username: "ali_yilmaz",
      email: "ali@okul.test",
      role: "STUDENT",
      accountStatus: "ACTIVE",
      termsAccepted: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: nowPast(),
    })
  );

  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: nowPast(),
    })
  );

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).update({
      phone: "05551234567",
      updatedAt: nowPast(),
    })
  );
});

test("Student and parent grade isolation works strictly", async () => {
  const ts = nowPast();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("grades").doc("grade_1").set({
      studentUid: STUDENT_UID,
      studentName: "Ali Yılmaz",
      studentNumber: "1042",
      parentUids: [PARENT_UID],
      teacherUid: TEACHER_UID,
      teacherName: "Ayşe Öğretmen",
      classId: "class_10a",
      className: "10-A",
      subjectId: "subj_mat",
      subjectName: "Matematik",
      termName: "1. Dönem",
      academicYear: "2026-2027",
      gradeType: "WRITTEN",
      score: 92,
      weightPercent: 50,
      weeklyHours: 6,
      published: true,
      createdBy: TEACHER_UID,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const otherStudentDb = testEnv.authenticatedContext(OTHER_STUDENT_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const unlinkedParentDb = testEnv.authenticatedContext(UNLINKED_PARENT_UID).firestore();

  await assertSucceeds(studentDb.collection("grades").where("studentUid", "==", STUDENT_UID).get());
  await assertSucceeds(parentDb.collection("grades").where("parentUids", "array-contains", PARENT_UID).get());

  await assertFails(otherStudentDb.collection("grades").doc("grade_1").get());
  await assertFails(unlinkedParentDb.collection("grades").doc("grade_1").get());
  await assertFails(studentDb.collection("grades").get());
});

test("Verified SUPER_ADMIN can manage settings, read audit logs, and write grades", async () => {
  const db = adminCtx();
  const ts = nowPast();

  await assertSucceeds(
    db.collection("app_settings").doc("school").set({
      schoolName: "EduCore Ultra Anadolu Lisesi",
      activeAcademicYear: "2026-2027",
      activeTerm: "1. Dönem",
      writtenWeight: 50,
      oralWeight: 20,
      practicalWeight: 15,
      projectWeight: 15,
      absenceWarningLimit: 10,
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    db.collection("audit_logs").doc("log_1").set({
      actorUid: ADMIN_UID,
      actorName: "Ana Yönetici",
      action: "SETTINGS_UPDATE",
      entityType: "app_settings",
      entityId: "school",
      summary: "Not ağırlıkları güncellendi",
      createdAt: ts,
    })
  );

  await assertFails(
    db.collection("audit_logs").doc("log_1").update({ summary: "Tampered" })
  );
  await assertFails(db.collection("audit_logs").doc("log_1").delete());
});
