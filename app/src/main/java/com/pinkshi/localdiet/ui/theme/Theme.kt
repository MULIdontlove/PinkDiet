package com.pinkshi.localdiet.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun PinkDietTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = Rose,
        onPrimary = White,
        primaryContainer = RoseLight,
        onPrimaryContainer = RoseDark,
        secondary = Yellow,
        onSecondary = Ink,
        secondaryContainer = YellowLight,
        background = Cream,
        onBackground = Ink,
        surface = White,
        onSurface = Ink,
        surfaceVariant = CreamDark,
        onSurfaceVariant = Muted,
        outline = RoseLight
    )
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (view.context as? Activity)?.window?.let {
                WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = true
                it.statusBarColor = Color.Transparent.toArgb()
            }
        }
    }
    MaterialTheme(colorScheme = colors, typography = AppTypography, content = content)
}
