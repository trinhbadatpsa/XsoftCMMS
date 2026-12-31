package com.example.ui.ar

import com.example.data.ar.ArGuidanceService
import com.example.data.model.RepairStep
import com.example.data.model.WorkOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ArRepairViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeArGuidanceService(
        var steps: List<RepairStep> = emptyList(),
        var workOrder: WorkOrder? = null,
        var shouldThrow: Boolean = false,
        var completeResult: Result<Unit> = Result.success(Unit),
        initialArAvailable: Boolean = true,
    ) : ArGuidanceService {
        val avail = MutableStateFlow(initialArAvailable)
        var syncedCount = 0

        override suspend fun loadSteps(assetId: String): List<RepairStep> {
            if (shouldThrow) throw IllegalStateException("load error")
            return steps
        }

        override suspend fun loadActiveWorkOrder(assetId: String): WorkOrder? = workOrder

        override suspend fun completeChecklistItem(
            workOrderId: String,
            checklistItemId: String,
            done: Boolean,
        ): Result<Unit> {
            syncedCount++
            return completeResult
        }

        override fun observeArAvailability(): StateFlow<Boolean> = avail
        override fun refreshArAvailability() {
            avail.value = !avail.value
        }
    }

    @Test
    fun load_sortsStepsNavigatesAndCompletesChecklistItem() = runTest {
        val service = FakeArGuidanceService(
            steps = listOf(
                RepairStep(id = "s2", order = 2, title = "Step 2", description = "d2", checklistItemId = null),
                RepairStep(id = "s1", order = 1, title = "Step 1", description = "d1", checklistItemId = "chk_1"),
            ),
            workOrder = WorkOrder(id = "wo_1", assetName = "Chiller 1"),
        )
        val vm = ArRepairViewModel("asset_1", service)
        advanceUntilIdle()

        val ready = vm.uiState.value as ArUiState.Ready
        assertEquals(listOf("s1", "s2"), ready.steps.map { it.id })
        assertEquals("Chiller 1", ready.assetName)
        assertEquals(0, ready.currentStepIndex)

        vm.nextStep()
        assertEquals(1, (vm.uiState.value as ArUiState.Ready).currentStepIndex)
        vm.nextStep() // clamped at last
        assertEquals(1, (vm.uiState.value as ArUiState.Ready).currentStepIndex)

        vm.previousStep()
        assertEquals(0, (vm.uiState.value as ArUiState.Ready).currentStepIndex)
        vm.previousStep() // clamped at 0
        assertEquals(0, (vm.uiState.value as ArUiState.Ready).currentStepIndex)

        vm.selectStep(99)
        assertEquals(1, (vm.uiState.value as ArUiState.Ready).currentStepIndex)

        // Complete step without checklistItemId
        vm.completeStep("s2")
        advanceUntilIdle()
        assertEquals(0, service.syncedCount)
        assertTrue((vm.uiState.value as ArUiState.Ready).feedbackMessage!!.contains("bước 2"))

        // Complete step with checklistItemId -> syncs and completes all
        vm.completeStep("s1")
        advanceUntilIdle()
        val afterAll = vm.uiState.value as ArUiState.Ready
        assertEquals(1, service.syncedCount)
        assertTrue(afterAll.allCompleted)
        assertTrue(afterAll.feedbackMessage!!.contains("checklist"))

        vm.clearFeedback()
        assertNull((vm.uiState.value as ArUiState.Ready).feedbackMessage)

        vm.refreshAvailability()
        assertEquals(service.avail.value, (vm.uiState.value as ArUiState.Ready).arCoreAvailable)
    }

    @Test
    fun load_emptyAndErrorAndCompleteFailureHandledGracefully() = runTest {
        val emptyService = FakeArGuidanceService(steps = emptyList())
        val emptyVm = ArRepairViewModel("a1", emptyService)
        advanceUntilIdle()
        assertTrue(emptyVm.uiState.value is ArUiState.Error)

        val errService = FakeArGuidanceService(shouldThrow = true)
        val errVm = ArRepairViewModel("a2", errService)
        advanceUntilIdle()
        assertEquals("load error", (errVm.uiState.value as ArUiState.Error).message)

        errService.shouldThrow = false
        errService.steps = listOf(RepairStep(id = "s1", order = 1, title = "S1", description = "d1", checklistItemId = "c1"))
        errService.workOrder = WorkOrder(id = "wo1", assetName = "Pump")
        errService.completeResult = Result.failure(RuntimeException("sync failed"))
        errVm.retry()
        advanceUntilIdle()

        errVm.completeStep("missing_id")
        errVm.completeStep("s1")
        advanceUntilIdle()
        val ready = errVm.uiState.value as ArUiState.Ready
        assertFalse(ready.allCompleted)
        assertEquals("sync failed", ready.feedbackMessage)
    }
}
