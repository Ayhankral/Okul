package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.remote.GoogleAuthHelper
import com.example.ui.components.ErrorInlineBanner
import com.example.ui.components.LegalTextDialog
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyRoyal
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SkyPrimary

@Composable
fun AuthScreen(
    rememberMe: Boolean,
    onRememberMeChange: (Boolean) -> Unit,
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }
    var showEmailGuide by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (rememberMe) {
            GoogleAuthHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {}
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyDeep, NavyRoyal, MaterialTheme.colorScheme.background),
                    startY = 0f,
                    endY = 980f
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            // Brand emblem
            Surface(
                shape = CircleShape,
                color = PureWhite.copy(alpha = 0.14f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.School,
                        contentDescription = "EduCore Ultra logosu",
                        tint = SkyBright,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "EduCore Ultra",
                style = MaterialTheme.typography.displaySmall,
                color = PureWhite,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Güvenli Eğitim, Öğrenci ve Okul Yönetim Platformu",
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            // Hero Artwork
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_auth_hero),
                    contentDescription = "EduCore Ultra eğitim paneli illüstrasyonu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, NavyDeep.copy(alpha = 0.72f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = "Güvenli erişim",
                        tint = SkyBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Rol tabanlı sıfır güven mimarisi • Çevrimdışı önbellek",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Sign-In Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Hesabınıza Giriş Yapın",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Öğrenci, Veli, Öğretmen ve Yönetici panellerine güvenli Google oturumu ile erişin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    ErrorInlineBanner(message = errorMessage, onDismiss = { errorMessage = null })

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = rememberMe,
                            onCheckedChange = onRememberMeChange,
                            modifier = Modifier.testTag("remember_me_checkbox")
                        )
                        Text(
                            text = "Oturumumu hatırla",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            GoogleAuthHelper.launchInteractiveSignIn(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                    errorMessage = "Giriş işlemi iptal edildi. Devam etmek için bir Google hesabı seçin."
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                }
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = PureWhite,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Giriş yapılıyor...")
                        } else {
                            Icon(Icons.Filled.Login, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Google ile Giriş Yap",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    TextButton(
                        onClick = { showEmailGuide = true },
                        modifier = Modifier.testTag("email_verification_guide_button")
                    ) {
                        Icon(
                            Icons.Outlined.MarkEmailRead,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = SkyPrimary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("E-posta Doğrulama ve Kurulum Rehberi", color = SkyPrimary)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TextButton(
                            onClick = { showPrivacy = true },
                            modifier = Modifier.testTag("privacy_policy_button")
                        ) {
                            Icon(Icons.Outlined.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Gizlilik Politikası", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = { showTerms = true },
                            modifier = Modifier.testTag("terms_of_use_button")
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Kullanım Koşulları", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "EduCore Ultra bağımsız bir okul yönetim platformudur; resmî e-Okul uygulaması değildir.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showPrivacy) {
        LegalTextDialog(
            title = "Gizlilik Politikası",
            content = "EduCore Ultra, öğrenci, veli, öğretmen ve yönetici kayıtlarını rol tabanlı Firebase Cloud Firestore güvenlik kurallarıyla korur.\n\n" +
                "• Şifreler hiçbir zaman uygulama içinde düz metin olarak saklanmaz.\n" +
                "• Öğrenciler yalnızca kendi not, devamsızlık ve ödev bilgilerine erişebilir.\n" +
                "• Veliler yalnızca yönetici tarafından doğrulanıp bağlanan çocuklarının kayıtlarını görebilir.\n" +
                "• Kişisel veriler herkese açık depolama alanlarında tutulmaz.\n" +
                "• Profil ekranından istediğiniz zaman hesap silme talebi oluşturabilirsiniz.",
            onDismiss = { showPrivacy = false }
        )
    }

    if (showTerms) {
        LegalTextDialog(
            title = "Kullanım Koşulları",
            content = "EduCore Ultra platformunu kullanarak aşağıdaki kuralları kabul etmiş olursunuz:\n\n" +
                "1. Kayıt sırasında doğru ad, soyad ve benzersiz kullanıcı adı kullanılmalıdır.\n" +
                "2. Güvenlik gereği kayıt ekranından yönetici (SUPER_ADMIN) hesabı oluşturulamaz.\n" +
                "3. Öğretmen hesapları yönetici onayından sonra aktif edilir.\n" +
                "4. Uygulamadaki ağırlıklı not hesaplamaları yapılandırılabilir okul ayarlarına dayanır; resmî mevzuat garantisi taşımaz.\n" +
                "5. Yetkisiz erişim veya veri manipülasyonu girişimleri işlem geçmişine (audit log) kaydedilir.",
            onDismiss = { showTerms = false }
        )
    }

    if (showEmailGuide) {
        LegalTextDialog(
            title = "E-posta Doğrulama & Hesap Rehberi",
            content = "Bu ortamda Firebase Authentication otomatik olarak Google ile Giriş (Credential Manager) sağlayıcısı ile kurulmuştur.\n\n" +
                "Google hesabınızın doğrulanmış e-posta adresi doğrudan Firebase Auth tarafından kontrol edilir. " +
                "Ana yönetici (SUPER_ADMIN) yetkisi yalnızca doğrulanmış e-posta ve sunucu taraflı /admins/{uid} kaydı veya Cloud Functions Custom Claims ile verilir.\n\n" +
                "Eğer üretim ortamınızda ayrıca E-posta/Şifre girişi, şifre sıfırlama bağlantısı veya Cloud Functions / FCM bildirimlerini etkinleştirmek isterseniz, " +
                "proje kökündeki README.md dosyasındaki Firebase Konsolu kurulum adımlarını takip edebilirsiniz.",
            onDismiss = { showEmailGuide = false }
        )
    }
}
