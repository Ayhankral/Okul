package com.example.data.remote

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Yalnızca SUPER_ADMIN tarafından isteğe bağlı çağrılan örnek okul verisi yükleyici.
 * Veritabanı ilk kurulumda tamamen boş başlar; bu araç test ve inceleme kolaylığı sağlar.
 */
object DemoSeedHelper {
    suspend fun seedRealisticTurkishSchool(
        db: FirebaseFirestore,
        adminUid: String,
        adminName: String,
    ): Result<Unit> = runCatching {
        val batch = db.batch()
        val now = FieldValue.serverTimestamp()

        // 1. Academic Year & Terms
        batch.set(
            db.collection("academic_years").document("yr_2026_2027"),
            mapOf(
                "label" to "2026-2027",
                "active" to true,
                "startDate" to "2026-09-14",
                "endDate" to "2027-06-18",
                "createdBy" to adminUid,
                "createdAt" to now,
                "updatedAt" to now,
            )
        )
        batch.set(
            db.collection("terms").document("term_1"),
            mapOf(
                "name" to "1. Dönem",
                "academicYear" to "2026-2027",
                "active" to true,
                "createdBy" to adminUid,
                "createdAt" to now,
                "updatedAt" to now,
            )
        )

        // 2. Settings
        batch.set(
            db.collection("app_settings").document("school"),
            mapOf(
                "schoolName" to "EduCore Ultra Anadolu Lisesi",
                "activeAcademicYear" to "2026-2027",
                "activeTerm" to "1. Dönem",
                "writtenWeight" to 50.0,
                "oralWeight" to 20.0,
                "practicalWeight" to 15.0,
                "projectWeight" to 15.0,
                "absenceWarningLimit" to 10.0,
                "updatedBy" to adminUid,
                "updatedAt" to now,
            )
        )

        // 3. Branches & Classes
        listOf("branch_a" to "A Şubesi", "branch_b" to "B Şubesi").forEach { (id, name) ->
            batch.set(
                db.collection("branches").document(id),
                mapOf(
                    "name" to name,
                    "description" to "Sayısal ve eşit ağırlık programı",
                    "createdBy" to adminUid,
                    "createdAt" to now,
                    "updatedAt" to now,
                )
            )
        }

        val classes = listOf(
            Triple("class_9a", "9-A", Pair(9L, 84.6)),
            Triple("class_10a", "10-A", Pair(10L, 87.2)),
            Triple("class_11b", "11-B", Pair(11L, 81.9)),
            Triple("class_12a", "12-A", Pair(12L, 89.4)),
        )
        classes.forEach { (id, name, meta) ->
            batch.set(
                db.collection("classes").document(id),
                mapOf(
                    "name" to name,
                    "gradeLevel" to meta.first,
                    "branchName" to name.substringAfter("-"),
                    "academicYear" to "2026-2027",
                    "classroomCode" to "D-${meta.first}01",
                    "assignedTeacherUids" to listOf(adminUid),
                    "studentCount" to 28L,
                    "averageScore" to meta.second,
                    "createdBy" to adminUid,
                    "createdAt" to now,
                    "updatedAt" to now,
                )
            )
        }

        // 4. Subjects
        val subjects = listOf(
            Triple("subj_mat", "Matematik", Pair("MAT", 6L)),
            Triple("subj_fiz", "Fizik", Pair("FIZ", 4L)),
            Triple("subj_edb", "Türk Dili ve Edebiyatı", Pair("EDB", 5L)),
            Triple("subj_ing", "İngilizce", Pair("ING", 4L)),
            Triple("subj_tar", "Tarih", Pair("TAR", 2L)),
            Triple("subj_bil", "Bilişim Teknolojileri", Pair("BIL", 2L)),
        )
        subjects.forEach { (id, name, meta) ->
            batch.set(
                db.collection("subjects").document(id),
                mapOf(
                    "name" to name,
                    "code" to meta.first,
                    "weeklyHours" to meta.second,
                    "teacherUid" to adminUid,
                    "teacherName" to adminName,
                    "classId" to "class_10a",
                    "className" to "10-A",
                    "createdBy" to adminUid,
                    "createdAt" to now,
                    "updatedAt" to now,
                )
            )
        }

        // 5. Students (sample records visible immediately to SUPER_ADMIN)
        val demoStudents = listOf(
            Triple("stu_1001", "Zeynep Demir", Pair("1001", 91.5)),
            Triple("stu_1002", "Kerem Aydın", Pair("1002", 83.2)),
            Triple("stu_1003", "Elif Kaya", Pair("1003", 88.8)),
            Triple("stu_1004", "Mert Şahin", Pair("1004", 78.4)),
        )
        demoStudents.forEachIndexed { idx, (id, name, meta) ->
            val cls = if (idx < 2) "class_10a" to "10-A" else "class_12a" to "12-A"
            batch.set(
                db.collection("students").document(id),
                mapOf(
                    "userId" to id,
                    "fullName" to name,
                    "studentNumber" to meta.first,
                    "classId" to cls.first,
                    "className" to cls.second,
                    "branchName" to "A",
                    "termAverage" to meta.second,
                    "generalAverage" to (meta.second - 0.8),
                    "excusedAbsences" to (idx % 3).toDouble(),
                    "unexcusedAbsences" to if (idx == 3) 2.5 else 0.5,
                    "archived" to false,
                    "parentUids" to emptyList<String>(),
                    "teacherUids" to listOf(adminUid),
                    "createdBy" to adminUid,
                    "createdAt" to now,
                    "updatedAt" to now,
                )
            )
        }

        // 6. Sample Grades
        val gradeSeeds = listOf(
            Triple("g_1", "Matematik", 92.0),
            Triple("g_2", "Fizik", 85.0),
            Triple("g_3", "Türk Dili ve Edebiyatı", 94.0),
            Triple("g_4", "İngilizce", 89.0),
            Triple("g_5", "Tarih", 86.0),
            Triple("g_6", "Bilişim Teknolojileri", 98.0),
        )
        gradeSeeds.forEachIndexed { i, (id, subj, score) ->
            batch.set(
                db.collection("grades").document(id),
                mapOf(
                    "studentUid" to "stu_1001",
                    "studentName" to "Zeynep Demir",
                    "studentNumber" to "1001",
                    "parentUids" to emptyList<String>(),
                    "teacherUid" to adminUid,
                    "teacherName" to adminName,
                    "classId" to "class_10a",
                    "className" to "10-A",
                    "subjectId" to "subj_$i",
                    "subjectName" to subj,
                    "termName" to "1. Dönem",
                    "academicYear" to "2026-2027",
                    "gradeType" to if (i % 2 == 0) "WRITTEN" else "ORAL",
                    "score" to score,
                    "weightPercent" to if (i % 2 == 0) 50.0 else 20.0,
                    "weeklyHours" to if (i == 0) 6L else 4L,
                    "note" to "Dönem değerlendirme notu",
                    "published" to true,
                    "createdBy" to adminUid,
                    "createdAt" to now,
                    "updatedAt" to now,
                )
            )
        }

        // 7. Attendance
        batch.set(
            db.collection("attendance").document("att_1"),
            mapOf(
                "studentUid" to "stu_1001",
                "studentName" to "Zeynep Demir",
                "studentNumber" to "1001",
                "parentUids" to emptyList<String>(),
                "teacherUid" to adminUid,
                "classId" to "class_10a",
                "className" to "10-A",
                "dateKey" to "2026-12-10",
                "status" to "EXCUSED",
                "durationDays" to 1.0,
                "reason" to "Sağlık raporu",
                "createdBy" to adminUid,
                "createdAt" to now,
                "updatedAt" to now,
            )
        )
        batch.set(
            db.collection("attendance").document("att_2"),
            mapOf(
                "studentUid" to "stu_1002",
                "studentName" to "Kerem Aydın",
                "studentNumber" to "1002",
                "parentUids" to emptyList<String>(),
                "teacherUid" to adminUid,
                "classId" to "class_10a",
                "className" to "10-A",
                "dateKey" to "2026-12-16",
                "status" to "UNEXCUSED",
                "durationDays" to 0.5,
                "reason" to "Sabah ilk iki derse katılmadı",
                "createdBy" to adminUid,
                "createdAt" to now,
                "updatedAt" to now,
            )
        )

        // 8. Timetable
        val schedule = listOf(
            Triple(1L, 1L, Triple("08:30", "09:10", "Matematik")),
            Triple(1L, 2L, Triple("09:20", "10:00", "Fizik")),
            Triple(1L, 3L, Triple("10:10", "10:50", "Türk Dili ve Edebiyatı")),
            Triple(2L, 1L, Triple("08:30", "09:10", "İngilizce")),
            Triple(2L, 2L, Triple("09:20", "10:00", "Bilişim Teknolojileri")),
            Triple(3L, 1L, Triple("08:30", "09:10", "Tarih")),
            Triple(4L, 1L, Triple("08:30", "09:10", "Matematik")),
            Triple(5L, 1L, Triple("08:30", "09:10", "Fizik")),
        )
        schedule.forEachIndexed { idx, (day, period, info) ->
            batch.set(
                db.collection("timetables").document("tt_${idx + 1}"),
                mapOf(
                    "classId" to "class_10a",
                    "className" to "10-A",
                    "dayOfWeek" to day,
                    "period" to period,
                    "startTime" to info.first,
                    "endTime" to info.second,
                    "subjectName" to info.third,
                    "teacherUid" to adminUid,
                    "teacherName" to adminName,
                    "classroom" to "D-20${idx % 4 + 1}",
                    "changedNotice" to "",
                    "createdBy" to adminUid,
                    "createdAt" to now,
                    "updatedAt" to now,
                )
            )
        }

        // 9. Exams & Assignments
        batch.set(
            db.collection("exams").document("ex_1"),
            mapOf(
                "title" to "Matematik 1. Dönem 2. Yazılı",
                "subjectId" to "subj_mat",
                "subjectName" to "Matematik",
                "classId" to "class_10a",
                "className" to "10-A",
                "teacherUid" to adminUid,
                "examType" to "WRITTEN",
                "examDate" to "2026-12-28",
                "classroom" to "D-201",
                "gradesPublished" to false,
                "createdBy" to adminUid,
                "createdAt" to now,
                "updatedAt" to now,
            )
        )
        batch.set(
            db.collection("assignments").document("hw_1"),
            mapOf(
                "title" to "Fonksiyonlar Çalışma Fasikülü",
                "description" to "Sayfa 42-50 arasındaki tüm soruları çözüp teslim edin.",
                "subjectId" to "subj_mat",
                "subjectName" to "Matematik",
                "classId" to "class_10a",
                "className" to "10-A",
                "teacherUid" to adminUid,
                "dueDate" to "2026-12-26",
                "attachmentLabel" to "fasikul_fonksiyonlar.pdf",
                "completedByUids" to emptyList<String>(),
                "status" to "OPEN",
                "createdBy" to adminUid,
                "createdAt" to now,
                "updatedAt" to now,
            )
        )

        // 10. Announcements & Audit Log
        batch.set(
            db.collection("announcements").document("ann_1"),
            mapOf(
                "title" to "1. Dönem 2. Sınav Takvimi Yayınlandı",
                "body" to "Tüm sınıf ve şubelerin sınav tarihleri güncellenmiştir. Ders Programı ve Sınavlar bölümünden kontrol edebilirsiniz.",
                "authorUid" to adminUid,
                "authorName" to adminName,
                "authorRole" to "SUPER_ADMIN",
                "audienceKeys" to listOf("ALL"),
                "audienceLabel" to "Tüm Kullanıcılar",
                "priority" to "IMPORTANT",
                "createdAt" to now,
                "updatedAt" to now,
            )
        )
        batch.set(
            db.collection("audit_logs").document("log_seed_1"),
            mapOf(
                "actorUid" to adminUid,
                "actorName" to adminName,
                "action" to "SEED_DEMO_DATA",
                "entityType" to "system",
                "entityId" to "demo",
                "summary" to "Örnek okul verileri yönetici onayıyla yüklendi.",
                "createdAt" to now,
            )
        )

        batch.commit().await()
    }
}
