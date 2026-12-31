package com.example.data.repository

import com.example.data.export.FirestoreRulesValidator
import com.example.data.sync.OpType
import com.example.data.sync.Resolution
import com.example.data.sync.SyncConflictResolver
import com.example.data.sync.SyncOp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CmmsRepositoryValidationTest {

    @Test
    fun `FirestoreRulesValidator enforces ownership and document field bounds`() {
        assertFalse(FirestoreRulesValidator.requireOwner(null, "alice").allowed)
        assertFalse(FirestoreRulesValidator.requireOwner("bob", "alice").allowed)
        assertTrue(FirestoreRulesValidator.requireOwner("alice", "alice").allowed)

        assertFalse(FirestoreRulesValidator.validateAssetName("   ").allowed)
        assertFalse(FirestoreRulesValidator.validateAssetName("A".repeat(121)).allowed)
        assertTrue(FirestoreRulesValidator.validateAssetName("Chiller Daikin 350RT").allowed)

        assertFalse(FirestoreRulesValidator.validateWorkOrderTitle("").allowed)
        assertFalse(FirestoreRulesValidator.validateWorkOrderTitle("W".repeat(141)).allowed)
        assertTrue(FirestoreRulesValidator.validateWorkOrderTitle("Bảo trì định kỳ Chiller 1").allowed)
    }

    @Test
    fun `SyncConflictResolver picks SKIP when remote is newer and APPLY otherwise`() {
        val op = SyncOp(
            collection = "workOrders",
            docId = "wo_1",
            payload = mapOf("updatedBy" to "alice"),
            op = OpType.UPDATE,
            enqueuedAt = 1_000L,
        )
        assertEquals(Resolution.SKIP, SyncConflictResolver.resolve(op, remoteUpdatedAt = 2_000L))
        assertEquals(Resolution.MERGE_FIELDS, SyncConflictResolver.resolve(op, remoteUpdatedAt = 1_000L))
        assertEquals(Resolution.APPLY, SyncConflictResolver.resolve(op, remoteUpdatedAt = 500L))
    }

    @Test
    fun `SyncConflictResolver applies CREATE and DELETE when timestamps tie and skips when remote newer`() {
        val createOp = SyncOp(
            collection = "assets",
            docId = "a_new",
            payload = emptyMap(),
            op = OpType.CREATE,
            enqueuedAt = 1_000L,
        )
        val deleteOp = SyncOp(
            collection = "assets",
            docId = "a_del",
            payload = emptyMap(),
            op = OpType.DELETE,
            enqueuedAt = 1_000L,
        )
        assertEquals(Resolution.APPLY, SyncConflictResolver.resolve(createOp, remoteUpdatedAt = 1_000L))
        assertEquals(Resolution.APPLY, SyncConflictResolver.resolve(deleteOp, remoteUpdatedAt = 1_000L))
        assertEquals(Resolution.SKIP, SyncConflictResolver.resolve(createOp, remoteUpdatedAt = 1_500L))
        assertEquals(Resolution.SKIP, SyncConflictResolver.resolve(deleteOp, remoteUpdatedAt = 1_500L))
    }
}
