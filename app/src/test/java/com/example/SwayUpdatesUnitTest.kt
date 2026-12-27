package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.DateUtils
import com.example.data.PendingAvatarMode
import com.example.data.SwayProfileDraft
import com.example.ui.screens.PhotoCropMath
import com.example.ui.theme.LightOnSurface
import com.example.ui.theme.argbToHsv
import com.example.ui.theme.contrastInkFor
import com.example.ui.theme.formatColorHex
import com.example.ui.theme.hsvToArgb
import com.example.ui.theme.isCustomColorKey
import com.example.ui.theme.normalizeCustomHex
import com.example.ui.theme.parseCustomColorArgb
import com.example.ui.theme.relativeLuminance
import com.example.ui.theme.sanitizeColorKey
import com.example.ui.theme.softCardBackground
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SwayUpdatesUnitTest {

    // --- SwayColorUtils ---

    @Test
    fun colorHexValidationAndNormalization() {
        assertTrue(isCustomColorKey("#a1b2c3"))
        assertTrue(isCustomColorKey(" #00FF88 "))
        assertFalse(isCustomColorKey("#12345"))
        assertFalse(isCustomColorKey("#1234567"))
        assertFalse(isCustomColorKey("lavender"))
        assertFalse(isCustomColorKey(null))

        assertEquals("#A1B2C3", normalizeCustomHex(" #a1b2c3 "))
        assertNull(normalizeCustomHex("pink"))
        assertEquals(0xFF12ABEF.toInt(), parseCustomColorArgb("#12abef"))
        assertEquals("#12ABEF", formatColorHex(0x8012ABEF.toInt()))
    }

    @Test
    fun sanitizeColorKey_preservesPresetsAndValidHex() {
        assertEquals("lavender", sanitizeColorKey("lavender"))
        assertEquals("pink", sanitizeColorKey("PINK"))
        assertEquals("#FF3366", sanitizeColorKey("#ff3366"))
        assertEquals("lavender", sanitizeColorKey("unknown_key"))
        assertEquals("blue", sanitizeColorKey("", fallback = "blue"))
        assertEquals("lavender", sanitizeColorKey(null))
    }

    @Test
    fun hsvRoundTrip_matchesOriginalColorClosely() {
        val samples = listOf(
            0xFFFF0000.toInt(),
            0xFF00FF00.toInt(),
            0xFF0000FF.toInt(),
            0xFF6B4EFF.toInt(),
            0xFFFF9800.toInt(),
            0xFF222222.toInt(),
            0xFFFFFFFF.toInt(),
        )
        for (orig in samples) {
            val hsv = argbToHsv(orig)
            val roundTrip = hsvToArgb(hsv[0], hsv[1], hsv[2])
            val dr = abs(((orig shr 16) and 0xFF) - ((roundTrip shr 16) and 0xFF))
            val dg = abs(((orig shr 8) and 0xFF) - ((roundTrip shr 8) and 0xFF))
            val db = abs((orig and 0xFF) - (roundTrip and 0xFF))
            assertTrue("R mismatch for ${formatColorHex(orig)}: $dr", dr <= 1)
            assertTrue("G mismatch for ${formatColorHex(orig)}: $dg", dg <= 1)
            assertTrue("B mismatch for ${formatColorHex(orig)}: $db", db <= 1)
        }
    }

    @Test
    fun contrastInk_picksDarkOnBrightAndLightOnDark() {
        assertEquals(LightOnSurface, contrastInkFor(Color(0xFFFFEB3B)))
        assertEquals(LightOnSurface, contrastInkFor(Color(0xFFFFFFFF)))
        assertEquals(Color.White, contrastInkFor(Color(0xFF1A103D)))
        assertEquals(Color.White, contrastInkFor(Color(0xFF000000)))
    }

    @Test
    fun softCardBackground_producesReadableLightAndDarkTints() {
        val accent = Color(0xFF00BFA5)
        val lightBg = softCardBackground(accent, isDark = false)
        val darkBg = softCardBackground(accent, isDark = true)
        assertNotEquals(lightBg, darkBg)
        assertTrue(relativeLuminance(lightBg) > 0.7f)
        assertTrue(relativeLuminance(darkBg) < 0.25f)
    }

    // --- DateUtils.millisUntilNextMidnight ---

    @Test
    fun millisUntilNextMidnight_isPositiveAndWithinOneDay() {
        val ms = DateUtils.millisUntilNextMidnight()
        assertTrue("Expected positive delay, got $ms", ms > 0L)
        assertTrue("Expected <= 24h, got $ms", ms <= DateUtils.ONE_DAY_MILLIS + 60_000L)
    }

    // --- SwayProfileDraft ---

    @Test
    fun profileDraft_disablesSaveWhenUnchangedBlankOrBusy() {
        assertFalse(
            SwayProfileDraft.isSaveEnabled(
                draftName = "Aryan",
                draftDescription = "Bio",
                pendingAvatarMode = PendingAvatarMode.KEEP,
                pendingTempPath = null,
                savedName = "Aryan",
                savedDescription = "Bio",
                savedAvatarPath = "/data/avatar.jpg",
            ),
        )
        assertFalse(
            SwayProfileDraft.isSaveEnabled(
                draftName = "   ",
                draftDescription = "Bio",
                pendingAvatarMode = PendingAvatarMode.KEEP,
                pendingTempPath = null,
                savedName = "Aryan",
                savedDescription = "Bio",
                savedAvatarPath = null,
            ),
        )
        assertFalse(
            SwayProfileDraft.isSaveEnabled(
                draftName = "New Name",
                draftDescription = "Bio",
                pendingAvatarMode = PendingAvatarMode.KEEP,
                pendingTempPath = null,
                savedName = "Aryan",
                savedDescription = "Bio",
                savedAvatarPath = null,
                isBusy = true,
            ),
        )
    }

    @Test
    fun profileDraft_enablesSaveOnAnyEditAndDisablesWhenReverted() {
        assertTrue(
            SwayProfileDraft.isSaveEnabled(
                draftName = "Aryan K",
                draftDescription = "Bio",
                pendingAvatarMode = PendingAvatarMode.KEEP,
                pendingTempPath = null,
                savedName = "Aryan",
                savedDescription = "Bio",
                savedAvatarPath = null,
            ),
        )
        assertTrue(
            SwayProfileDraft.isSaveEnabled(
                draftName = "Aryan",
                draftDescription = "Updated bio",
                pendingAvatarMode = PendingAvatarMode.KEEP,
                pendingTempPath = null,
                savedName = "Aryan",
                savedDescription = "Bio",
                savedAvatarPath = null,
            ),
        )
        assertTrue(
            SwayProfileDraft.isSaveEnabled(
                draftName = "Aryan",
                draftDescription = "Bio",
                pendingAvatarMode = PendingAvatarMode.SET_TEMP,
                pendingTempPath = "/cache/preview.jpg",
                savedName = "Aryan",
                savedDescription = "Bio",
                savedAvatarPath = null,
            ),
        )
        assertTrue(
            SwayProfileDraft.isSaveEnabled(
                draftName = "Aryan",
                draftDescription = "Bio",
                pendingAvatarMode = PendingAvatarMode.REMOVE,
                pendingTempPath = null,
                savedName = "Aryan",
                savedDescription = "Bio",
                savedAvatarPath = "/data/avatar.jpg",
            ),
        )
        // Removing when there was never a saved photo is NOT a change
        assertFalse(
            SwayProfileDraft.isSaveEnabled(
                draftName = "Aryan",
                draftDescription = "Bio",
                pendingAvatarMode = PendingAvatarMode.REMOVE,
                pendingTempPath = null,
                savedName = "Aryan",
                savedDescription = "Bio",
                savedAvatarPath = null,
            ),
        )
    }

    // --- PhotoCropMath ---

    @Test
    fun photoCropMath_normalizesRotationAndSwapsDimensions() {
        assertEquals(0, PhotoCropMath.normalizeRotation(0))
        assertEquals(90, PhotoCropMath.normalizeRotation(90))
        assertEquals(270, PhotoCropMath.normalizeRotation(-90))
        assertEquals(0, PhotoCropMath.normalizeRotation(360))
        assertEquals(180, PhotoCropMath.normalizeRotation(540))

        assertEquals(1200f to 600f, PhotoCropMath.rotatedDimensions(1200, 600, 0))
        assertEquals(600f to 1200f, PhotoCropMath.rotatedDimensions(1200, 600, 90))
        assertEquals(1200f to 600f, PhotoCropMath.rotatedDimensions(1200, 600, 180))
        assertEquals(600f to 1200f, PhotoCropMath.rotatedDimensions(1200, 600, 270))
    }

    @Test
    fun photoCropMath_clampsPanInsideCoverBoundsAcrossZoomAndAngles() {
        // 2:1 landscape at zoom=1: vertical has 0 slack, horizontal has 0.5 slack
        val (maxX1, maxY1) = PhotoCropMath.maxPanNorm(1200, 600, 0, zoom = 1f)
        assertEquals(0.5f, maxX1, 1e-4f)
        assertEquals(0f, maxY1, 1e-4f)

        val (cx, cy) = PhotoCropMath.clampPan(2f, -1f, 1200, 600, 0, zoom = 1f)
        assertEquals(0.5f, cx, 1e-4f)
        assertEquals(0f, cy, 1e-4f)

        // Rotated 90° becomes portrait 1:2: horizontal has 0 slack, vertical has 0.5 slack
        val rotated = PhotoCropMath.rotateClockwise90(
            current = PhotoCropMath.CropState(rotationDeg = 0, zoom = 1f, panXNorm = 0.4f, panYNorm = 0f),
            srcWidth = 1200,
            srcHeight = 600,
        )
        assertEquals(90, rotated.rotationDeg)
        assertEquals(0f, rotated.panXNorm, 1e-4f)
        assertEquals(0.4f, rotated.panYNorm, 1e-4f)

        // At zoom=2 on square image, slack is (2-1)/2 = 0.5 on both axes
        val (sqX, sqY) = PhotoCropMath.maxPanNorm(1000, 1000, 180, zoom = 2f)
        assertEquals(0.5f, sqX, 1e-4f)
        assertEquals(0.5f, sqY, 1e-4f)
    }
}
