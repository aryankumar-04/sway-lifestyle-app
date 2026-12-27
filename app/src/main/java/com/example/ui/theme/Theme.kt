package com.example.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class SwayColors(
    val isDark: Boolean,
    val surface: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val surfaceCard: Color,
    val surfaceRaised: Color,
    val cardLavender: Color,
    val cardBlue: Color,
    val cardPink: Color,
    val cardYellow: Color,
    val navBg: Color,
    val navCircle: Color,
    val borderSubtle: Color,
    val seeAll: Color,
    val primary: Color = SwayPrimary,
    val onPrimary: Color = SwayOnPrimary,
    val brandPurple: Color = BrandPurple,
    val brandFab: Color = BrandFab,
    val accentYellow: Color = AccentYellow,
    val accentBlue: Color = AccentBlue,
    val accentPink: Color = AccentPink,
    val accentOrange: Color = AccentOrange,
) {
    fun cardForTint(tint: SwayTint): Color = when (tint) {
        SwayTint.LAVENDER -> cardLavender
        SwayTint.BLUE -> cardBlue
        SwayTint.PINK -> cardPink
        SwayTint.YELLOW -> cardYellow
        SwayTint.ORANGE -> cardYellow
        SwayTint.NEUTRAL -> surfaceCard
    }

    fun accentForTint(tint: SwayTint): Color = when (tint) {
        SwayTint.LAVENDER -> brandPurple
        SwayTint.BLUE -> accentBlue
        SwayTint.PINK -> accentPink
        SwayTint.YELLOW -> accentYellow
        SwayTint.ORANGE -> accentOrange
        SwayTint.NEUTRAL -> primary
    }

    fun cardForKey(colorKey: String?): Color {
        parseCustomColor(colorKey)?.let { return softCardBackground(it, isDark) }
        return cardForTint(SwayTint.fromKey(colorKey))
    }

    fun accentForKey(colorKey: String?): Color {
        parseCustomColor(colorKey)?.let { return it }
        return accentForTint(SwayTint.fromKey(colorKey))
    }

    fun onAccentForKey(colorKey: String?): Color {
        parseCustomColor(colorKey)?.let { return contrastInkFor(it) }
        return Color.White
    }

    val brandGradient: Brush = Brush.linearGradient(listOf(GradPurple, GradPink, GradYellow))

    val brandHorizontalGradient: Brush = Brush.horizontalGradient(listOf(GradPurple, GradPink, GradYellow))

    val barVerticalGradient: Brush = Brush.verticalGradient(listOf(GradPink, GradPurple))
}

val LightSwayColors = SwayColors(
    isDark = false,
    surface = LightSurface,
    onSurface = LightOnSurface,
    onSurfaceMuted = LightOnSurfaceMuted,
    surfaceCard = LightSurfaceCard,
    surfaceRaised = LightSurfaceRaised,
    cardLavender = LightCardLavender,
    cardBlue = LightCardBlue,
    cardPink = LightCardPink,
    cardYellow = LightCardYellow,
    navBg = LightNavBg,
    navCircle = LightNavCircle,
    borderSubtle = LightBorderSubtle,
    seeAll = LightSeeAll,
)

val DarkSwayColors = SwayColors(
    isDark = true,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    onSurfaceMuted = DarkOnSurfaceMuted,
    surfaceCard = DarkSurfaceCard,
    surfaceRaised = DarkSurfaceRaised,
    cardLavender = DarkCardLavender,
    cardBlue = DarkCardBlue,
    cardPink = DarkCardPink,
    cardYellow = DarkCardYellow,
    navBg = DarkNavBg,
    navCircle = DarkNavCircle,
    borderSubtle = DarkBorderSubtle,
    seeAll = DarkSeeAll,
)

private val SwayLightColorScheme = lightColorScheme(
    primary = SwayPrimary,
    onPrimary = SwayOnPrimary,
    primaryContainer = LightCardLavender,
    onPrimaryContainer = LightOnSurface,
    secondary = BrandPurple,
    onSecondary = SwayOnPrimary,
    secondaryContainer = LightCardBlue,
    onSecondaryContainer = LightOnSurface,
    tertiary = AccentPink,
    onTertiary = SwayOnPrimary,
    background = LightSurface,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceCard,
    onSurfaceVariant = LightOnSurfaceMuted,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceCard,
    surfaceContainer = LightSurfaceCard,
    surfaceContainerHigh = LightSurfaceRaised,
    surfaceContainerHighest = LightCardLavender,
    outline = LightBorderSubtle,
    outlineVariant = LightBorderSubtle,
)

private val SwayDarkColorScheme = darkColorScheme(
    primary = SwayPrimary,
    onPrimary = SwayOnPrimary,
    primaryContainer = DarkCardLavender,
    onPrimaryContainer = DarkOnSurface,
    secondary = BrandPurple,
    onSecondary = DarkSurface,
    secondaryContainer = DarkCardBlue,
    onSecondaryContainer = DarkOnSurface,
    tertiary = AccentPink,
    onTertiary = SwayOnPrimary,
    background = DarkSurface,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceCard,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainerLowest = DarkSurface,
    surfaceContainerLow = DarkSurfaceCard,
    surfaceContainer = DarkSurfaceCard,
    surfaceContainerHigh = DarkSurfaceRaised,
    surfaceContainerHighest = DarkCardLavender,
    outline = DarkBorderSubtle,
    outlineVariant = DarkBorderSubtle,
)

val SwayShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

val LocalSwayColors = staticCompositionLocalOf { LightSwayColors }
val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalIsLowRam = staticCompositionLocalOf { false }

object SwayTheme {
    val colors: SwayColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSwayColors.current

    val reduceMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReduceMotion.current

    val isLowRam: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalIsLowRam.current
}

private fun isSystemAnimationDisabled(context: Context): Boolean {
    return try {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        scale == 0f
    } catch (_: Exception) {
        false
    }
}

private fun isLowRamDevice(context: Context): Boolean {
    return try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.isLowRamDevice == true
    } catch (_: Exception) {
        false
    }
}

@Composable
fun SwayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val reduceMotion = remember(context) { isSystemAnimationDisabled(context) }
    val lowRam = remember(context) { isLowRamDevice(context) }
    val swayColors = if (darkTheme) DarkSwayColors else LightSwayColors
    val m3Scheme = if (darkTheme) SwayDarkColorScheme else SwayLightColorScheme

    CompositionLocalProvider(
        LocalSwayColors provides swayColors,
        LocalReduceMotion provides reduceMotion,
        LocalIsLowRam provides lowRam,
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = SwayTypography,
            shapes = SwayShapes,
            content = content,
        )
    }
}

// Keep alias so any reference compiles cleanly
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) = SwayTheme(darkTheme = darkTheme, content = content)
