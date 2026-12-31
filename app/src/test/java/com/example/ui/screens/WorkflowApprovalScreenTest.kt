package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.core.rbac.AdminModule
import com.example.core.rbac.AdminRole
import com.example.ui.theme.XsoftCmmsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w600dp-h915dp")
class WorkflowApprovalScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleRequests = listOf(
        WorkflowApprovalUiItem("1", "PR-01", "Mua van điện từ", "Ban Kỹ thuật", "IN_REVIEW", 2, "An"),
        WorkflowApprovalUiItem("2", "PR-02", "Thay bạc đạn", "Ban Vận hành", "APPROVED", 4, "Bình"),
        WorkflowApprovalUiItem("3", "PR-03", "Sửa tủ MSB", "Ban Điện", "RETURNED", 1, "Cường"),
        WorkflowApprovalUiItem("4", "PR-04", "Đề xuất cũ", "Ban Nước", "REJECTED", 1, "Dũng"),
    )

    @Test
    fun adminRole_approvesRequestWithComment() {
        var decisionId = ""
        var decisionType = ""
        var decisionComment = ""

        composeRule.setContent {
            XsoftCmmsTheme {
                WorkflowApprovalScreen(
                    requests = sampleRequests,
                    onDecision = { id, dec, comment ->
                        decisionId = id
                        decisionType = dec
                        decisionComment = comment
                    },
                    roleMode = "AUTO",
                    adminRole = AdminRole.ADMIN,
                    requiredModule = AdminModule.ORDERS,
                )
            }
        }

        composeRule.onNodeWithTag("workflow_rbac_gate_badge").assertIsDisplayed()
        composeRule.onNodeWithText("PR-01 • Bước 2/4").assertIsDisplayed()
        composeRule.onNodeWithTag("workflow_approve_btn").performClick()
        composeRule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextInput("OK đồng ý")
        composeRule.onNodeWithText("Xác nhận").performClick()

        assertEquals("1", decisionId)
        assertEquals("APPROVE", decisionType)
        assertEquals("OK đồng ý", decisionComment)
    }

    @Test
    fun returnAndRejectDialogs_openAndDismissCleanly() {
        composeRule.setContent {
            XsoftCmmsTheme {
                WorkflowApprovalScreen(
                    requests = sampleRequests.take(1),
                    onDecision = { _, _, _ -> },
                    roleMode = "AUTO",
                    adminRole = AdminRole.ADMIN,
                    requiredModule = AdminModule.ORDERS,
                )
            }
        }

        composeRule.onNodeWithTag("workflow_return_btn").performClick()
        composeRule.onNodeWithText("Xác nhận RETURN — PR-01").assertIsDisplayed()
        composeRule.onNodeWithText("Đóng").performClick()

        composeRule.onNodeWithTag("workflow_reject_btn").performClick()
        composeRule.onNodeWithText("Xác nhận REJECT — PR-01").assertIsDisplayed()
        composeRule.onNodeWithText("Đóng").performClick()
    }

    @Test
    fun nullRole_locksMutationButtonsAndShowsBlockedBadge() {
        composeRule.setContent {
            XsoftCmmsTheme {
                WorkflowApprovalScreen(
                    requests = sampleRequests.take(1),
                    onDecision = { _, _, _ -> },
                    roleMode = "AUTO",
                    adminRole = null,
                    requiredModule = AdminModule.ORDERS,
                )
            }
        }

        composeRule.onNodeWithText("RBAC UX: NONE • ORDERS (Bị khóa)").assertIsDisplayed()
        composeRule.onNodeWithTag("workflow_approve_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("workflow_return_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("workflow_reject_btn").assertIsNotEnabled()
    }
}
