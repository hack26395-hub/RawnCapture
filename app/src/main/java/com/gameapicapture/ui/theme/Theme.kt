package com.gameapicapture.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = ProxyGreen,
    onPrimary = Color.Black,
    primaryContainer = ProxyGreenDark,
    onPrimaryContainer = Color.Black,
    secondary = ProxyBlue,
    onSecondary = Color.Black,
    tertiary = ProxyOrange,
    background = SurfaceDark,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = ErrorRed,
    onError = Color.White,
    outline = DividerColor
)

@Composable
fun GameAPICaptureTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
