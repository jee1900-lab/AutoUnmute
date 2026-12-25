package com.autounmute.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val TealPrimary = Color(0xFF0F766E)
val TealLight = Color(0xFF14B8A6)
val TealContainer = Color(0xFFCCFBF1)
val TealOnContainer = Color(0xFF042F2E)

val AmberAccent = Color(0xFFD97706)
val AmberLight = Color(0xFFF59E0B)
val AmberContainer = Color(0xFFFEF3C7)
val AmberOnContainer = Color(0xFF451A03)

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealOnContainer,
    secondary = AmberAccent,
    onSecondary = Color.White,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberOnContainer,
    background = Color(0xFFF4F7F6),
    onBackground = Color(0xFF111827),
    surface = Color.White,
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE7EFED),
    onSurfaceVariant = Color(0xFF475569)
)

private val DarkColors = darkColorScheme(
    primary = TealLight,
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = AmberLight,
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0B1413),
    onBackground = Color(0xFFE6F0EE),
    surface = Color(0xFF121E1D),
    onSurface = Color(0xFFE6F0EE),
    surfaceVariant = Color(0xFF1C2D2B),
    onSurfaceVariant = Color(0xFFA7B7B5)
)

@Composable
fun AutoUnmuteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
