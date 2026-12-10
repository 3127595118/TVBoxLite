package com.afuse.tvboxlite.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Afusekt 风格配色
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

private val Scheme = darkColorScheme(
    primary = Pri,
    onPrimary = Color.White,
    secondary = Pri2,
    background = Bg,
    onBackground = Ink,
    surface = Surf,
    onSurface = Ink,
    surfaceVariant = Card,
    onSurfaceVariant = Dim,
    outline = Line,
    error = Err
)

@Composable
fun TvBoxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
