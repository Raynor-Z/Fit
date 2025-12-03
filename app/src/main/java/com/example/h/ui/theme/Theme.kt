package com.example.h.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun HTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val currentTheme by ThemeManager.getThemeColor(context)
        .collectAsState(initial = ThemeManager.ThemeColor.Default)

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamicScheme = if (darkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            // 覆盖动态颜色方案中的主题色
            dynamicScheme.copy(
                primary = currentTheme.primary,
                onPrimary = currentTheme.onPrimary,
                primaryContainer = currentTheme.primaryContainer,
                onPrimaryContainer = currentTheme.onPrimaryContainer
            )
        }
        darkTheme -> darkColorScheme(
            primary = currentTheme.primary,
            onPrimary = currentTheme.onPrimary,
            primaryContainer = currentTheme.primaryContainer,
            onPrimaryContainer = currentTheme.onPrimaryContainer
        )
        else -> lightColorScheme(
            primary = currentTheme.primary,
            onPrimary = currentTheme.onPrimary,
            primaryContainer = currentTheme.primaryContainer,
            onPrimaryContainer = currentTheme.onPrimaryContainer
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}