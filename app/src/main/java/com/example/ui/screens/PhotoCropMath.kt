package com.example.ui.screens

import kotlin.math.max

/**
 * Pure JVM-testable geometry math shared by the circular Photo Crop Editor preview
 * and the off-main-thread JPEG cropper so saved output matches preview exactly.
 *
 * Pan values are normalized to the crop circle diameter (1.0 == full circle width/height).
 */
object PhotoCropMath {
    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 4f

    data class CropState(
        val rotationDeg: Int = 0,
        val zoom: Float = 1f,
        val panXNorm: Float = 0f,
        val panYNorm: Float = 0f,
    )

    fun normalizeRotation(deg: Int): Int {
        val mod = ((deg % 360) + 360) % 360
        return (mod / 90) * 90
    }

    /** Effective displayed (width, height) after applying right-angle rotation. */
    fun rotatedDimensions(srcWidth: Int, srcHeight: Int, rotationDeg: Int): Pair<Float, Float> {
        val norm = normalizeRotation(rotationDeg)
        val w = srcWidth.coerceAtLeast(1).toFloat()
        val h = srcHeight.coerceAtLeast(1).toFloat()
        return if (norm == 90 || norm == 270) h to w else w to h
    }

    /** Scale multiplier mapping source pixels into unit-circle-diameter space to cover the circle at zoom=1. */
    fun unitCoverScale(srcWidth: Int, srcHeight: Int, rotationDeg: Int): Float {
        val (rotW, rotH) = rotatedDimensions(srcWidth, srcHeight, rotationDeg)
        return max(1f / rotW, 1f / rotH)
    }

    /** Maximum allowed normalized pan offset so the rotated image always completely covers the circle. */
    fun maxPanNorm(srcWidth: Int, srcHeight: Int, rotationDeg: Int, zoom: Float): Pair<Float, Float> {
        val safeZoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val (rotW, rotH) = rotatedDimensions(srcWidth, srcHeight, rotationDeg)
        val scale = unitCoverScale(srcWidth, srcHeight, rotationDeg) * safeZoom
        val maxX = max(0f, (rotW * scale - 1f) / 2f)
        val maxY = max(0f, (rotH * scale - 1f) / 2f)
        return maxX to maxY
    }

    /** Clamps normalized pan offsets strictly inside valid image-cover bounds. */
    fun clampPan(
        panXNorm: Float,
        panYNorm: Float,
        srcWidth: Int,
        srcHeight: Int,
        rotationDeg: Int,
        zoom: Float,
    ): Pair<Float, Float> {
        val (maxX, maxY) = maxPanNorm(srcWidth, srcHeight, rotationDeg, zoom)
        return panXNorm.coerceIn(-maxX, maxX) to panYNorm.coerceIn(-maxY, maxY)
    }

    /** Rotates current crop state 90 degrees clockwise, keeping the pan vector aligned and clamped. */
    fun rotateClockwise90(
        current: CropState,
        srcWidth: Int,
        srcHeight: Int,
    ): CropState {
        val nextRot = normalizeRotation(current.rotationDeg + 90)
        val (clampedX, clampedY) = clampPan(
            panXNorm = -current.panYNorm,
            panYNorm = current.panXNorm,
            srcWidth = srcWidth,
            srcHeight = srcHeight,
            rotationDeg = nextRot,
            zoom = current.zoom,
        )
        return current.copy(
            rotationDeg = nextRot,
            panXNorm = clampedX,
            panYNorm = clampedY,
        )
    }
}
