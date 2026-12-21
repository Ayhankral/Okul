package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UserRole
import com.example.ui.components.ErrorInlineBanner
import com.example.ui.components.LegalTextDialog
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SuccessEmerald

@Composable
fun RegistrationProfileScreen(
    email: String,
    isVerifiedSuperAdmin: Boolean,
    isBusy: Boolean,
    onSubmit: (
        firstName: String,
        lastName: String,
        username: String,
        phone: String,
        role: UserRole,
        termsAccepted: Boolean,
        onError: (String) -> Unit
    ) -> Unit,
    onSignOut: () -> Unit,
) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf(if (isVerifiedSuperAdmin) "secim698" else "") }
    var phone by remember { mutableStateOf("") }
    var selectedRole by remember {
        mutableStateOf(if (isVerifiedSuperAdmin) UserRole.SUPER_ADMIN else UserRole.STUDENT)
    }
    var termsAccepted by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showTermsDialog by remember { mutableStateOf(false) }

    val selectableRoles = listOf(
        Triple(UserRole.STUDENT, "Öğrenci", Icons.Outlined.School),
        Triple(UserRole.PARENT, "Veli", Icons.Outlined.FamilyRestroom),
        Triple(UserRole.TEACHER, "Öğretmen", Icons.Outlined.Person),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hesap Profilini Tamamla",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onSignOut) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Çıkış yap", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Çıkış")
                }
            }

            Spacer(Modifier.height(14.dp))

            if (isVerifiedSuperAdmin) {
                Surface(
                    color = SuccessEmerald.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = SuccessEmerald)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Doğrulanmış ana yönetici hesabı algılandı (secim698@gmail.com). Profiliniz SUPER_ADMIN olarak oluşturulacaktır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            ErrorInlineBanner(message = errorMessage, onDismiss = { errorMessage = null })

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = { Text("Ad") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_first_name_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        label = { Text("Soyad") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_last_name_input")
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch in "._-" } },
                        label = { Text("Kullanıcı Adı (benzersiz)") },
                        supportingText = { Text("Küçük harf, rakam, nokta, tire veya alt çizgi (3-32 karakter)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_username_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Telefon Numarası (isteğe bağlı)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_phone_input")
                    )

                    if (!isVerifiedSuperAdmin) {
                        Text(
                            text = "Kullanıcı Türü",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            selectableRoles.forEach { (role, label, icon) ->
                                val selected = selectedRole == role
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) SkyPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedRole = role }
                                        .testTag("role_option_${role.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (selected) SkyPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) SkyPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp), tint = NavyDeep)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when (selectedRole) {
                                        UserRole.TEACHER -> "Öğretmen hesapları yönetici onayından sonra aktif olur."
                                        UserRole.PARENT -> "Veli hesapları güvenli öğrenci bağlantısı onaylanınca verileri görür."
                                        else -> "Kayıt ekranından yönetici hesabı oluşturulamaz."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = termsAccepted,
                            onCheckedChange = { termsAccepted = it },
                            modifier = Modifier.testTag("reg_terms_checkbox")
                        )
                        Text(
                            text = "Kullanım koşullarını ve gizlilik politikasını okudum, kabul ediyorum.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f).clickable { showTermsDialog = true }
                        )
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            onSubmit(firstName, lastName, username, phone, selectedRole, termsAccepted) {
                                errorMessage = it
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("reg_submit_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                        } else {
                            Text("Hesabı Oluştur ve Başla")
                        }
                    }
                }
            }
        }
    }

    if (showTermsDialog) {
        LegalTextDialog(
            title = "Kullanım Koşulları",
            content = "EduCore Ultra üzerinde oluşturulan hesaplar kişisel okul verilerini güvenli şekilde saklamak için kullanılır. " +
                "Kayıt sırasında sahte rol veya yönetici yetkisi talep edilemez. Öğretmen ve veli erişimleri yönetici doğrulamasına tabidir.",
            onDismiss = { showTermsDialog = false }
        )
    }
}
