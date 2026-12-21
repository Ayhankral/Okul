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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TimerOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementPriority
import com.example.data.model.AppSettings
import com.example.data.model.AttendanceStatus
import com.example.data.model.ExamType
import com.example.data.model.GradeEntry
import com.example.data.model.GradeType
import com.example.data.model.NotificationItem
import com.example.data.model.SchoolClass
import com.example.data.model.StudentRecord
import com.example.data.model.UserProfile
import com.example.data.util.GradeCalculator
import com.example.ui.components.BarMetricChart
import com.example.ui.components.ChartBarDatum
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.WelcomeHeroCard
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun TeacherHomeTab(
    profile: UserProfile,
    classes: List<SchoolClass>,
    students: List<StudentRecord>,
    grades: List<GradeEntry>,
    onQuickAddGrade: (StudentRecord, String, GradeType, Double, Double, Long, String) -> Unit,
    onQuickAddAttendance: (StudentRecord, String, AttendanceStatus, Double, String) -> Unit,
    onQuickAddExam: (String, String, SchoolClass, ExamType, String, String) -> Unit,
    onQuickAddAssignment: (String, String, String, SchoolClass, String, String) -> Unit,
) {
    var showGradeDialog by remember { mutableStateOf(false) }
    var showAttDialog by remember { mutableStateOf(false) }
    var showExamDialog by remember { mutableStateOf(false) }
    var showHwDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WelcomeHeroCard(
                firstName = profile.firstName,
                subtitle = "Bugünkü sınıf, not ve yoklama işlemleriniz hazır.",
                badgeLabel = "Öğretmen Paneli"
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard("Sınıf", classes.size.toString(), Icons.Outlined.Class, NavyDeep, Modifier.weight(1f))
                KpiStatCard("Öğrenci", students.size.toString(), Icons.Outlined.Groups, SkyPrimary, Modifier.weight(1f))
                KpiStatCard("Not Kaydı", grades.size.toString(), Icons.Outlined.Grade, SuccessEmerald, Modifier.weight(1f))
            }
        }
        item { SectionHeader(title = "Hızlı Öğretmen İşlemleri") }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { showGradeDialog = true },
                    modifier = Modifier.weight(1f).testTag("teacher_add_grade_btn")
                ) {
                    Icon(Icons.Outlined.Grade, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Not Gir")
                }
                OutlinedButton(
                    onClick = { showAttDialog = true },
                    modifier = Modifier.weight(1f).testTag("teacher_add_att_btn")
                ) {
                    Icon(Icons.Outlined.TimerOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Yoklama")
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showExamDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.EventNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sınav Ekle")
                }
                OutlinedButton(onClick = { showHwDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Assignment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ödev Ver")
                }
            }
        }
        if (classes.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Sınıf Başarı Özeti", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(10.dp))
                        BarMetricChart(classes.take(6).map { ChartBarDatum(it.name, it.averageScore) })
                    }
                }
            }
        }
    }

    if (showGradeDialog) {
        AddGradeDialog(
            students = students,
            onDismiss = { showGradeDialog = false },
            onSave = { stu, subj, type, score, weight, hours, note ->
                onQuickAddGrade(stu, subj, type, score, weight, hours, note)
                showGradeDialog = false
            }
        )
    }
    if (showAttDialog) {
        AddAttendanceDialog(
            students = students,
            onDismiss = { showAttDialog = false },
            onSave = { stu, date, status, days, reason ->
                onQuickAddAttendance(stu, date, status, days, reason)
                showAttDialog = false
            }
        )
    }
    if (showExamDialog) {
        AddExamDialog(
            classes = classes,
            onDismiss = { showExamDialog = false },
            onSave = { title, subj, cls, type, date, room ->
                onQuickAddExam(title, subj, cls, type, date, room)
                showExamDialog = false
            }
        )
    }
    if (showHwDialog) {
        AddAssignmentDialog(
            classes = classes,
            onDismiss = { showHwDialog = false },
            onSave = { title, desc, subj, cls, due, att ->
                onQuickAddAssignment(title, desc, subj, cls, due, att)
                showHwDialog = false
            }
        )
    }
}

@Composable
fun TeacherClassesTab(
    classes: List<SchoolClass>,
    students: List<StudentRecord>,
) {
    var search by remember { mutableStateOf("") }
    var selectedClassId by remember { mutableStateOf<String?>(null) }
    val filteredStudents = remember(students, search, selectedClassId) {
        students.filter { stu ->
            val mClass = selectedClassId == null || stu.classId == selectedClassId
            val mSearch = search.isBlank() ||
                stu.fullName.contains(search, ignoreCase = true) ||
                stu.studentNumber.contains(search, ignoreCase = true)
            mClass && mSearch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Sınıflarım ve Öğrenciler", style = MaterialTheme.typography.headlineMedium) }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Öğrenci adı veya numarası ara") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("teacher_student_search")
            )
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedClassId == null, onClick = { selectedClassId = null }, label = { Text("Tümü") })
                classes.forEach { cls ->
                    FilterChip(
                        selected = selectedClassId == cls.id,
                        onClick = { selectedClassId = if (selectedClassId == cls.id) null else cls.id },
                        label = { Text(cls.name) }
                    )
                }
            }
        }
        if (filteredStudents.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Atanmış Öğrenci Bulunamadı",
                    description = "Yönetici sizi sınıf ve derslere atadığında öğrenciler burada listelenir."
                )
            }
        } else {
            items(filteredStudents, key = { it.id.ifBlank { it.studentNumber } }) { stu ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stu.fullName, style = MaterialTheme.typography.titleMedium)
                            Text("${stu.className} • No: ${stu.studentNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill("Ort: ${String.format(Locale.US, "%.1f", stu.termAverage)}", SkyPrimary)
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherGradeOpsTab(
    students: List<StudentRecord>,
    grades: List<GradeEntry>,
    onAddGrade: (StudentRecord, String, GradeType, Double, Double, Long, String) -> Unit,
    onUpdateGrade: (GradeEntry, Double, String) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    var editingGrade by remember { mutableStateOf<GradeEntry?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Not İşlemleri", style = MaterialTheme.typography.headlineMedium)
                Button(onClick = { showAdd = true }, modifier = Modifier.testTag("grade_ops_add_button")) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Not Ekle")
                }
            }
        }
        if (grades.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Not Kaydı Yok",
                    description = "Yetkili olduğunuz sınıflara yeni not eklemek için yukarıdaki butonu kullanın."
                )
            }
        } else {
            items(grades, key = { it.id.ifBlank { "${it.studentUid}_${it.subjectName}_${it.gradeType}" } }) { g ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${g.studentName} • ${g.subjectName}", style = MaterialTheme.typography.titleSmall)
                            Text("${g.gradeTypeEnum.labelTr} • %${g.weightPercent.toInt()} • ${g.className}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(String.format(Locale.US, "%.0f", g.score), style = MaterialTheme.typography.titleLarge, color = SkyPrimary)
                        IconButton(onClick = { editingGrade = g }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Notu düzenle")
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddGradeDialog(
            students = students,
            onDismiss = { showAdd = false },
            onSave = { stu, subj, type, score, weight, hours, note ->
                onAddGrade(stu, subj, type, score, weight, hours, note)
                showAdd = false
            }
        )
    }
    editingGrade?.let { target ->
        var scoreStr by remember { mutableStateOf(target.score.toInt().toString()) }
        var noteStr by remember { mutableStateOf(target.note) }
        AlertDialog(
            onDismissRequest = { editingGrade = null },
            title = { Text("Notu Güncelle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${target.studentName} — ${target.subjectName}", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(value = scoreStr, onValueChange = { scoreStr = it }, label = { Text("Yeni Puan (0-100)") }, singleLine = true)
                    OutlinedTextField(value = noteStr, onValueChange = { noteStr = it }, label = { Text("Açıklama") }, singleLine = true)
                    Text("Not: Her değişiklik işlem geçmişine (audit log) kaydedilir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = scoreStr.toDoubleOrNull()
                    if (v != null && v in 0.0..100.0) {
                        onUpdateGrade(target, v, noteStr)
                        editingGrade = null
                    }
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { editingGrade = null }) { Text("İptal") } }
        )
    }
}

@Composable
fun AnnouncementsTab(
    announcements: List<Announcement>,
    notifications: List<NotificationItem>,
    canPublish: Boolean,
    onPublish: (String, String, String, String, AnnouncementPriority) -> Unit,
    onMarkRead: (String) -> Unit,
) {
    var showCreate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Duyurular ve Bildirimler", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                if (canPublish) {
                    Button(onClick = { showCreate = true }, modifier = Modifier.testTag("publish_announcement_button")) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Yayınla")
                    }
                }
            }
        }
        if (announcements.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Henüz Duyuru Yok",
                    description = "Yeni okul ve sınıf duyuruları yayınlandığında burada görüntülenecektir."
                )
            }
        } else {
            items(announcements, key = { it.id.ifBlank { it.title } }) { ann ->
                val badgeColor = when (ann.priorityEnum) {
                    AnnouncementPriority.URGENT -> ErrorCrimson
                    AnnouncementPriority.IMPORTANT -> WarningAmber
                    AnnouncementPriority.NORMAL -> SkyPrimary
                }
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Campaign, contentDescription = null, tint = badgeColor, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(ann.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusPill(ann.priorityEnum.labelTr, badgeColor)
                        }
                        Text(ann.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${ann.authorName} • Hedef: ${ann.audienceLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (notifications.isNotEmpty()) {
            item { SectionHeader(title = "Bildirim Geçmişi") }
            items(notifications, key = { it.id.ifBlank { "${it.title}_${it.body}" } }) { n ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (n.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth().clickable { onMarkRead(n.id) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var selectedAudience by remember { mutableStateOf("ALL" to "Tüm Kullanıcılar") }
        var priority by remember { mutableStateOf(AnnouncementPriority.NORMAL) }
        val audiences = listOf(
            "ALL" to "Tüm Kullanıcılar",
            "STUDENTS" to "Öğrenciler",
            "PARENTS" to "Veliler",
            "TEACHERS" to "Öğretmenler"
        )

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Yeni Duyuru Yayınla") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Başlık") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Duyuru metni") }, minLines = 3)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        audiences.forEach { aud ->
                            FilterChip(
                                selected = selectedAudience.first == aud.first,
                                onClick = { selectedAudience = aud },
                                label = { Text(aud.second) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnnouncementPriority.entries.forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(p.labelTr) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.trim().length >= 2 && body.trim().length >= 2) {
                        onPublish(title, body, selectedAudience.first, selectedAudience.second, priority)
                        showCreate = false
                    }
                }) { Text("Yayınla") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("İptal") } }
        )
    }
}

@Composable
private fun AddGradeDialog(
    students: List<StudentRecord>,
    onDismiss: () -> Unit,
    onSave: (StudentRecord, String, GradeType, Double, Double, Long, String) -> Unit,
) {
    var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
    var subject by remember { mutableStateOf("Matematik") }
    var score by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("50") }
    var hours by remember { mutableStateOf("4") }
    var note by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(GradeType.WRITTEN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Not Girişi") },
        text = {
            if (students.isEmpty()) {
                Text("Önce sisteme en az bir öğrenci kaydı eklenmelidir.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        students.forEach { s ->
                            FilterChip(
                                selected = selectedStudent?.id == s.id,
                                onClick = { selectedStudent = s },
                                label = { Text(s.fullName) }
                            )
                        }
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Ders") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GradeType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.labelTr) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = score, onValueChange = { score = it }, label = { Text("Puan") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Ağırlık %") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Not / Açıklama") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedStudent != null,
                onClick = {
                    val stu = selectedStudent ?: return@Button
                    val s = score.toDoubleOrNull() ?: return@Button
                    val w = weight.toDoubleOrNull() ?: 50.0
                    val h = hours.toLongOrNull() ?: 4L
                    if (s in 0.0..100.0 && subject.isNotBlank()) {
                        onSave(stu, subject, type, s, w, h, note)
                    }
                }
            ) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
private fun AddAttendanceDialog(
    students: List<StudentRecord>,
    onDismiss: () -> Unit,
    onSave: (StudentRecord, String, AttendanceStatus, Double, String) -> Unit,
) {
    var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
    var dateKey by remember { mutableStateOf("2026-12-21") }
    var status by remember { mutableStateOf(AttendanceStatus.UNEXCUSED) }
    var days by remember { mutableStateOf("1.0") }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Devamsızlık Kaydı") },
        text = {
            if (students.isEmpty()) {
                Text("Önce sisteme öğrenci kaydı eklenmelidir.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        students.forEach { s ->
                            FilterChip(selected = selectedStudent?.id == s.id, onClick = { selectedStudent = s }, label = { Text(s.fullName) })
                        }
                    }
                    OutlinedTextField(value = dateKey, onValueChange = { dateKey = it }, label = { Text("Tarih (YYYY-AA-GG)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AttendanceStatus.entries.forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.labelTr) })
                        }
                    }
                    OutlinedTextField(value = days, onValueChange = { days = it }, label = { Text("Süre (Gün)") }, singleLine = true)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Açıklama") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedStudent != null,
                onClick = {
                    val stu = selectedStudent ?: return@Button
                    val d = days.toDoubleOrNull() ?: 1.0
                    if (dateKey.length >= 8 && d in 0.5..5.0) {
                        onSave(stu, dateKey, status, d, reason)
                    }
                }
            ) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
private fun AddExamDialog(
    classes: List<SchoolClass>,
    onDismiss: () -> Unit,
    onSave: (String, String, SchoolClass, ExamType, String, String) -> Unit,
) {
    var selectedClass by remember { mutableStateOf(classes.firstOrNull()) }
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Matematik") }
    var date by remember { mutableStateOf("2026-12-28") }
    var room by remember { mutableStateOf("D-201") }
    var type by remember { mutableStateOf(ExamType.WRITTEN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Sınav Planla") },
        text = {
            if (classes.isEmpty()) {
                Text("Önce en az bir sınıf tanımlanmalıdır.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.forEach { c ->
                            FilterChip(selected = selectedClass?.id == c.id, onClick = { selectedClass = c }, label = { Text(c.name) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Sınav Başlığı") }, singleLine = true)
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Ders") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Tarih (YYYY-AA-GG)") }, singleLine = true)
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Derslik") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(enabled = selectedClass != null && title.isNotBlank(), onClick = {
                selectedClass?.let { onSave(title, subject, it, type, date, room) }
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
private fun AddAssignmentDialog(
    classes: List<SchoolClass>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, SchoolClass, String, String) -> Unit,
) {
    var selectedClass by remember { mutableStateOf(classes.firstOrNull()) }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Matematik") }
    var due by remember { mutableStateOf("2026-12-30") }
    var attachment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Ödev Oluştur") },
        text = {
            if (classes.isEmpty()) {
                Text("Önce en az bir sınıf tanımlanmalıdır.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.forEach { c ->
                            FilterChip(selected = selectedClass?.id == c.id, onClick = { selectedClass = c }, label = { Text(c.name) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Başlık") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Açıklama") }, minLines = 2)
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Ders") }, singleLine = true)
                    OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Son Teslim (YYYY-AA-GG)") }, singleLine = true)
                    OutlinedTextField(value = attachment, onValueChange = { attachment = it }, label = { Text("Dosya / Ek Etiketi (opsiyonel)") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(enabled = selectedClass != null && title.isNotBlank() && desc.isNotBlank(), onClick = {
                selectedClass?.let { onSave(title, desc, subject, it, due, attachment) }
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}
