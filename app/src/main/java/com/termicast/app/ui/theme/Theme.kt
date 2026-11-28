package com.termicast.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val TermiDarkScheme = darkColorScheme(
    primary = TermiCyan,
    onPrimary = TermiBase,
    primaryContainer = TermiBlue,
    onPrimaryContainer = TermiText,
    secondary = TermiBlue,
    onSecondary = TermiText,
    tertiary = TermiPurple,
    background = TermiBase,
    onBackground = TermiText,
    surface = TermiGlass,
    onSurface = TermiText,
    surfaceVariant = TermiGlassSoft,
    onSurfaceVariant = TermiMuted,
    outline = Color(0x553B82F6),
    error = TermiRed
)

@Composable
fun TermiCastTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }
    MaterialTheme(
        colorScheme = TermiDarkScheme,
        typography = TermiTypography,
        content = content
    )
}
