package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.theme.XsoftCmmsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CrossAuditScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun activeSession_togglesComplianceAndCompletesSession() {
        var savedCompliant = true
        var completedId = ""
        val sessions = listOf(
            CrossAuditSessionUi(
                id = "s1",
                auditCode = "CA-01",
                scopeLabel = "L1",
                auditedDeptName = "Ban Điện",
                status = "IN_PROGRESS",
                criteria = listOf(
                    CrossAuditCriterionUi("c1", "An toàn LOTO", maxScore = 10f, actualScore = 8f, isCompliant = true),
                ),
            ),
            CrossAuditSessionUi(
                id = "s2",
                auditCode = "CA-02",
                scopeLabel = "L2",
                auditedDeptName = "Ban Nước",
                status = "COMPLETED",
                criteria = listOf(
                    CrossAuditCriterionUi("c2", "Vệ sinh phòng bơm", maxScore = 0f, actualScore = 0f, isCompliant = false),
                ),
            ),
        )

        composeRule.setContent {
            XsoftCmmsTheme {
                CrossAuditScreen(
                    sessions = sessions,
                    onSaveCriterionScore = { _, _, _, compliant -> savedCompliant = compliant },
                    onCompleteSession = { completedId = it },
                )
            }
        }

        composeRule.onNodeWithText("80%").assertIsDisplayed()
        composeRule.onAllNodes(isToggleable()).onFirst().performClick()
        assertFalse(savedCompliant)

        composeRule.onNodeWithText("Hoàn tất phiên đánh giá").performClick()
        assertEquals("s1", completedId)
    }
}
