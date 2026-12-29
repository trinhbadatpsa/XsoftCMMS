package com.example.ar

import com.example.data.ar.ArGuidanceService
import com.example.data.model.AnchorType
import com.example.data.model.RepairStep
import com.example.data.model.Vec3
import com.example.data.model.WorkOrder
import com.example.ui.ar.ArRepairViewModel
import com.example.ui.ar.ArUiState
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArGuidanceServiceTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadSteps returns ordered repair steps and completeStep syncs linked checklist item`() = runTest {
        val completedCalls = mutableListOf<Triple<String, String, Boolean>>()
        val fakeService = object : ArGuidanceService {
            private val arAvail = MutableStateFlow(false)

            override suspend fun loadSteps(assetId: String): List<RepairStep> = listOf(
                RepairStep(
                    id = "s3",
                    order = 3,
                    title = "Chạy thử nghiệm thu",
                    description = "Đo dòng tải ổn định.",
                    anchorType = AnchorType.IMAGE_MARKER,
                    markerOffset = Vec3(0.2f, 0.1f, -1.0f),
                    mediaUrl = null,
                    checklistItemId = "chk_3",
                ),
                RepairStep(
                    id = "s1",
                    order = 1,
                    title = "Cô lập nguồn điện",
                    description = "Ngắt CB chính và treo thẻ LOTO.",
                    anchorType = AnchorType.PLANE_VERTICAL,
                    markerOffset = Vec3(0f, 0f, -0.8f),
                    mediaUrl = null,
                    checklistItemId = "chk_1",
                ),
                RepairStep(
                    id = "s2",
                    order = 2,
                    title = "Kiểm tra áp suất gas",
                    description = "Đọc đồng hồ cao/thấp áp.",
                    anchorType = AnchorType.WORLD_OFFSET,
                    markerOffset = Vec3(-0.2f, 0.1f, -0.9f),
                    mediaUrl = null,
                    checklistItemId = "chk_2",
                ),
            )

            override suspend fun loadActiveWorkOrder(assetId: String): WorkOrder = WorkOrder(
                id = "wo-100",
                assetId = assetId,
                assetName = "Chiller #1",
                checklistItems = listOf("chk_1", "chk_2", "chk_3"),
            )

            override suspend fun completeChecklistItem(
                workOrderId: String,
                checklistItemId: String,
                done: Boolean,
            ): Result<Unit> {
                completedCalls.add(Triple(workOrderId, checklistItemId, done))
                return Result.success(Unit)
            }

            override fun observeArAvailability(): StateFlow<Boolean> = arAvail
        }

        val vm = ArRepairViewModel(assetId = "ch-1", guidanceService = fakeService)
        advanceUntilIdle()

        val ready = vm.uiState.value as ArUiState.Ready
        assertEquals(listOf(1, 2, 3), ready.steps.map { it.order })
        assertEquals("Cô lập nguồn điện", ready.currentStep?.title)

        vm.completeStep("s1")
        advanceUntilIdle()

        val afterComplete = vm.uiState.value as ArUiState.Ready
        assertTrue(afterComplete.steps.first { it.id == "s1" }.completed)
        assertEquals(listOf(Triple("wo-100", "chk_1", true)), completedCalls)
    }

    @Test
    fun `ArAvailability returns deterministic fallback on unsupported Robolectric environment`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val supported = ArAvailability.isArCoreSupported(context)
        // Robolectric has no ARCore Play Services backend; call must never crash.
        assertEquals(false, supported)
    }
}
