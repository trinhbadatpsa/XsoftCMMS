package com.example.core.rbac

/**
 * Tier 1 Zero-Trust RBAC Policy (Client UI & ViewModel Gate — UX ONLY).
 * Synchronized 1:1 with `shared/rbac-matrix.json`, `web/rbac-policy.mjs`,
 * `functions/rbac-guard.mjs`, and `firestore.rules`.
 *
 * Security enforcement ALWAYS happens server-side via signed Custom Claims (`adminRole`).
 * Self-editable profile fields (e.g., `preferredRole`) NEVER grant authority.
 */
enum class AdminRole(val labelVi: String, val labelEn: String) {
    ADMIN("Super Admin", "Super Admin"),
    SUPPORT("Điều phối viên / Helpdesk", "Operations Support"),
    INSURER("Thẩm định OEM / Bảo hiểm", "Warranty & Insurer"),
    FINANCE("Tài chính – Kế toán vật tư", "Finance & Materials"),
    FRANCHISEE("Quản lý Nhà máy / Chi nhánh", "Plant / Branch Manager"),
    PARTNER("Đối tác B2B / IoT API", "B2B / IoT Partner");

    companion object {
        fun fromClaim(raw: String?): AdminRole? =
            entries.firstOrNull { it.name == raw?.trim()?.uppercase() }
    }
}

enum class AdminModule {
    DASHBOARD,
    OPS_OVERVIEW,
    DEVICE_HEALTH,
    ORDERS,
    DISPUTES,
    WORKERS,
    INSURANCE,
    LEDGER,
    ANOMALY,
    FINOPS,
    FRANCHISE,
    PARTNER_API,
    COMMERCIALIZATION,
    AUDIT,
    CONFIG,
    REVIEWS,
    TICKETS,
    CUSTOMERS,
    FLAGS,
    REFERRAL,
    SERVICES,
}

data class RbacActionRequirement(
    val roles: Set<AdminRole>,
    val module: AdminModule,
    val description: String,
)

object AdminRbacPolicy {

    const val MATRIX_VERSION = "7.2.0"

    val RBAC_MATRIX: Map<AdminRole, Set<AdminModule>> = mapOf(
        AdminRole.ADMIN to AdminModule.entries.toSet(),
        AdminRole.SUPPORT to setOf(
            AdminModule.DASHBOARD,
            AdminModule.OPS_OVERVIEW,
            AdminModule.DEVICE_HEALTH,
            AdminModule.ORDERS,
            AdminModule.DISPUTES,
            AdminModule.WORKERS,
            AdminModule.ANOMALY,
            AdminModule.AUDIT,
            AdminModule.REVIEWS,
            AdminModule.TICKETS,
            AdminModule.CUSTOMERS,
            AdminModule.SERVICES,
        ),
        AdminRole.INSURER to setOf(
            AdminModule.DASHBOARD,
            AdminModule.ORDERS,
            AdminModule.DISPUTES,
            AdminModule.INSURANCE,
            AdminModule.AUDIT,
            AdminModule.TICKETS,
        ),
        AdminRole.FINANCE to setOf(
            AdminModule.DASHBOARD,
            AdminModule.ORDERS,
            AdminModule.LEDGER,
            AdminModule.FINOPS,
            AdminModule.COMMERCIALIZATION,
            AdminModule.AUDIT,
            AdminModule.CONFIG,
            AdminModule.REFERRAL,
        ),
        AdminRole.FRANCHISEE to setOf(
            AdminModule.DASHBOARD,
            AdminModule.OPS_OVERVIEW,
            AdminModule.ORDERS,
            AdminModule.WORKERS,
            AdminModule.FRANCHISE,
            AdminModule.REVIEWS,
            AdminModule.TICKETS,
            AdminModule.CUSTOMERS,
            AdminModule.SERVICES,
        ),
        AdminRole.PARTNER to setOf(
            AdminModule.DASHBOARD,
            AdminModule.PARTNER_API,
            AdminModule.SERVICES,
            AdminModule.AUDIT,
        ),
    )

    val rbacActionRequirements: Map<String, RbacActionRequirement> = mapOf(
        "APPROVE_LEAVE" to RbacActionRequirement(
            roles = setOf(AdminRole.ADMIN, AdminRole.FRANCHISEE, AdminRole.SUPPORT),
            module = AdminModule.WORKERS,
            description = "Phê duyệt nghỉ phép / ca trực kỹ thuật viên",
        ),
        "ADVANCE_CANDIDATE" to RbacActionRequirement(
            roles = setOf(AdminRole.ADMIN, AdminRole.FRANCHISEE, AdminRole.SUPPORT),
            module = AdminModule.WORKERS,
            description = "Chuyển bước phê duyệt hồ sơ kỹ thuật viên KYC",
        ),
        "SIGN_DOCUMENT" to RbacActionRequirement(
            roles = setOf(AdminRole.ADMIN, AdminRole.FRANCHISEE, AdminRole.FINANCE),
            module = AdminModule.ORDERS,
            description = "Ký xác nhận biên bản nghiệm thu / quyết toán WO",
        ),
        "APPROVE_INSURANCE" to RbacActionRequirement(
            roles = setOf(AdminRole.ADMIN, AdminRole.INSURER),
            module = AdminModule.INSURANCE,
            description = "Phê duyệt hồ sơ bảo hành OEM / bồi thường thiết bị",
        ),
        "LEDGER_SIM_IPN" to RbacActionRequirement(
            roles = setOf(AdminRole.ADMIN, AdminRole.FINANCE),
            module = AdminModule.LEDGER,
            description = "Mô phỏng đối soát IPN sổ cái chi phí vật tư",
        ),
        "RESOLVE_TICKET" to RbacActionRequirement(
            roles = setOf(AdminRole.ADMIN, AdminRole.SUPPORT, AdminRole.INSURER),
            module = AdminModule.TICKETS,
            description = "Đóng Ticket sự cố / SLA",
        ),
        "SET_FLAG" to RbacActionRequirement(
            roles = setOf(AdminRole.ADMIN),
            module = AdminModule.FLAGS,
            description = "Bật/tắt Feature Flag hệ thống",
        ),
        "ROTATE_PARTNER_SECRET" to RbacActionRequirement(
            roles = setOf(AdminRole.ADMIN, AdminRole.PARTNER),
            module = AdminModule.PARTNER_API,
            description = "Xoay khóa bí mật HMAC cho tích hợp đối tác IoT",
        ),
    )

    fun allowedModulesFor(role: AdminRole?): Set<AdminModule> {
        if (role == null) return emptySet()
        return RBAC_MATRIX[role].orEmpty()
    }

    fun canAccess(role: AdminRole?, module: AdminModule): Boolean {
        if (role == null) return false
        return RBAC_MATRIX[role]?.contains(module) == true
    }

    /**
     * Evaluates UX permission gate combining optional UI preview mode (`roleMode`)
     * with the authenticated signed claim (`adminRole`).
     * In preview mode (`roleMode != "AUTO"`), it can only restrict UX — never escalate
     * beyond the user's real `adminRole`.
     */
    fun canPerform(
        roleMode: String?,
        adminRole: AdminRole?,
        module: AdminModule,
    ): Boolean {
        if (adminRole == null) return false
        if (!canAccess(adminRole, module)) return false
        val normalizedMode = roleMode?.trim()?.uppercase().orEmpty()
        if (normalizedMode.isEmpty() || normalizedMode == "AUTO") return true
        val previewRole = AdminRole.fromClaim(normalizedMode) ?: return false
        return canAccess(previewRole, module)
    }

    fun roleScopeSummary(role: AdminRole?): String = when (role) {
        AdminRole.ADMIN -> "Toàn quyền hệ thống, cấu hình an ninh, cờ tính năng, quy tắc bất thường và audit bất biến."
        AdminRole.SUPPORT -> "Điều phối Lệnh bảo trì (WO), Ticket sự cố/SLA, sức khỏe thiết bị nhân sự và giám sát vận hành."
        AdminRole.INSURER -> "Thẩm định hồ sơ bảo hành/bồi thường thiết bị và tra cứu nhật ký audit liên quan."
        AdminRole.FINANCE -> "Quản lý sổ cái chi phí vật tư, đối soát quyết toán, FinOps/AI cost và tuân thủ định mức."
        AdminRole.FRANCHISEE -> "Điều phối WO tại nhà máy, duyệt kỹ thuật viên KYC và theo dõi chất lượng dịch vụ khu vực."
        AdminRole.PARTNER -> "Quản lý API Key, xoay HMAC Secret, Webhook Sandbox và hàng đợi DLQ cho tích hợp IoT."
        null -> "Chưa có Custom Claim adminRole đã ký — chỉ xem dữ liệu cá nhân được phép."
    }
}
