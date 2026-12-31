package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.catalog.OperationFormsCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.OperationLog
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
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class ReportsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun vietnameseMode_rendersReportsAndTriggersCallbacks() {
        var shifted = 0
        var selectedForm = ""
        var toggledLang = false
        var signedOut = false
        var analyticsToggled = false
        var deleteRequested = false
        val firstForm = OperationFormsCatalog.allForms.first()
        val secondForm = OperationFormsCatalog.allForms.getOrElse(1) { firstForm }

        composeRule.setContent {
            XsoftCmmsTheme {
                ReportsScreen(
                    language = AppLanguage.VI,
                    userEmail = "engineer@xsoft.vn",
                    selectedFormId = firstForm.id,
                    selectedMonth = "2026-12",
                    assetsState = UiState.Success(listOf(TechnicalAsset(id = "a1", assetCode = "1.1", name = "Chiller"))),
                    logsState = UiState.Success(listOf(OperationLog(id = "l1", formId = firstForm.id, logDate = "2026-12-10"))),
                    onSelectForm = { selectedForm = it },
                    onShiftMonth = { shifted += it },
                    onToggleLanguage = { toggledLang = true },
                    onPostMessage = {},
                    onSignOut = { signedOut = true },
                    analyticsEnabled = false,
                    onToggleAnalytics = { analyticsToggled = it },
                    onRequestDeleteAccount = { deleteRequested = true },
                )
            }
        }

        composeRule.onNodeWithText("Trung tâm Xuất Báo Cáo Chuẩn").assertIsDisplayed()
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(androidx.compose.ui.test.hasText("12/2026"))
        composeRule.onNodeWithText("12/2026").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Tháng trước").performClick()
        composeRule.onNodeWithContentDescription("Tháng sau").performClick()
        assertEquals(0, shifted)

        if (secondForm.id != firstForm.id) {
            composeRule.onNodeWithText("${secondForm.code} · ${secondForm.title.take(18)}").performClick()
            assertEquals(secondForm.id, selectedForm)
        }

        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("sign_out_button"))
        composeRule.onNodeWithText("Ngôn ngữ: VI").performClick()
        composeRule.onNodeWithTag("sign_out_button").performClick()
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("analytics_consent_switch"))
        composeRule.onNodeWithTag("analytics_consent_switch").performClick()
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("open_account_delete_button"))
        composeRule.onNodeWithTag("open_account_delete_button").performClick()

        assertTrue(toggledLang)
        assertTrue(signedOut)
        assertTrue(analyticsToggled)
        assertTrue(deleteRequested)
    }

    @Test
    fun englishMode_blankEmailAndNonSuccessStates_rendersCleanly() {
        composeRule.setContent {
            XsoftCmmsTheme {
                ReportsScreen(
                    language = AppLanguage.EN,
                    userEmail = "",
                    selectedFormId = "non_existent_form",
                    selectedMonth = "2026-05",
                    assetsState = UiState.Loading,
                    logsState = UiState.Error("offline"),
                    onSelectForm = {},
                    onShiftMonth = {},
                    onToggleLanguage = {},
                    onPostMessage = {},
                    onSignOut = {},
                    analyticsEnabled = true,
                )
            }
        }

        composeRule.onNodeWithText("Standard Report Export Center").assertIsDisplayed()
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("open_account_delete_button"))
        composeRule.onNodeWithText("Language: EN").assertIsDisplayed()
        composeRule.onNodeWithText("Sign Out").assertIsDisplayed()
        composeRule.onNodeWithText("Delete Account & Data").assertIsDisplayed()
    }
}
