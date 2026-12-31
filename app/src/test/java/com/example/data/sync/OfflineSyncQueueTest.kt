package com.example.data.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.ConnectivityMonitor
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineSyncQueueTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "xsoft_sync_ops.json").delete()
        File(context.filesDir, "xsoft_offline_queue.json").delete()
    }

    @Test
    fun `enqueue 3 offline ops tracks pendingCount and drain clears queue when online`() = runTest {
        var online = false
        val applied = mutableListOf<String>()
        val executor = object : SyncOpExecutor {
            override suspend fun fetchRemoteUpdatedAt(collection: String, docId: String): Long? = null
            override suspend fun applyOp(op: SyncOp, resolution: Resolution) {
                applied.add(op.docId)
            }
        }

        val queue = OfflineSyncQueue(
            context = context,
            executor = executor,
            clock = Clock.fixed(Instant.ofEpochMilli(1_000_000L), ZoneOffset.UTC),
            delayProvider = {},
            isOnlineProvider = { online },
        )

        queue.enqueue(SyncOp(collection = "assets", docId = "a1", payload = mapOf("status" to "OK"), op = OpType.UPDATE, enqueuedAt = 1_000L))
        queue.enqueue(SyncOp(collection = "assets", docId = "a2", payload = mapOf("status" to "OK"), op = OpType.UPDATE, enqueuedAt = 2_000L))
        queue.enqueue(SyncOp(collection = "workOrders", docId = "w1", payload = mapOf("note" to "Done"), op = OpType.UPDATE, enqueuedAt = 3_000L))
        assertEquals(3, queue.pendingCount.value)

        assertEquals(0, queue.drain())
        assertEquals(3, queue.pendingCount.value)

        online = true
        val processed = queue.drain()
        assertEquals(3, processed)
        assertEquals(0, queue.pendingCount.value)
        assertEquals(listOf("a1", "a2", "w1"), applied)
    }

    @Test
    fun `failing op stops at MAX_SYNC_ATTEMPTS as FAILED without blocking subsequent ops`() = runTest {
        val backoffDelays = mutableListOf<Long>()
        val executor = object : SyncOpExecutor {
            override suspend fun fetchRemoteUpdatedAt(collection: String, docId: String): Long? = null
            override suspend fun applyOp(op: SyncOp, resolution: Resolution) {
                if (op.docId == "bad") throw IllegalStateException("Transient server error")
            }
        }

        val queue = OfflineSyncQueue(
            context = context,
            executor = executor,
            delayProvider = { backoffDelays.add(it) },
            isOnlineProvider = { true },
        )

        queue.enqueue(SyncOp(collection = "assets", docId = "bad", payload = emptyMap(), op = OpType.UPDATE, enqueuedAt = 100L))
        queue.enqueue(SyncOp(collection = "assets", docId = "good", payload = emptyMap(), op = OpType.UPDATE, enqueuedAt = 200L))

        queue.drain()

        val ops = queue.listSyncOps().associateBy { it.docId }
        assertEquals(OfflineQueueStatus.FAILED, ops["bad"]?.status)
        assertEquals(MAX_SYNC_ATTEMPTS, ops["bad"]?.attempts)
        assertEquals(OfflineQueueStatus.SYNCED, ops["good"]?.status)
        assertEquals(MAX_SYNC_ATTEMPTS - 1, backoffDelays.size)
        assertTrue(backoffDelays.zipWithNext().all { (a, b) -> b >= a })
    }

    @Test
    fun `newer server timestamp resolves conflict as SKIP and marks op CONFLICT`() = runTest {
        var applied = false
        val executor = object : SyncOpExecutor {
            override suspend fun fetchRemoteUpdatedAt(collection: String, docId: String): Long? = 50_000L
            override suspend fun applyOp(op: SyncOp, resolution: Resolution) {
                applied = true
            }
        }

        val queue = OfflineSyncQueue(
            context = context,
            executor = executor,
            delayProvider = {},
            isOnlineProvider = { true },
        )

        queue.enqueue(SyncOp(collection = "assets", docId = "conflict_1", payload = emptyMap(), op = OpType.UPDATE, enqueuedAt = 10_000L))
        queue.drain()

        val ops = queue.listSyncOps()
        assertEquals(OfflineQueueStatus.CONFLICT, ops.single().status)
        assertEquals(false, applied)
        assertEquals(0, queue.pendingCount.value)
    }

    @Test
    fun `interrupted drain persists state and resumes remaining ops on restart`() = runTest {
        var online = true
        val appliedBeforeKill = mutableListOf<String>()
        val executorBeforeKill = object : SyncOpExecutor {
            override suspend fun fetchRemoteUpdatedAt(collection: String, docId: String): Long? = null
            override suspend fun applyOp(op: SyncOp, resolution: Resolution) {
                appliedBeforeKill.add(op.docId)
                // Simulate connectivity drop / process kill after first op succeeds
                online = false
            }
        }

        val queueBeforeKill = OfflineSyncQueue(
            context = context,
            executor = executorBeforeKill,
            delayProvider = {},
            isOnlineProvider = { online },
        )

        queueBeforeKill.enqueue(SyncOp(collection = "assets", docId = "k1", payload = mapOf("s" to "1"), op = OpType.UPDATE, enqueuedAt = 1_000L))
        queueBeforeKill.enqueue(SyncOp(collection = "assets", docId = "k2", payload = mapOf("s" to "2"), op = OpType.UPDATE, enqueuedAt = 2_000L))
        queueBeforeKill.enqueue(SyncOp(collection = "assets", docId = "k3", payload = mapOf("s" to "3"), op = OpType.UPDATE, enqueuedAt = 3_000L))

        val processedBeforeKill = queueBeforeKill.drain()
        assertEquals(1, processedBeforeKill)
        assertEquals(listOf("k1"), appliedBeforeKill)
        assertEquals(2, queueBeforeKill.pendingCount.value)

        // Simulate app restart with a brand-new OfflineSyncQueue instance reading persisted disk state
        val appliedAfterRestart = mutableListOf<String>()
        val executorAfterRestart = object : SyncOpExecutor {
            override suspend fun fetchRemoteUpdatedAt(collection: String, docId: String): Long? = null
            override suspend fun applyOp(op: SyncOp, resolution: Resolution) {
                appliedAfterRestart.add(op.docId)
            }
        }

        val restartedQueue = OfflineSyncQueue(
            context = context,
            executor = executorAfterRestart,
            delayProvider = {},
            isOnlineProvider = { true },
        )

        assertEquals(2, restartedQueue.pendingCount.value)
        val processedAfterRestart = restartedQueue.drain()
        assertEquals(2, processedAfterRestart)
        assertEquals(listOf("k2", "k3"), appliedAfterRestart)
        assertEquals(0, restartedQueue.pendingCount.value)
    }

    @Test
    fun `enqueue stamps clock when enqueuedAt non-positive and persists null payload values`() = runTest {
        val queue = OfflineSyncQueue(
            context = context,
            executor = null,
            clock = Clock.fixed(Instant.ofEpochMilli(777_000L), ZoneOffset.UTC),
            isOnlineProvider = { true },
        )

        val persisted = queue.enqueue(
            SyncOp(
                collection = "assets",
                docId = "null_val",
                payload = mapOf("note" to null, "status" to "OK"),
                op = OpType.CREATE,
                enqueuedAt = 0L,
            ),
        )
        assertEquals(777_000L, persisted.enqueuedAt)
        assertEquals(0, queue.drain()) // null executor returns 0 immediately

        val loaded = queue.listSyncOps().single()
        assertNull(loaded.payload["note"])
        assertEquals("OK", loaded.payload["status"])
        assertEquals(OpType.CREATE, loaded.op)
    }

    @Test
    fun `drain handles remote fetch error, older remote timestamp, and empty queue`() = runTest {
        val resolutions = mutableListOf<Resolution>()
        var failFetch = true
        val executor = object : SyncOpExecutor {
            override suspend fun fetchRemoteUpdatedAt(collection: String, docId: String): Long? {
                if (failFetch) throw RuntimeException("offline fetch")
                return 100L
            }

            override suspend fun applyOp(op: SyncOp, resolution: Resolution) {
                resolutions.add(resolution)
            }
        }

        val queue = OfflineSyncQueue(
            context = context,
            executor = executor,
            delayProvider = {},
            isOnlineProvider = { true },
        )

        assertEquals(0, queue.drain()) // empty queue

        queue.enqueue(SyncOp(collection = "assets", docId = "err_fetch", payload = emptyMap(), op = OpType.UPDATE, enqueuedAt = 500L))
        assertEquals(1, queue.drain())

        failFetch = false
        queue.enqueue(SyncOp(collection = "assets", docId = "older_remote", payload = emptyMap(), op = OpType.UPDATE, enqueuedAt = 500L))
        assertEquals(1, queue.drain())

        assertEquals(listOf(Resolution.APPLY, Resolution.APPLY), resolutions)
    }

    @Test
    fun `drain handles op already at MAX_SYNC_ATTEMPTS and corrupted blank ops file`() = runTest {
        val opsFile = File(context.filesDir, "xsoft_sync_ops.json")
        opsFile.writeText("   ")
        val executor = object : SyncOpExecutor {
            override suspend fun fetchRemoteUpdatedAt(collection: String, docId: String): Long? = 10L
            override suspend fun applyOp(op: SyncOp, resolution: Resolution) {}
        }
        val queue = OfflineSyncQueue(context = context, executor = executor, delayProvider = {}, isOnlineProvider = { true })
        assertTrue(queue.listSyncOps().isEmpty())

        queue.enqueue(
            SyncOp(
                collection = "assets",
                docId = "exhausted",
                payload = emptyMap(),
                op = OpType.UPDATE,
                enqueuedAt = 100L,
                attempts = MAX_SYNC_ATTEMPTS,
            ),
        )
        assertEquals(0, queue.drain())
        assertEquals(MAX_SYNC_ATTEMPTS, queue.listSyncOps().single().attempts)
    }

    @Test
    fun `readOpsUnsafe falls back for unknown enum values and missing fields`() = runTest {
        val opsFile = File(context.filesDir, "xsoft_sync_ops.json")
        opsFile.writeText(
            """[{"id":"x1","collection":"assets","docId":"d1","op":"UNKNOWN_OP","status":"UNKNOWN_STATUS","lastError":"boom"}]""",
        )
        val queue = OfflineSyncQueue(context = context, isOnlineProvider = { true })
        val op = queue.listSyncOps().single()
        assertEquals(OpType.UPDATE, op.op)
        assertEquals(OfflineQueueStatus.PENDING, op.status)
        assertEquals("boom", op.lastError)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `start observes connectivity changes and stop cancels job`() = runTest {
        val onlineFlow = MutableSharedFlow<Boolean>()
        val monitor = mockk<ConnectivityMonitor>(relaxed = true)
        every { monitor.observeOnlineStatus() } returns onlineFlow
        every { monitor.isCurrentlyOnline() } returns true

        val applied = java.util.Collections.synchronizedList(mutableListOf<String>())
        val firstApplied = kotlinx.coroutines.CompletableDeferred<Unit>()
        val executor = object : SyncOpExecutor {
            override suspend fun fetchRemoteUpdatedAt(collection: String, docId: String): Long? = null
            override suspend fun applyOp(op: SyncOp, resolution: Resolution) {
                applied.add(op.docId)
                firstApplied.complete(Unit)
            }
        }
        val queue = OfflineSyncQueue(
            context = context,
            connectivity = monitor,
            executor = executor,
            delayProvider = {},
        )
        queue.enqueue(SyncOp(collection = "assets", docId = "conn1", payload = emptyMap(), op = OpType.UPDATE, enqueuedAt = 10L))

        queue.start(backgroundScope)
        queue.start(backgroundScope) // idempotent when already active
        onlineFlow.emit(false)
        runCurrent()
        assertTrue(applied.isEmpty())

        onlineFlow.emit(true)
        runCurrent()
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            kotlinx.coroutines.withTimeout(5_000L) { firstApplied.await() }
        }
        assertEquals(listOf("conn1"), applied.toList())

        queue.stop()
        queue.enqueue(SyncOp(collection = "assets", docId = "conn2", payload = emptyMap(), op = OpType.UPDATE, enqueuedAt = 20L))
        onlineFlow.emit(false)
        onlineFlow.emit(true)
        runCurrent()
        assertEquals(listOf("conn1"), applied.toList())
    }

    @Test
    fun `start without connectivity monitor is a safe no-op`() = runTest {
        val queue = OfflineSyncQueue(context = context, connectivity = null, isOnlineProvider = { true })
        queue.start(backgroundScope)
        queue.stop()
        assertEquals(0, queue.pendingCount.value)
    }

    @Test
    fun `submission queue API supports enqueue, listPending, listAll, updateStatus, and pruneSynced`() = runTest {
        val queue = OfflineSyncQueue(context = context)
        assertTrue(queue.listAll().isEmpty())

        File(context.filesDir, "xsoft_offline_queue.json").writeText("   ")
        assertTrue(queue.listAll().isEmpty())

        val e1 = queue.enqueue(
            formVersionId = "bm_04_03_03",
            templateName = "Chiller Log",
            payloadJson = """{"t":"7.0"}""",
            attachmentPaths = listOf("/tmp/a.jpg"),
            clientUpdatedAtIso = "2026-12-29T08:00:00Z",
        )
        val e2 = queue.enqueue(
            formVersionId = "bm_04_03_04",
            templateName = "Pump Log",
            payloadJson = """{"p":"4.2"}""",
            attachmentPaths = emptyList(),
            clientUpdatedAtIso = "2026-12-29T09:00:00Z",
        )
        assertEquals(64, e1.idempotencyKey.length)
        assertEquals(2, queue.listPending().size)

        queue.updateStatus(e1.localId, OfflineQueueStatus.FAILED, errorMessage = "timeout", incrementAttempt = true)
        queue.updateStatus(e2.localId, OfflineQueueStatus.SYNCED, errorMessage = null, incrementAttempt = false)

        val allAfter = queue.listAll().associateBy { it.localId }
        assertEquals(1, allAfter[e1.localId]?.attempts)
        assertEquals("timeout", allAfter[e1.localId]?.lastError)
        assertEquals(0, allAfter[e2.localId]?.attempts)
        assertNull(allAfter[e2.localId]?.lastError)
        assertEquals(1, queue.listPending().size)

        val pruned = queue.pruneSynced()
        assertEquals(1, pruned)
        assertEquals(listOf(e1.localId), queue.listAll().map { it.localId })

        assertNotNull(computeSyncBackoffMs(-1))
        assertEquals(BASE_BACKOFF_MS, computeSyncBackoffMs(-1))
        assertEquals(MAX_BACKOFF_MS, computeSyncBackoffMs(20))
    }
}
