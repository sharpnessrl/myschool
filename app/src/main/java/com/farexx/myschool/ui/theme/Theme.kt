package com.farexx.myschool.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA6D388),
    onPrimary = Color(0xFF0E1A0A),
    primaryContainer = Color(0xFF2F4426),
    onPrimaryContainer = Color(0xFFD7F0C8),
    secondary = Color(0xFF8FCB74),
    onSecondary = Color(0xFF0E1A0A),
    background = Color(0xFF10160D),
    onBackground = Color(0xFFE8F0E2),
    surface = Color(0xFF1C2716),
    onSurface = Color(0xFFE8F0E2),
    surfaceVariant = Color(0xFF24321D),
    onSurfaceVariant = Color(0xFFA8B8A0),
    outline = Color(0xFF3A4F2E),
    error = Color(0xFFF2B8B5)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF4E7A34),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7E8C5),
    onPrimaryContainer = Color(0xFF1A2415),
    secondary = Color(0xFF6B9B4A),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFFBFDF8),
    onBackground = Color(0xFF1A2415),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A2415),
    surfaceVariant = Color(0xFFEEF6E8),
    onSurfaceVariant = Color(0xFF5A6B52),
    outline = Color(0xFFD7E6CD),
    error = Color(0xFFB3261E)
)

@Composable
fun MySchoolTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
