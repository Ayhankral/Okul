package com.example.data.remote

import android.util.Log
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun toTurkishErrorMessage(error: Throwable?): String {
    if (error == null) return "Beklenmeyen bir hata oluştu. Lütfen tekrar deneyin."
    val causes = generateSequence(error) { it.cause }.toList()

    val authException = causes.filterIsInstance<FirebaseAuthException>().firstOrNull()
    if (authException != null) {
        return when (authException.errorCode) {
            "ERROR_NETWORK_REQUEST_FAILED" ->
                "İnternet bağlantısı kurulamadı. Bağlantınızı kontrol edip tekrar deneyin."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Google ile Giriş sağlayıcısı Firebase Console'da etkin değil."
            "ERROR_USER_DISABLED" ->
                "Bu hesap yönetici tarafından devre dışı bırakılmış."
            "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_USER_TOKEN" ->
                "Google oturum bilgisi doğrulanamadı. Tekrar giriş yapmayı deneyin."
            else ->
                "Kimlik doğrulama hatası (${authException.errorCode}). Lütfen tekrar deneyin."
        }
    }

    val noCredential = causes.filterIsInstance<NoCredentialException>().firstOrNull()
    if (noCredential != null) {
        return "Cihazınızda kullanılabilir Google hesabı bulunamadı veya bu APK'nın SHA-1 parmak izi Firebase Console'a ekli değil."
    }

    val credentialException = causes.filterIsInstance<GetCredentialException>().firstOrNull()
    if (credentialException != null) {
        val detail = credentialException.message.orEmpty()
        return when {
            detail.contains("DEVELOPER_ERROR", ignoreCase = true) ||
                detail.contains("28444") ||
                detail.contains("[10]") ||
                detail.contains("10:") ||
                detail.contains("SHA", ignoreCase = true) ->
                "Google ile Giriş yapılandırma hatası: Bu APK'nın SHA-1 imzası Firebase Console'a eklenmemiş."
            detail.contains("network", ignoreCase = true) ||
                detail.contains("timeout", ignoreCase = true) ->
                "Google sunucularına bağlanılamadı. İnternet bağlantınızı kontrol edin."
            else ->
                "Google ile Giriş başarısız oldu (${credentialException.type.substringAfterLast('.')}). SHA-1 ayarını ve internet bağlantısını kontrol edin."
        }
    }

    val firestoreCode = causes
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()?.code

    return when (firestoreCode) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Hesap kaydı için izin hatası oluştu. Kullanıcı adını ve bilgilerinizi kontrol edip tekrar deneyin."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "İnternet bağlantısı kurulamadı. Bağlantınızı kontrol edip tekrar deneyin."
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Oturum süreniz doldu. Lütfen tekrar giriş yapın."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "Sunucu yanıt vermedi. Bağlantınızı kontrol edip tekrar deneyin."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "İstenen kayıt bulunamadı."
        FirebaseFirestoreException.Code.ALREADY_EXISTS ->
            "Bu kayıt zaten mevcut."
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "Günlük kullanım kotasına ulaşıldı. Lütfen daha sonra tekrar deneyin."
        FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
            "Girilen bilgiler geçersiz. Alanları kontrol edin."
        else -> {
            val msg = error.message.orEmpty()
            when {
                msg.contains("network", ignoreCase = true) || msg.contains("offline", ignoreCase = true) ->
                    "İnternet bağlantısı yok. Lütfen bağlantınızı kontrol edin."
                msg.contains("username", ignoreCase = true) || msg.contains("kullanıcı adı", ignoreCase = true) ->
                    msg
                msg.isNotBlank() && msg.length <= 160 && !msg.contains("PERMISSION_DENIED") ->
                    msg
                else -> "İşlem sırasında bir hata oluştu. Lütfen tekrar deneyin."
            }
        }
    }
}
