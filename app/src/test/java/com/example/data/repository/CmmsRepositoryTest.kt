package com.example.data.repository

import com.example.data.firestore.firestoreExceptionToUiMessage
import com.example.data.model.AssetStatus
import com.example.data.model.OperationLog
import com.example.data.model.TechnicalAsset
import com.example.data.model.WorkOrder
import com.example.data.model.WorkOrderPriority
import com.example.data.model.WorkOrderStatus
import com.example.data.model.WorkOrderType
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.WriteBatch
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
}
