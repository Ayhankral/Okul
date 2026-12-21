package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalPreferences
import com.example.data.local.PreferencesRepository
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
import com.example.data.model.NotificationItem
import com.example.data.model.ParentStudentLink
import com.example.data.model.SchoolClass
import com.example.data.model.StudentRecord
import com.example.data.model.SubjectItem
import com.example.data.model.TermItem
import com.example.data.model.ThemePreference
import com.example.data.model.TimetableEntry
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.remote.DemoSeedHelper
import com.example.data.remote.EduCoreRepository
import com.example.data.remote.toTurkishErrorMessage
import com.example.data.util.NetworkMonitor
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class EduCoreViewModel(
    val uid: String,
    private val repository: EduCoreRepository,
    private val preferencesRepository: PreferencesRepository,
    networkMonitor: NetworkMonitor,
) : ViewModel() {

    private val _feedbackMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedbackMessage: SharedFlow<String> = _feedbackMessage.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _selectedChildUid = MutableStateFlow<String?>(null)
    val selectedChildUid: StateFlow<String?> = _selectedChildUid.asStateFlow()

    private val _profileLoadFinished = MutableStateFlow(false)
    val profileLoadFinished: StateFlow<Boolean> = _profileLoadFinished.asStateFlow()

    private val _globalError = MutableStateFlow<String?>(null)
    val globalError: StateFlow<String?> = _globalError.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val preferences: StateFlow<LocalPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalPreferences())

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(uid)
        .map { profile ->
            _profileLoadFinished.value = true
            if (profile != null && repository.isVerifiedSuperAdminEmail() && profile.roleEnum != UserRole.SUPER_ADMIN) {
                profile.copy(role = UserRole.SUPER_ADMIN.name, accountStatus = AccountStatus.ACTIVE.name)
            } else {
                profile
            }
        }
        .catch { error ->
            unwrapOrRethrow(error)
            _profileLoadFinished.value = true
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val activeRoleFlow: Flow<UserRole> = userProfile
        .filterNotNull()
        .map { it.roleEnum }
        .distinctUntilChanged()

    private fun <T> Flow<List<T>>.safeListState(fallback: Flow<List<T>> = flowOf(emptyList())): StateFlow<List<T>> =
        this.catch { error ->
            unwrapOrRethrow(error)
            fallback.collect { emit(it) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val students: StateFlow<List<StudentRecord>> = activeRoleFlow
        .flatMapLatest { role -> repository.observeStudentsForRole(role, uid) }
        .safeListState()

    val grades: StateFlow<List<GradeEntry>> = combine(activeRoleFlow, isOnline) { role, online -> role to online }
        .flatMapLatest { (role, online) ->
            if (online) {
                repository.observeGradesForRole(role, uid).catch { error ->
                    unwrapOrRethrow(error)
                    repository.observeCachedGrades(uid).collect { emit(it) }
                }
            } else {
                repository.observeCachedGrades(uid)
            }
        }
        .safeListState(repository.observeCachedGrades(uid))

    val attendance: StateFlow<List<AttendanceRecord>> = combine(activeRoleFlow, isOnline) { role, online -> role to online }
        .flatMapLatest { (role, online) ->
            if (online) {
                repository.observeAttendanceForRole(role, uid).catch { error ->
                    unwrapOrRethrow(error)
                    repository.observeCachedAttendance(uid).collect { emit(it) }
                }
            } else {
                repository.observeCachedAttendance(uid)
            }
        }
        .safeListState(repository.observeCachedAttendance(uid))

    val classes: StateFlow<List<SchoolClass>> = activeRoleFlow
        .flatMapLatest { repository.observeClasses() }
        .safeListState()

    val branches: StateFlow<List<BranchItem>> = activeRoleFlow
        .flatMapLatest { repository.observeBranches() }
        .safeListState()

    val subjects: StateFlow<List<SubjectItem>> = activeRoleFlow
        .flatMapLatest { repository.observeSubjects() }
        .safeListState()

    val exams: StateFlow<List<ExamItem>> = activeRoleFlow
        .flatMapLatest { repository.observeExams() }
        .safeListState()

    val assignments: StateFlow<List<AssignmentItem>> = activeRoleFlow
        .flatMapLatest { repository.observeAssignments() }
        .safeListState()

    val timetables: StateFlow<List<TimetableEntry>> = combine(activeRoleFlow, isOnline) { _, online -> online }
        .flatMapLatest { online ->
            if (online) {
                repository.observeTimetables().catch { error ->
                    unwrapOrRethrow(error)
                    repository.observeCachedTimetables().collect { emit(it) }
                }
            } else {
                repository.observeCachedTimetables()
            }
        }
        .safeListState(repository.observeCachedTimetables())

    val announcements: StateFlow<List<Announcement>> = combine(activeRoleFlow, isOnline) { role, online -> role to online }
        .flatMapLatest { (role, online) ->
            if (online) {
                repository.observeAnnouncements(role).catch { error ->
                    unwrapOrRethrow(error)
                    repository.observeCachedAnnouncements().collect { emit(it) }
                }
            } else {
                repository.observeCachedAnnouncements()
            }
        }
        .safeListState(repository.observeCachedAnnouncements())

    val notifications: StateFlow<List<NotificationItem>> = activeRoleFlow
        .flatMapLatest { repository.observeNotifications(uid) }
        .safeListState()

    val parentLinks: StateFlow<List<ParentStudentLink>> = activeRoleFlow
        .flatMapLatest { role -> repository.observeParentLinksForRole(role, uid) }
        .safeListState()

    val academicYears: StateFlow<List<AcademicYearItem>> = activeRoleFlow
        .flatMapLatest { repository.observeAcademicYears() }
        .safeListState()

    val terms: StateFlow<List<TermItem>> = activeRoleFlow
        .flatMapLatest { repository.observeTerms() }
        .safeListState()

    val appSettings: StateFlow<AppSettings> = activeRoleFlow
        .flatMapLatest { repository.observeAppSettings() }
        .catch { error ->
            unwrapOrRethrow(error)
            emit(AppSettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    // Admin-only collections
    val allUsers: StateFlow<List<UserProfile>> = activeRoleFlow
        .flatMapLatest { role ->
            if (role == UserRole.SUPER_ADMIN) repository.observeAllUsers() else flowOf(emptyList())
        }
        .safeListState()

    val auditLogs: StateFlow<List<AuditLog>> = activeRoleFlow
        .flatMapLatest { role ->
            if (role == UserRole.SUPER_ADMIN) repository.observeAuditLogs() else flowOf(emptyList())
        }
        .safeListState()

    private fun unwrapOrRethrow(error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (firestoreError != null) {
            _globalError.value = toTurkishErrorMessage(firestoreError)
        }
    }

    fun clearGlobalError() {
        _globalError.value = null
    }

    fun selectChild(studentUid: String) {
        _selectedChildUid.value = studentUid
    }

    fun isVerifiedSuperAdminEmail(): Boolean = repository.isVerifiedSuperAdminEmail()
    fun currentEmail(): String = repository.currentEmail()
    fun currentDisplayName(): String = repository.currentDisplayName()

    // --- PREFERENCES ---
    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            preferencesRepository.setTheme(theme)
            val profile = userProfile.value
            if (profile != null && isOnline.value) {
                repository.updateOwnProfile(
                    firstName = profile.firstName,
                    lastName = profile.lastName,
                    phone = profile.phone,
                    notificationsEnabled = profile.notificationsEnabled,
                    theme = theme
                )
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
            val profile = userProfile.value
            if (profile != null && isOnline.value) {
                repository.updateOwnProfile(
                    firstName = profile.firstName,
                    lastName = profile.lastName,
                    phone = profile.phone,
                    notificationsEnabled = enabled,
                    theme = preferences.value.themePreference
                )
            }
        }
    }

    fun setRememberMe(remember: Boolean) {
        viewModelScope.launch { preferencesRepository.setRememberMe(remember) }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { preferencesRepository.setLanguage(code) }
    }

    // --- ACCOUNT & PROFILE ---
    fun completeRegistration(
        firstName: String,
        lastName: String,
        username: String,
        phone: String,
        selectedRole: UserRole,
        termsAccepted: Boolean,
        onError: (String) -> Unit,
    ) {
        if (!isOnline.value) {
            onError("Kayıt tamamlamak için internet bağlantısı gereklidir.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createUserProfile(firstName, lastName, username, phone, selectedRole, termsAccepted)
            _isBusy.value = false
            result.onSuccess { profile ->
                val msg = if (profile.statusEnum == AccountStatus.PENDING_APPROVAL) {
                    "Öğretmen hesabınız oluşturuldu. Yönetici onayı bekleniyor."
                } else {
                    "Hesabınız başarıyla oluşturuldu. Hoş geldiniz, ${profile.firstName}!"
                }
                _feedbackMessage.emit(msg)
            }.onFailure { err ->
                onError(toTurkishErrorMessage(err))
            }
        }
    }

    fun updateProfile(firstName: String, lastName: String, phone: String) {
        if (!isOnline.value) {
            emitToast("Çevrimdışı modda profil güncellenemez.")
            return
        }
        executeAction("Profil bilgileriniz güncellendi.") {
            repository.updateOwnProfile(
                firstName = firstName,
                lastName = lastName,
                phone = phone,
                notificationsEnabled = preferences.value.notificationsEnabled,
                theme = preferences.value.themePreference,
            )
        }
    }

    fun requestAccountDeletion() {
        executeAction("Hesap silme talebiniz yönetici onayına iletildi.") {
            repository.requestAccountDeletion()
        }
    }

    // --- ACADEMIC ACTIONS ---
    fun addGrade(
        student: StudentRecord,
        subjectName: String,
        gradeType: GradeType,
        score: Double,
        weightPercent: Double,
        weeklyHours: Long,
        note: String,
    ) {
        if (!requireOnlineForMutation()) return
        val actor = userProfile.value?.fullName.orEmpty().ifBlank { "Öğretmen" }
        val settings = appSettings.value
        executeAction("Not kaydedildi ve bildirim gönderildi.") {
            repository.createGrade(
                student = student,
                subjectId = "",
                subjectName = subjectName,
                teacherName = actor,
                gradeType = gradeType,
                score = score,
                weightPercent = weightPercent,
                weeklyHours = weeklyHours,
                termName = settings.activeTerm,
                academicYear = settings.activeAcademicYear,
                note = note,
            )
        }
    }

    fun updateGrade(grade: GradeEntry, newScore: Double, newNote: String) {
        if (!requireOnlineForMutation()) return
        val actor = userProfile.value?.fullName.orEmpty().ifBlank { "Öğretmen" }
        executeAction("Not güncellendi ve işlem kaydı alındı.") {
            repository.updateGradeScore(grade, newScore, newNote, actor)
        }
    }

    fun addAttendance(
        student: StudentRecord,
        dateKey: String,
        status: AttendanceStatus,
        durationDays: Double,
        reason: String,
    ) {
        if (!requireOnlineForMutation()) return
        val actor = userProfile.value?.fullName.orEmpty().ifBlank { "Öğretmen" }
        executeAction("Devamsızlık kaydı eklendi.") {
            repository.createAttendance(student, dateKey, status, durationDays, reason, actor)
        }
    }

    fun addExam(
        title: String,
        subjectName: String,
        schoolClass: SchoolClass,
        examType: ExamType,
        examDate: String,
        classroom: String,
    ) {
        if (!requireOnlineForMutation()) return
        val actor = userProfile.value?.fullName.orEmpty().ifBlank { "Öğretmen" }
        executeAction("Sınav takvime eklendi.") {
            repository.createExam(title, "", subjectName, schoolClass.id, schoolClass.name, examType, examDate, classroom, actor)
        }
    }

    fun addAssignment(
        title: String,
        description: String,
        subjectName: String,
        schoolClass: SchoolClass,
        dueDate: String,
        attachmentLabel: String,
    ) {
        if (!requireOnlineForMutation()) return
        val actor = userProfile.value?.fullName.orEmpty().ifBlank { "Öğretmen" }
        executeAction("Ödev oluşturuldu.") {
            repository.createAssignment(title, description, subjectName, schoolClass.id, schoolClass.name, dueDate, attachmentLabel, actor)
        }
    }

    fun toggleAssignment(assignment: AssignmentItem) {
        if (!requireOnlineForMutation()) return
        executeAction("Ödev durumu güncellendi.") {
            repository.toggleAssignmentComplete(assignment, uid)
        }
    }

    fun publishAnnouncement(
        title: String,
        body: String,
        audienceKey: String,
        audienceLabel: String,
        priority: AnnouncementPriority,
    ) {
        if (!requireOnlineForMutation()) return
        val profile = userProfile.value
        executeAction("Duyuru yayınlandı.") {
            repository.createAnnouncement(
                title = title,
                body = body,
                authorName = profile?.fullName.orEmpty().ifBlank { "Yönetici" },
                authorRole = profile?.role ?: UserRole.SUPER_ADMIN.name,
                audienceKey = audienceKey,
                audienceLabel = audienceLabel,
                priority = priority,
            )
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun submitParentLinkRequest(studentNumber: String) {
        if (!requireOnlineForMutation()) return
        val name = userProfile.value?.fullName.orEmpty().ifBlank { "Veli" }
        executeAction("Veli-öğrenci bağlantı talebi yönetici onayına gönderildi.") {
            repository.requestParentStudentLink(name, studentNumber)
        }
    }

    // --- ADMIN ACTIONS ---
    fun adminChangeUserRole(target: UserProfile, role: UserRole, status: AccountStatus) {
        if (!requireOnlineForMutation()) return
        val actor = userProfile.value?.fullName.orEmpty().ifBlank { "SUPER_ADMIN" }
        executeAction("${target.fullName} hesabı güncellendi.") {
            repository.adminUpdateUserRoleAndStatus(target, role, status, actor)
        }
    }

    fun adminApproveLink(link: ParentStudentLink, student: StudentRecord) {
        if (!requireOnlineForMutation()) return
        val actor = userProfile.value?.fullName.orEmpty().ifBlank { "SUPER_ADMIN" }
        executeAction("Veli-öğrenci bağlantısı onaylandı.") {
            repository.adminApproveParentLink(link, student, actor)
        }
    }

    fun adminAddClass(name: String, gradeLevel: Long, branchName: String, academicYear: String, classroomCode: String) {
        if (!requireOnlineForMutation()) return
        val actor = userProfile.value?.fullName.orEmpty().ifBlank { "SUPER_ADMIN" }
        executeAction("$name sınıfı oluşturuldu.") {
            repository.adminCreateClass(name, gradeLevel, branchName, academicYear, classroomCode, actor)
        }
    }

    fun adminAddSubject(name: String, code: String, weeklyHours: Long, classId: String, className: String, teacherName: String) {
        if (!requireOnlineForMutation()) return
        val actor = userProfile.value?.fullName.orEmpty().ifBlank { "SUPER_ADMIN" }
        executeAction("$name dersi eklendi.") {
            repository.adminCreateSubject(name, code, weeklyHours, classId, className, teacherName, actor)
        }
    }

    fun adminAddStudent(fullName: String, studentNumber: String, schoolClass: SchoolClass) {
        if (!requireOnlineForMutation()) return
        val actor = userProfile.value?.fullName.orEmpty().ifBlank { "SUPER_ADMIN" }
        executeAction("$fullName öğrencisi kaydedildi.") {
            repository.adminCreateStudent("", fullName, studentNumber, schoolClass, actor)
        }
    }

    fun adminSaveSettings(settings: AppSettings) {
        if (!requireOnlineForMutation()) return
        val actor = userProfile.value?.fullName.orEmpty().ifBlank { "SUPER_ADMIN" }
        executeAction("Sistem ve not ağırlığı ayarları kaydedildi.") {
            repository.adminUpdateSettings(settings, actor)
        }
    }

    fun seedDemoSchoolData() {
        if (!requireOnlineForMutation()) return
        val actor = userProfile.value?.fullName.orEmpty().ifBlank { "SUPER_ADMIN" }
        executeAction("Örnek okul verileri başarıyla yüklendi.") {
            DemoSeedHelper.seedRealisticTurkishSchool(repository.db, uid, actor)
        }
    }

    fun clearOfflineCache() {
        viewModelScope.launch {
            repository.clearLocalCache()
            _feedbackMessage.emit("Çevrimdışı önbellek temizlendi.")
        }
    }

    fun emitToast(message: String) {
        viewModelScope.launch { _feedbackMessage.emit(message) }
    }

    private fun requireOnlineForMutation(): Boolean {
        if (!isOnline.value) {
            emitToast("Çevrimdışı modda değişiklik yapılamaz. İnternet bağlantısını kontrol edin.")
            return false
        }
        return true
    }

    private fun executeAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                preferencesRepository.markSynced()
                _feedbackMessage.emit(successMessage)
            }.onFailure { err ->
                _feedbackMessage.emit(toTurkishErrorMessage(err))
            }
        }
    }

    companion object {
        fun create(context: Context, uid: String): EduCoreViewModel {
            return EduCoreViewModel(
                uid = uid,
                repository = EduCoreRepository(context),
                preferencesRepository = PreferencesRepository(context),
                networkMonitor = NetworkMonitor(context),
            )
        }
    }
}
