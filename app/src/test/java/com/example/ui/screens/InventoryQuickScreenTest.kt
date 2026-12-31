package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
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
class InventoryQuickScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleStocks = listOf(
        SparePartStockUiItem("w1", "Kho A", "p1", "PT-01", "Lọc dầu Chiller", "cái", currentStock = 2.0, minStock = 5.0),
        SparePartStockUiItem("w1", "Kho A", "p2", "PT-02", "Ron cao su", "bộ", currentStock = 10.0, minStock = 4.0),
    )

    @Test
    fun lowStockWarningAndImportDialog_submitsAdjustment() {
        var isImportResult = false
        var qtyResult = 0.0

        composeRule.setContent {
            XsoftCmmsTheme {
                InventoryQuickScreen(
                    stocks = sampleStocks,
                    onAdjustStock = { _, isImport, qty ->
                        isImportResult = isImport
                        qtyResult = qty
                    },
                )
            }
        }

        composeRule.onNodeWithText(" Dưới Min").assertIsDisplayed()
        composeRule.onAllNodesWithText("Nhập kho").onFirst().performClick()
        composeRule.onNodeWithText("Nhập PT-01").assertIsDisplayed()
        composeRule.onNodeWithText("Số lượng (cái)").performTextClearance()
        composeRule.onNodeWithText("Số lượng (cái)").performTextInput("3")
        composeRule.onNodeWithText("Thực hiện").performClick()

        assertTrue(isImportResult)
        assertEquals(3.0, qtyResult, 0.001)
    }

    @Test
    fun exportExceedingStock_disablesConfirmAndShowsWarning() {
        composeRule.setContent {
            XsoftCmmsTheme {
                InventoryQuickScreen(
                    stocks = sampleStocks.take(1),
                    onAdjustStock = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Xuất kho").performClick()
        composeRule.onNodeWithText("Xuất PT-01").assertIsDisplayed()
        composeRule.onNodeWithText("Số lượng (cái)").performTextClearance()
        composeRule.onNodeWithText("Số lượng (cái)").performTextInput("9")

        composeRule.onNodeWithText("Vượt quá tồn kho hiện tại (2.0 cái)").assertIsDisplayed()
        composeRule.onNodeWithText("Thực hiện").assertIsNotEnabled()
        composeRule.onNodeWithText("Hủy").performClick()
    }
}
