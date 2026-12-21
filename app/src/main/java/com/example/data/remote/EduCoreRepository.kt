package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.CachedAnnouncementEntity
import com.example.data.local.CachedAttendanceEntity
import com.example.data.local.CachedGradeEntity
import com.example.data.local.CachedTimetableEntity
import com.example.data.local.EduCoreCacheDao
import com.example.data.local.EduCoreDatabase
import com.example.data.model.AcademicYearItem
import com.example.data.model.AccountStatus
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementPriority
import com.example.data.model.AppSettings
import com.example.data.model.AssignmentItem
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.AuditLog
import com.example.data.model.BranchItem
import com.example.data.model.ExamItem
import com.example.data.model.ExamType
import com.example.data.model.GradeEntry
import com.example.data.model.GradeType
import com.example.data.model.LinkStatus
import com.example.data.model.NotificationCategory
import com.example.data.model.NotificationItem
import com.example.data.model.ParentStudentLink
import com.example.data.model.SchoolClass
import com.example.data.model.StudentRecord
import com.example.data.model.SubjectItem
import com.example.data.model.TeacherRecord
import com.example.data.model.TermItem
import com.example.data.model.ThemePreference
import com.example.data.model.TimetableEntry
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class EduCoreRepository(
    val db: FirebaseFirestore,
    private val cacheDao: EduCoreCacheDao,
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        cacheDao = EduCoreDatabase.getInstance(context.applicationContext).cacheDao()
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Bu işlem için Google ile oturum açmanız gerekiyor.")

    fun currentEmail(): String = auth.currentUser?.email.orEmpty()

    fun currentDisplayName(): String = auth.currentUser?.displayName.orEmpty()

    fun isVerifiedSuperAdminEmail(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals("secim698@gmail.com", ignoreCase = true) && user.isEmailVerified
    }

    // --- SAFE REALTIME FLOW HELPER ---
    private fun <T> safeQueryListFlow(
        path: String,
        query: Query,
        clazz: Class<T>,
        onCache: (suspend (List<T>) -> Unit)? = null,
    ): Flow<List<T>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            query.snapshots().map { snapshot ->
                val items = snapshot.toObjects(clazz, ServerTimestampBehavior.ESTIMATE)
                if (onCache != null) {
                    try { onCache(items) } catch (_: Exception) {}
                }
                items
            }.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
        )
    }

    // --- USER PROFILE & REGISTRATION ---
    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { it.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createUserProfile(
        firstName: String,
        lastName: String,
        usernameInput: String,
        phone: String,
        selectedRole: UserRole,
        termsAccepted: Boolean,
    ): Result<UserProfile> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val fName = firstName.trim()
            val lName = lastName.trim()
            val normalizedUsername = normalizeUsername(usernameInput)

            require(fName.length in 1..60) { "Ad 1 ile 60 karakter arasında olmalıdır." }
            require(lName.length in 1..60) { "Soyad 1 ile 60 karakter arasında olmalıdır." }
            require(
                normalizedUsername.length in 3..32 &&
                    normalizedUsername.matches(Regex("^[a-z0-9._\\-]+$")) &&
                    !normalizedUsername.matches(Regex("^\\.+$"))
            ) {
                "Kullanıcı adı 3-32 karakter olmalı ve sadece İngilizce küçük harf, rakam, nokta, tire veya alt çizgi içermelidir."
            }
            require(termsAccepted) { "Devam etmek için kullanım koşullarını kabul etmelisiniz." }

            // If user profile already exists (e.g. double submit or previous retry), return it cleanly
            val userRef = db.collection("users").document(uid)
            val existingUserSnap = userRef.get().await()
            if (existingUserSnap.exists()) {
                val existingProfile = existingUserSnap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                if (existingProfile != null) {
                    return Result.success(existingProfile)
                }
            }

            // Check uniqueness reservation
            val usernameRef = db.collection("usernames").document(normalizedUsername)
            val existingUsername = usernameRef.get().await()
            if (existingUsername.exists() && existingUsername.getString("userId") != uid) {
                throw IllegalArgumentException("'$normalizedUsername' kullanıcı adı zaten kullanılıyor. Başka bir kullanıcı adı deneyin.")
            }

            // Determine role safely — self-signup CANNOT grant SUPER_ADMIN unless verified admin email/doc
            val effectiveRole: UserRole
            val effectiveStatus: AccountStatus
            if (isVerifiedSuperAdminEmail() || checkAdminDocExists(uid)) {
                effectiveRole = UserRole.SUPER_ADMIN
                effectiveStatus = AccountStatus.ACTIVE
            } else {
                effectiveRole = if (selectedRole == UserRole.SUPER_ADMIN) UserRole.STUDENT else selectedRole
                effectiveStatus = if (effectiveRole == UserRole.TEACHER) {
                    AccountStatus.PENDING_APPROVAL
                } else {
                    AccountStatus.ACTIVE
                }
            }

            val fullName = "$fName $lName".trim().take(125)
            val email = auth.currentUser?.email.orEmpty().ifBlank { "$normalizedUsername@educore.local" }
            val userPayload = mapOf(
                "userId" to uid,
                "firstName" to fName,
                "lastName" to lName,
                "fullName" to fullName,
                "username" to normalizedUsername,
                "email" to email,
                "phone" to phone.trim().take(30),
                "role" to effectiveRole.name,
                "accountStatus" to effectiveStatus.name,
                "termsAccepted" to true,
                "notificationsEnabled" to true,
                "themePreference" to ThemePreference.SYSTEM.name,
                "languagePreference" to "tr",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            if (!existingUsername.exists()) {
                batch.set(
                    usernameRef,
                    mapOf(
                        "userId" to uid,
                        "username" to normalizedUsername,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(userRef, userPayload)
            batch.commit().await()

            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    firstName = fName,
                    lastName = lName,
                    fullName = fullName,
                    username = normalizedUsername,
                    email = email,
                    phone = phone.trim().take(30),
                    role = effectiveRole.name,
                    accountStatus = effectiveStatus.name,
                    termsAccepted = true,
                    notificationsEnabled = true,
                    themePreference = ThemePreference.SYSTEM.name,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        fun normalizeUsername(raw: String): String {
            val mapped = buildString(raw.length) {
                for (ch in raw.trim()) {
                    when (ch) {
                        'ç', 'Ç' -> append('c')
                        'ğ', 'Ğ' -> append('g')
                        'ı', 'I', 'İ' -> append('i')
                        'ö', 'Ö' -> append('o')
                        'ş', 'Ş' -> append('s')
                        'ü', 'Ü' -> append('u')
                        else -> append(ch.lowercaseChar())
                    }
                }
            }
            return mapped
                .lowercase(Locale.ROOT)
                .filter { it in 'a'..'z' || it in '0'..'9' || it == '.' || it == '_' || it == '-' }
                .take(32)
        }
    }

    private suspend fun checkAdminDocExists(uid: String): Boolean = try {
        db.collection("admins").document(uid).get().await().exists()
    } catch (_: Exception) {
        false
    }

    suspend fun updateOwnProfile(
        firstName: String,
        lastName: String,
        phone: String,
        notificationsEnabled: Boolean,
        theme: ThemePreference,
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val f = firstName.trim()
            val l = lastName.trim()
            require(f.isNotEmpty() && l.isNotEmpty()) { "Ad ve soyad boş bırakılamaz." }
            db.collection("users").document(uid).update(
                mapOf(
                    "firstName" to f.take(60),
                    "lastName" to l.take(60),
                    "fullName" to "$f $l".take(125),
                    "phone" to phone.trim().take(30),
                    "notificationsEnabled" to notificationsEnabled,
                    "themePreference" to theme.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun requestAccountDeletion(): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "accountStatus" to AccountStatus.DELETE_REQUESTED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- ROLE-SCOPED OBSERVERS ---
    fun observeAllUsers(): Flow<List<UserProfile>> =
        safeQueryListFlow("users", db.collection("users"), UserProfile::class.java)

    fun observeStudentsForRole(role: UserRole, uid: String): Flow<List<StudentRecord>> {
        val query = when (role) {
            UserRole.SUPER_ADMIN -> db.collection("students")
            UserRole.TEACHER -> db.collection("students").whereArrayContains("teacherUids", uid)
            UserRole.PARENT -> db.collection("students").whereArrayContains("parentUids", uid)
            UserRole.STUDENT -> db.collection("students").whereEqualTo("userId", uid)
        }
        return safeQueryListFlow("students", query, StudentRecord::class.java)
    }

    fun observeGradesForRole(role: UserRole, uid: String): Flow<List<GradeEntry>> {
        val query = when (role) {
            UserRole.SUPER_ADMIN -> db.collection("grades")
            UserRole.TEACHER -> db.collection("grades").whereEqualTo("teacherUid", uid)
            UserRole.PARENT -> db.collection("grades").whereArrayContains("parentUids", uid)
            UserRole.STUDENT -> db.collection("grades").whereEqualTo("studentUid", uid)
        }
        return safeQueryListFlow("grades", query, GradeEntry::class.java) { items ->
            val now = System.currentTimeMillis()
            cacheDao.clearGrades(uid)
            cacheDao.upsertGrades(items.map {
                CachedGradeEntity(
                    id = it.id.ifBlank { "${it.studentUid}_${it.subjectName}_${it.gradeType}" },
                    ownerKey = uid,
                    studentName = it.studentName,
                    studentNumber = it.studentNumber,
                    subjectName = it.subjectName,
                    termName = it.termName,
                    academicYear = it.academicYear,
                    gradeType = it.gradeType,
                    score = it.score,
                    weightPercent = it.weightPercent,
                    weeklyHours = it.weeklyHours,
                    note = it.note,
                    cachedAtMs = now
                )
            })
        }
    }

    fun observeCachedGrades(uid: String): Flow<List<GradeEntry>> =
        cacheDao.observeGrades(uid).map { list ->
            list.map {
                GradeEntry(
                    id = it.id,
                    studentName = it.studentName,
                    studentNumber = it.studentNumber,
                    subjectName = it.subjectName,
                    termName = it.termName,
                    academicYear = it.academicYear,
                    gradeType = it.gradeType,
                    score = it.score,
                    weightPercent = it.weightPercent,
                    weeklyHours = it.weeklyHours,
                    note = it.note,
                )
            }
        }

    fun observeAttendanceForRole(role: UserRole, uid: String): Flow<List<AttendanceRecord>> {
        val query = when (role) {
            UserRole.SUPER_ADMIN -> db.collection("attendance")
            UserRole.TEACHER -> db.collection("attendance").whereEqualTo("teacherUid", uid)
            UserRole.PARENT -> db.collection("attendance").whereArrayContains("parentUids", uid)
            UserRole.STUDENT -> db.collection("attendance").whereEqualTo("studentUid", uid)
        }
        return safeQueryListFlow("attendance", query, AttendanceRecord::class.java) { items ->
            val now = System.currentTimeMillis()
            cacheDao.clearAttendance(uid)
            cacheDao.upsertAttendance(items.map {
                CachedAttendanceEntity(
                    id = it.id.ifBlank { "${it.studentUid}_${it.dateKey}" },
                    ownerKey = uid,
                    studentName = it.studentName,
                    dateKey = it.dateKey,
                    status = it.status,
                    durationDays = it.durationDays,
                    reason = it.reason,
                    cachedAtMs = now
                )
            })
        }
    }

    fun observeCachedAttendance(uid: String): Flow<List<AttendanceRecord>> =
        cacheDao.observeAttendance(uid).map { list ->
            list.map {
                AttendanceRecord(
                    id = it.id,
                    studentName = it.studentName,
                    dateKey = it.dateKey,
                    status = it.status,
                    durationDays = it.durationDays,
                    reason = it.reason,
                )
            }
        }

    fun observeClasses(): Flow<List<SchoolClass>> =
        safeQueryListFlow("classes", db.collection("classes"), SchoolClass::class.java)

    fun observeBranches(): Flow<List<BranchItem>> =
        safeQueryListFlow("branches", db.collection("branches"), BranchItem::class.java)

    fun observeSubjects(): Flow<List<SubjectItem>> =
        safeQueryListFlow("subjects", db.collection("subjects"), SubjectItem::class.java)

    fun observeTeachers(): Flow<List<TeacherRecord>> =
        safeQueryListFlow("teachers", db.collection("teachers"), TeacherRecord::class.java)

    fun observeParentLinksForRole(role: UserRole, uid: String): Flow<List<ParentStudentLink>> {
        val query = if (role == UserRole.SUPER_ADMIN) {
            db.collection("parent_student_links")
        } else {
            db.collection("parent_student_links").whereEqualTo("parentUid", uid)
        }
        return safeQueryListFlow("parent_student_links", query, ParentStudentLink::class.java)
    }

    fun observeExams(): Flow<List<ExamItem>> =
        safeQueryListFlow("exams", db.collection("exams"), ExamItem::class.java)

    fun observeAssignments(): Flow<List<AssignmentItem>> =
        safeQueryListFlow("assignments", db.collection("assignments"), AssignmentItem::class.java)

    fun observeTimetables(): Flow<List<TimetableEntry>> =
        safeQueryListFlow("timetables", db.collection("timetables"), TimetableEntry::class.java) { items ->
            val now = System.currentTimeMillis()
            cacheDao.upsertTimetable(items.map {
                CachedTimetableEntity(
                    id = it.id.ifBlank { "${it.classId}_${it.dayOfWeek}_${it.period}" },
                    classId = it.classId,
                    className = it.className,
                    dayOfWeek = it.dayOfWeek,
                    period = it.period,
                    startTime = it.startTime,
                    endTime = it.endTime,
                    subjectName = it.subjectName,
                    teacherName = it.teacherName,
                    classroom = it.classroom,
                    changedNotice = it.changedNotice,
                    cachedAtMs = now
                )
            })
        }

    fun observeCachedTimetables(): Flow<List<TimetableEntry>> =
        cacheDao.observeTimetable().map { list ->
            list.map {
                TimetableEntry(
                    id = it.id,
                    classId = it.classId,
                    className = it.className,
                    dayOfWeek = it.dayOfWeek,
                    period = it.period,
                    startTime = it.startTime,
                    endTime = it.endTime,
                    subjectName = it.subjectName,
                    teacherName = it.teacherName,
                    classroom = it.classroom,
                    changedNotice = it.changedNotice,
                )
            }
        }

    fun observeAnnouncements(role: UserRole): Flow<List<Announcement>> {
        val query = if (role == UserRole.SUPER_ADMIN) {
            db.collection("announcements")
        } else {
            val targetKey = when (role) {
                UserRole.STUDENT -> "STUDENTS"
                UserRole.PARENT -> "PARENTS"
                UserRole.TEACHER -> "TEACHERS"
                UserRole.SUPER_ADMIN -> "ALL"
            }
            db.collection("announcements").whereArrayContainsAny("audienceKeys", listOf("ALL", targetKey))
        }
        return safeQueryListFlow("announcements", query, Announcement::class.java) { items ->
            val now = System.currentTimeMillis()
            cacheDao.upsertAnnouncements(items.map {
                CachedAnnouncementEntity(
                    id = it.id.ifBlank { "${it.title}_${it.authorUid}" },
                    title = it.title,
                    body = it.body,
                    authorName = it.authorName,
                    audienceLabel = it.audienceLabel,
                    priority = it.priority,
                    cachedAtMs = now
                )
            })
        }
    }

    fun observeCachedAnnouncements(): Flow<List<Announcement>> =
        cacheDao.observeAnnouncements().map { list ->
            list.map {
                Announcement(
                    id = it.id,
                    title = it.title,
                    body = it.body,
                    authorName = it.authorName,
                    audienceLabel = it.audienceLabel,
                    priority = it.priority,
                )
            }
        }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        safeQueryListFlow(
            "notifications",
            db.collection("notifications").whereEqualTo("userId", uid),
            NotificationItem::class.java
        )

    fun observeAcademicYears(): Flow<List<AcademicYearItem>> =
        safeQueryListFlow("academic_years", db.collection("academic_years"), AcademicYearItem::class.java)

    fun observeTerms(): Flow<List<TermItem>> =
        safeQueryListFlow("terms", db.collection("terms"), TermItem::class.java)

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        safeQueryListFlow("audit_logs", db.collection("audit_logs"), AuditLog::class.java)

    fun observeAppSettings(): Flow<AppSettings> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(AppSettings())
            return@flow
        }
        emitAll(
            db.collection("app_settings").document("school").snapshots()
                .map { it.toObject(AppSettings::class.java, ServerTimestampBehavior.ESTIMATE) ?: AppSettings() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(AppSettings())
                }
        )
    }

    // --- MUTATIONS (ALL RETURN Result<Unit>, VALIDATE BOUNDS, LOG AUDIT) ---
    suspend fun logAudit(actorName: String, action: String, entityType: String, entityId: String, summary: String) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actorName.ifBlank { "Kullanıcı" }.take(125),
                    "action" to action.take(60),
                    "entityType" to entityType.take(60),
                    "entityId" to entityId.ifBlank { "system" }.take(128),
                    "summary" to summary.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun createGrade(
        student: StudentRecord,
        subjectId: String,
        subjectName: String,
        teacherName: String,
        gradeType: GradeType,
        score: Double,
        weightPercent: Double,
        weeklyHours: Long,
        termName: String,
        academicYear: String,
        note: String,
        published: Boolean = true,
    ): Result<Unit> = runMutation(OperationType.CREATE, "grades") {
        val uid = requireUserId()
        require(score in 0.0..100.0) { "Not 0 ile 100 arasında olmalıdır." }
        require(weightPercent in 0.0..100.0) { "Ağırlık 0 ile 100 arasında olmalıdır." }
        require(subjectName.isNotBlank()) { "Ders adı zorunludur." }
        val docRef = db.collection("grades").document()
        val payload = mapOf(
            "studentUid" to student.userId,
            "studentName" to student.fullName,
            "studentNumber" to student.studentNumber,
            "parentUids" to student.parentUids.take(10),
            "teacherUid" to uid,
            "teacherName" to teacherName.ifBlank { "Öğretmen" },
            "classId" to student.classId,
            "className" to student.className,
            "subjectId" to subjectId.ifBlank { "subj_${subjectName.lowercase(Locale.ROOT).replace(" ", "_")}" },
            "subjectName" to subjectName.trim().take(80),
            "termName" to termName.ifBlank { "1. Dönem" },
            "academicYear" to academicYear.ifBlank { "2026-2027" },
            "gradeType" to gradeType.name,
            "score" to score,
            "weightPercent" to weightPercent,
            "weeklyHours" to weeklyHours.coerceIn(1L, 20L),
            "note" to note.trim().take(300),
            "published" to published,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
        sendNotificationInternal(
            targetUserId = student.userId,
            title = "Yeni Not Girildi: $subjectName",
            body = "${gradeType.labelTr} notunuz: ${score.toInt()} puan.",
            category = NotificationCategory.GRADE,
            actorUid = uid
        )
        student.parentUids.forEach { pUid ->
            sendNotificationInternal(
                targetUserId = pUid,
                title = "${student.fullName} — Yeni Not",
                body = "$subjectName (${gradeType.labelTr}): ${score.toInt()} puan.",
                category = NotificationCategory.GRADE,
                actorUid = uid
            )
        }
        logAudit(teacherName, "GRADE_CREATE", "grades", docRef.id, "${student.fullName} - $subjectName: $score")
    }

    suspend fun updateGradeScore(
        grade: GradeEntry,
        newScore: Double,
        newNote: String,
        actorName: String,
    ): Result<Unit> = runMutation(OperationType.UPDATE, "grades/${grade.id}") {
        val uid = requireUserId()
        require(grade.id.isNotBlank()) { "Geçersiz not kimliği." }
        require(newScore in 0.0..100.0) { "Not 0 ile 100 arasında olmalıdır." }
        db.collection("grades").document(grade.id).update(
            mapOf(
                "score" to newScore,
                "note" to newNote.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        sendNotificationInternal(
            targetUserId = grade.studentUid,
            title = "Not Güncellendi: ${grade.subjectName}",
            body = "Önceki: ${grade.score.toInt()} → Yeni: ${newScore.toInt()}",
            category = NotificationCategory.GRADE,
            actorUid = uid
        )
        logAudit(actorName, "GRADE_UPDATE", "grades", grade.id, "${grade.studentName} ${grade.subjectName}: ${grade.score} -> $newScore")
    }

    suspend fun createAttendance(
        student: StudentRecord,
        dateKey: String,
        status: AttendanceStatus,
        durationDays: Double,
        reason: String,
        actorName: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "attendance") {
        val uid = requireUserId()
        require(dateKey.length in 8..20) { "Tarih formatı geçersiz (örn: 2026-12-21)." }
        require(durationDays > 0.0 && durationDays <= 5.0) { "Süre 0.5 ile 5 gün arasında olmalıdır." }
        val docRef = db.collection("attendance").document()
        docRef.set(
            mapOf(
                "studentUid" to student.userId,
                "studentName" to student.fullName,
                "studentNumber" to student.studentNumber,
                "parentUids" to student.parentUids.take(10),
                "teacherUid" to uid,
                "classId" to student.classId,
                "className" to student.className,
                "dateKey" to dateKey.trim(),
                "status" to status.name,
                "durationDays" to durationDays,
                "reason" to reason.trim().take(300),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        sendNotificationInternal(
            targetUserId = student.userId,
            title = "Devamsızlık Kaydedildi",
            body = "$dateKey — ${status.labelTr} ($durationDays gün)",
            category = NotificationCategory.ATTENDANCE,
            actorUid = uid
        )
        logAudit(actorName, "ATTENDANCE_CREATE", "attendance", docRef.id, "${student.fullName} $dateKey ${status.labelTr}")
    }

    suspend fun createExam(
        title: String,
        subjectId: String,
        subjectName: String,
        classId: String,
        className: String,
        examType: ExamType,
        examDate: String,
        classroom: String,
        actorName: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "exams") {
        val uid = requireUserId()
        require(title.trim().length in 2..120) { "Sınav başlığı en az 2 karakter olmalıdır." }
        require(examDate.trim().length >= 8) { "Geçerli bir sınav tarihi girin." }
        val ref = db.collection("exams").document()
        ref.set(
            mapOf(
                "title" to title.trim().take(120),
                "subjectId" to subjectId.ifBlank { "subj_genel" },
                "subjectName" to subjectName.trim().take(80),
                "classId" to classId,
                "className" to className,
                "teacherUid" to uid,
                "examType" to examType.name,
                "examDate" to examDate.trim().take(30),
                "classroom" to classroom.trim().take(60),
                "gradesPublished" to false,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logAudit(actorName, "EXAM_CREATE", "exams", ref.id, "$className - $title ($examDate)")
    }

    suspend fun createAssignment(
        title: String,
        description: String,
        subjectName: String,
        classId: String,
        className: String,
        dueDate: String,
        attachmentLabel: String,
        actorName: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "assignments") {
        val uid = requireUserId()
        require(title.trim().length in 2..120) { "Ödev başlığı en az 2 karakter olmalıdır." }
        require(description.trim().length in 2..1000) { "Ödev açıklaması en az 2 karakter olmalıdır." }
        require(dueDate.trim().length >= 8) { "Son teslim tarihini girin." }
        val ref = db.collection("assignments").document()
        ref.set(
            mapOf(
                "title" to title.trim().take(120),
                "description" to description.trim().take(1000),
                "subjectId" to "subj_${subjectName.lowercase(Locale.ROOT).replace(" ", "_")}",
                "subjectName" to subjectName.trim().take(80),
                "classId" to classId,
                "className" to className,
                "teacherUid" to uid,
                "dueDate" to dueDate.trim().take(30),
                "attachmentLabel" to attachmentLabel.trim().take(160),
                "completedByUids" to emptyList<String>(),
                "status" to "OPEN",
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logAudit(actorName, "ASSIGNMENT_CREATE", "assignments", ref.id, "$className - $title")
    }

    suspend fun toggleAssignmentComplete(assignment: AssignmentItem, studentUid: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "assignments/${assignment.id}") {
            val updated = assignment.completedByUids.toMutableSet()
            if (updated.contains(studentUid)) updated.remove(studentUid) else updated.add(studentUid)
            db.collection("assignments").document(assignment.id).update(
                mapOf(
                    "completedByUids" to updated.toList().take(200),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun createAnnouncement(
        title: String,
        body: String,
        authorName: String,
        authorRole: String,
        audienceKey: String,
        audienceLabel: String,
        priority: AnnouncementPriority,
    ): Result<Unit> = runMutation(OperationType.CREATE, "announcements") {
        val uid = requireUserId()
        require(title.trim().length in 2..140) { "Duyuru başlığı en az 2 karakter olmalıdır." }
        require(body.trim().length in 2..2000) { "Duyuru içeriği en az 2 karakter olmalıdır." }
        val ref = db.collection("announcements").document()
        ref.set(
            mapOf(
                "title" to title.trim().take(140),
                "body" to body.trim().take(2000),
                "authorUid" to uid,
                "authorName" to authorName.ifBlank { "Yönetici" }.take(125),
                "authorRole" to authorRole.ifBlank { "SUPER_ADMIN" }.take(30),
                "audienceKeys" to listOf(audienceKey),
                "audienceLabel" to audienceLabel.take(80),
                "priority" to priority.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logAudit(authorName, "ANNOUNCEMENT_CREATE", "announcements", ref.id, "$title ($audienceLabel)")
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "notifications/$notificationId") {
            db.collection("notifications").document(notificationId).update(
                mapOf("read" to true)
            ).await()
        }

    suspend fun requestParentStudentLink(parentName: String, studentNumber: String): Result<Unit> =
        runMutation(OperationType.CREATE, "parent_student_links") {
            val uid = requireUserId()
            require(studentNumber.trim().isNotEmpty()) { "Öğrenci numarası girilmelidir." }
            db.collection("parent_student_links").document().set(
                mapOf(
                    "parentUid" to uid,
                    "parentName" to parentName.ifBlank { "Veli" }.take(125),
                    "studentNumber" to studentNumber.trim().take(40),
                    "status" to LinkStatus.PENDING.name,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    // --- ADMIN OPERATIONS ---
    suspend fun adminUpdateUserRoleAndStatus(
        targetUser: UserProfile,
        newRole: UserRole,
        newStatus: AccountStatus,
        actorName: String,
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/${targetUser.userId}") {
        requireUserId()
        db.collection("users").document(targetUser.userId).update(
            mapOf(
                "role" to newRole.name,
                "accountStatus" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logAudit(
            actorName,
            "USER_ROLE_UPDATE",
            "users",
            targetUser.userId,
            "${targetUser.fullName}: Rol=${newRole.labelTr}, Durum=${newStatus.labelTr}"
        )
    }

    suspend fun adminApproveParentLink(link: ParentStudentLink, student: StudentRecord, actorName: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "parent_student_links/${link.id}") {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("parent_student_links").document(link.id),
                mapOf(
                    "studentUid" to student.userId,
                    "studentName" to student.fullName,
                    "status" to LinkStatus.APPROVED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val newParents = (student.parentUids + link.parentUid).distinct().take(10)
            batch.update(
                db.collection("students").document(student.id),
                mapOf(
                    "parentUids" to newParents,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            logAudit(actorName, "PARENT_LINK_APPROVE", "parent_student_links", link.id, "${link.parentName} <-> ${student.fullName}")
        }

    suspend fun adminCreateClass(
        name: String,
        gradeLevel: Long,
        branchName: String,
        academicYear: String,
        classroomCode: String,
        actorName: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "classes") {
        val uid = requireUserId()
        require(name.trim().isNotEmpty()) { "Sınıf adı zorunludur." }
        val ref = db.collection("classes").document()
        ref.set(
            mapOf(
                "name" to name.trim().take(80),
                "gradeLevel" to gradeLevel.coerceIn(1L, 12L),
                "branchName" to branchName.trim().ifBlank { "A" }.take(60),
                "academicYear" to academicYear.trim().ifBlank { "2026-2027" }.take(25),
                "classroomCode" to classroomCode.trim().take(40),
                "assignedTeacherUids" to emptyList<String>(),
                "studentCount" to 0L,
                "averageScore" to 0.0,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logAudit(actorName, "CLASS_CREATE", "classes", ref.id, "Yeni sınıf: $name")
    }

    suspend fun adminCreateSubject(
        name: String,
        code: String,
        weeklyHours: Long,
        classId: String,
        className: String,
        teacherName: String,
        actorName: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "subjects") {
        val uid = requireUserId()
        require(name.trim().isNotEmpty() && code.trim().isNotEmpty()) { "Ders adı ve kodu zorunludur." }
        val ref = db.collection("subjects").document()
        ref.set(
            mapOf(
                "name" to name.trim().take(80),
                "code" to code.trim().uppercase(Locale.ROOT).take(20),
                "weeklyHours" to weeklyHours.coerceIn(1L, 20L),
                "teacherUid" to "",
                "teacherName" to teacherName.trim().take(125),
                "classId" to classId.ifBlank { "all" },
                "className" to className.ifBlank { "Tüm Sınıflar" },
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logAudit(actorName, "SUBJECT_CREATE", "subjects", ref.id, "Yeni ders: $name ($code)")
    }

    suspend fun adminCreateStudent(
        userId: String,
        fullName: String,
        studentNumber: String,
        schoolClass: SchoolClass,
        actorName: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "students") {
        val uid = requireUserId()
        require(fullName.trim().length >= 2) { "Öğrenci adı en az 2 karakter olmalıdır." }
        require(studentNumber.trim().isNotEmpty()) { "Öğrenci numarası zorunludur." }
        val ref = db.collection("students").document()
        ref.set(
            mapOf(
                "userId" to userId.ifBlank { "stu_${studentNumber.trim()}" },
                "fullName" to fullName.trim().take(125),
                "studentNumber" to studentNumber.trim().take(40),
                "classId" to schoolClass.id,
                "className" to schoolClass.name,
                "branchName" to schoolClass.branchName,
                "termAverage" to 0.0,
                "generalAverage" to 0.0,
                "excusedAbsences" to 0.0,
                "unexcusedAbsences" to 0.0,
                "archived" to false,
                "parentUids" to emptyList<String>(),
                "teacherUids" to schoolClass.assignedTeacherUids.take(40),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        logAudit(actorName, "STUDENT_CREATE", "students", ref.id, "$fullName (#$studentNumber) -> ${schoolClass.name}")
    }

    suspend fun adminUpdateSettings(settings: AppSettings, actorName: String): Result<Unit> =
        runMutation(OperationType.WRITE, "app_settings/school") {
            val uid = requireUserId()
            val totalWeight = settings.writtenWeight + settings.oralWeight + settings.practicalWeight + settings.projectWeight
            require(totalWeight in 1.0..400.0) { "Not ağırlıkları geçersiz." }
            db.collection("app_settings").document("school").set(
                mapOf(
                    "schoolName" to settings.schoolName.trim().take(120),
                    "activeAcademicYear" to settings.activeAcademicYear.trim().take(30),
                    "activeTerm" to settings.activeTerm.trim().take(60),
                    "writtenWeight" to settings.writtenWeight,
                    "oralWeight" to settings.oralWeight,
                    "practicalWeight" to settings.practicalWeight,
                    "projectWeight" to settings.projectWeight,
                    "absenceWarningLimit" to settings.absenceWarningLimit.coerceIn(1.0, 60.0),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            logAudit(actorName, "SETTINGS_UPDATE", "app_settings", "school", "Okul ve not ağırlığı ayarları güncellendi.")
        }

    suspend fun clearLocalCache() {
        try {
            cacheDao.wipeGrades()
            cacheDao.wipeAttendance()
            cacheDao.wipeTimetable()
            cacheDao.wipeAnnouncements()
        } catch (_: Exception) {
        }
    }

    private suspend fun sendNotificationInternal(
        targetUserId: String,
        title: String,
        body: String,
        category: NotificationCategory,
        actorUid: String,
    ) {
        if (targetUserId.isBlank()) return
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "userId" to targetUserId,
                    "title" to title.take(140),
                    "body" to body.take(500),
                    "category" to category.name,
                    "read" to false,
                    "createdBy" to actorUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    private suspend fun runMutation(
        op: OperationType,
        path: String,
        block: suspend () -> Unit,
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
