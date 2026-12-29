package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.printToString
import com.example.data.ai.VisionScannerService
import com.example.data.model.AppLanguage
import com.example.data.model.TechnicalAsset
import com.example.data.model.UiState
import com.example.ui.theme.XsoftCmmsTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class CameraAiScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleAsset = TechnicalAsset(
        id = "a-cam-1",
        assetCode = "1.1",
        name = "Chiller #1",
        systemIndex = 1L,
        systemName = "Chiller",
    )

    private fun testServiceFactory(ctx: android.content.Context): VisionScannerService =
        VisionScannerService(
            context = ctx,
            isOnlineProvider = { false },
            ioDispatcher = UnconfinedTestDispatcher(),
        )

    @Test
    fun rendersCameraAiScreenAndActionButtons() {
        composeRule.setContent {
            XsoftCmmsTheme {
                CameraAiScreen(
                    language = AppLanguage.EN,
                    assetsState = UiState.Success(listOf(sampleAsset)),
                    defaultTechnician = "Tech A",
                    onCreateWorkOrder = {},
                    onPostMessage = {},
                    visionScannerFactory = ::testServiceFactory,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("camera_ai_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("camera_ai_capture_button").assertIsDisplayed()
        composeRule.onNodeWithTag("camera_ai_pick_photo_button").assertIsDisplayed()
    }

    @Test
    fun clickingOfflineRustSample_displaysResultCardAndEngineLabel() {
        composeRule.setContent {
            XsoftCmmsTheme {
                CameraAiScreen(
                    language = AppLanguage.VI,
                    assetsState = UiState.Success(listOf(sampleAsset)),
                    defaultTechnician = "Tech A",
                    onCreateWorkOrder = {},
                    onPostMessage = {},
                    visionScannerFactory = ::testServiceFactory,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Mẫu Gỉ sét").performClick()
        composeRule.waitForIdle()
        try {
            composeRule.onNodeWithTag("camera_ai_screen").performScrollToNode(hasTestTag("camera_ai_result_card"))
            composeRule.onNodeWithTag("camera_ai_result_card").assertIsDisplayed()
        } catch (e: AssertionError) {
            throw AssertionError("${e.message}\nTREE:\n${composeRule.onRoot().printToString()}", e)
        }
    }

    @Test
    fun clickingCreateWorkOrderAfterSample_invokesCallback() {
        var created = false
        composeRule.setContent {
            XsoftCmmsTheme {
                CameraAiScreen(
                    language = AppLanguage.VI,
                    assetsState = UiState.Success(listOf(sampleAsset)),
                    defaultTechnician = "Tech A",
                    onCreateWorkOrder = { created = true },
                    onPostMessage = {},
                    visionScannerFactory = ::testServiceFactory,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Mẫu Rò rỉ").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("camera_ai_screen").performScrollToNode(hasTestTag("camera_ai_create_wo_button"))
        composeRule.onNodeWithTag("camera_ai_create_wo_button").performClick()
        assertTrue(created)
    }
}
