package com.hongyang.githubdaily.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = Color(0xFFD13A2F),
    onPrimary = Color.White,
    secondary = Color(0xFF285F7A),
    tertiary = Color(0xFFA66B12),
    background = Color(0xFFF4EFE5),
    onBackground = Color(0xFF181715),
    surface = Color(0xFFFFFCF6),
    onSurface = Color(0xFF181715),
    surfaceVariant = Color(0xFFE4DDD0),
    onSurfaceVariant = Color(0xFF5F5A52),
    outline = Color(0xFFC9C0B2),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF06050),
    onPrimary = Color(0xFF2B0906),
    secondary = Color(0xFF75B6D4),
    tertiary = Color(0xFFE7B25B),
    background = Color(0xFF11100F),
    onBackground = Color(0xFFF2ECE1),
    surface = Color(0xFF1B1917),
    onSurface = Color(0xFFF2ECE1),
    surfaceVariant = Color(0xFF2A2723),
    onSurfaceVariant = Color(0xFFB6AEA2),
    outline = Color(0xFF4A453E),
    error = Color(0xFFFFB4AB)
)

@Composable
fun GitHubDailyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}