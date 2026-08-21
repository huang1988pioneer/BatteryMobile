package com.huang1988pioneer.batterymobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BatteryColors = darkColorScheme(
    primary = Color(0xFFB7F397), onPrimary = Color(0xFF153809), primaryContainer = Color(0xFF284D1D),
    secondary = Color(0xFF73E6AF), background = Color(0xFF0B1511), surface = Color(0xFF111F19),
    surfaceVariant = Color(0xFF1A2B23), onBackground = Color(0xFFE7F1EA), onSurface = Color(0xFFE7F1EA),
    onSurfaceVariant = Color(0xFFAEC1B5), outline = Color(0xFF40564A), error = Color(0xFFFFB4AB),
)

@Composable
fun BatteryMobileTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BatteryColors, content = content)
}

