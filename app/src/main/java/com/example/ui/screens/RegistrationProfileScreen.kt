package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.UserRole
import com.example.data.remote.EduCoreRepository
import com.example.ui.components.ErrorInlineBanner
import com.example.ui.components.LegalTextDialog
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SuccessEmerald

@Composable
fun RegistrationProfileScreen(
    email: String,
    initialDisplayName: String = "",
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
    val nameParts = remember(initialDisplayName) {
        initialDisplayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    }
    val defaultFirstName = remember(nameParts) { nameParts.firstOrNull().orEmpty().take(60) }
    val defaultLastName = remember(nameParts) {
        if (nameParts.size > 1) nameParts.drop(1).joinToString(" ").take(60) else ""
    }
    val defaultUsername = remember(email, isVerifiedSuperAdmin) {
        if (isVerifiedSuperAdmin) {
            "secim698"
        } else {
            val base = EduCoreRepository.normalizeUsername(email.substringBefore("@"))
            if (base.length >= 3) base else ""
        }
    }

    var firstName by remember(defaultFirstName) { mutableStateOf(defaultFirstName) }
    var lastName by remember(defaultLastName) { mutableStateOf(defaultLastName) }
    var username by remember(defaultUsername) { mutableStateOf(defaultUsername) }
    var phone by remember { mutableStateOf("") }
    var selectedRole by remember(isVerifiedSuperAdmin) {
        mutableStateOf(if (isVerifiedSuperAdmin) UserRole.SUPER_ADMIN else UserRole.STUDENT)
    }
    var termsAccepted by remember { mutableStateOf(false) }

    var firstNameError by remember { mutableStateOf<String?>(null) }
    var lastNameError by remember { mutableStateOf<String?>(null) }
    var usernameError by remember { mutableStateOf<String?>(null) }
    var termsError by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showTermsDialog by remember { mutableStateOf(false) }

    val selectableRoles = listOf(
        Triple(UserRole.STUDENT, "Öğrenci", Icons.Outlined.School),
        Triple(UserRole.PARENT, "Veli", Icons.Outlined.FamilyRestroom),
        Triple(UserRole.TEACHER, "Öğretmen", Icons.Outlined.Person),
    )

    fun validateAndSubmit() {
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val cleanUser = EduCoreRepository.normalizeUsername(username)
        username = cleanUser

        firstNameError = if (cleanFirst.isEmpty()) "Adınızı girin." else null
        lastNameError = if (cleanLast.isEmpty()) "Soyadınızı girin." else null
        usernameError = when {
            cleanUser.length < 3 -> "En az 3 karakter olmalıdır."
            cleanUser.matches(Regex("^\\.+$")) -> "Sadece noktadan oluşamaz."
            !cleanUser.matches(Regex("^[a-z0-9._\\-]+$")) -> "Geçersiz karakter içeriyor."
            else -> null
        }
        termsError = if (!termsAccepted) "Devam etmek için kullanım koşullarını onaylayın." else null

        val firstIssue = firstNameError ?: lastNameError ?: usernameError ?: termsError
        if (firstIssue != null) {
            errorMessage = firstIssue
            return
        }

        errorMessage = null
        onSubmit(cleanFirst, cleanLast, cleanUser, phone.trim(), selectedRole, termsAccepted) { msg ->
            errorMessage = msg
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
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
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("reg_sign_out_button")
                ) {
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
                        onValueChange = {
                            firstName = it.take(60)
                            if (firstNameError != null) firstNameError = null
                        },
                        label = { Text("Ad") },
                        isError = firstNameError != null,
                        supportingText = firstNameError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("reg_first_name_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = {
                            lastName = it.take(60)
                            if (lastNameError != null) lastNameError = null
                        },
                        label = { Text("Soyad") },
                        isError = lastNameError != null,
                        supportingText = lastNameError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("reg_last_name_input")
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = EduCoreRepository.normalizeUsername(it)
                            if (usernameError != null) usernameError = null
                        },
                        label = { Text("Kullanıcı Adı (benzersiz)") },
                        isError = usernameError != null,
                        supportingText = {
                            Text(
                                usernameError ?: "Türkçe harfler otomatik dönüştürülür (3-32 karakter: a-z, 0-9, . _ -)"
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("reg_username_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.take(30) },
                        label = { Text("Telefon Numarası (isteğe bağlı)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done
                        ),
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
                                    border = if (selected) BorderStroke(1.5.dp, SkyPrimary) else null,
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

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    termsAccepted = !termsAccepted
                                    if (termsAccepted) termsError = null
                                }
                        ) {
                            Checkbox(
                                checked = termsAccepted,
                                onCheckedChange = {
                                    termsAccepted = it
                                    if (it) termsError = null
                                },
                                modifier = Modifier.testTag("reg_terms_checkbox")
                            )
                            Text(
                                text = "Kullanım koşullarını ve gizlilik politikasını okudum, kabul ediyorum.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        TextButton(
                            onClick = { showTermsDialog = true },
                            modifier = Modifier.padding(start = 36.dp).testTag("reg_view_terms_button")
                        ) {
                            Text("Koşulları görüntüle", style = MaterialTheme.typography.labelMedium, color = SkyPrimary)
                        }
                        if (termsError != null) {
                            Text(
                                text = termsError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }

                    ErrorInlineBanner(message = errorMessage, onDismiss = { errorMessage = null })

                    Button(
                        onClick = { validateAndSubmit() },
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
                            Spacer(Modifier.width(10.dp))
                            Text("Hesap oluşturuluyor...")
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
