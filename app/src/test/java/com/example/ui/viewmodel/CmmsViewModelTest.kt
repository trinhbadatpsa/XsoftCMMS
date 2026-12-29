package com.example.ui.viewmodel

import app.cash.turbine.test
import com.example.data.ai.VisionScanResult
import com.example.data.ai.VisionScannerService
import com.example.data.catalog.OperationFormsCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.OperationLog
import com.example.data.model.TechnicalAsset
import com.example.data.model.UiState
import com.example.data.model.WorkOrder
import com.example.data.model.WorkOrderStatus
import com.example.data.repository.CmmsRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CmmsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: CmmsRepository
    private lateinit var visionScanner: VisionScannerService

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        visionScanner = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun assetsState_emitsLoadingThenSuccess() = runTest {
        val asset = TechnicalAsset(id = "a1", name = "Chiller 1")
        every { repository.observeAssets("u1") } returns flowOf(listOf(asset))
        every { repository.observeOperationLogs("u1") } returns flowOf(emptyList())
        every { repository.observeWorkOrders("u1") } returns flowOf(emptyList())

        val vm = CmmsViewModel(repository, visionScanner, "u1")
        vm.assetsState.test {
            assertEquals(UiState.Loading, awaitItem())
            val ok = awaitItem()
            assertTrue(ok is UiState.Success && ok.data == listOf(asset))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeFlows_emitUiStateErrorOnFirestoreException() = runTest {
        val fsError = mockk<FirebaseFirestoreException>(relaxed = true) {
            every { message } returns "Permission denied"
        }
        every { repository.observeAssets("u1") } returns flow { throw fsError }
        every { repository.observeOperationLogs("u1") } returns flow { throw fsError }
        every { repository.observeWorkOrders("u1") } returns flow { throw fsError }

        val vm = CmmsViewModel(repository, visionScanner, "u1")
        vm.assetsState.test {
            assertEquals(UiState.Loading, awaitItem())
            val err = awaitItem()
            assertTrue(err is UiState.Error && err.message.contains("Permission denied"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun uiTogglesSeedAndMutations_updateStateFlowsAndInvokeRepository() = runTest {
        every { repository.observeAssets("u1") } returns flowOf(emptyList())
        every { repository.observeOperationLogs("u1") } returns flowOf(emptyList())
        every { repository.observeWorkOrders("u1") } returns flowOf(emptyList())
        coEvery { repository.seedStarterAssets() } returns Result.success(25)
        coEvery { repository.saveOperationLog(any()) } returns Result.success(Unit)
        coEvery { repository.saveAsset(any()) } returns Result.success(Unit)
        coEvery { repository.createWorkOrder(any()) } returns Result.success(Unit)
        coEvery { repository.updateWorkOrderChecklist(any(), any(), any(), any()) } returns Result.success(Unit)
        coEvery { repository.completeWorkOrder(any(), any()) } returns Result.success(Unit)

        val vm = CmmsViewModel(repository, visionScanner, "u1")
        vm.toggleLanguage()
        assertEquals(AppLanguage.EN, vm.language.value)
        vm.selectForm("custom_form")
        assertEquals("custom_form", vm.selectedFormId.value)
        val initialMonth = vm.selectedMonth.value
        vm.shiftMonth(1)
        assertTrue(vm.selectedMonth.value != initialMonth)

        vm.ensureStarterCatalogSeeded()
        vm.ensureStarterCatalogSeeded() // second call is ignored
        advanceUntilIdle()
        coVerify(exactly = 1) { repository.seedStarterAssets() }

        vm.forceSeedStarterAssets()
        advanceUntilIdle()
        assertTrue(vm.actionMessage.value!!.contains("25"))
        vm.clearMessage()
        assertNull(vm.actionMessage.value)

        var savedLog = false
        vm.saveOperationLog(OperationLog(formCode = "BM.04.03")) { savedLog = true }
        advanceUntilIdle()
        assertTrue(savedLog)

        var savedAsset = false
        vm.saveAsset(TechnicalAsset(name = "Pump 1")) { savedAsset = true }
        advanceUntilIdle()
        assertTrue(savedAsset)

        var createdWo = false
        val wo = WorkOrder(id = "wo1", title = "Check", completedChecklistItems = listOf("s1"))
        vm.createWorkOrder(wo) { createdWo = true }
        advanceUntilIdle()
        assertTrue(createdWo)

        vm.toggleChecklistItem(wo, "s1")
        advanceUntilIdle()
        coVerify { repository.updateWorkOrderChecklist("wo1", WorkOrderStatus.OPEN, emptyList(), "") }

        vm.completeWorkOrder(wo, null)
        advanceUntilIdle()
        assertTrue(vm.actionMessage.value!!.contains("nghiệm thu"))
    }

    @Test
    fun scanFormImages_transitionsIdleToReadyAndError() = runTest {
        every { repository.observeAssets("u1") } returns flowOf(emptyList())
        every { repository.observeOperationLogs("u1") } returns flowOf(emptyList())
        every { repository.observeWorkOrders("u1") } returns flowOf(emptyList())
        val form = OperationFormsCatalog.allForms.first()
        val expected = VisionScanResult(mapOf("f3" to "ON"), emptyList())
        coEvery { visionScanner.scanImagesForForm(form, emptyList(), null) } returns Result.success(expected)

        val vm = CmmsViewModel(repository, visionScanner, "u1")
        assertEquals(VisionScanUiState.Idle, vm.visionState.value)
        vm.scanFormImages(form, emptyList())
        advanceUntilIdle()
        assertEquals(VisionScanUiState.Ready(expected), vm.visionState.value)

        coEvery { visionScanner.scanImagesForForm(form, emptyList(), null) } returns Result.failure(RuntimeException("Timeout"))
        vm.scanFormImages(form, emptyList())
        advanceUntilIdle()
        assertEquals(VisionScanUiState.Error("Timeout"), vm.visionState.value)

        vm.resetVisionScan()
        assertEquals(VisionScanUiState.Idle, vm.visionState.value)
    }
}
