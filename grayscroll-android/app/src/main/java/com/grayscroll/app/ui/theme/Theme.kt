package com.grayscroll.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF090D16)
val SurfaceDark = Color(0xFF111827)
val SurfaceElevated = Color(0xFF1E293B)
val BorderSubtle = Color(0xFF283548)
val IndigoAccent = Color(0xFF818CF8)
val IndigoBright = Color(0xFFA5B4FC)
val EmeraldOk = Color(0xFF34D399)
val AmberWarn = Color(0xFFFBBF24)
val RoseAlert = Color(0xFFF87171)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)

private val GrayScrollColors = darkColorScheme(
    primary = IndigoAccent,
    onPrimary = Color(0xFF090D16),
    secondary = EmeraldOk,
    onSecondary = Color(0xFF090D16),
    background = BgDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = RoseAlert
)

@Composable
fun GrayScrollTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GrayScrollColors,
        content = content
    )
}
