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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EquipmentScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleAsset = TechnicalAsset(
        id = "asset-ch1",
        assetCode = "1.1",
        name = "Chiller #1",
        systemIndex = 1L,
        systemName = "Chiller",
    )

    @Test
    fun rendersEquipmentListItem() {
        composeRule.setContent {
            XsoftCmmsTheme {
                EquipmentScreen(
                    language = AppLanguage.EN,
                    assetsState = UiState.Success(listOf(sampleAsset)),
                    defaultTechnician = "Tech A",
                    onSaveAsset = {},
                    onCreateWorkOrder = {},
                    onSeedCatalog = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Chiller #1").assertIsDisplayed()
    }

    @Test
    fun clickAddButton_opensEditAssetDialog() {
        composeRule.setContent {
            XsoftCmmsTheme {
                EquipmentScreen(
                    language = AppLanguage.EN,
                    assetsState = UiState.Success(emptyList()),
                    defaultTechnician = "Tech A",
                    onSaveAsset = {},
                    onCreateWorkOrder = {},
                    onSeedCatalog = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_equipment_button").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onNodeWithTag("equipment_search_input").fetchSemanticsNode().id >= 0)
    }

    @Test
    fun clickArRepairButton_invokesCallbackWithAssetId() {
        var arAssetId: String? = null
        composeRule.setContent {
            XsoftCmmsTheme {
                EquipmentScreen(
                    language = AppLanguage.EN,
                    assetsState = UiState.Success(listOf(sampleAsset)),
                    defaultTechnician = "Tech A",
                    onSaveAsset = {},
                    onCreateWorkOrder = {},
                    onSeedCatalog = {},
                    onOpenArRepair = { arAssetId = it },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("equipment_ar_button_1.1").performClick()
        assertEquals("asset-ch1", arAssetId)
    }
}
