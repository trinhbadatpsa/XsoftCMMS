package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.auth.AuthUiState
import com.example.ui.auth.AuthViewModel
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.Surface1
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * In-app Account Deletion screen required by Google Play Data Safety policy.
 */
@Composable
fun AccountDeletionScreen(
    vm: AuthViewModel,
    isVi: Boolean = false,
    onCancel: () -> Unit,
    onDone: () -> Unit,
) {
    val authState by vm.uiState.collectAsStateWithLifecycle()
    val isLoading = authState is AuthUiState.Loading
    var localError by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = !isLoading, onBack = onCancel)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            IconButton(
                onClick = onCancel,
                enabled = !isLoading,
                modifier = Modifier.testTag("account_delete_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isVi) "Quay lại" else "Back",
                    tint = TextPrimary,
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isVi) "Xóa tài khoản & dữ liệu" else "Delete Account & Data",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Surface1),
            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isVi) "Hành động không thể hoàn tác" else "Permanent action",
                        style = MaterialTheme.typography.titleMedium,
                        color = DangerRed,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Text(
                    text = if (isVi) {
                        "Xóa hồ sơ người dùng khỏi Firestore và xóa tài khoản Firebase Auth của bạn. Nếu đăng nhập đã lâu, hệ thống có thể yêu cầu đăng nhập lại để xác thực."
                    } else {
                        "Delete your user profile from Firestore and remove your Firebase Auth account. If you signed in a while ago, you may be asked to sign in again first."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )

                val errorText = localError ?: (authState as? AuthUiState.Error)?.message
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerRed,
                        modifier = Modifier.testTag("account_delete_error_text"),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("account_delete_cancel_button"),
                        border = BorderStroke(1.dp, BorderSubtle),
                    ) {
                        Text(if (isVi) "Hủy" else "Cancel", color = GoldAccent)
                    }

                    Button(
                        onClick = {
                            localError = null
                            vm.deleteAccount { success ->
                                if (success) {
                                    onDone()
                                } else {
                                    localError = if (isVi) {
                                        "Không thể xóa tài khoản lúc này. Vui lòng thử lại."
                                    } else {
                                        "Unable to delete account right now. Please try again."
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("account_delete_confirm_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DangerRed,
                            contentColor = TextPrimary,
                        ),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = TextPrimary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isVi) "Xóa tài khoản" else "Delete account")
                        }
                    }
                }
            }
        }
    }
}
