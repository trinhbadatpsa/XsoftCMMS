package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val XsoftDarkColorScheme = darkColorScheme(
    primary = BrandRed,
    onPrimary = TextPrimary,
    primaryContainer = BrandRedDeep,
    onPrimaryContainer = GoldLight,
    secondary = GoldAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = GoldMuted,
    onSecondaryContainer = GoldLight,
    tertiary = EmeraldOk,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = Surface1,
    onSurface = TextPrimary,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = Surface1,
    surfaceContainer = Surface2,
    surfaceContainerHigh = Surface3,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = DangerRed,
    onError = TextPrimary,
    errorContainer = DangerSoft,
    onErrorContainer = DangerRed,
)

private val XsoftShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun XsoftCmmsTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = XsoftDarkColorScheme,
        typography = Typography,
        shapes = XsoftShapes,
        content = content,
    )
}
