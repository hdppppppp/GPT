package com.gis.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// C 端沉浸式深色主题（AI 绘画产品主流审美）
private val DarkColors = darkColorScheme(
    primary = Color(0xFFA78BFA),
    onPrimary = Color(0xFF17102B),
    primaryContainer = Color(0xFF3B2A66),
    onPrimaryContainer = Color(0xFFE9DEFF),
    secondary = Color(0xFFF472B6),
    onSecondary = Color(0xFF2B0E1D),
    background = Color(0xFF0B0A14),
    onBackground = Color(0xFFECEAF4),
    surface = Color(0xFF161322),
    onSurface = Color(0xFFECEAF4),
    surfaceVariant = Color(0xFF211D30),
    onSurfaceVariant = Color(0xFFA9A3C2),
    outline = Color(0xFF3A3452),
    error = Color(0xFFF87171),
    surfaceContainer = Color(0xFF1B1828),
)

@Composable
fun GisTheme(content: @Composable () -> Unit) {
    // App 内固定深色；如需跟随系统可改用 isSystemInDarkTheme() 分支
    MaterialTheme(
        colorScheme = DarkColors,
        content = content,
    )
}
