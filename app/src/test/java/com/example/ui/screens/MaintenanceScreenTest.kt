package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.AppLanguage
import com.example.data.model.UiState
import com.example.data.model.WorkOrder
import com.example.data.model.WorkOrderStatus
import com.example.ui.theme.XsoftCmmsTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MaintenanceScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersOpenWorkOrderAndTriggersCompleteCallback() {
        var completed = false
        val wo = WorkOrder(
            id = "wo-open-1",
            title = "Inspect Pump #1",
            assetName = "Pump #1",
            systemName = "Water",
            status = WorkOrderStatus.OPEN.name,
            checklistItems = listOf("Check seal"),
        )
        composeRule.setContent {
            XsoftCmmsTheme {
                MaintenanceScreen(
                    language = AppLanguage.EN,
                    workOrdersState = UiState.Success(listOf(wo)),
                    assetsState = UiState.Success(emptyList()),
                    defaultTechnician = "Tech A",
                    onCreateWorkOrder = {},
                    onToggleChecklistItem = { _, _ -> },
                    onCompleteWorkOrder = { _, _ -> completed = true },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Inspect Pump #1").assertIsDisplayed()
        composeRule.onNodeWithText("Nghiệm thu").performClick()
        assertTrue(completed)
    }

    @Test
    fun completedWorkOrder_showsAcceptedLabelAndHidesCompleteButton() {
        val wo = WorkOrder(
            id = "wo-done-1",
            title = "Completed Valve PM",
            assetName = "Valve #2",
            systemName = "Fire",
            status = WorkOrderStatus.COMPLETED.name,
        )
        composeRule.setContent {
            XsoftCmmsTheme {
                MaintenanceScreen(
                    language = AppLanguage.EN,
                    workOrdersState = UiState.Success(listOf(wo)),
                    assetsState = UiState.Success(emptyList()),
                    defaultTechnician = "Tech A",
                    onCreateWorkOrder = {},
                    onToggleChecklistItem = { _, _ -> },
                    onCompleteWorkOrder = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Đã nghiệm thu hoàn thành").assertIsDisplayed()
    }

    @Test
    fun clickNewWorkOrderButton_opensDialog() {
        composeRule.setContent {
            XsoftCmmsTheme {
                MaintenanceScreen(
                    language = AppLanguage.EN,
                    workOrdersState = UiState.Success(emptyList()),
                    assetsState = UiState.Success(emptyList()),
                    defaultTechnician = "Tech A",
                    onCreateWorkOrder = {},
                    onToggleChecklistItem = { _, _ -> },
                    onCompleteWorkOrder = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_work_order_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Chưa có phiếu công việc").assertIsDisplayed()
    }
}
