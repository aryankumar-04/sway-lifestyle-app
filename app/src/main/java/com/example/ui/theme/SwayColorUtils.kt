package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

val PRESET_TINT_KEYS: List<String> = listOf("lavender", "blue", "pink", "yellow")

private val CUSTOM_HEX_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

/** Returns true when [key] is a valid `#RRGGBB` custom card color string. */
fun isCustomColorKey(key: String?): Boolean {
    if (key == null) return false
    return CUSTOM_HEX_REGEX.matches(key.trim())
}

/** Normalizes valid `#RRGGBB` strings to uppercase; returns null otherwise. */
fun normalizeCustomHex(key: String?): String? {
    val trimmed = key?.trim() ?: return null
    return if (CUSTOM_HEX_REGEX.matches(trimmed)) trimmed.uppercase() else null
}

/** Returns a safe persisted color key: preset name or uppercase `#RRGGBB`, else [fallback]. */
fun sanitizeColorKey(raw: String?, fallback: String = "lavender"): String {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return fallback
    normalizeCustomHex(trimmed)?.let { return it }
    val preset = SwayTint.entries.firstOrNull { it.key.equals(trimmed, ignoreCase = true) }
    return preset?.key ?: fallback
}

/** Parses `#RRGGBB` into an opaque Compose [Color], or null if invalid. */
fun parseCustomColor(key: String?): Color? {
    val argb = parseCustomColorArgb(key) ?: return null
    return Color(argb)
}

/** Parses `#RRGGBB` into an opaque ARGB Int (`0xFFRRGGBB`), or null if invalid. */
fun parseCustomColorArgb(key: String?): Int? {
    val normalized = normalizeCustomHex(key) ?: return null
    val rgb = normalized.substring(1).toIntOrNull(16) ?: return null
    return (0xFF shl 24) or rgb
}

/** Formats an ARGB Int as uppercase `#RRGGBB` (alpha discarded). */
fun formatColorHex(argb: Int): String {
    val rgb = argb and 0x00FFFFFF
    return "#%06X".format(rgb)
}

/** Formats a Compose [Color] as uppercase `#RRGGBB`. */
fun formatColorHex(color: Color): String {
    val r = (color.red.coerceIn(0f, 1f) * 255f).roundToInt()
    val g = (color.green.coerceIn(0f, 1f) * 255f).roundToInt()
    val b = (color.blue.coerceIn(0f, 1f) * 255f).roundToInt()
    return "#%02X%02X%02X".format(r, g, b)
}

/**
 * Converts HSV ([hue] in 0..360, [saturation] in 0..1, [value] in 0..1)
 * to an opaque ARGB Int without depending on `android.graphics.Color`.
 */
fun hsvToArgb(hue: Float, saturation: Float, value: Float): Int {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val v = value.coerceIn(0f, 1f)
    val c = v * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val r = ((r1 + m).coerceIn(0f, 1f) * 255f).roundToInt()
    val g = ((g1 + m).coerceIn(0f, 1f) * 255f).roundToInt()
    val b = ((b1 + m).coerceIn(0f, 1f) * 255f).roundToInt()
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

/**
 * Converts an ARGB Int to `[hue (0..360), saturation (0..1), value (0..1)]`
 * without depending on `android.graphics.Color`.
 */
fun argbToHsv(argb: Int): FloatArray {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC

    val h = when {
        delta <= 1e-6f -> 0f
        maxC == r -> 60f * (((g - b) / delta) % 6f)
        maxC == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }

    val s = if (maxC <= 1e-6f) 0f else delta / maxC
    return floatArrayOf(h, s, maxC)
}

/** Creates a calm, readable card background tint from [accent] for Light and Dark themes. */
fun softCardBackground(accent: Color, isDark: Boolean): Color {
    return if (isDark) {
        lerp(CharcoalCard, accent, DarkCardTintAlpha)
    } else {
        lerp(Color.White, accent, 0.14f)
    }
}

/** W3C relative luminance (0 = black, 1 = white) for sRGB [Color]. */
fun relativeLuminance(color: Color): Float {
    fun linearize(channel: Float): Float {
        val c = channel.coerceIn(0f, 1f)
        return if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
    }
    return 0.2126f * linearize(color.red) +
        0.7152f * linearize(color.green) +
        0.0722f * linearize(color.blue)
}

/** Returns dark or light ink maximizing WCAG contrast ratio against [background]. */
fun contrastInkFor(background: Color): Color {
    val bgLum = relativeLuminance(background)
    val darkInk = LightOnSurface
    val lightInk = Color.White
    val darkLum = relativeLuminance(darkInk)
    val lightLum = relativeLuminance(lightInk)
    val contrastDark = (max(bgLum, darkLum) + 0.05f) / (min(bgLum, darkLum) + 0.05f)
    val contrastLight = (max(bgLum, lightLum) + 0.05f) / (min(bgLum, lightLum) + 0.05f)
    return if (contrastDark >= contrastLight) darkInk else lightInk
}
