package com.example.ui.ar

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.RepairStep
import com.example.ui.theme.XsoftCmmsTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class ArRepairScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingAndErrorStates_renderAndTriggerRetryOrBack() {
        composeRule.mainClock.autoAdvance = false
        val state = MutableStateFlow<ArUiState>(ArUiState.Loading)
        val vm = mockk<ArRepairViewModel>(relaxed = true)
        every { vm.uiState } returns state
        var backed = false

        composeRule.setContent {
            XsoftCmmsTheme {
                ArRepairScreen(assetId = "a1", onBack = { backed = true }, vm = vm)
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("Đang khởi tạo hướng dẫn AR…").assertIsDisplayed()

        state.value = ArUiState.Error("AR unavailable")
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("AR unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Thử lại").performClick()
        verify { vm.retry() }

        composeRule.onNodeWithText("Quay lại").performClick()
        assertTrue(backed)
    }

    @Test
    fun readyState_selectsStepsCompletesAndNavigates() {
        composeRule.mainClock.autoAdvance = false
        val steps = listOf(
            RepairStep(
                id = "s1",
                order = 1,
                title = "Khóa van đầu vào",
                description = "Đóng van cách ly trước khi tháo",
                componentTag = "VALVE-1",
                torqueOrSpec = "25 Nm",
                safetyWarningVi = "Cẩn thận áp suất dư",
                completed = false,
            ),
            RepairStep(
                id = "s2",
                order = 2,
                title = "Thay phớt cơ khí",
                description = "Lắp phớt mới đúng chiều",
                completed = true,
            ),
        )
        val state = MutableStateFlow<ArUiState>(
            ArUiState.Ready(
                assetId = "a1",
                assetName = "Pump P-01",
                workOrderId = "wo_1",
                steps = steps,
                currentStepIndex = 0,
                arCoreAvailable = false,
                feedbackMessage = "Đã lưu",
            ),
        )
        val vm = mockk<ArRepairViewModel>(relaxed = true)
        every { vm.uiState } returns state
        var backed = false

        composeRule.setContent {
            XsoftCmmsTheme {
                ArRepairScreen(assetId = "a1", onBack = { backed = true }, vm = vm)
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithText("Pump P-01").assertIsDisplayed()
        composeRule.onNodeWithText("25 Nm").assertIsDisplayed()
        composeRule.onNodeWithText("Cẩn thận áp suất dư").assertIsDisplayed()
        composeRule.onNodeWithTag("ar_repair_feedback").assertIsDisplayed()

        composeRule.onNodeWithTag("ar_complete_step_button").performClick()
        verify { vm.completeStep("s1") }

        composeRule.onNodeWithTag("ar_repair_next_button").performClick()
        verify { vm.nextStep() }

        composeRule.onNodeWithTag("ar_step_row_2").performClick()
        verify { vm.selectStep(1) }

        composeRule.onNodeWithTag("ar_repair_close_button").performClick()
        assertTrue(backed)
    }
}
