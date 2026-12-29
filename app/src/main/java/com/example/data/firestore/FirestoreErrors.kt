package com.example.data.firestore

import com.example.util.AppLog
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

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
    AppLog.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exception ->
        if (cont.isActive) cont.resumeWithException(exception)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}

fun firestoreExceptionToUiMessage(exception: Throwable): String {
    val root = generateSequence(exception) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
        ?: return exception.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Đã xảy ra lỗi không xác định."

    return when (root.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Bạn không có quyền thực hiện thao tác này."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Mất kết nối tới máy chủ dữ liệu. Vui lòng thử lại khi có mạng."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "Quá thời gian chờ phản hồi từ máy chủ."
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "Không tìm thấy dữ liệu yêu cầu."
        FirebaseFirestoreException.Code.ALREADY_EXISTS ->
            "Bản ghi đã tồn tại."
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "Vượt giới hạn truy cập tạm thời. Vui lòng thử lại sau."
        FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
            "Dữ liệu gửi lên không hợp lệ."
        else -> root.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Lỗi cơ sở dữ liệu (${root.code.name})."
    }
}
