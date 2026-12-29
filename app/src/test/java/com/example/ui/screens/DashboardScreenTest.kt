package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.AppLanguage
import com.example.data.model.TechnicalAsset
import com.example.data.model.UiState
import com.example.ui.theme.XsoftCmmsTheme
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performScrollToNode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DashboardScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptySuccessState_showsSeedCatalogButtonAndTriggersCallback() {
        var seeded = false
        composeRule.setContent {
            XsoftCmmsTheme {
                DashboardScreen(
                    language = AppLanguage.EN,
                    assetsState = UiState.Success(emptyList()),
                    logsState = UiState.Success(emptyList()),
                    workOrdersState = UiState.Success(emptyList()),
                    onOpenAiScan = {},
                    onOpenEquipment = {},
                    onOpenMaintenance = {},
                    onOpenReports = {},
                    onSeedCatalog = { seeded = true },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("seed_catalog_button"))
        composeRule.onNodeWithTag("seed_catalog_button").assertIsDisplayed().performClick()
        assertTrue(seeded)
    }

    @Test
    fun errorState_displaysErrorMessage() {
        composeRule.setContent {
            XsoftCmmsTheme {
                DashboardScreen(
                    language = AppLanguage.EN,
                    assetsState = UiState.Error("Firestore unavailable"),
                    logsState = UiState.Success(emptyList()),
                    workOrdersState = UiState.Success(emptyList()),
                    onOpenAiScan = {},
                    onOpenEquipment = {},
                    onOpenMaintenance = {},
                    onOpenReports = {},
                    onSeedCatalog = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Firestore unavailable").assertIsDisplayed()
    }

    @Test
    fun actionButtons_invokeAiScanAndReportsCallbacks() {
        var scanClicked = false
        var exportClicked = false
        val assets = listOf(TechnicalAsset(id = "a1", assetCode = "1.1", name = "Chiller #1", systemIndex = 1L, systemName = "Chiller"))

        composeRule.setContent {
            XsoftCmmsTheme {
                DashboardScreen(
                    language = AppLanguage.EN,
                    assetsState = UiState.Success(assets),
                    logsState = UiState.Success(emptyList()),
                    workOrdersState = UiState.Success(emptyList()),
                    onOpenAiScan = { scanClicked = true },
                    onOpenEquipment = {},
                    onOpenMaintenance = {},
                    onOpenReports = { exportClicked = true },
                    onSeedCatalog = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_scan_ai_button").performClick()
        composeRule.onNodeWithTag("dashboard_export_button").performClick()
        assertTrue(scanClicked)
        assertTrue(exportClicked)
    }
}
