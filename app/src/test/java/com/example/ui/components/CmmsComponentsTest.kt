package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.XsoftCmmsTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h1400dp")
class CmmsComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allComponents_renderAllVisualStates() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            XsoftCmmsTheme {
                Column {
                    KpiMetricCard(
                        label = "Thiết bị hoạt động",
                        value = "42",
                        hint = "+3 hôm nay",
                        icon = Icons.Filled.Build,
                        accent = EmeraldOk,
                    )
                    LiveTelemetryChip(text = "LIVE")
                    SystemHealthBar(label = "Chiller", operationalCount = 8, attentionCount = 0, totalCount = 8)
                    SystemHealthBar(label = "Pump", operationalCount = 3, attentionCount = 2, totalCount = 5)
                    SystemHealthBar(label = "Empty", operationalCount = 0, attentionCount = 0, totalCount = 0)
                    StatusPill(text = "OK", color = GoldAccent)
                    AnimatedLaserScanOverlay(modifier = Modifier.fillMaxWidth().height(80.dp))
                    SyncStatusBadge(pendingCount = 0, isOnline = true)
                    SyncStatusBadge(pendingCount = 3, isOnline = true)
                    SyncStatusBadge(pendingCount = 0, isOnline = false)
                    SyncStatusBadge(pendingCount = 2, isOnline = false)
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithText("Thiết bị hoạt động").assertIsDisplayed()
        composeRule.onNodeWithText("42").assertIsDisplayed()
        composeRule.onNodeWithText("LIVE").assertIsDisplayed()
        composeRule.onNodeWithText("8/8").assertIsDisplayed()
        composeRule.onNodeWithText("3/5").assertIsDisplayed()
        composeRule.onNodeWithText("OK").assertIsDisplayed()
        composeRule.onNodeWithText("Đã đồng bộ").assertIsDisplayed()
        composeRule.onNodeWithText("Chờ đồng bộ (3)").assertIsDisplayed()
        composeRule.onNodeWithText("Offline").assertIsDisplayed()
        composeRule.onNodeWithText("Offline (2)").assertIsDisplayed()
    }
}
