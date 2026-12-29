package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.catalog.OperationFormsCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.UiState
import com.example.ui.theme.XsoftCmmsTheme
import com.example.ui.viewmodel.VisionScanUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OperationsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersActiveFormCodeAndSearchInput() {
        val firstForm = OperationFormsCatalog.allForms.first()
        composeRule.setContent {
            XsoftCmmsTheme {
                OperationsScreen(
                    language = AppLanguage.EN,
                    selectedFormId = firstForm.id,
                    selectedMonth = "2026-12",
                    logsState = UiState.Success(emptyList()),
                    visionState = VisionScanUiState.Idle,
                    defaultTechnician = "Tech A",
                    openScannerImmediately = false,
                    onConsumeOpenScanner = {},
                    onSelectForm = {},
                    onShiftMonth = {},
                    onScanImages = { _, _, _ -> },
                    onResetVision = {},
                    onSaveLog = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("operations_search_input").assertIsDisplayed()
        assert(composeRule.onAllNodesWithText(firstForm.code).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun monthShiftButtons_invokeCallbackWithDirection() {
        val shifts = mutableListOf<Int>()
        val firstForm = OperationFormsCatalog.allForms.first()
        composeRule.setContent {
            XsoftCmmsTheme {
                OperationsScreen(
                    language = AppLanguage.VI,
                    selectedFormId = firstForm.id,
                    selectedMonth = "2026-12",
                    logsState = UiState.Success(emptyList()),
                    visionState = VisionScanUiState.Idle,
                    defaultTechnician = "Tech A",
                    openScannerImmediately = false,
                    onConsumeOpenScanner = {},
                    onSelectForm = {},
                    onShiftMonth = { shifts.add(it) },
                    onScanImages = { _, _, _ -> },
                    onResetVision = {},
                    onSaveLog = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Tháng trước").performClick()
        composeRule.onNodeWithContentDescription("Tháng sau").performClick()
        assertEquals(listOf(-1, 1), shifts)
    }

    @Test
    fun openScannerButton_opensOperationLogDialog() {
        val firstForm = OperationFormsCatalog.allForms.first()
        composeRule.setContent {
            XsoftCmmsTheme {
                OperationsScreen(
                    language = AppLanguage.EN,
                    selectedFormId = firstForm.id,
                    selectedMonth = "2026-12",
                    logsState = UiState.Success(emptyList()),
                    visionState = VisionScanUiState.Idle,
                    defaultTechnician = "Tech A",
                    openScannerImmediately = false,
                    onConsumeOpenScanner = {},
                    onSelectForm = {},
                    onShiftMonth = {},
                    onScanImages = { _, _, _ -> },
                    onResetVision = {},
                    onSaveLog = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_operation_scanner_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_operation_log_button").assertIsDisplayed()
    }

    @Test
    fun searchInput_acceptsQueryText() {
        val firstForm = OperationFormsCatalog.allForms.first()
        composeRule.setContent {
            XsoftCmmsTheme {
                OperationsScreen(
                    language = AppLanguage.EN,
                    selectedFormId = firstForm.id,
                    selectedMonth = "2026-12",
                    logsState = UiState.Success(emptyList()),
                    visionState = VisionScanUiState.Idle,
                    defaultTechnician = "Tech A",
                    openScannerImmediately = false,
                    onConsumeOpenScanner = {},
                    onSelectForm = {},
                    onShiftMonth = {},
                    onScanImages = { _, _, _ -> },
                    onResetVision = {},
                    onSaveLog = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("operations_search_input").performTextInput("Chiller")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("operations_search_input").assertIsDisplayed()
    }
}
