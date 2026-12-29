package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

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

// Semantic / Toast / Danger / Pin tokens
val DangerRedLight = Color(0xFFDC2626)
val DangerRedDark = Color(0xFFF87171)
val DangerRedBase = Color(0xFFEF4444)
val ToastSurfaceLight = Color(0xFFEDE5FF)
val ToastTextLight = Color(0xFF1A1408)
val ToastAccentLight = Color(0xFF5B3FE0)
val ToastAccentDark = BrandPurple
val ToastErrorLight = Color(0xFFD92D20)
val ToastErrorDark = Color(0xFFFF6B6B)
val PinIconLight = Color(0xFF5B3FE0)
val PinIconDark = BrandPurple

// Light tokens (unchanged — exact match to Stitch design)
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
val LightScrim = Color.Black.copy(alpha = 0.40f)
val LightCropViewport = Color(0xFF1A1426)

// Charcoal Dark tokens
val CharcoalBackground = Color(0xFF121212)
val CharcoalCard = Color(0xFF1E1E1E)
val CharcoalRaised = Color(0xFF282828)
val CharcoalPressed = Color(0xFF333333)
val CharcoalBorder = Color(0xFF333333)
val CharcoalTextPrimary = Color(0xFFEDEDED)
val CharcoalTextSecondary = Color(0xFFA8A8A8)
const val CharcoalDisabledAlpha = 0.40f
val CharcoalScrim = Color.Black.copy(alpha = 0.60f)
val CharcoalCropViewport = Color(0xFF0A0A0A)

// Small category tinted cards (Charcoal #1E1E1E + 14% accent)
val DarkCardTintAlpha = 0.14f
val DarkCardLavender = lerp(CharcoalCard, BrandPurple, DarkCardTintAlpha)
val DarkCardBlue = lerp(CharcoalCard, AccentBlue, DarkCardTintAlpha)
val DarkCardPink = lerp(CharcoalCard, AccentPink, DarkCardTintAlpha)
val DarkCardYellow = lerp(CharcoalCard, AccentYellow, DarkCardTintAlpha)
val DarkCardOrange = lerp(CharcoalCard, AccentOrange, DarkCardTintAlpha)

// Bottom dock (ONLY deep purple surface allowed in Dark mode)
val DarkNavBg = Color(0xFF19024C)
val DarkNavCircle = Color(0xFF3B2566)
val DarkNavBorder = Color.White.copy(alpha = 0.12f)

// Dark aliases mapped to Charcoal tokens
val DarkSurface = CharcoalBackground
val DarkOnSurface = CharcoalTextPrimary
val DarkOnSurfaceMuted = CharcoalTextSecondary
val DarkSurfaceCard = CharcoalCard
val DarkSurfaceRaised = CharcoalRaised
val DarkBorderSubtle = CharcoalBorder
val DarkSeeAll = BrandPurple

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
