package com.example.h.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore by preferencesDataStore(name = "theme_settings")

object ThemeManager {
    private val THEME_KEY = stringPreferencesKey("selected_theme")
    
    // 定义可用的主题色
    enum class ThemeColor(
        val title: String,
        val primary: Color,
        val onPrimary: Color = Color.White,
        val primaryContainer: Color,
        val onPrimaryContainer: Color = Color.Black
    ) {
        Default(
            title = "默认蓝",
            primary = Color(0xFF2196F3),
            primaryContainer = Color(0xFFBBDEFB),
        ),
        SakuraPink(
            title = "樱花粉",
            primary = Color(0xFFFF69B4),
            primaryContainer = Color(0xFFFFE4E1),
        ),
        MatteGreen(
            title = "抹茶绿",
            primary = Color(0xFF4CAF50),
            primaryContainer = Color(0xFFC8E6C9),
        ),
        SunsetOrange(
            title = "日落橙",
            primary = Color(0xFFFF5722),
            primaryContainer = Color(0xFFFFCCBC),
        ),
        LavenderPurple(
            title = "薰衣草紫",
            primary = Color(0xFF9C27B0),
            primaryContainer = Color(0xFFE1BEE7),
        )
    }

    // 保存主题选择
    suspend fun saveThemeColor(context: Context, theme: ThemeColor) {
        context.themeDataStore.edit { preferences ->
            preferences[THEME_KEY] = theme.name
        }
    }

    // 获取保存的主题
    fun getThemeColor(context: Context): Flow<ThemeColor> {
        return context.themeDataStore.data.map { preferences ->
            val themeName = preferences[THEME_KEY] ?: ThemeColor.Default.name
            ThemeColor.valueOf(themeName)
        }
    }
} 