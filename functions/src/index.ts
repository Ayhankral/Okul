import * as admin from "firebase-admin";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { onDocumentCreated } from "firebase-functions/v2/firestore";

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-educoreu-3763dbd8-7da5-41f0-9046-4603199d934c";
const db = admin.firestore();
// NOTE: When deploying against the named Firestore Enterprise DB, configure getFirestore(DATABASE_ID)
// import { getFirestore } from "firebase-admin/firestore";
// const db = getFirestore(DATABASE_ID);

const SUPER_ADMIN_USERNAME = "secim698";

async function assertSuperAdmin(request: { auth?: { uid: string; token: Record<string, unknown> } }): Promise<string> {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Bu işlem için oturum açmanız gerekiyor.");
  }
  const uid = request.auth.uid;
  const adminDoc = await db.collection("admins").doc(uid).get();
  const hasClaim = request.auth.token.role === "SUPER_ADMIN";
  const verifiedEmail =
    typeof request.auth.token.email === "string" &&
    request.auth.token.email === "secim698@gmail.com" &&
    request.auth.token.email_verified === true;

  if (!adminDoc.exists && !hasClaim && !verifiedEmail) {
    throw new HttpsError("permission-denied", "Yalnızca SUPER_ADMIN bu işlemi gerçekleştirebilir.");
  }
  return uid;
}

/**
 * Tek seferlik güvenli yönetici kurulum fonksiyonu.
 * Kaynak kodda şifre tutulmaz. Firebase Admin SDK veya ortam değişkeni üzerinden
 * önceden tanımlanmış hedef UID (SUPER_ADMIN_UID) ile çağrılmalıdır.
 */
export const bootstrapSuperAdmin = onCall(async (request) => {
  const configuredUid = process.env.SUPER_ADMIN_UID;
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Oturum gerekli.");
  }
  if (!configuredUid || request.auth.uid !== configuredUid) {
    throw new HttpsError("permission-denied", "Bu hesap ana yönetici kurulumu için yetkilendirilmemiş.");
  }

  const uid = request.auth.uid;
  await admin.auth().setCustomUserClaims(uid, { role: "SUPER_ADMIN", username: SUPER_ADMIN_USERNAME });

  const now = admin.firestore.FieldValue.serverTimestamp();
  await db.collection("admins").doc(uid).set(
    {
      userId: uid,
      username: SUPER_ADMIN_USERNAME,
      role: "SUPER_ADMIN",
      createdAt: now,
    },
    { merge: true }
  );

  await db.collection("users").doc(uid).set(
    {
      role: "SUPER_ADMIN",
      accountStatus: "ACTIVE",
      updatedAt: now,
    },
    { merge: true }
  );

  await db.collection("audit_logs").add({
    actorUid: uid,
    actorName: "Sistem Kurulumu",
    action: "BOOTSTRAP_SUPER_ADMIN",
    entityType: "admins",
    entityId: uid,
    summary: `SUPER_ADMIN yetkisi güvenli kurulumla tanımlandı (${DATABASE_ID}).`,
    createdAt: now,
  });

  return { status: "ok", role: "SUPER_ADMIN" };
});

/**
 * Öğretmen onayı, rol güncelleme ve hesap durumu değiştirme (yalnızca SUPER_ADMIN).
 */
export const updateUserRoleAndStatus = onCall(async (request) => {
  const actorUid = await assertSuperAdmin(request);
  const { targetUid, role, accountStatus } = request.data as {
    targetUid?: string;
    role?: string;
    accountStatus?: string;
  };

  const allowedRoles = ["STUDENT", "PARENT", "TEACHER", "SUPER_ADMIN"];
  const allowedStatuses = ["ACTIVE", "PENDING_APPROVAL", "SUSPENDED", "DELETE_REQUESTED"];
  if (!targetUid || !role || !allowedRoles.includes(role) || !accountStatus || !allowedStatuses.includes(accountStatus)) {
    throw new HttpsError("invalid-argument", "Geçersiz kullanıcı veya yetki parametresi.");
  }

  const now = admin.firestore.FieldValue.serverTimestamp();
  await admin.auth().setCustomUserClaims(targetUid, { role });
  await db.collection("users").doc(targetUid).update({
    role,
    accountStatus,
    updatedAt: now,
  });

  if (role === "SUPER_ADMIN") {
    await db.collection("admins").doc(targetUid).set({
      userId: targetUid,
      username: SUPER_ADMIN_USERNAME,
      role: "SUPER_ADMIN",
      createdAt: now,
    }, { merge: true });
  }

  await db.collection("audit_logs").add({
    actorUid,
    actorName: "SUPER_ADMIN",
    action: "UPDATE_USER_ROLE",
    entityType: "users",
    entityId: targetUid,
    summary: `Rol=${role}, Durum=${accountStatus} olarak güncellendi.`,
    createdAt: now,
  });

  return { status: "ok" };
});

/**
 * Veli-öğrenci bağlantısını güvenli biçimde onaylar ve denormalize parentUids listelerini senkronize eder.
 */
export const approveParentStudentLink = onCall(async (request) => {
  const actorUid = await assertSuperAdmin(request);
  const { linkId, studentUid } = request.data as { linkId?: string; studentUid?: string };
  if (!linkId || !studentUid) {
    throw new HttpsError("invalid-argument", "linkId ve studentUid zorunludur.");
  }

  const now = admin.firestore.FieldValue.serverTimestamp();
  const linkRef = db.collection("parent_student_links").doc(linkId);
  const linkSnap = await linkRef.get();
  if (!linkSnap.exists) {
    throw new HttpsError("not-found", "Bağlantı talebi bulunamadı.");
  }

  const parentUid = linkSnap.data()?.parentUid as string;
  const studentSnap = await db.collection("students").doc(studentUid).get();
  if (!studentSnap.exists) {
    throw new HttpsError("not-found", "Öğrenci kaydı bulunamadı.");
  }

  const batch = db.batch();
  batch.update(linkRef, {
    studentUid,
    studentName: studentSnap.data()?.fullName ?? "",
    status: "APPROVED",
    updatedAt: now,
  });
  batch.update(db.collection("students").doc(studentUid), {
    parentUids: admin.firestore.FieldValue.arrayUnion(parentUid),
    updatedAt: now,
  });
  batch.set(
    db.collection("parents").doc(parentUid),
    {
      userId: parentUid,
      linkedStudentUids: admin.firestore.FieldValue.arrayUnion(studentUid),
      updatedAt: now,
    },
    { merge: true }
  );
  batch.set(db.collection("audit_logs").doc(), {
    actorUid,
    actorName: "SUPER_ADMIN",
    action: "APPROVE_PARENT_LINK",
    entityType: "parent_student_links",
    entityId: linkId,
    summary: `Veli (${parentUid}) ile öğrenci (${studentUid}) bağlantısı onaylandı.`,
    createdAt: now,
  });

  await batch.commit();
  return { status: "approved" };
});

/**
 * Yeni notifications belgesi oluşturulduğunda FCM push bildirimi gönderir.
 * Kullanıcının FCM token'ı /users/{uid}/devices/{tokenId} altında tutulmalıdır.
 */
export const sendPushOnNotificationCreate = onDocumentCreated(
  {
    document: "notifications/{notificationId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data?.userId) return;

    const devicesSnap = await db.collection("users").doc(data.userId).collection("devices").get();
    const tokens = devicesSnap.docs.map((doc) => doc.data().fcmToken as string).filter(Boolean);
    if (tokens.length === 0) return;

    await admin.messaging().sendEachForMulticast({
      tokens,
      notification: {
        title: String(data.title ?? "EduCore Ultra"),
        body: String(data.body ?? "Yeni bir bildiriminiz var."),
      },
      data: {
        category: String(data.category ?? "ANNOUNCEMENT"),
      },
    });
  }
);
