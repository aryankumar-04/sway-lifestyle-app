package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand & Accents (shared across Light and Dark)
val SwayPrimary = Color(0xFF6B4EFF)
val SwayOnPrimary = Color(0xFFFFFFFF)
val BrandPurple = Color(0xFFBEA1FF)
val BrandFab = Color(0xFFC39FFF)
val AccentYellow = Color(0xFFF4C042)
val AccentBlue = Color(0xFF44A5E6)
val AccentPink = Color(0xFFF980BB)
val AccentOrange = Color(0xFFF28B50)

// Gradients
val GradPurple = Color(0xFFB99CFA)
val GradPink = Color(0xFFF980BB)
val GradYellow = Color(0xFFF2C852)

// Light tokens (exact match to Stitch design)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF1A1408)
val LightOnSurfaceMuted = Color(0xFF55535A)
val LightSurfaceCard = Color(0xFFF6F5F8)
val LightSurfaceRaised = Color(0xFFFFFFFF)
val LightCardLavender = Color(0xFFF5F0FF)
val LightCardBlue = Color(0xFFEBF7FF)
val LightCardPink = Color(0xFFFFF3F9)
val LightCardYellow = Color(0xFFFFF8E6)
val LightNavBg = Color(0xFF19024C)
val LightNavCircle = Color(0xFF3B2566)
val LightBorderSubtle = Color(0xFFE8E6EE)
val LightSeeAll = Color(0xFF6B4EFF)

// Dark tokens (exact match to Stitch design)
val DarkSurface = Color(0xFF0F0A1F)
val DarkOnSurface = Color(0xFFF5F3FF)
val DarkOnSurfaceMuted = Color(0xFFA9A3C2)
val DarkSurfaceCard = Color(0xFF1B1433)
val DarkSurfaceRaised = Color(0xFF241B42)
val DarkCardLavender = Color(0xFF231B3E)
val DarkCardBlue = Color(0xFF16203B)
val DarkCardPink = Color(0xFF2B1733)
val DarkCardYellow = Color(0xFF2B221C)
val DarkNavBg = Color(0xFF241556)
val DarkNavCircle = Color(0xFF35236E)
val DarkBorderSubtle = Color(0xFF2F264A)
val DarkSeeAll = Color(0xFFBEA1FF)

enum class SwayTint(val key: String) {
    LAVENDER("lavender"),
    BLUE("blue"),
    PINK("pink"),
    YELLOW("yellow"),
    ORANGE("orange"),
    NEUTRAL("neutral");

    companion object {
        fun fromKey(key: String?): SwayTint =
            entries.firstOrNull { it.key == key } ?: LAVENDER
    }
}
