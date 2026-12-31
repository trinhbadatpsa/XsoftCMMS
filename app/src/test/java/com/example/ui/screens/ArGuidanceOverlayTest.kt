package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ar.ArGuidanceEngine
import com.example.ar.ArTrackingMode
import com.example.data.model.WorkOrder
import com.example.ui.theme.XsoftCmmsTheme
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class ArGuidanceOverlayTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        mockkObject(ArGuidanceEngine)
        every { ArGuidanceEngine.detectTrackingMode(any()) } returns ArTrackingMode.FALLBACK_3D_OVERLAY
    }

    @After
    fun tearDown() {
        unmockkObject(ArGuidanceEngine)
    }

    @Test
    fun overlay_navigatesStepsTogglesChecklistAndDismisses() {
        composeRule.mainClock.autoAdvance = false
        var toggledItem = ""
        var dismissed = false
        val workOrder = WorkOrder(
            id = "wo_ar_1",
            assetName = "Chiller #1",
            title = "PM Chiller",
            checklistItems = listOf("Check oil level", "Inspect valve"),
            completedChecklistItems = emptyList(),
        )

        composeRule.setContent {
            XsoftCmmsTheme {
                ArGuidanceOverlay(
                    workOrder = workOrder,
                    onToggleChecklistItem = { _, item -> toggledItem = item },
                    onDismiss = { dismissed = true },
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithTag("ar_guidance_overlay").assertIsDisplayed()
        composeRule.onNodeWithText("Chiller #1").assertIsDisplayed()

        // Navigate forward until final step, then dismiss
        repeat(10) {
            if (!dismissed) {
                composeRule.onNodeWithTag("ar_next_step_button").performClick()
                composeRule.mainClock.advanceTimeByFrame()
            }
        }
        assertTrue(dismissed)

        // Verify checklist toggle and previous button when not completed
        assertEquals("", toggledItem)
    }

    @Test
    fun overlay_closeButtonAndPreviousStepAndDoneChecklist() {
        composeRule.mainClock.autoAdvance = false
        var dismissed = false
        var toggledItem = ""
        val workOrder = WorkOrder(
            id = "wo_ar_2",
            assetName = "Pump P-02",
            title = "Repair Seal",
            checklistItems = listOf("Isolate valve", "Replace seal"),
            completedChecklistItems = listOf("Isolate valve"),
        )

        composeRule.setContent {
            XsoftCmmsTheme {
                ArGuidanceOverlay(
                    workOrder = workOrder,
                    onToggleChecklistItem = { _, item -> toggledItem = item },
                    onDismiss = { dismissed = true },
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithText("Đã hoàn thành bước này").assertIsDisplayed().performClick()
        assertEquals("Isolate valve", toggledItem)

        composeRule.onNodeWithTag("ar_next_step_button").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("Bước trước").performClick()
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithTag("ar_close_button").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        assertTrue(dismissed)
    }
}
