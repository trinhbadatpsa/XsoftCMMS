package com.example.data.repository

import com.example.data.firestore.firestoreExceptionToUiMessage
import com.example.data.model.AssetStatus
import com.example.data.model.OperationLog
import com.example.data.model.TechnicalAsset
import com.example.data.model.WorkOrder
import com.example.data.model.WorkOrderPriority
import com.example.data.model.WorkOrderStatus
import com.example.data.model.WorkOrderType
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertFalse
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CmmsRepositoryTest {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var user: FirebaseUser
    private lateinit var usersCol: CollectionReference
    private lateinit var userDoc: DocumentReference
    private lateinit var assetsCol: CollectionReference
    private lateinit var logsCol: CollectionReference
    private lateinit var workOrdersCol: CollectionReference
    private lateinit var repo: CmmsRepository

    private val uid = "uid_engineer_1"

    private fun <T> immediateTask(value: T): Task<T> {
        val task = mockk<Task<T>>(relaxed = true)
        every { task.addOnSuccessListener(any()) } answers {
            firstArg<OnSuccessListener<in T>>().onSuccess(value)
            task
        }
        every { task.addOnFailureListener(any()) } returns task
        every { task.addOnCanceledListener(any()) } returns task
        return task
    }

    private fun <T> failingTask(ex: Exception): Task<T> {
        val task = mockk<Task<T>>(relaxed = true)
        every { task.addOnSuccessListener(any()) } returns task
        every { task.addOnFailureListener(any()) } answers {
            firstArg<OnFailureListener>().onFailure(ex)
            task
        }
        every { task.addOnCanceledListener(any()) } returns task
        return task
    }

    @Before
    fun setUp() {
        db = mockk(relaxed = true)
        auth = mockk(relaxed = true)
        user = mockk(relaxed = true)
        usersCol = mockk(relaxed = true)
        userDoc = mockk(relaxed = true)
        assetsCol = mockk(relaxed = true)
        logsCol = mockk(relaxed = true)
        workOrdersCol = mockk(relaxed = true)

        mockkStatic(FirebaseAuth::class)
        every { FirebaseAuth.getInstance() } returns auth

        every { auth.currentUser } returns user
        every { user.uid } returns uid
        every { db.collection("users") } returns usersCol
        every { usersCol.document(uid) } returns userDoc
        every { userDoc.collection("assets") } returns assetsCol
        every { userDoc.collection("operationLogs") } returns logsCol
        every { userDoc.collection("workOrders") } returns workOrdersCol

        repo = CmmsRepository(db = db, auth = auth)
    }

    @After
    fun tearDown() {
        unmockkStatic(FirebaseAuth::class)
    }

    @Test
    fun saveAsset_create_stampsUpdatedByAndUserId() = runTest {
        val docRef = mockk<DocumentReference>(relaxed = true)
        val payloadSlot = slot<Map<String, Any>>()
        every { assetsCol.document() } returns docRef
        every { docRef.path } returns "users/$uid/assets/new_asset"
        every { docRef.set(capture(payloadSlot)) } returns immediateTask(null)

        val asset = TechnicalAsset(
            assetCode = "6.1",
            name = "Chiller Daikin #1",
            systemIndex = 6,
            systemName = "HỆ THỐNG CHILLER",
            cycleDays = 90,
            status = AssetStatus.OPERATIONAL.name,
        )

        val result = repo.saveAsset(asset)
        assertTrue(result.isSuccess)
        assertEquals(uid, payloadSlot.captured["userId"])
        assertEquals(uid, payloadSlot.captured["updatedBy"])
        assertEquals("Chiller Daikin #1", payloadSlot.captured["name"])
    }

    @Test
    fun saveAsset_update_stampsUpdatedByAndClampsBounds() = runTest {
        val docRef = mockk<DocumentReference>(relaxed = true)
        val payloadSlot = slot<Map<String, Any>>()
        every { assetsCol.document("asset_42") } returns docRef
        every { docRef.path } returns "users/$uid/assets/asset_42"
        every { docRef.update(capture(payloadSlot)) } returns immediateTask(null)

        val asset = TechnicalAsset(
            id = "asset_42",
            assetCode = "6.2",
            name = "Pump P-02",
            systemIndex = 99,
            systemName = "CHILLER",
            cycleDays = 0,
            maintenanceCount = -5,
            status = "INVALID_STATUS",
        )

        val result = repo.saveAsset(asset)
        assertTrue(result.isSuccess)
        assertEquals(uid, payloadSlot.captured["updatedBy"])
        assertEquals(20L, payloadSlot.captured["systemIndex"])
        assertEquals(1L, payloadSlot.captured["cycleDays"])
        assertEquals(0L, payloadSlot.captured["maintenanceCount"])
        assertEquals(AssetStatus.OPERATIONAL.name, payloadSlot.captured["status"])
    }

    @Test
    fun saveAsset_blankName_returnsValidationFailure() = runTest {
        val asset = TechnicalAsset(assetCode = "6.3", name = "   ")
        val result = repo.saveAsset(asset)
        assertTrue(result.isFailure)
    }

    @Test
    fun saveOperationLog_create_sanitizesReadingsAndStampsUpdatedBy() = runTest {
        val docRef = mockk<DocumentReference>(relaxed = true)
        val payloadSlot = slot<Map<String, Any>>()
        every { logsCol.document() } returns docRef
        every { docRef.path } returns "users/$uid/operationLogs/log_1"
        every { docRef.set(capture(payloadSlot)) } returns immediateTask(null)

        val log = OperationLog(
            formId = "bm_04_03_03",
            formCode = "BM.QT.KT.04.03.03",
            formTitle = "Chiller 1",
            systemName = "CHILLER",
            logDate = "2026-12-29",
            logTime = "08:00",
            readings = mapOf("f1" to "7.2", "empty" to "   "),
            aiSuggestedKeys = listOf("f1", "f1"),
        )

        val result = repo.saveOperationLog(log)
        assertTrue(result.isSuccess)
        assertEquals(uid, payloadSlot.captured["updatedBy"])
        assertEquals(mapOf("f1" to "7.2"), payloadSlot.captured["readings"])
        assertEquals(listOf("f1"), payloadSlot.captured["aiSuggestedKeys"])
    }

    @Test
    fun createWorkOrder_setsInitialOpenStatusAndUpdatedBy() = runTest {
        val docRef = mockk<DocumentReference>(relaxed = true)
        val payloadSlot = slot<Map<String, Any>>()
        every { workOrdersCol.document() } returns docRef
        every { docRef.path } returns "users/$uid/workOrders/wo_1"
        every { docRef.set(capture(payloadSlot)) } returns immediateTask(null)

        val wo = WorkOrder(
            assetId = "asset_42",
            assetName = "Chiller 1",
            title = "PM Quarterly Check",
            woType = WorkOrderType.PM.name,
            priority = WorkOrderPriority.HIGH.name,
            status = WorkOrderStatus.COMPLETED.name, // must be forced to OPEN on create
            checklistItems = listOf("Check pressure"),
        )

        val result = repo.createWorkOrder(wo)
        assertTrue(result.isSuccess)
        assertEquals(WorkOrderStatus.OPEN.name, payloadSlot.captured["status"])
        assertEquals(uid, payloadSlot.captured["updatedBy"])
    }

    @Test
    fun updateWorkOrderChecklistItem_blocksMutationWhenCompleted() = runTest {
        val docRef = mockk<DocumentReference>(relaxed = true)
        val snapshot = mockk<DocumentSnapshot>(relaxed = true)
        every { workOrdersCol.document("wo_done") } returns docRef
        every { docRef.path } returns "users/$uid/workOrders/wo_done"
        every { docRef.get() } returns immediateTask(snapshot)
        every { snapshot.toObject(WorkOrder::class.java) } returns WorkOrder(
            id = "wo_done",
            status = WorkOrderStatus.COMPLETED.name,
            checklistItems = listOf("Step 1"),
        )

        val result = repo.updateWorkOrderChecklistItem("wo_done", "Step 1", done = true)
        assertTrue(result.isFailure)
        verify(exactly = 0) { docRef.update(any<Map<String, Any>>()) }
    }

    @Test
    fun completeWorkOrder_commitsBatchAndIncrementsRepairCountForCm() = runTest {
        val batch = mockk<WriteBatch>(relaxed = true)
        val woRef = mockk<DocumentReference>(relaxed = true)
        val assetRef = mockk<DocumentReference>(relaxed = true)
        val woUpdateSlot = slot<Map<String, Any>>()
        val assetUpdateSlot = slot<Map<String, Any>>()

        every { db.batch() } returns batch
        every { workOrdersCol.document("wo_cm") } returns woRef
        every { woRef.path } returns "users/$uid/workOrders/wo_cm"
        every { assetsCol.document("asset_1") } returns assetRef
        every { batch.update(woRef, capture(woUpdateSlot)) } returns batch
        every { batch.update(assetRef, capture(assetUpdateSlot)) } returns batch
        every { batch.commit() } returns immediateTask(null)

        val wo = WorkOrder(
            id = "wo_cm",
            assetId = "asset_1",
            woType = WorkOrderType.CM.name,
            checklistItems = listOf("Replace seal"),
        )
        val asset = TechnicalAsset(
            id = "asset_1",
            cycleDays = 30,
            maintenanceCount = 4,
            repairCount = 2,
        )

        val result = repo.completeWorkOrder(wo, asset)
        assertTrue(result.isSuccess)
        assertEquals(WorkOrderStatus.COMPLETED.name, woUpdateSlot.captured["status"])
        assertEquals(uid, woUpdateSlot.captured["updatedBy"])
        assertEquals(3L, assetUpdateSlot.captured["repairCount"])
        assertEquals(4L, assetUpdateSlot.captured["maintenanceCount"])
        assertEquals(uid, assetUpdateSlot.captured["updatedBy"])
    }

    @Test
    fun saveAsset_unauthenticatedOrPermissionDenied_mapsErrorMessage() = runTest {
        every { auth.currentUser } returns null
        val unauthResult = repo.saveAsset(TechnicalAsset(assetCode = "1", name = "Pump"))
        assertTrue(unauthResult.isFailure)

        val permEx = mockk<FirebaseFirestoreException>()
        every { permEx.code } returns FirebaseFirestoreException.Code.PERMISSION_DENIED
        every { permEx.cause } returns null
        val uiMsg = firestoreExceptionToUiMessage(permEx)
        assertTrue(uiMsg.contains("quyền", ignoreCase = true))
    }

    @Test
    fun seedStarterAssets_emptyCollection_seedsAndNonEmptyReturnsZero() = runTest {
        val query = mockk<Query>(relaxed = true)
        val snapshot = mockk<QuerySnapshot>(relaxed = true)
        val batch = mockk<WriteBatch>(relaxed = true)
        val docRef = mockk<DocumentReference>(relaxed = true)

        every { assetsCol.limit(1) } returns query
        every { query.get() } returns immediateTask(snapshot)
        every { snapshot.isEmpty } returns true
        every { db.batch() } returns batch
        every { assetsCol.document() } returns docRef
        every { batch.set(docRef, any<Map<String, Any>>()) } returns batch
        every { batch.commit() } returns immediateTask(null)

        val seeded = repo.seedStarterAssets()
        assertTrue(seeded.isSuccess)
        assertTrue((seeded.getOrNull() ?: 0) > 0)

        every { snapshot.isEmpty } returns false
        val already = repo.seedStarterAssets()
        assertEquals(0, already.getOrNull())
    }

    @Test
    fun seedStarterAssets_unauthAndErrorAndCancellation() = runTest {
        every { auth.currentUser } returns null
        assertTrue(repo.seedStarterAssets().isFailure)

        every { auth.currentUser } returns user
        val query = mockk<Query>(relaxed = true)
        every { assetsCol.limit(1) } returns query
        every { query.get() } returns failingTask(RuntimeException("network down"))
        assertTrue(repo.seedStarterAssets().isFailure)

        every { query.get() } returns failingTask(CancellationException("cancelled"))
        var rethrown = false
        try {
            repo.seedStarterAssets()
        } catch (_: CancellationException) {
            rethrown = true
        }
        assertTrue(rethrown)
    }

    @Test
    fun saveAsset_validationBoundsAndFirestoreFailure() = runTest {
        assertTrue(repo.saveAsset(TechnicalAsset(assetCode = "   ", name = "Pump")).isFailure)
        assertTrue(repo.saveAsset(TechnicalAsset(assetCode = "A".repeat(31), name = "Pump")).isFailure)
        assertTrue(repo.saveAsset(TechnicalAsset(assetCode = "1.1", name = "N".repeat(121))).isFailure)

        val docRef = mockk<DocumentReference>(relaxed = true)
        every { assetsCol.document() } returns docRef
        every { docRef.path } returns "users/$uid/assets/fail"
        every { docRef.set(any<Map<String, Any>>()) } returns failingTask(RuntimeException("write fail"))
        assertTrue(repo.saveAsset(TechnicalAsset(assetCode = "1.1", name = "Pump")).isFailure)
    }

    @Test
    fun saveOperationLog_updateAndValidationAndErrorBranches() = runTest {
        assertTrue(repo.saveOperationLog(OperationLog(logDate = "bad", formId = "f", formCode = "c")).isFailure)
        assertTrue(repo.saveOperationLog(OperationLog(logDate = "2026-12-29", formId = "", formCode = "c")).isFailure)
        assertTrue(repo.saveOperationLog(OperationLog(logDate = "2026-12-29", formId = "f", formCode = "")).isFailure)

        every { auth.currentUser } returns null
        assertTrue(repo.saveOperationLog(OperationLog(logDate = "2026-12-29", formId = "f", formCode = "c")).isFailure)

        every { auth.currentUser } returns user
        val docRef = mockk<DocumentReference>(relaxed = true)
        val payloadSlot = slot<Map<String, Any>>()
        every { logsCol.document("log_42") } returns docRef
        every { docRef.path } returns "users/$uid/operationLogs/log_42"
        every { docRef.update(capture(payloadSlot)) } returns immediateTask(null)

        val updateResult = repo.saveOperationLog(
            OperationLog(
                id = "log_42",
                formId = "bm_04",
                formCode = "BM.04",
                logDate = "2026-12-29",
                readings = mapOf("k1" to "10", "blank" to ""),
            ),
        )
        assertTrue(updateResult.isSuccess)
        assertEquals(uid, payloadSlot.captured["updatedBy"])

        every { docRef.update(any<Map<String, Any>>()) } returns failingTask(RuntimeException("boom"))
        assertTrue(
            repo.saveOperationLog(
                OperationLog(id = "log_42", formId = "bm_04", formCode = "BM.04", logDate = "2026-12-29"),
            ).isFailure,
        )
    }

    @Test
    fun createWorkOrder_validationDefaultsAndFailure() = runTest {
        assertTrue(repo.createWorkOrder(WorkOrder(title = "  ")).isFailure)
        assertTrue(repo.createWorkOrder(WorkOrder(title = "T".repeat(141))).isFailure)

        every { auth.currentUser } returns null
        assertTrue(repo.createWorkOrder(WorkOrder(title = "Valid")).isFailure)

        every { auth.currentUser } returns user
        val docRef = mockk<DocumentReference>(relaxed = true)
        val payloadSlot = slot<Map<String, Any>>()
        every { workOrdersCol.document() } returns docRef
        every { docRef.path } returns "users/$uid/workOrders/wo_def"
        every { docRef.set(capture(payloadSlot)) } returns immediateTask(null)

        val res = repo.createWorkOrder(WorkOrder(title = "Fix Pump", assetName = " ", systemName = " "))
        assertTrue(res.isSuccess)
        assertEquals("Thiết bị kỹ thuật", payloadSlot.captured["assetName"])
        assertEquals("HỆ THỐNG CHILLER", payloadSlot.captured["systemName"])

        every { docRef.set(any<Map<String, Any>>()) } returns failingTask(RuntimeException("fail"))
        assertTrue(repo.createWorkOrder(WorkOrder(title = "Fail WO")).isFailure)
    }

    @Test
    fun updateWorkOrderChecklist_successValidationAndFailure() = runTest {
        assertTrue(repo.updateWorkOrderChecklist("", WorkOrderStatus.IN_PROGRESS, emptyList(), "").isFailure)

        every { auth.currentUser } returns null
        assertTrue(repo.updateWorkOrderChecklist("wo1", WorkOrderStatus.IN_PROGRESS, emptyList(), "").isFailure)

        every { auth.currentUser } returns user
        val docRef = mockk<DocumentReference>(relaxed = true)
        val payloadSlot = slot<Map<String, Any>>()
        every { workOrdersCol.document("wo1") } returns docRef
        every { docRef.path } returns "users/$uid/workOrders/wo1"
        every { docRef.update(capture(payloadSlot)) } returns immediateTask(null)

        val ok = repo.updateWorkOrderChecklist("wo1", WorkOrderStatus.IN_PROGRESS, listOf("A", "A", "B"), " note ")
        assertTrue(ok.isSuccess)
        assertEquals(listOf("A", "B"), payloadSlot.captured["completedChecklistItems"])
        assertEquals("note", payloadSlot.captured["note"])

        every { docRef.update(any<Map<String, Any>>()) } returns failingTask(RuntimeException("err"))
        assertTrue(repo.updateWorkOrderChecklist("wo1", WorkOrderStatus.OPEN, emptyList(), "").isFailure)
    }

    @Test
    fun updateWorkOrderChecklistItem_checkUncheckMissingAndCancelled() = runTest {
        assertTrue(repo.updateWorkOrderChecklistItem("", "Step 1").isFailure)
        assertTrue(repo.updateWorkOrderChecklistItem("wo1", "  ").isFailure)

        every { auth.currentUser } returns null
        assertTrue(repo.updateWorkOrderChecklistItem("wo1", "Step 1").isFailure)

        every { auth.currentUser } returns user
        val docRef = mockk<DocumentReference>(relaxed = true)
        val snapshot = mockk<DocumentSnapshot>(relaxed = true)
        val payloadSlot = slot<Map<String, Any>>()
        every { workOrdersCol.document("wo1") } returns docRef
        every { docRef.path } returns "users/$uid/workOrders/wo1"
        every { docRef.get() } returns immediateTask(snapshot)
        every { docRef.update(capture(payloadSlot)) } returns immediateTask(null)

        // Not found
        every { snapshot.toObject(WorkOrder::class.java) } returns null
        assertTrue(repo.updateWorkOrderChecklistItem("wo1", "Step 1").isFailure)

        // Cancelled lock
        every { snapshot.toObject(WorkOrder::class.java) } returns WorkOrder(
            id = "wo1",
            status = WorkOrderStatus.CANCELLED.name,
        )
        assertTrue(repo.updateWorkOrderChecklistItem("wo1", "Step 1").isFailure)

        // Check item -> IN_PROGRESS
        every { snapshot.toObject(WorkOrder::class.java) } returns WorkOrder(
            id = "wo1",
            status = WorkOrderStatus.OPEN.name,
            completedChecklistItems = emptyList(),
        )
        assertTrue(repo.updateWorkOrderChecklistItem("wo1", "Step 1", done = true).isSuccess)
        assertEquals(WorkOrderStatus.IN_PROGRESS.name, payloadSlot.captured["status"])
        assertEquals(listOf("Step 1"), payloadSlot.captured["completedChecklistItems"])

        // Uncheck last item -> OPEN
        every { snapshot.toObject(WorkOrder::class.java) } returns WorkOrder(
            id = "wo1",
            status = WorkOrderStatus.IN_PROGRESS.name,
            completedChecklistItems = listOf("Step 1"),
        )
        assertTrue(repo.updateWorkOrderChecklistItem("wo1", "Step 1", done = false).isSuccess)
        assertEquals(WorkOrderStatus.OPEN.name, payloadSlot.captured["status"])
        assertEquals(emptyList<String>(), payloadSlot.captured["completedChecklistItems"])

        // Add duplicate item does not duplicate
        assertTrue(repo.updateWorkOrderChecklistItem("wo1", "Step 1", done = true).isSuccess)
        assertEquals(listOf("Step 1"), payloadSlot.captured["completedChecklistItems"])

        // Firestore error
        every { docRef.get() } returns failingTask(RuntimeException("read error"))
        assertTrue(repo.updateWorkOrderChecklistItem("wo1", "Step 1").isFailure)
    }

    @Test
    fun completeWorkOrder_pmNullAssetBlankIdAndFailure() = runTest {
        assertTrue(repo.completeWorkOrder(WorkOrder(id = " "), null).isFailure)

        every { auth.currentUser } returns null
        assertTrue(repo.completeWorkOrder(WorkOrder(id = "wo_pm"), null).isFailure)

        every { auth.currentUser } returns user
        val batch = mockk<WriteBatch>(relaxed = true)
        val woRef = mockk<DocumentReference>(relaxed = true)
        val assetRef = mockk<DocumentReference>(relaxed = true)
        val assetUpdateSlot = slot<Map<String, Any>>()

        every { db.batch() } returns batch
        every { workOrdersCol.document("wo_pm") } returns woRef
        every { woRef.path } returns "users/$uid/workOrders/wo_pm"
        every { assetsCol.document("a1") } returns assetRef
        every { batch.update(woRef, any<Map<String, Any>>()) } returns batch
        every { batch.update(assetRef, capture(assetUpdateSlot)) } returns batch
        every { batch.commit() } returns immediateTask(null)

        // PM increments maintenanceCount
        val pmResult = repo.completeWorkOrder(
            WorkOrder(id = "wo_pm", woType = WorkOrderType.PM.name, checklistItems = listOf("Oil")),
            TechnicalAsset(id = "a1", cycleDays = 30, maintenanceCount = 2, repairCount = 1),
        )
        assertTrue(pmResult.isSuccess)
        assertEquals(3L, assetUpdateSlot.captured["maintenanceCount"])
        assertEquals(1L, assetUpdateSlot.captured["repairCount"])

        // Null asset skips asset update
        assertTrue(repo.completeWorkOrder(WorkOrder(id = "wo_pm"), null).isSuccess)

        // Failure
        every { batch.commit() } returns failingTask(RuntimeException("batch fail"))
        assertTrue(repo.completeWorkOrder(WorkOrder(id = "wo_pm"), TechnicalAsset(id = "")).isFailure)
    }

    @Test
    fun observeCollections_sortAndEmitSnapshots() = runTest {
        val reg = mockk<ListenerRegistration>(relaxed = true)
        val assetSnap = mockk<QuerySnapshot>(relaxed = true)
        val logSnap = mockk<QuerySnapshot>(relaxed = true)
        val woSnap = mockk<QuerySnapshot>(relaxed = true)

        every { assetSnap.toObjects(TechnicalAsset::class.java, any()) } returns listOf(
            TechnicalAsset(id = "2", systemIndex = 2, assetCode = "2.1"),
            TechnicalAsset(id = "1", systemIndex = 1, assetCode = "1.1"),
        )
        every { logSnap.toObjects(OperationLog::class.java, any()) } returns listOf(
            OperationLog(id = "l1", logDate = "2026-12-01", logTime = "08:00"),
            OperationLog(id = "l2", logDate = "2026-12-29", logTime = "09:00"),
        )
        every { woSnap.toObjects(WorkOrder::class.java, any()) } returns listOf(
            WorkOrder(id = "w2", dueDate = "2026-12-30"),
            WorkOrder(id = "w1", dueDate = "2026-12-10"),
        )

        every { assetsCol.addSnapshotListener(any<com.google.firebase.firestore.MetadataChanges>(), any<EventListener<QuerySnapshot>>()) } answers {
            secondArg<EventListener<QuerySnapshot>>().onEvent(assetSnap, null)
            reg
        }
        every { logsCol.addSnapshotListener(any<com.google.firebase.firestore.MetadataChanges>(), any<EventListener<QuerySnapshot>>()) } answers {
            secondArg<EventListener<QuerySnapshot>>().onEvent(logSnap, null)
            reg
        }
        every { workOrdersCol.addSnapshotListener(any<com.google.firebase.firestore.MetadataChanges>(), any<EventListener<QuerySnapshot>>()) } answers {
            secondArg<EventListener<QuerySnapshot>>().onEvent(woSnap, null)
            reg
        }

        val assets = repo.observeAssets(uid).first()
        assertEquals(listOf("1", "2"), assets.map { it.id })

        val logs = repo.observeOperationLogs(uid).first()
        assertEquals(listOf("l2", "l1"), logs.map { it.id })

        val wos = repo.observeWorkOrders(uid).first()
        assertEquals(listOf("w1", "w2"), wos.map { it.id })
        assertFalse(wos.isEmpty())
    }
}
