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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PictureAsPdf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountStatus
import com.example.data.model.AttendanceRecord
import com.example.data.model.AuditLog
import com.example.data.model.GradeEntry
import com.example.data.model.LinkStatus
import com.example.data.model.ParentStudentLink
import com.example.data.model.SchoolClass
import com.example.data.model.StudentRecord
import com.example.data.model.SubjectItem
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.util.GradeCalculator
import com.example.data.util.ReportExporter
import com.example.ui.components.AttendanceDonutChart
import com.example.ui.components.BarMetricChart
import com.example.ui.components.ChartBarDatum
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.WelcomeHeroCard
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun AdminOverviewTab(
    profile: UserProfile,
    users: List<UserProfile>,
    students: List<StudentRecord>,
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    attendance: List<AttendanceRecord>,
    auditLogs: List<AuditLog>,
    isBusy: Boolean,
    onSeedDemo: () -> Unit,
) {
    val teacherCount = users.count { it.roleEnum == UserRole.TEACHER }
    val parentCount = users.count { it.roleEnum == UserRole.PARENT }
    val pendingCount = users.count { it.statusEnum == AccountStatus.PENDING_APPROVAL }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WelcomeHeroCard(
                firstName = profile.firstName.ifBlank { "Yönetici" },
                subtitle = if (pendingCount > 0) "$pendingCount hesap onayınızı bekliyor." else "Sistem tüm modüllerle aktif çalışıyor.",
                badgeLabel = "SUPER_ADMIN • seçim698"
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard("Öğrenci", students.size.toString(), Icons.Outlined.Groups, SkyPrimary, Modifier.weight(1f))
                KpiStatCard("Öğretmen", teacherCount.toString(), Icons.Outlined.Person, NavyDeep, Modifier.weight(1f))
                KpiStatCard("Veli", parentCount.toString(), Icons.Outlined.FamilyRestroom, SuccessEmerald, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard("Sınıf", classes.size.toString(), Icons.Outlined.Class, NavyDeep, Modifier.weight(1f))
                KpiStatCard("Ders", subjects.size.toString(), Icons.Outlined.Book, SkyPrimary, Modifier.weight(1f))
                KpiStatCard("Devamsızlık", attendance.size.toString(), Icons.Outlined.TimerOff, WarningAmber, Modifier.weight(1f))
            }
        }

        if (classes.isEmpty() && students.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Veritabanı Şu An Boş",
                    description = "Gerçek okul kayıtlarınızı ekleyebilir veya tüm grafikleri ve modülleri hemen incelemek için örnek Türkçe okul verilerini yükleyebilirsiniz.",
                    actionText = if (isBusy) "Yükleniyor..." else "Örnek Okul Verisi Yükle",
                    onAction = onSeedDemo
                )
            }
        } else {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Sınıf Bazında Başarı Karşılaştırması", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(10.dp))
                        BarMetricChart(classes.take(6).map { ChartBarDatum(it.name, it.averageScore) })
                    }
                }
            }
        }

        item { SectionHeader(title = "Son İşlem Geçmişi (Audit Log)") }
        if (auditLogs.isEmpty()) {
            item {
                Text("Henüz işlem kaydı oluşmadı.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(auditLogs.take(5), key = { it.id.ifBlank { "${it.action}_${it.entityId}" } }) { log ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.History, contentDescription = null, tint = SkyPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                            Text("${log.actorName} • ${log.action}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminUsersTab(
    users: List<UserProfile>,
    students: List<StudentRecord>,
    classes: List<SchoolClass>,
    parentLinks: List<ParentStudentLink>,
    onUpdateRole: (UserProfile, UserRole, AccountStatus) -> Unit,
    onApproveLink: (ParentStudentLink, StudentRecord) -> Unit,
    onAddStudent: (String, String, SchoolClass) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf<UserRole?>(null) }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    var showAddStudent by remember { mutableStateOf(false) }

    val filteredUsers = remember(users, search, roleFilter) {
        users.filter { u ->
            val mRole = roleFilter == null || u.roleEnum == roleFilter
            val mQuery = search.isBlank() ||
                u.fullName.contains(search, ignoreCase = true) ||
                u.username.contains(search, ignoreCase = true) ||
                u.email.contains(search, ignoreCase = true)
            mRole && mQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Kullanıcı Yönetimi", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                Button(onClick = { showAddStudent = true }, modifier = Modifier.testTag("admin_add_student_btn")) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Öğrenci")
                }
            }
        }

        if (parentLinks.any { it.statusEnum == LinkStatus.PENDING }) {
            item { SectionHeader(title = "Bekleyen Veli-Öğrenci Talepleri") }
            items(parentLinks.filter { it.statusEnum == LinkStatus.PENDING }, key = { it.id }) { link ->
                val matchedStudent = students.firstOrNull { it.studentNumber == link.studentNumber }
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(link.parentName, style = MaterialTheme.typography.titleSmall)
                            Text("Öğrenci No: ${link.studentNumber} • ${matchedStudent?.fullName ?: "Eşleşen öğrenci yok"}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (matchedStudent != null) {
                            Button(onClick = { onApproveLink(link, matchedStudent) }) { Text("Onayla") }
                        } else {
                            StatusPill("Kayıt Yok", WarningAmber)
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Ad, kullanıcı adı veya e-posta ara") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_users_search")
            )
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = roleFilter == null, onClick = { roleFilter = null }, label = { Text("Tümü") })
                UserRole.entries.forEach { r ->
                    FilterChip(
                        selected = roleFilter == r,
                        onClick = { roleFilter = if (roleFilter == r) null else r },
                        label = { Text(r.labelTr) }
                    )
                }
            }
        }

        items(filteredUsers, key = { it.userId.ifBlank { it.username } }) { u ->
            val stColor = when (u.statusEnum) {
                AccountStatus.ACTIVE -> SuccessEmerald
                AccountStatus.PENDING_APPROVAL -> WarningAmber
                else -> ErrorCrimson
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().clickable { editingUser = u }
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.fullName, style = MaterialTheme.typography.titleMedium)
                        Text("@${u.username} • ${u.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusPill(u.roleEnum.labelTr, NavyDeep)
                        StatusPill(u.statusEnum.labelTr, stColor)
                    }
                }
            }
        }
    }

    editingUser?.let { target ->
        var newRole by remember { mutableStateOf(target.roleEnum) }
        var newStatus by remember { mutableStateOf(target.statusEnum) }
        AlertDialog(
            onDismissRequest = { editingUser = null },
            title = { Text("Kullanıcı Yetkisini Düzenle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${target.fullName} (@${target.username})", style = MaterialTheme.typography.titleSmall)
                    Text("Rol", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UserRole.entries.forEach { r ->
                            FilterChip(selected = newRole == r, onClick = { newRole = r }, label = { Text(r.labelTr) })
                        }
                    }
                    Text("Hesap Durumu", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccountStatus.entries.forEach { st ->
                            FilterChip(selected = newStatus == st, onClick = { newStatus = st }, label = { Text(st.labelTr) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateRole(target, newRole, newStatus)
                    editingUser = null
                }) { Text("Güncelle") }
            },
            dismissButton = { TextButton(onClick = { editingUser = null }) { Text("İptal") } }
        )
    }

    if (showAddStudent) {
        var name by remember { mutableStateOf("") }
        var number by remember { mutableStateOf("") }
        var selectedClass by remember { mutableStateOf(classes.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { showAddStudent = false },
            title = { Text("Yeni Öğrenci Ekle") },
            text = {
                if (classes.isEmpty()) {
                    Text("Önce Akademik Yönetim sekmesinden sınıf ekleyin.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ad Soyad") }, singleLine = true)
                        OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("Öğrenci No") }, singleLine = true)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            classes.forEach { c ->
                                FilterChip(selected = selectedClass?.id == c.id, onClick = { selectedClass = c }, label = { Text(c.name) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = selectedClass != null && name.isNotBlank() && number.isNotBlank(), onClick = {
                    selectedClass?.let { onAddStudent(name, number, it) }
                    showAddStudent = false
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { showAddStudent = false }) { Text("İptal") } }
        )
    }
}

@Composable
fun AdminAcademicTab(
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    onAddClass: (String, Long, String, String, String) -> Unit,
    onAddSubject: (String, String, Long, String, String, String) -> Unit,
) {
    var showAddClass by remember { mutableStateOf(false) }
    var showAddSubject by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Akademik Yönetim", style = MaterialTheme.typography.headlineMedium) }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showAddClass = true }, modifier = Modifier.weight(1f).testTag("admin_add_class_btn")) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sınıf Ekle")
                }
                OutlinedButton(onClick = { showAddSubject = true }, modifier = Modifier.weight(1f).testTag("admin_add_subject_btn")) {
                    Icon(Icons.Outlined.Book, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ders Ekle")
                }
            }
        }
        item { SectionHeader(title = "Sınıflar (${classes.size})") }
        if (classes.isEmpty()) {
            item { Text("Kayıtlı sınıf yok.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(classes, key = { it.id.ifBlank { it.name } }) { cls ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cls.name, style = MaterialTheme.typography.titleMedium)
                            Text("${cls.academicYear} • Derslik: ${cls.classroomCode.ifBlank { "-" }} • ${cls.studentCount} öğrenci", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill("${cls.gradeLevel}. Sınıf", SkyPrimary)
                    }
                }
            }
        }
        item { SectionHeader(title = "Dersler (${subjects.size})") }
        if (subjects.isEmpty()) {
            item { Text("Kayıtlı ders yok.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(subjects, key = { it.id.ifBlank { it.code } }) { sub ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${sub.name} (${sub.code})", style = MaterialTheme.typography.titleSmall)
                            Text("${sub.className} • ${sub.teacherName.ifBlank { "Öğretmen atanmadı" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill("${sub.weeklyHours} saat/hf", NavyDeep)
                    }
                }
            }
        }
    }

    if (showAddClass) {
        var name by remember { mutableStateOf("") }
        var level by remember { mutableStateOf("10") }
        var branch by remember { mutableStateOf("A") }
        var room by remember { mutableStateOf("D-201") }
        AlertDialog(
            onDismissRequest = { showAddClass = false },
            title = { Text("Yeni Sınıf Oluştur") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Sınıf Adı (örn: 10-A)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = level, onValueChange = { level = it }, label = { Text("Kademe (1-12)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("Şube") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Derslik Kodu") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddClass(name, level.toLongOrNull() ?: 10L, branch, "2026-2027", room)
                        showAddClass = false
                    }
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { showAddClass = false }) { Text("İptal") } }
        )
    }

    if (showAddSubject) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var hours by remember { mutableStateOf("4") }
        var teacher by remember { mutableStateOf("") }
        var selectedClass by remember { mutableStateOf(classes.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { showAddSubject = false },
            title = { Text("Yeni Ders Ekle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ders Adı") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Kod (MAT)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Haftalık Saat") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Öğretmen Adı") }, singleLine = true)
                    if (classes.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            classes.forEach { c ->
                                FilterChip(selected = selectedClass?.id == c.id, onClick = { selectedClass = c }, label = { Text(c.name) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && code.isNotBlank()) {
                        onAddSubject(name, code, hours.toLongOrNull() ?: 2L, selectedClass?.id ?: "all", selectedClass?.name ?: "Tüm Sınıflar", teacher)
                        showAddSubject = false
                    }
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { showAddSubject = false }) { Text("İptal") } }
        )
    }
}

@Composable
fun AdminReportsTab(
    grades: List<GradeEntry>,
    attendance: List<AttendanceRecord>,
    classes: List<SchoolClass>,
    auditLogs: List<AuditLog>,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val attSummary = remember(attendance) { GradeCalculator.computeAttendanceSummary(attendance) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("Raporlar ve Dışa Aktarım", style = MaterialTheme.typography.headlineMedium) }
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Belge Oluştur ve Paylaş", style = MaterialTheme.typography.titleSmall)
                    Button(
                        onClick = {
                            ReportExporter.exportGradesPdf(
                                context, "Okul Genel Not ve Devamsızlık Raporu", "SUPER_ADMIN Raporu", grades, attendance
                            ).onSuccess { f ->
                                ReportExporter.shareFile(context, f, "application/pdf", "Raporu Paylaş")
                                onMessage("PDF raporu hazırlandı.")
                            }.onFailure { onMessage("PDF oluşturulamadı.") }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().testTag("admin_export_pdf_btn")
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Not Raporu PDF Oluştur")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                ReportExporter.exportGradesCsv(context, grades).onSuccess { f ->
                                    ReportExporter.shareFile(context, f, "text/csv", "Not CSV Paylaş")
                                    onMessage("Not CSV dosyası hazırlandı.")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Notlar CSV")
                        }
                        OutlinedButton(
                            onClick = {
                                ReportExporter.exportClassesCsv(context, classes).onSuccess { f ->
                                    ReportExporter.shareFile(context, f, "text/csv", "Sınıf CSV Paylaş")
                                    onMessage("Sınıf CSV dosyası hazırlandı.")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sınıflar CSV")
                        }
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Okul Geneli Devamsızlık Özeti", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(10.dp))
                    AttendanceDonutChart(attSummary.excusedDays, attSummary.unexcusedDays, attSummary.lateCount)
                }
            }
        }
        item { SectionHeader(title = "Tam İşlem Geçmişi (${auditLogs.size})") }
        if (auditLogs.isEmpty()) {
            item { Text("Henüz işlem kaydı yok.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(auditLogs, key = { it.id.ifBlank { "${it.action}_${it.summary}" } }) { log ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(log.summary, style = MaterialTheme.typography.bodySmall)
                        Text("${log.actorName} • ${log.action} • ${log.entityType}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
