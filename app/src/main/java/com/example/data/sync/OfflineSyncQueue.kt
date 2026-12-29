package com.example.data.sync

import android.content.Context
import com.example.util.AppLog
import com.example.util.ConnectivityMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.time.Clock
import java.util.UUID
import kotlin.math.min
import kotlin.math.pow

private const val TAG = "OfflineSyncQueue"
const val MAX_SYNC_ATTEMPTS = 5
const val BASE_BACKOFF_MS = 500L
const val MAX_BACKOFF_MS = 30_000L

enum class OfflineQueueStatus { PENDING, SYNCING, CONFLICT, FAILED, SYNCED }

enum class OpType { CREATE, UPDATE, DELETE }

data class SyncOp(
    val id: String = UUID.randomUUID().toString(),
    val collection: String,
    val docId: String,
    val payload: Map<String, Any?>,
    val op: OpType,
    val enqueuedAt: Long,
    val attempts: Int = 0,
    val status: OfflineQueueStatus = OfflineQueueStatus.PENDING,
    val lastError: String? = null,
)

interface SyncOpExecutor {
    suspend fun fetchRemoteUpdatedAt(collection: String, docId: String): Long?
    suspend fun applyOp(op: SyncOp, resolution: Resolution)
}

data class OfflineSubmissionEntry(
    val localId: String,
    val formVersionId: String,
    val templateName: String,
    val payloadJson: String,
    val attachmentPaths: List<String>,
    val clientUpdatedAtIso: String,
    val idempotencyKey: String,
    val status: OfflineQueueStatus = OfflineQueueStatus.PENDING,
    val attempts: Int = 0,
    val lastError: String? = null,
)

fun computeSyncBackoffMs(attempts: Int): Long {
    val safeAttempts = attempts.coerceAtLeast(0)
    val raw = (BASE_BACKOFF_MS * 2.0.pow(safeAttempts.toDouble())).toLong()
    return min(raw, MAX_BACKOFF_MS)
}

class OfflineSyncQueue(
    private val context: Context,
    private val connectivity: ConnectivityMonitor? = null,
    private val executor: SyncOpExecutor? = null,
    private val clock: Clock = Clock.systemUTC(),
    private val delayProvider: suspend (Long) -> Unit = { delay(it) },
    private val isOnlineProvider: () -> Boolean = { connectivity?.isCurrentlyOnline() ?: true },
    private val queueCrypto: SyncQueueCrypto = SyncQueueCrypto(),
) {

    private val mutex = Mutex()
    private val opMutex = Mutex()
    private var monitorJob: Job? = null

    private val _pendingCount = MutableStateFlow(0)
    val pendingCount: StateFlow<Int> = _pendingCount.asStateFlow()

    private val queueFile: File
        get() = File(context.filesDir, "xsoft_offline_queue.json")

    private val opsFile: File
        get() = File(context.filesDir, "xsoft_sync_ops.json")

    init {
        refreshPendingCountSync()
    }

    // --- New P-07 SyncOp queue with exponential backoff + conflict resolution ---

    suspend fun enqueue(op: SyncOp): SyncOp = withContext(Dispatchers.IO) {
        val persisted = if (op.enqueuedAt <= 0L) op.copy(enqueuedAt = clock.millis()) else op
        opMutex.withLock {
            val all = readOpsUnsafe().toMutableList()
            all.add(persisted)
            writeOpsUnsafe(all)
            updatePendingCountUnsafe(all)
        }
        persisted
    }

    suspend fun listSyncOps(): List<SyncOp> = withContext(Dispatchers.IO) {
        opMutex.withLock { readOpsUnsafe() }
    }

    fun start(scope: CoroutineScope) {
        if (monitorJob?.isActive == true) return
        val onlineFlow = connectivity?.observeOnlineStatus() ?: return
        monitorJob = scope.launch {
            onlineFlow
                .distinctUntilChanged()
                .filter { it }
                .collect {
                    drain()
                }
        }
    }

    fun stop() {
        monitorJob?.cancel()
        monitorJob = null
    }

    suspend fun drain(): Int = withContext(Dispatchers.IO) {
        val activeExecutor = executor ?: return@withContext 0
        if (!isOnlineProvider()) return@withContext 0

        var processed = 0
        val snapshot = opMutex.withLock {
            readOpsUnsafe()
                .filter { it.status == OfflineQueueStatus.PENDING }
                .sortedBy { it.enqueuedAt }
        }

        for (op in snapshot) {
            if (!isOnlineProvider()) break

            val remoteUpdatedAt = runCatching {
                activeExecutor.fetchRemoteUpdatedAt(op.collection, op.docId)
            }.getOrNull()

            if (remoteUpdatedAt != null) {
                val resolution = SyncConflictResolver.resolve(op, remoteUpdatedAt)
                if (resolution == Resolution.SKIP) {
                    AppLog.i(TAG, "Conflict resolved SKIP for ${op.collection}/${op.docId} (remote=$remoteUpdatedAt > local=${op.enqueuedAt})")
                    updateOpState(op.id, OfflineQueueStatus.CONFLICT, error = "Bản ghi trên máy chủ mới hơn.")
                    processed++
                    continue
                }
                val succeeded = executeWithBackoff(op, resolution, activeExecutor)
                if (succeeded) processed++
            } else {
                val succeeded = executeWithBackoff(op, Resolution.APPLY, activeExecutor)
                if (succeeded) processed++
            }
        }
        processed
    }

    private suspend fun executeWithBackoff(
        op: SyncOp,
        resolution: Resolution,
        activeExecutor: SyncOpExecutor,
    ): Boolean {
        var currentAttempts = op.attempts
        while (currentAttempts < MAX_SYNC_ATTEMPTS) {
            try {
                activeExecutor.applyOp(op.copy(attempts = currentAttempts), resolution)
                updateOpState(op.id, OfflineQueueStatus.SYNCED, attempts = currentAttempts + 1, error = null)
                return true
            } catch (e: Exception) {
                currentAttempts++
                val backoffMs = computeSyncBackoffMs(currentAttempts)
                AppLog.w(TAG, "Sync failed for ${op.id} (attempt $currentAttempts/$MAX_SYNC_ATTEMPTS), backoff=${backoffMs}ms", e)
                if (currentAttempts >= MAX_SYNC_ATTEMPTS) {
                    updateOpState(op.id, OfflineQueueStatus.FAILED, attempts = currentAttempts, error = e.message)
                    return false
                }
                updateOpState(op.id, OfflineQueueStatus.PENDING, attempts = currentAttempts, error = e.message)
                delayProvider(backoffMs)
            }
        }
        return false
    }

    private suspend fun updateOpState(
        opId: String,
        status: OfflineQueueStatus,
        attempts: Int? = null,
        error: String? = null,
    ) {
        opMutex.withLock {
            val updated = readOpsUnsafe().map { item ->
                if (item.id == opId) {
                    item.copy(
                        status = status,
                        attempts = attempts ?: item.attempts,
                        lastError = error,
                    )
                } else {
                    item
                }
            }
            writeOpsUnsafe(updated)
            updatePendingCountUnsafe(updated)
        }
    }

    private fun refreshPendingCountSync() {
        val ops = runCatching { readOpsUnsafe() }.getOrDefault(emptyList())
        updatePendingCountUnsafe(ops)
    }

    private fun updatePendingCountUnsafe(allOps: List<SyncOp>) {
        _pendingCount.value = allOps.count { it.status == OfflineQueueStatus.PENDING }
    }

    private fun readOpsUnsafe(): List<SyncOp> {
        if (!opsFile.exists()) return emptyList()
        val raw = runCatching { queueCrypto.readText(opsFile) }.getOrNull().orEmpty()
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            val payloadObj = obj.optJSONObject("payload") ?: JSONObject()
            val payload = linkedMapOf<String, Any?>()
            payloadObj.keys().forEach { key ->
                payload[key] = if (payloadObj.isNull(key)) null else payloadObj.get(key)
            }
            SyncOp(
                id = obj.getString("id"),
                collection = obj.getString("collection"),
                docId = obj.getString("docId"),
                payload = payload,
                op = OpType.entries.firstOrNull { it.name == obj.optString("op") } ?: OpType.UPDATE,
                enqueuedAt = obj.optLong("enqueuedAt", 0L),
                attempts = obj.optInt("attempts", 0),
                status = OfflineQueueStatus.entries.firstOrNull { it.name == obj.optString("status") } ?: OfflineQueueStatus.PENDING,
                lastError = obj.optString("lastError").ifBlank { null },
            )
        }
    }

    private fun writeOpsUnsafe(items: List<SyncOp>) {
        val arr = JSONArray()
        items.forEach { item ->
            val payloadObj = JSONObject()
            item.payload.forEach { (k, v) ->
                payloadObj.put(k, v ?: JSONObject.NULL)
            }
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("collection", item.collection)
                    put("docId", item.docId)
                    put("payload", payloadObj)
                    put("op", item.op.name)
                    put("enqueuedAt", item.enqueuedAt)
                    put("attempts", item.attempts)
                    put("status", item.status.name)
                    put("lastError", item.lastError ?: "")
                },
            )
        }
        queueCrypto.writeText(opsFile, arr.toString(2))
    }

    // --- Existing submission queue API preserved unchanged ---

    suspend fun enqueue(
        formVersionId: String,
        templateName: String,
        payloadJson: String,
        attachmentPaths: List<String>,
        clientUpdatedAtIso: String,
    ): OfflineSubmissionEntry = withContext(Dispatchers.IO) {
        val localId = UUID.randomUUID().toString()
        val idempotencyKey = sha256Hex("$localId:$formVersionId:$payloadJson")
        val entry = OfflineSubmissionEntry(
            localId = localId,
            formVersionId = formVersionId,
            templateName = templateName,
            payloadJson = payloadJson,
            attachmentPaths = attachmentPaths,
            clientUpdatedAtIso = clientUpdatedAtIso,
            idempotencyKey = idempotencyKey,
        )
        mutex.withLock {
            val all = readAllUnsafe().toMutableList()
            all.add(entry)
            writeAllUnsafe(all)
        }
        entry
    }

    suspend fun listPending(): List<OfflineSubmissionEntry> = withContext(Dispatchers.IO) {
        mutex.withLock {
            readAllUnsafe().filter {
                it.status == OfflineQueueStatus.PENDING || it.status == OfflineQueueStatus.FAILED
            }
        }
    }

    suspend fun listAll(): List<OfflineSubmissionEntry> = withContext(Dispatchers.IO) {
        mutex.withLock { readAllUnsafe() }
    }

    suspend fun updateStatus(
        localId: String,
        status: OfflineQueueStatus,
        errorMessage: String? = null,
        incrementAttempt: Boolean = false,
    ) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val updated = readAllUnsafe().map { item ->
                if (item.localId == localId) {
                    item.copy(
                        status = status,
                        attempts = if (incrementAttempt) item.attempts + 1 else item.attempts,
                        lastError = errorMessage,
                    )
                } else {
                    item
                }
            }
            writeAllUnsafe(updated)
        }
    }

    suspend fun pruneSynced(): Int = withContext(Dispatchers.IO) {
        mutex.withLock {
            val all = readAllUnsafe()
            val remaining = all.filter { it.status != OfflineQueueStatus.SYNCED }
            writeAllUnsafe(remaining)
            all.size - remaining.size
        }
    }

    private fun readAllUnsafe(): List<OfflineSubmissionEntry> {
        if (!queueFile.exists()) return emptyList()
        val raw = runCatching { queueFile.readText() }.getOrNull().orEmpty()
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            val attArr = obj.optJSONArray("attachmentPaths") ?: JSONArray()
            val paths = (0 until attArr.length()).map { i -> attArr.getString(i) }
            OfflineSubmissionEntry(
                localId = obj.getString("localId"),
                formVersionId = obj.getString("formVersionId"),
                templateName = obj.optString("templateName", "Checklist"),
                payloadJson = obj.getString("payloadJson"),
                attachmentPaths = paths,
                clientUpdatedAtIso = obj.getString("clientUpdatedAtIso"),
                idempotencyKey = obj.getString("idempotencyKey"),
                status = OfflineQueueStatus.valueOf(obj.optString("status", "PENDING")),
                attempts = obj.optInt("attempts", 0),
                lastError = obj.optString("lastError").ifBlank { null },
            )
        }
    }

    private fun writeAllUnsafe(items: List<OfflineSubmissionEntry>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("localId", item.localId)
                    put("formVersionId", item.formVersionId)
                    put("templateName", item.templateName)
                    put("payloadJson", item.payloadJson)
                    put("attachmentPaths", JSONArray(item.attachmentPaths))
                    put("clientUpdatedAtIso", item.clientUpdatedAtIso)
                    put("idempotencyKey", item.idempotencyKey)
                    put("status", item.status.name)
                    put("attempts", item.attempts)
                    put("lastError", item.lastError ?: "")
                },
            )
        }
        queueFile.writeText(arr.toString(2))
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
