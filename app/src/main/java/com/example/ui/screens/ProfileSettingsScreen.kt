package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Save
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.local.LocalPreferences
import com.example.data.model.AppSettings
import com.example.data.model.ThemePreference
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyPrimary

@Composable
fun ProfileSettingsScreen(
    profile: UserProfile,
    preferences: LocalPreferences,
    settings: AppSettings,
    onUpdateProfile: (String, String, String) -> Unit,
    onThemeChange: (ThemePreference) -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    onSaveAdminSettings: (AppSettings) -> Unit,
    onSeedDemo: () -> Unit,
    onClearCache: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onSignOut: () -> Unit,
) {
    val isAdmin = profile.roleEnum == UserRole.SUPER_ADMIN
    var firstName by remember(profile.firstName) { mutableStateOf(profile.firstName) }
    var lastName by remember(profile.lastName) { mutableStateOf(profile.lastName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Admin settings fields
    var schoolName by remember(settings.schoolName) { mutableStateOf(settings.schoolName) }
    var writtenW by remember(settings.writtenWeight) { mutableStateOf(settings.writtenWeight.toInt().toString()) }
    var oralW by remember(settings.oralWeight) { mutableStateOf(settings.oralWeight.toInt().toString()) }
    var pracW by remember(settings.practicalWeight) { mutableStateOf(settings.practicalWeight.toInt().toString()) }
    var projW by remember(settings.projectWeight) { mutableStateOf(settings.projectWeight.toInt().toString()) }
    var absLimit by remember(settings.absenceWarningLimit) { mutableStateOf(settings.absenceWarningLimit.toInt().toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = SkyPrimary.copy(alpha = 0.14f), modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Outlined.Person, contentDescription = "Profil", tint = SkyPrimary, modifier = Modifier.padding(14.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.fullName, style = MaterialTheme.typography.titleLarge)
                        Text("@${profile.username} • ${profile.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(profile.roleEnum.labelTr, NavyDeep)
                            StatusPill(profile.statusEnum.labelTr, SkyPrimary)
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Hesap Bilgileri", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text("Ad") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = lastName, onValueChange = { lastName = it }, label = { Text("Soyad") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefon") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onUpdateProfile(firstName, lastName, phone) },
                        modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bilgileri Kaydet")
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Görünüm ve Bildirim Tercihleri", style = MaterialTheme.typography.titleMedium)
                    Text("Tema Seçimi", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { pref ->
                            FilterChip(
                                selected = preferences.themePreference == pref,
                                onClick = { onThemeChange(pref) },
                                label = { Text(pref.labelTr) },
                                modifier = Modifier.testTag("theme_chip_${pref.name.lowercase()}")
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bildirimler", style = MaterialTheme.typography.titleSmall)
                            Text("Not, devamsızlık ve duyuru uyarıları", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.notificationsEnabled,
                            onCheckedChange = onNotificationsToggle,
                            modifier = Modifier.testTag("notifications_switch")
                        )
                    }
                    Text("Uygulama Dili: Türkçe (TR)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (isAdmin) {
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Yönetici Sistem ve Not Ağırlığı Ayarları", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text("Okul Adı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = writtenW, onValueChange = { writtenW = it }, label = { Text("Yazılı %") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = oralW, onValueChange = { oralW = it }, label = { Text("Sözlü %") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = pracW, onValueChange = { pracW = it }, label = { Text("Uygulama %") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = projW, onValueChange = { projW = it }, label = { Text("Proje %") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = absLimit, onValueChange = { absLimit = it }, label = { Text("Devamsızlık Uyarı Sınırı (Gün)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                onSaveAdminSettings(
                                    settings.copy(
                                        schoolName = schoolName,
                                        writtenWeight = writtenW.toDoubleOrNull() ?: 50.0,
                                        oralWeight = oralW.toDoubleOrNull() ?: 20.0,
                                        practicalWeight = pracW.toDoubleOrNull() ?: 15.0,
                                        projectWeight = projW.toDoubleOrNull() ?: 15.0,
                                        absenceWarningLimit = absLimit.toDoubleOrNull() ?: 10.0,
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Sistem Ayarlarını Kaydet")
                        }
                        OutlinedButton(
                            onClick = onSeedDemo,
                            modifier = Modifier.fillMaxWidth().testTag("settings_seed_demo_btn")
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Örnek Okul Verisi Yükle")
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Çevrimdışı Önbelleği Temizle")
                    }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Hesap Silme Talebi Oluştur", color = ErrorCrimson)
                    }
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Güvenli Çıkış Yap")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hesap Silme Talebi") },
            text = { Text("Hesap silme talebiniz oluşturulduğunda hesabınız yönetici incelemesine alınacaktır. Devam etmek istiyor musunuz?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson),
                    onClick = {
                        onRequestDeleteAccount()
                        showDeleteConfirm = false
                    }
                ) { Text("Talebi Gönder") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("İptal") } }
        )
    }
}
