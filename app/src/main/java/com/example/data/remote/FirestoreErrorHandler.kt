package com.example.data.remote

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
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
    val firestoreCode = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()?.code

    return when (firestoreCode) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Bu işlem için yetkiniz bulunmuyor."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "İnternet bağlantısı kurulamadı. Çevrimdışı önbellek kullanılıyor."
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
                    "Bu kullanıcı adı zaten kullanılıyor."
                msg.isNotBlank() && msg.length <= 140 && !msg.contains("PERMISSION_DENIED") ->
                    msg
                else -> "İşlem sırasında bir hata oluştu. Lütfen tekrar deneyin."
            }
        }
    }
}
