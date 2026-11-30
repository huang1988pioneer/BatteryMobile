package com.huang1988pioneer.batterymobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BatteryColors = darkColorScheme(
    primary = Color(0xFFFFC45D),
    onPrimary = Color(0xFF211C14),
    primaryContainer = Color(0xFF443620),
    onPrimaryContainer = Color(0xFFFFDFA6),
    secondary = Color(0xFFA6DAD9),
    background = Color(0xFF151618),
    surface = Color(0xFF202225),
    surfaceVariant = Color(0xFF292C30),
    onBackground = Color(0xFFF6F3EB),
    onSurface = Color(0xFFF6F3EB),
    onSurfaceVariant = Color(0xFFBCBEC1),
    outlineVariant = Color(0xFF3E4043),
    error = Color(0xFFFFB4AB),
)

@Composable
fun BatteryMobileTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BatteryColors, content = content)
}
