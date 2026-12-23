package com.localvideo.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AccentCyan = Color(0xFF38BDF8)
val AccentAmber = Color(0xFFF59E0B)
val AccentEmerald = Color(0xFF10B981)
val SurfaceDark = Color(0xFF111827)
val SurfaceCard = Color(0xFF1F2937)
val SurfaceOverlay = Color(0xCC0F172A)

private val AppDarkColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = Color(0xFF06202E),
    secondary = AccentEmerald,
    onSecondary = Color(0xFF04261B),
    tertiary = AccentAmber,
    background = Color(0xFF0B0F19),
    onBackground = Color(0xFFF3F4F6),
    surface = SurfaceDark,
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = Color(0xFFD1D5DB),
    error = Color(0xFFEF4444),
    onError = Color.White
)

@Composable
fun LocalVideoPlayerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppDarkColorScheme,
        content = content
    )
}
