package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material.icons.outlined.TimerOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.AppSettings
import com.example.data.model.AssignmentItem
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.ExamItem
import com.example.data.model.GradeEntry
import com.example.data.model.GradeType
import com.example.data.model.NotificationItem
import com.example.data.model.StudentRecord
import com.example.data.model.TimetableEntry
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.util.GradeCalculator
import com.example.data.util.ReportExporter
import com.example.ui.components.AttendanceDonutChart
import com.example.ui.components.AverageGaugeRing
import com.example.ui.components.BarMetricChart
import com.example.ui.components.ChartBarDatum
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.WelcomeHeroCard
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.InfoAzure
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import java.util.Calendar
import java.util.Locale

@Composable
fun StudentParentHomeTab(
    profile: UserProfile,
    students: List<StudentRecord>,
    selectedChildUid: String?,
    grades: List<GradeEntry>,
    attendance: List<AttendanceRecord>,
    exams: List<ExamItem>,
    assignments: List<AssignmentItem>,
    timetables: List<TimetableEntry>,
    announcements: List<Announcement>,
    notifications: List<NotificationItem>,
    onSelectChild: (String) -> Unit,
    onToggleAssignment: (AssignmentItem) -> Unit,
    onRequestParentLink: (String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
) {
    val isParent = profile.roleEnum == UserRole.PARENT
    val activeChild = if (isParent) {
        students.firstOrNull { it.userId == selectedChildUid } ?: students.firstOrNull()
    } else {
        students.firstOrNull()
    }

    val filteredGrades = if (isParent && activeChild != null) {
        grades.filter { it.studentUid == activeChild.userId }
    } else grades

    val filteredAttendance = if (isParent && activeChild != null) {
        attendance.filter { it.studentUid == activeChild.userId }
    } else attendance

    val termAverage = GradeCalculator.computeWeightedTermAverage(filteredGrades)
    val attSummary = GradeCalculator.computeAttendanceSummary(filteredAttendance)
    val todayDay = remember {
        val cal = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        when (cal) {
            Calendar.MONDAY -> 1L
            Calendar.TUESDAY -> 2L
            Calendar.WEDNESDAY -> 3L
            Calendar.THURSDAY -> 4L
            Calendar.FRIDAY -> 5L
            else -> 1L
        }
    }
    val todayLessons = timetables.filter { it.dayOfWeek == todayDay }.sortedBy { it.period }
    val unreadCount = notifications.count { !it.read }

    var showLinkDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WelcomeHeroCard(
                firstName = profile.firstName,
                subtitle = if (isParent) {
                    activeChild?.let { "${it.fullName} • ${it.className} (#${it.studentNumber})" }
                        ?: "Öğrencinizi bağlamak için doğrulama talebi gönderin."
                } else {
                    "Bugünkü okul durumuna hoş geldin."
                },
                badgeLabel = profile.roleEnum.labelTr,
                trailing = {
                    AverageGaugeRing(average = termAverage, label = "Ortalama")
                }
            )
        }

        if (isParent) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    students.forEach { stu ->
                        FilterChip(
                            selected = stu.userId == activeChild?.userId,
                            onClick = { onSelectChild(stu.userId) },
                            label = { Text("${stu.fullName} (${stu.className})") }
                        )
                    }
                    OutlinedButton(
                        onClick = { showLinkDialog = true },
                        modifier = Modifier.testTag("parent_link_student_button")
                    ) {
                        Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Öğrenci Bağla")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiStatCard(
                    title = "Not Sayısı",
                    value = filteredGrades.size.toString(),
                    icon = Icons.Outlined.Grade,
                    accentColor = SkyPrimary,
                    modifier = Modifier.weight(1f)
                )
                KpiStatCard(
                    title = "Devamsızlık",
                    value = "${attSummary.totalDays} gün",
                    icon = Icons.Outlined.TimerOff,
                    accentColor = if (attSummary.unexcusedDays >= 5) ErrorCrimson else WarningAmber,
                    modifier = Modifier.weight(1f)
                )
                KpiStatCard(
                    title = "Bildirim",
                    value = unreadCount.toString(),
                    icon = Icons.Outlined.Notifications,
                    accentColor = SuccessEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (isParent && students.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Henüz Bağlı Öğrenci Yok",
                    description = "Öğrencinin notlarını ve devamsızlık durumunu görüntülemek için öğrenci numarasıyla güvenli bağlantı talebi gönderin.",
                    actionText = "Bağlantı Talebi Oluştur",
                    onAction = { showLinkDialog = true }
                )
            }
        }

        if (notifications.any { !it.read }) {
            item { SectionHeader(title = "Okunmamış Bildirimler") }
            items(notifications.filter { !it.read }.take(3), key = { it.id.ifBlank { it.title } }) { n ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().clickable { onMarkNotificationRead(n.id) }
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Notifications, contentDescription = null, tint = SkyPrimary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                            Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(n.categoryEnum.labelTr, SkyPrimary)
                    }
                }
            }
        }

        item { SectionHeader(title = "Bugünkü Ders Programı") }
        if (todayLessons.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        "Bugün için kayıtlı ders programı bulunmuyor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(todayLessons.take(4), key = { it.id.ifBlank { "${it.dayOfWeek}_${it.period}" } }) { lesson ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(12.dp), color = SkyPrimary.copy(alpha = 0.14f)) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(lesson.startTime, style = MaterialTheme.typography.labelLarge, color = SkyPrimary)
                                Text(lesson.endTime, style = MaterialTheme.typography.labelSmall, color = SkyPrimary)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lesson.subjectName, style = MaterialTheme.typography.titleSmall)
                            Text("${lesson.teacherName} • ${lesson.classroom}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill("${lesson.period}. Ders", NavyDeep)
                    }
                }
            }
        }

        item { SectionHeader(title = "Yaklaşan Sınavlar") }
        if (exams.isEmpty()) {
            item {
                Text(
                    "Yaklaşan sınav kaydı bulunmuyor.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        } else {
            items(exams.take(3), key = { it.id.ifBlank { it.title } }) { exam ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.EventNote, contentDescription = null, tint = SkyPrimary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exam.title, style = MaterialTheme.typography.titleSmall)
                            Text("${exam.subjectName} • ${exam.classroom.ifBlank { exam.className }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(exam.examDate, WarningAmber)
                    }
                }
            }
        }

        item { SectionHeader(title = "Ödev Takibi") }
        if (assignments.isEmpty()) {
            item {
                Text(
                    "Aktif ödev bulunmuyor.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(assignments.take(4), key = { it.id.ifBlank { it.title } }) { hw ->
                val done = hw.completedByUids.contains(profile.userId)
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (!isParent) onToggleAssignment(hw) },
                            modifier = Modifier.testTag("toggle_assignment_${hw.id}")
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (done) "Tamamlandı" else "Tamamlanmadı",
                                tint = if (done) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hw.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${hw.subjectName} • Son teslim: ${hw.dueDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(if (done) "Tamamlandı" else "Bekliyor", if (done) SuccessEmerald else InfoAzure)
                    }
                }
            }
        }

        if (announcements.isNotEmpty()) {
            item { SectionHeader(title = "Son Duyurular") }
            items(announcements.take(3), key = { it.id.ifBlank { it.title } }) { ann ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Campaign, contentDescription = null, tint = SkyPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(ann.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusPill(ann.priorityEnum.labelTr, SkyPrimary)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    if (showLinkDialog) {
        var studentNo by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            title = { Text("Öğrenci Bağlantı Talebi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Güvenlik gereği bağlantı talebiniz okul yöneticisi tarafından doğrulandıktan sonra aktif edilir.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = studentNo,
                        onValueChange = { studentNo = it },
                        label = { Text("Öğrenci Numarası") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("parent_link_number_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (studentNo.isNotBlank()) {
                            onRequestParentLink(studentNo)
                            showLinkDialog = false
                        }
                    }
                ) { Text("Talep Gönder") }
            },
            dismissButton = { TextButton(onClick = { showLinkDialog = false }) { Text("İptal") } }
        )
    }
}

@Composable
fun GradesTab(
    profile: UserProfile,
    grades: List<GradeEntry>,
    attendance: List<AttendanceRecord>,
    settings: AppSettings,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<GradeType?>(null) }

    val filtered = remember(grades, searchQuery, selectedType) {
        grades.filter { g ->
            val matchesQuery = searchQuery.isBlank() ||
                g.subjectName.contains(searchQuery, ignoreCase = true) ||
                g.note.contains(searchQuery, ignoreCase = true)
            val matchesType = selectedType == null || g.gradeTypeEnum == selectedType
            matchesQuery && matchesType
        }
    }
    val subjectAverages = remember(grades) { GradeCalculator.computeSubjectAverages(grades) }
    val termAvg = remember(grades) { GradeCalculator.computeWeightedTermAverage(grades) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Notlarım", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${settings.activeAcademicYear} • ${settings.activeTerm} • Ağırlıklı Ort: ${String.format(Locale.US, "%.2f", termAvg)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(
                        onClick = {
                            ReportExporter.exportGradesPdf(
                                context = context,
                                title = "Öğrenci Not Raporu",
                                subtitle = "${profile.fullName} (${settings.activeTerm})",
                                grades = grades,
                                attendance = attendance
                            ).onSuccess { file ->
                                ReportExporter.shareFile(context, file, "application/pdf", "Not Raporunu Paylaş")
                                onMessage("PDF raporu oluşturuldu.")
                            }.onFailure { onMessage("PDF oluşturulamadı: ${it.localizedMessage}") }
                        },
                        modifier = Modifier.testTag("export_grades_pdf_button")
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = "PDF dışa aktar", tint = NavyDeep)
                    }
                    IconButton(
                        onClick = {
                            ReportExporter.exportGradesCsv(context, grades)
                                .onSuccess { file ->
                                    ReportExporter.shareFile(context, file, "text/csv", "CSV Dosyasını Paylaş")
                                    onMessage("CSV dosyası oluşturuldu.")
                                }.onFailure { onMessage("CSV oluşturulamadı: ${it.localizedMessage}") }
                        },
                        modifier = Modifier.testTag("export_grades_csv_button")
                    ) {
                        Icon(Icons.Outlined.TableView, contentDescription = "CSV dışa aktar", tint = SkyPrimary)
                    }
                }
            }
        }

        if (subjectAverages.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Ders Başarı Grafiği", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(10.dp))
                        BarMetricChart(
                            data = subjectAverages.take(6).map {
                                ChartBarDatum(label = it.subjectName, value = it.weightedAverage)
                            }
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Ders veya açıklama ara") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("grades_search_input")
            )
        }

        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedType == null, onClick = { selectedType = null }, label = { Text("Tümü") })
                GradeType.entries.forEach { t ->
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = if (selectedType == t) null else t },
                        label = { Text(t.labelTr) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Kayıtlı Not Bulunamadı",
                    description = "Öğretmeniniz not girişi yaptığında veya filtreyi temizlediğinizde notlarınız burada listelenir."
                )
            }
        } else {
            items(filtered, key = { it.id.ifBlank { "${it.subjectName}_${it.gradeType}_${it.score}" } }) { grade ->
                val color = if (grade.score >= 85) SuccessEmerald else if (grade.score >= 60) SkyPrimary else ErrorCrimson
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(grade.subjectName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${grade.gradeTypeEnum.labelTr} • ${grade.weeklyHours} saat • Ağırlık %${grade.weightPercent.toInt()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (grade.note.isNotBlank()) {
                                Text(grade.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(shape = RoundedCornerShape(14.dp), color = color.copy(alpha = 0.14f)) {
                            Text(
                                text = String.format(Locale.US, "%.0f", grade.score),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = color,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
        item {
            Text(
                "Not: Ağırlıklı ortalama okul ayarlarındaki katsayılara göre hesaplanır; resmî mevzuat hesabı garantisi taşımaz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AttendanceTab(
    attendance: List<AttendanceRecord>,
    settings: AppSettings,
) {
    val summary = remember(attendance) { GradeCalculator.computeAttendanceSummary(attendance) }
    val limit = settings.absenceWarningLimit.coerceAtLeast(1.0)
    val progress = (summary.totalDays / limit).toFloat().coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Devamsızlık Durumu", style = MaterialTheme.typography.headlineMedium)
        }
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AttendanceDonutChart(
                        excused = summary.excusedDays,
                        unexcused = summary.unexcusedDays,
                        late = summary.lateCount
                    )
                    Text(
                        text = "Uyarı Sınırı: ${summary.totalDays} / $limit gün",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (progress >= 0.8f) ErrorCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = if (progress >= 0.8f) ErrorCrimson else SkyPrimary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }

        if (attendance.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Devamsızlık Kaydı Yok",
                    description = "Harika! Henüz kayıtlı bir devamsızlık bilginiz bulunmuyor."
                )
            }
        } else {
            items(attendance.sortedByDescending { it.dateKey }, key = { it.id.ifBlank { "${it.dateKey}_${it.status}" } }) { rec ->
                val pillColor = when (rec.statusEnum) {
                    AttendanceStatus.EXCUSED -> WarningAmber
                    AttendanceStatus.UNEXCUSED -> ErrorCrimson
                    AttendanceStatus.LATE -> InfoAzure
                }
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.dateKey, style = MaterialTheme.typography.titleSmall)
                            Text(
                                rec.reason.ifBlank { "${rec.studentName} devamsızlık kaydı" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            StatusPill(rec.statusEnum.labelTr, pillColor)
                            Spacer(Modifier.height(4.dp))
                            Text("${rec.durationDays} gün", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimetableTab(timetables: List<TimetableEntry>) {
    val days = listOf(1 to "Pzt", 2 to "Sal", 3 to "Çar", 4 to "Per", 5 to "Cum")
    var selectedDay by remember { mutableIntStateOf(1) }
    val daySlots = remember(timetables, selectedDay) {
        timetables.filter { it.dayOfWeek.toInt() == selectedDay }.sortedBy { it.period }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Haftalık Ders Programı", style = MaterialTheme.typography.headlineMedium)
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                days.forEach { (num, label) ->
                    FilterChip(
                        selected = selectedDay == num,
                        onClick = { selectedDay = num },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f).testTag("timetable_day_$num")
                    )
                }
            }
        }

        if (daySlots.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Ders Programı Bulunamadı",
                    description = "Seçilen gün için henüz ders saati tanımlanmamış."
                )
            }
        } else {
            items(daySlots, key = { it.id.ifBlank { "${it.dayOfWeek}_${it.period}_${it.subjectName}" } }) { slot ->
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(slot.startTime, style = MaterialTheme.typography.labelLarge, color = NavyDeep)
                                Text(slot.endTime, style = MaterialTheme.typography.labelSmall, color = NavyDeep)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(slot.subjectName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${slot.teacherName} • Derslik ${slot.classroom} • ${slot.className}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (slot.changedNotice.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                StatusPill("Değişiklik: ${slot.changedNotice}", WarningAmber)
                            }
                        }
                    }
                }
            }
        }
    }
}
