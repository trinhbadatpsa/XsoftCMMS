package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.catalog.TechnicalCatalog
import com.example.data.firestore.OperationType
import com.example.data.firestore.awaitTask
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.AssetStatus
import com.example.data.model.OperationLog
import com.example.data.model.ScheduleUtils
import com.example.data.model.TechnicalAsset
import com.example.data.model.WorkOrder
import com.example.data.model.WorkOrderPriority
import com.example.data.model.WorkOrderStatus
import com.example.data.model.WorkOrderType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CmmsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Vui lòng đăng nhập Google trước khi truy cập dữ liệu.")

    fun observeAssets(userId: String): Flow<List<TechnicalAsset>> =
        db.collection("users").document(userId).collection("assets")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TechnicalAsset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy({ it.systemIndex }, { it.assetCode }))
            }

    fun observeOperationLogs(userId: String): Flow<List<OperationLog>> =
        db.collection("users").document(userId).collection("operationLogs")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(OperationLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<OperationLog> { it.logDate }.thenByDescending { it.logTime })
            }

    fun observeWorkOrders(userId: String): Flow<List<WorkOrder>> =
        db.collection("users").document(userId).collection("workOrders")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WorkOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.dueDate }
            }

    suspend fun seedStarterAssets(): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Chưa đăng nhập."))
        val path = "users/$uid/assets"
        return try {
            val existing = db.collection("users").document(uid).collection("assets").limit(1).get().awaitTask()
            if (!existing.isEmpty) {
                return Result.success(0)
            }
            val starter = TechnicalCatalog.starterAssetsForUser(uid)
            val batch = db.batch()
            for (asset in starter) {
                val docRef = db.collection("users").document(uid).collection("assets").document()
                batch.set(docRef, assetCreateMap(uid, asset))
            }
            batch.commit().awaitTask()
            Result.success(starter.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAsset(asset: TechnicalAsset): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/assets"
        return try {
            val uid = requireUserId()
            require(asset.assetCode.trim().isNotEmpty() && asset.assetCode.length <= 30) {
                "Mã thiết bị không hợp lệ (1-30 ký tự)."
            }
            require(asset.name.trim().isNotEmpty() && asset.name.length <= 120) {
                "Tên thiết bị không hợp lệ (1-120 ký tự)."
            }
            val col = db.collection("users").document(uid).collection("assets")
            if (asset.id.isBlank()) {
                val docRef = col.document()
                docPath = docRef.path
                docRef.set(assetCreateMap(uid, asset)).awaitTask()
            } else {
                val docRef = col.document(asset.id)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "assetCode" to asset.assetCode.trim().take(30),
                        "name" to asset.name.trim().take(120),
                        "displayCode" to asset.displayCode.trim().take(60),
                        "systemIndex" to asset.systemIndex.coerceIn(1L, 20L),
                        "systemName" to asset.systemName.trim().take(100),
                        "location" to asset.location.trim().take(100),
                        "model" to asset.model.trim().take(100),
                        "serial" to asset.serial.trim().take(100),
                        "manufactureYear" to asset.manufactureYear.trim().take(20),
                        "cycleDays" to asset.cycleDays.coerceIn(1L, 3650L),
                        "maintenanceCount" to asset.maintenanceCount.coerceAtLeast(0L),
                        "repairCount" to asset.repairCount.coerceAtLeast(0L),
                        "lastMaintainedDate" to asset.lastMaintainedDate.trim().take(20),
                        "nextDueDate" to asset.nextDueDate.trim().take(20),
                        "status" to AssetStatus.fromRaw(asset.status).name,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveOperationLog(log: OperationLog): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/operationLogs"
        return try {
            val uid = requireUserId()
            require(log.logDate.length == 10) { "Ngày ghi sổ phải theo định dạng YYYY-MM-DD." }
            require(log.formId.isNotBlank() && log.formCode.isNotBlank()) { "Thiếu thông tin biểu mẫu." }
            val col = db.collection("users").document(uid).collection("operationLogs")
            val sanitizedReadings = log.readings.entries
                .filter { it.value.isNotBlank() }
                .take(40)
                .associate { it.key to it.value.take(120) }
            val sanitizedAiKeys = log.aiSuggestedKeys.distinct().take(40)

            if (log.id.isBlank()) {
                val docRef = col.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "formId" to log.formId.take(64),
                        "formCode" to log.formCode.take(40),
                        "formTitle" to log.formTitle.take(120),
                        "systemName" to log.systemName.take(100),
                        "logDate" to log.logDate,
                        "logTime" to log.logTime.take(10),
                        "checkedBy" to log.checkedBy.trim().take(80),
                        "readings" to sanitizedReadings,
                        "aiSuggestedKeys" to sanitizedAiKeys,
                        "abnormalFlag" to log.abnormalFlag,
                        "abnormalSummary" to log.abnormalSummary.take(300),
                        "note" to log.note.trim().take(500),
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).awaitTask()
            } else {
                val docRef = col.document(log.id)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "logDate" to log.logDate,
                        "logTime" to log.logTime.take(10),
                        "checkedBy" to log.checkedBy.trim().take(80),
                        "readings" to sanitizedReadings,
                        "aiSuggestedKeys" to sanitizedAiKeys,
                        "abnormalFlag" to log.abnormalFlag,
                        "abnormalSummary" to log.abnormalSummary.take(300),
                        "note" to log.note.trim().take(500),
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createWorkOrder(wo: WorkOrder): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workOrders"
        return try {
            val uid = requireUserId()
            require(wo.title.trim().isNotEmpty() && wo.title.length <= 140) {
                "Tiêu đề phiếu công việc không hợp lệ."
            }
            val docRef = db.collection("users").document(uid).collection("workOrders").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "assetId" to wo.assetId.take(128),
                    "assetName" to wo.assetName.trim().ifBlank { "Thiết bị kỹ thuật" }.take(120),
                    "systemName" to wo.systemName.trim().ifBlank { "HỆ THỐNG CHILLER" }.take(100),
                    "title" to wo.title.trim().take(140),
                    "woType" to WorkOrderType.fromRaw(wo.woType).name,
                    "priority" to WorkOrderPriority.fromRaw(wo.priority).name,
                    "status" to WorkOrderStatus.OPEN.name,
                    "assigneeName" to wo.assigneeName.trim().take(80),
                    "dueDate" to wo.dueDate.trim().take(20),
                    "checklistItems" to wo.checklistItems.take(30),
                    "completedChecklistItems" to emptyList<String>(),
                    "note" to wo.note.trim().take(500),
                    "updatedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWorkOrderChecklist(
        woId: String,
        status: WorkOrderStatus,
        completedItems: List<String>,
        note: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workOrders/$woId"
        return try {
            val uid = requireUserId()
            require(woId.isNotBlank()) { "Thiếu mã phiếu công việc." }
            val docRef = db.collection("users").document(uid).collection("workOrders").document(woId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "completedChecklistItems" to completedItems.distinct().take(30),
                    "note" to note.trim().take(500),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWorkOrderChecklistItem(
        woId: String,
        checklistItem: String,
        done: Boolean = true,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workOrders/$woId"
        return try {
            val uid = requireUserId()
            require(woId.isNotBlank()) { "Thiếu mã phiếu công việc." }
            require(checklistItem.isNotBlank()) { "Thiếu mục checklist cần cập nhật." }
            val docRef = db.collection("users").document(uid).collection("workOrders").document(woId)
            docPath = docRef.path
            val snapshot = docRef.get().awaitTask()
            val wo = snapshot.toObject(WorkOrder::class.java)
                ?: return Result.failure(IllegalStateException("Không tìm thấy phiếu công việc."))
            if (wo.status == WorkOrderStatus.COMPLETED.name || wo.status == WorkOrderStatus.CANCELLED.name) {
                return Result.failure(IllegalStateException("Phiếu công việc đã đóng, không thể sửa."))
            }
            val updated = wo.completedChecklistItems.toMutableList()
            if (done) {
                if (!updated.contains(checklistItem)) updated.add(checklistItem)
            } else {
                updated.remove(checklistItem)
            }
            val nextStatus = if (updated.isEmpty()) WorkOrderStatus.OPEN else WorkOrderStatus.IN_PROGRESS
            docRef.update(
                mapOf(
                    "status" to nextStatus.name,
                    "completedChecklistItems" to updated.distinct().take(30),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun completeWorkOrder(wo: WorkOrder, linkedAsset: TechnicalAsset?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workOrders/${wo.id}"
        return try {
            val uid = requireUserId()
            require(wo.id.isNotBlank()) { "Thiếu mã phiếu công việc." }
            val batch = db.batch()
            val woRef = db.collection("users").document(uid).collection("workOrders").document(wo.id)
            docPath = woRef.path
            batch.update(
                woRef,
                mapOf(
                    "status" to WorkOrderStatus.COMPLETED.name,
                    "completedChecklistItems" to wo.checklistItems.take(30),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (linkedAsset != null && linkedAsset.id.isNotBlank()) {
                val today = ScheduleUtils.todayDateKey()
                val nextDue = ScheduleUtils.addDaysToDateKey(today, linkedAsset.cycleDays.toInt())
                val assetRef = db.collection("users").document(uid).collection("assets").document(linkedAsset.id)
                val isRepair = wo.woType == WorkOrderType.CM.name
                batch.update(
                    assetRef,
                    mapOf(
                        "maintenanceCount" to if (isRepair) linkedAsset.maintenanceCount else linkedAsset.maintenanceCount + 1L,
                        "repairCount" to if (isRepair) linkedAsset.repairCount + 1L else linkedAsset.repairCount,
                        "lastMaintainedDate" to today,
                        "nextDueDate" to nextDue,
                        "status" to AssetStatus.OPERATIONAL.name,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun assetCreateMap(uid: String, asset: TechnicalAsset): Map<String, Any> = mapOf(
        "userId" to uid,
        "assetCode" to asset.assetCode.trim().take(30),
        "name" to asset.name.trim().take(120),
        "displayCode" to asset.displayCode.trim().take(60),
        "systemIndex" to asset.systemIndex.coerceIn(1L, 20L),
        "systemName" to asset.systemName.trim().take(100),
        "location" to asset.location.trim().take(100),
        "model" to asset.model.trim().take(100),
        "serial" to asset.serial.trim().take(100),
        "manufactureYear" to asset.manufactureYear.trim().take(20),
        "cycleDays" to asset.cycleDays.coerceIn(1L, 3650L),
        "maintenanceCount" to asset.maintenanceCount.coerceAtLeast(0L),
        "repairCount" to asset.repairCount.coerceAtLeast(0L),
        "lastMaintainedDate" to asset.lastMaintainedDate.trim().take(20),
        "nextDueDate" to asset.nextDueDate.trim().take(20),
        "status" to AssetStatus.fromRaw(asset.status).name,
        "updatedBy" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}
