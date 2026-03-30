package com.has.android.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Palette — departure-board dark
val Amber       = Color(0xFFEF9F27)
val AmberDim    = Color(0xFFBA7517)
val AmberPale   = Color(0xFFFAEEDA)
val Surface     = Color(0xFF0F0F12)
val Surface2    = Color(0xFF1A1A1F)
val Surface3    = Color(0xFF252530)
val TextPrimary = Color(0xFFF0EDE8)
val TextDim     = Color(0x80F0EDE8)
val LineGreen   = Color(0xFF97C459)
val LineRed     = Color(0xFFE24B4A)

private val DarkColors = darkColorScheme(
    primary          = Amber,
    onPrimary        = Color(0xFF1A1000),
    primaryContainer = Surface3,
    background       = Surface,
    surface          = Surface2,
    surfaceVariant   = Surface3,
    onBackground     = TextPrimary,
    onSurface        = TextPrimary,
    onSurfaceVariant = TextDim,
    outline          = Color(0x20FFFFFF),
    error            = LineRed,
)

@Composable
fun HasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content     = content,
    )
}
