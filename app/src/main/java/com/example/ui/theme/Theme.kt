package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CircuitryColorScheme =
  darkColorScheme(
    primary = AccentCyan,
    onPrimary = AmoledBlack,
    secondary = NodeBoolOrange,
    onSecondary = AmoledBlack,
    tertiary = NodeNumberGreen,
    onTertiary = AmoledBlack,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = SurfacePanel,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = GridMajor,
    error = ErrorRed,
    onError = AmoledBlack,
  )

@Composable
fun CircuitryTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = CircuitryColorScheme,
    typography = Typography,
    content = content,
  )
}
