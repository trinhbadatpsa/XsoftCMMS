package com.example.data.export

import com.google.firebase.auth.FirebaseAuth

/**
 * Debug-only pre-flight guard validating session ownership and document bounds
 * before issuing writes to Cloud Firestore. Excluded from release builds via src/debug/.
 */
object FirestoreRulesValidator {

    data class ValidationResult(
        val allowed: Boolean,
        val reason: String? = null,
    )

    fun requireSignedIn(auth: FirebaseAuth): ValidationResult {
        val user = auth.currentUser
        return if (user == null || user.uid.isBlank()) {
            ValidationResult(allowed = false, reason = "Cần đăng nhập trước khi thực hiện thao tác.")
        } else {
            ValidationResult(allowed = true)
        }
    }

    fun requireOwner(currentUid: String?, targetUid: String): ValidationResult {
        return when {
            currentUid.isNullOrBlank() ->
                ValidationResult(allowed = false, reason = "Cần đăng nhập trước khi thực hiện thao tác.")
            currentUid != targetUid ->
                ValidationResult(allowed = false, reason = "Không được phép truy cập dữ liệu của tài khoản khác.")
            else -> ValidationResult(allowed = true)
        }
    }

    fun validateAssetName(name: String): ValidationResult {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Tên thiết bị không được để trống.")
            trimmed.length > 120 -> ValidationResult(false, "Tên thiết bị vượt quá 120 ký tự.")
            else -> ValidationResult(true)
        }
    }

    fun validateWorkOrderTitle(title: String): ValidationResult {
        val trimmed = title.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Tiêu đề phiếu công việc không được để trống.")
            trimmed.length > 140 -> ValidationResult(false, "Tiêu đề phiếu vượt quá 140 ký tự.")
            else -> ValidationResult(true)
        }
    }
}
