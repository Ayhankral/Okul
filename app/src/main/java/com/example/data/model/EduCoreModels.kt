package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val labelTr: String) {
    STUDENT("Öğrenci"),
    PARENT("Veli"),
    TEACHER("Öğretmen"),
    SUPER_ADMIN("Ana Yönetici");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class AccountStatus(val labelTr: String) {
    ACTIVE("Aktif"),
    PENDING_APPROVAL("Onay Bekliyor"),
    SUSPENDED("Askıda"),
    DELETE_REQUESTED("Silme Talebi");

    companion object {
        fun fromRaw(raw: String?): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ThemePreference(val labelTr: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu");

    companion object {
        fun fromRaw(raw: String?): ThemePreference =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class GradeType(val labelTr: String) {
    WRITTEN("Yazılı"),
    ORAL("Sözlü"),
    PRACTICAL("Uygulama"),
    PROJECT("Proje");

    companion object {
        fun fromRaw(raw: String?): GradeType =
            entries.firstOrNull { it.name == raw } ?: WRITTEN
    }
}

enum class AttendanceStatus(val labelTr: String) {
    EXCUSED("Özürlü"),
    UNEXCUSED("Özürsüz"),
    LATE("Geç Kalma");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: UNEXCUSED
    }
}

enum class ExamType(val labelTr: String) {
    WRITTEN("Yazılı"),
    ORAL("Sözlü"),
    PRACTICAL("Uygulama"),
    QUIZ("Kısa Sınav");

    companion object {
        fun fromRaw(raw: String?): ExamType =
            entries.firstOrNull { it.name == raw } ?: WRITTEN
    }
}

enum class AnnouncementPriority(val labelTr: String) {
    NORMAL("Normal"),
    IMPORTANT("Önemli"),
    URGENT("Acil");

    companion object {
        fun fromRaw(raw: String?): AnnouncementPriority =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class NotificationCategory(val labelTr: String) {
    GRADE("Not"),
    ATTENDANCE("Devamsızlık"),
    ASSIGNMENT("Ödev"),
    EXAM("Sınav"),
    ANNOUNCEMENT("Duyuru"),
    TIMETABLE("Ders Programı"),
    SECURITY("Güvenlik");

    companion object {
        fun fromRaw(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: ANNOUNCEMENT
    }
}

enum class LinkStatus(val labelTr: String) {
    PENDING("Onay Bekliyor"),
    APPROVED("Onaylandı"),
    REJECTED("Reddedildi");

    companion object {
        fun fromRaw(raw: String?): LinkStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.STUDENT.name,
    val accountStatus: String = AccountStatus.ACTIVE.name,
    val classId: String = "",
    val className: String = "",
    val studentNumber: String = "",
    val termsAccepted: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val themePreference: String = ThemePreference.SYSTEM.name,
    val languagePreference: String = "tr",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleEnum: UserRole get() = UserRole.fromRaw(role)
    val statusEnum: AccountStatus get() = AccountStatus.fromRaw(accountStatus)
    val themeEnum: ThemePreference get() = ThemePreference.fromRaw(themePreference)
}

@Keep
@IgnoreExtraProperties
data class StudentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val studentNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val branchName: String = "",
    val termAverage: Double = 0.0,
    val generalAverage: Double = 0.0,
    val excusedAbsences: Double = 0.0,
    val unexcusedAbsences: Double = 0.0,
    val archived: Boolean = false,
    val parentUids: List<String> = emptyList(),
    val teacherUids: List<String> = emptyList(),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TeacherRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val branchTitle: String = "",
    val assignedClassIds: List<String> = emptyList(),
    val assignedSubjectIds: List<String> = emptyList(),
    val approved: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ParentStudentLink(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val parentName: String = "",
    val studentUid: String = "",
    val studentNumber: String = "",
    val studentName: String = "",
    val status: String = LinkStatus.PENDING.name,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: LinkStatus get() = LinkStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class SchoolClass(
    @DocumentId val id: String = "",
    val name: String = "",
    val gradeLevel: Long = 9L,
    val branchName: String = "",
    val academicYear: String = "2026-2027",
    val classroomCode: String = "",
    val assignedTeacherUids: List<String> = emptyList(),
    val studentCount: Long = 0L,
    val averageScore: Double = 0.0,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BranchItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubjectItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val code: String = "",
    val weeklyHours: Long = 2L,
    val teacherUid: String = "",
    val teacherName: String = "",
    val classId: String = "",
    val className: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GradeEntry(
    @DocumentId val id: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val studentNumber: String = "",
    val parentUids: List<String> = emptyList(),
    val teacherUid: String = "",
    val teacherName: String = "",
    val classId: String = "",
    val className: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val termName: String = "1. Dönem",
    val academicYear: String = "2026-2027",
    val gradeType: String = GradeType.WRITTEN.name,
    val score: Double = 0.0,
    val weightPercent: Double = 50.0,
    val weeklyHours: Long = 4L,
    val note: String = "",
    val published: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val gradeTypeEnum: GradeType get() = GradeType.fromRaw(gradeType)
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val studentNumber: String = "",
    val parentUids: List<String> = emptyList(),
    val teacherUid: String = "",
    val classId: String = "",
    val className: String = "",
    val dateKey: String = "",
    val status: String = AttendanceStatus.UNEXCUSED.name,
    val durationDays: Double = 1.0,
    val reason: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: AttendanceStatus get() = AttendanceStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ExamItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val classId: String = "",
    val className: String = "",
    val teacherUid: String = "",
    val examType: String = ExamType.WRITTEN.name,
    val examDate: String = "",
    val classroom: String = "",
    val gradesPublished: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val examTypeEnum: ExamType get() = ExamType.fromRaw(examType)
}

@Keep
@IgnoreExtraProperties
data class AssignmentItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val classId: String = "",
    val className: String = "",
    val teacherUid: String = "",
    val dueDate: String = "",
    val attachmentLabel: String = "",
    val completedByUids: List<String> = emptyList(),
    val status: String = "OPEN",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TimetableEntry(
    @DocumentId val id: String = "",
    val classId: String = "",
    val className: String = "",
    val dayOfWeek: Long = 1L,
    val period: Long = 1L,
    val startTime: String = "08:30",
    val endTime: String = "09:10",
    val subjectName: String = "",
    val teacherUid: String = "",
    val teacherName: String = "",
    val classroom: String = "",
    val changedNotice: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "",
    val audienceKeys: List<String> = listOf("ALL"),
    val audienceLabel: String = "Tüm Kullanıcılar",
    val priority: String = AnnouncementPriority.NORMAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val priorityEnum: AnnouncementPriority get() = AnnouncementPriority.fromRaw(priority)
}

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = NotificationCategory.ANNOUNCEMENT.name,
    val read: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val categoryEnum: NotificationCategory get() = NotificationCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class AcademicYearItem(
    @DocumentId val id: String = "",
    val label: String = "",
    val active: Boolean = false,
    val startDate: String = "",
    val endDate: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TermItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val academicYear: String = "",
    val active: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val action: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "school",
    val schoolName: String = "EduCore Ultra Eğitim Kurumları",
    val activeAcademicYear: String = "2026-2027",
    val activeTerm: String = "1. Dönem",
    val writtenWeight: Double = 50.0,
    val oralWeight: Double = 20.0,
    val practicalWeight: Double = 15.0,
    val projectWeight: Double = 15.0,
    val absenceWarningLimit: Double = 10.0,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
