package com.floating.sidebar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.floating.sidebar.data.model.ThemeMode

@Composable
fun FloatingSidebarTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accent: Color = DefaultAccent,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (dark) {
        val surface = Color(0xFF1C1C20)
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.30f).compositeOver(surface),
            onPrimaryContainer = Color.White,
            secondary = accent,
            background = Color(0xFF121214),
            onBackground = Color(0xFFEDEAF2),
            surface = surface,
            onSurface = Color(0xFFEDEAF2),
            surfaceVariant = Color(0xFF2A2A30),
            onSurfaceVariant = Color(0xFFC9C5D0)
        )
    } else {
        val surface = Color.White
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.14f).compositeOver(surface),
            onPrimaryContainer = Color(0xFF1C1B1F),
            secondary = accent,
            background = Color(0xFFF7F6FA),
            onBackground = Color(0xFF1C1B1F),
            surface = surface,
            onSurface = Color(0xFF1C1B1F),
            surfaceVariant = Color(0xFFECEAF2),
            onSurfaceVariant = Color(0xFF49454F)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
