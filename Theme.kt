package com.example.batteryguard.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Emerald = Color(0xFF10B981)
private val EmeraldDark = Color(0xFF047857)
private val Amber = Color(0xFFF59E0B)
private val Coral = Color(0xFFEF4444)

private val LightColors = lightColorScheme(
    primary = EmeraldDark,
    onPrimary = Color.White,
    secondary = Amber,
    error = Coral,
    background = Color(0xFFF4F7F6),
    surface = Color.White,
    onBackground = Color(0xFF111827),
    onSurface = Color(0xFF111827)
)

private val DarkColors = darkColorScheme(
    primary = Emerald,
    onPrimary = Color(0xFF052E16),
    secondary = Amber,
    error = Coral,
    background = Color(0xFF0B1210),
    surface = Color(0xFF13201C),
    onBackground = Color(0xFFE5E7EB),
    onSurface = Color(0xFFE5E7EB)
)

@Composable
fun BatteryGuardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
