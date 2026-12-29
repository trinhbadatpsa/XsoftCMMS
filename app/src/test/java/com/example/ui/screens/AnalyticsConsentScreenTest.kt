package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.theme.XsoftCmmsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnalyticsConsentScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun clickingEnable_invokesOnDecisionTrueOnce() {
        val decisions = mutableListOf<Boolean>()
        composeRule.setContent {
            XsoftCmmsTheme {
                AnalyticsConsentScreen(isVi = false, onDecision = { decisions.add(it) })
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Privacy & Analytics").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_consent_enable_button").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(true), decisions)
    }

    @Test
    fun clickingSkip_invokesOnDecisionFalseOnce() {
        val decisions = mutableListOf<Boolean>()
        composeRule.setContent {
            XsoftCmmsTheme {
                AnalyticsConsentScreen(isVi = true, onDecision = { decisions.add(it) })
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Quyền riêng tư & Phân tích").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_consent_skip_button").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(false), decisions)
    }
}
