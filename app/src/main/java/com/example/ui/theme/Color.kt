package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val IndigoPrimary = Color(0xFF5B4CF5)
val IndigoLight = Color(0xFF9E97FF)
val MintSecondary = Color(0xFF00C49A)
val CoralAccent = Color(0xFFFF6B6B)

val DarkBackground = Color(0xFF0B0D14)
val DarkSurface = Color(0xFF131622)
val DarkSurfaceVariant = Color(0xFF1D2234)
val DarkOnSurface = Color(0xFFF3F4F8)
val DarkOnSurfaceVariant = Color(0xFFA2A9BE)

val LightBackground = Color(0xFFF7F6F2)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFECEAE2)
val LightOnSurface = Color(0xFF141620)
val LightOnSurfaceVariant = Color(0xFF5D6275)

fun parseHexColor(hex: String, fallback: Color = IndigoPrimary): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
    }.getOrDefault(fallback)
}
