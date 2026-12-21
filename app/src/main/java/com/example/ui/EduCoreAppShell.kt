package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TimerOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ThemePreference
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.ErrorInlineBanner
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.screens.AdminAcademicTab
import com.example.ui.screens.AdminOverviewTab
import com.example.ui.screens.AdminReportsTab
import com.example.ui.screens.AdminUsersTab
import com.example.ui.screens.AnnouncementsTab
import com.example.ui.screens.AttendanceTab
import com.example.ui.screens.GradesTab
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.StudentParentHomeTab
import com.example.ui.screens.TeacherClassesTab
import com.example.ui.screens.TeacherGradeOpsTab
import com.example.ui.screens.TeacherHomeTab
import com.example.ui.screens.TimetableTab
import com.example.ui.viewmodel.EduCoreViewModel

private data class NavTab(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EduCoreAppShell(
    viewModel: EduCoreViewModel,
    profile: UserProfile,
    isDarkActive: Boolean,
    onSignOut: () -> Unit,
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val grades by viewModel.grades.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()
    val classes by viewModel.classes.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val assignments by viewModel.assignments.collectAsStateWithLifecycle()
    val timetables by viewModel.timetables.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val parentLinks by viewModel.parentLinks.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val selectedChildUid by viewModel.selectedChildUid.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val globalError by viewModel.globalError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.feedbackMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val tabs = remember(profile.roleEnum) {
        when (profile.roleEnum) {
            UserRole.SUPER_ADMIN -> listOf(
                NavTab("admin_overview", "Genel Bakış", Icons.Outlined.Dashboard),
                NavTab("admin_users", "Kullanıcılar", Icons.Outlined.Groups),
                NavTab("admin_academic", "Akademik", Icons.Outlined.School),
                NavTab("admin_reports", "Raporlar", Icons.Outlined.Analytics),
                NavTab("admin_settings", "Ayarlar", Icons.Outlined.Settings),
            )
            UserRole.TEACHER -> listOf(
                NavTab("teacher_home", "Ana Sayfa", Icons.Outlined.Home),
                NavTab("teacher_classes", "Sınıflarım", Icons.Outlined.Class),
                NavTab("teacher_grades", "Not İşlem", Icons.Outlined.Grade),
                NavTab("teacher_announcements", "Duyurular", Icons.Outlined.Campaign),
                NavTab("teacher_profile", "Profil", Icons.Outlined.Person),
            )
            UserRole.STUDENT, UserRole.PARENT -> listOf(
                NavTab("sp_home", "Ana Sayfa", Icons.Outlined.Home),
                NavTab("sp_grades", "Notlar", Icons.Outlined.Grade),
                NavTab("sp_attendance", "Devamsızlık", Icons.Outlined.TimerOff),
                NavTab("sp_timetable", "Program", Icons.Outlined.CalendarMonth),
                NavTab("sp_profile", "Profil", Icons.Outlined.Person),
            )
        }
    }

    var selectedIndex by remember(profile.roleEnum) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, tabs.lastIndex)
    val currentTab = tabs[safeIndex]

    BackHandler(enabled = safeIndex != 0) {
        selectedIndex = 0
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "EduCore Ultra",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                val next = if (isDarkActive) ThemePreference.LIGHT else ThemePreference.DARK
                                viewModel.setThemePreference(next)
                            },
                            modifier = Modifier.testTag("toggle_theme_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkActive) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = if (isDarkActive) "Açık temaya geç" else "Koyu temaya geç"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = idx == safeIndex,
                                onClick = { selectedIndex = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.id}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = idx == safeIndex,
                                onClick = { selectedIndex = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_tab_${tab.id}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    OfflineStatusBanner(visible = !isOnline)
                    ErrorInlineBanner(message = globalError, onDismiss = { viewModel.clearGlobalError() })

                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab.id) {
                            // STUDENT & PARENT
                            "sp_home" -> StudentParentHomeTab(
                                profile = profile,
                                students = students,
                                selectedChildUid = selectedChildUid,
                                grades = grades,
                                attendance = attendance,
                                exams = exams,
                                assignments = assignments,
                                timetables = timetables,
                                announcements = announcements,
                                notifications = notifications,
                                onSelectChild = viewModel::selectChild,
                                onToggleAssignment = viewModel::toggleAssignment,
                                onRequestParentLink = viewModel::submitParentLinkRequest,
                                onMarkNotificationRead = viewModel::markNotificationRead,
                            )
                            "sp_grades" -> GradesTab(
                                profile = profile,
                                grades = grades,
                                attendance = attendance,
                                settings = appSettings,
                                onMessage = viewModel::emitToast,
                            )
                            "sp_attendance" -> AttendanceTab(
                                attendance = attendance,
                                settings = appSettings,
                            )
                            "sp_timetable" -> TimetableTab(timetables = timetables)

                            // TEACHER
                            "teacher_home" -> TeacherHomeTab(
                                profile = profile,
                                classes = classes,
                                students = students,
                                grades = grades,
                                onQuickAddGrade = viewModel::addGrade,
                                onQuickAddAttendance = viewModel::addAttendance,
                                onQuickAddExam = viewModel::addExam,
                                onQuickAddAssignment = viewModel::addAssignment,
                            )
                            "teacher_classes" -> TeacherClassesTab(
                                classes = classes,
                                students = students,
                            )
                            "teacher_grades" -> TeacherGradeOpsTab(
                                students = students,
                                grades = grades,
                                onAddGrade = viewModel::addGrade,
                                onUpdateGrade = viewModel::updateGrade,
                            )
                            "teacher_announcements" -> AnnouncementsTab(
                                announcements = announcements,
                                notifications = notifications,
                                canPublish = true,
                                onPublish = viewModel::publishAnnouncement,
                                onMarkRead = viewModel::markNotificationRead,
                            )

                            // SUPER_ADMIN
                            "admin_overview" -> AdminOverviewTab(
                                profile = profile,
                                users = allUsers,
                                students = students,
                                classes = classes,
                                subjects = subjects,
                                attendance = attendance,
                                auditLogs = auditLogs,
                                isBusy = isBusy,
                                onSeedDemo = viewModel::seedDemoSchoolData,
                            )
                            "admin_users" -> AdminUsersTab(
                                users = allUsers,
                                students = students,
                                classes = classes,
                                parentLinks = parentLinks,
                                onUpdateRole = viewModel::adminChangeUserRole,
                                onApproveLink = viewModel::adminApproveLink,
                                onAddStudent = viewModel::adminAddStudent,
                            )
                            "admin_academic" -> AdminAcademicTab(
                                classes = classes,
                                subjects = subjects,
                                onAddClass = viewModel::adminAddClass,
                                onAddSubject = viewModel::adminAddSubject,
                            )
                            "admin_reports" -> AdminReportsTab(
                                grades = grades,
                                attendance = attendance,
                                classes = classes,
                                auditLogs = auditLogs,
                                onMessage = viewModel::emitToast,
                            )

                            // PROFILE / SETTINGS (SHARED)
                            else -> ProfileSettingsScreen(
                                profile = profile,
                                preferences = preferences,
                                settings = appSettings,
                                onUpdateProfile = viewModel::updateProfile,
                                onThemeChange = viewModel::setThemePreference,
                                onNotificationsToggle = viewModel::setNotificationsEnabled,
                                onSaveAdminSettings = viewModel::adminSaveSettings,
                                onSeedDemo = viewModel::seedDemoSchoolData,
                                onClearCache = viewModel::clearOfflineCache,
                                onRequestDeleteAccount = viewModel::requestAccountDeletion,
                                onSignOut = onSignOut,
                            )
                        }
                    }
                }
            }
        }
    }
}
