package com.afuse.tvboxlite.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 基础配色
val Bg       = Color(0xFF0E1117)
val Surf     = Color(0xFF151B26)
val Card     = Color(0xFF1A2332)
val Card2    = Color(0xFF212D42)
val Pri      = Color(0xFF4F8CFF)
val Pri2     = Color(0xFF7C5CFF)
val Ink      = Color(0xFFE8EEFC)
val Dim      = Color(0xFF8B98B0)
val Line     = Color(0xFF233047)
val Ok       = Color(0xFF22C55E)
val Warn     = Color(0xFFF59E0B)
val Err      = Color(0xFFEF4444)

// 强调色方案
val ACCENTS = listOf(
    Pri to Pri2,                          // 蓝紫
    Color(0xFFFF6B35) to Color(0xFFFFA04F), // 橙
    Color(0xFF22C55E) to Color(0xFF4ADE80), // 绿
    Color(0xFFEC4899) to Color(0xFFF472B6), // 粉
    Color(0xFF06B6D4) to Color(0xFF22D3EE)  // 青
)

/** 当前主题色（由 App 运行时设置） */
object ThemeState {
    @Volatile var dark = true
    @Volatile var accent = 0
    fun primary(): Color = ACCENTS.getOrNull(accent)?.first ?: Pri
    fun secondary(): Color = ACCENTS.getOrNull(accent)?.second ?: Pri2
}

private fun scheme(dark: Boolean) = if (dark) darkColorScheme(
    primary = ThemeState.primary(),
    onPrimary = Color.White,
    secondary = ThemeState.secondary(),
    background = Bg,
    onBackground = Ink,
    surface = Surf,
    onSurface = Ink,
    surfaceVariant = Card,
    onSurfaceVariant = Dim,
    outline = Line,
    error = Err
) else lightColorScheme(
    primary = ThemeState.primary(),
    onPrimary = Color.White,
    secondary = ThemeState.secondary(),
    background = Color(0xFFF5F6F8),
    onBackground = Color(0xFF1A1A1A),
    surface = Color.White,
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFEEF0F3),
    onSurfaceVariant = Color(0xFF6B7280),
    outline = Color(0xFFDDD),
    error = Err
)

@Composable
fun TvBoxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme(ThemeState.dark), content = content)
}
