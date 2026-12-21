package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountStatus
import com.example.data.model.UserProfile
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber

@Composable
fun AccountStatusGateScreen(
    profile: UserProfile,
    onSignOut: () -> Unit,
) {
    val isPending = profile.statusEnum == AccountStatus.PENDING_APPROVAL
    val accent = if (isPending) WarningAmber else ErrorCrimson
    val title = when (profile.statusEnum) {
        AccountStatus.PENDING_APPROVAL -> "Yönetici Onayı Bekleniyor"
        AccountStatus.SUSPENDED -> "Hesabınız Askıya Alındı"
        AccountStatus.DELETE_REQUESTED -> "Silme Talebi İşleniyor"
        else -> "Hesap Durumu"
    }
    val description = when (profile.statusEnum) {
        AccountStatus.PENDING_APPROVAL ->
            "Merhaba ${profile.firstName}, öğretmen hesabınız başarıyla oluşturuldu. Güvenlik gereği sınıf ve not işlemlerine erişebilmeniz için ana yönetici (SUPER_ADMIN) onayı beklenmektedir."
        AccountStatus.SUSPENDED ->
            "Hesabınız yönetici tarafından geçici olarak devre dışı bırakıldı. Bilgi için okul yönetiminizle iletişime geçin."
        AccountStatus.DELETE_REQUESTED ->
            "Hesap silme talebiniz alınmıştır. İşlem yönetici tarafından onaylandığında verileriniz güvenli şekilde kaldırılacaktır."
        else -> ""
    }

    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPending) Icons.Outlined.HourglassTop else Icons.Outlined.Lock,
                            contentDescription = title,
                            tint = accent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("gate_sign_out_button")
                ) {
                    Text("Güvenli Çıkış Yap")
                }
            }
        }
    }
}
