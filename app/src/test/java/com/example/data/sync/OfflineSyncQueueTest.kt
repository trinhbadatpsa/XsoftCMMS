package com.example.data.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
}
