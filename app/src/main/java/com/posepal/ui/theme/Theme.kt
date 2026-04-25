package com.posepal.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val PosePalColorScheme = darkColorScheme(
    primary          = AccentGold,
    secondary        = AccentGreen,
    tertiary         = AccentAmber,
    background       = DarkBackground,
    surface          = SurfaceDark,
    surfaceVariant   = SurfaceMid,
    onPrimary        = DarkBackground,
    onSecondary      = DarkBackground,
    onBackground     = TextPrimary,
    onSurface        = TextPrimary,
    onSurfaceVariant = TextSecondary,
    error            = AccentRed,
    onError          = TextPrimary,
)

@Composable
fun PosePalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PosePalColorScheme,
        typography  = Typography,
        content     = content
    )
}
