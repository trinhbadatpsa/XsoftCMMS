package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.Surface1
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * First-launch GDPR/CCPA opt-in dialog/screen for Firebase Analytics telemetry.
 * No PII (email, user ID, location) is collected.
 */
@Composable
fun AnalyticsConsentScreen(
    isVi: Boolean = false,
    onDecision: (Boolean) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Surface1),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PrivacyTip,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isVi) "Quyền riêng tư & Phân tích" else "Privacy & Analytics",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Text(
                    text = if (isVi) {
                        "Bật phân tích ẩn danh để giúp cải thiện Xsoft CMMS. Ứng dụng không thu thập dữ liệu định danh cá nhân (email, UID, vị trí). Bạn có thể thay đổi bất cứ lúc nào trong Báo cáo → Tài khoản & Cài đặt."
                    } else {
                        "Enable analytics to help improve Xsoft CMMS. No personally identifiable information (email, user ID, or location) is included in analytics events. You can change this anytime under Reports → Account & Settings."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { onDecision(false) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("analytics_consent_skip_button"),
                        border = BorderStroke(1.dp, BorderSubtle),
                    ) {
                        Text(if (isVi) "Bỏ qua" else "Skip", color = TextPrimary)
                    }

                    Button(
                        onClick = { onDecision(true) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("analytics_consent_enable_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldAccent,
                            contentColor = ObsidianBg,
                        ),
                    ) {
                        Text(
                            text = if (isVi) "Bật" else "Enable",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
