package com.nanomechanic.app.presentation

import android.graphics.Bitmap
import android.graphics.Matrix
import kotlin.math.roundToInt

private const val MAX_IMAGE_DIMENSION = 1_600

fun Bitmap.prepareForAnalysis(rotationDegrees: Int = 0): Bitmap {
    val normalizedRotation = ((rotationDegrees % 360) + 360) % 360
    val rotated = if (normalizedRotation == 0) {
        this
    } else {
        Bitmap.createBitmap(
            this,
            0,
            0,
            width,
            height,
            Matrix().apply { postRotate(normalizedRotation.toFloat()) },
            true,
        )
    }
    val largestDimension = maxOf(rotated.width, rotated.height)
    val scaled = if (largestDimension <= MAX_IMAGE_DIMENSION) {
        rotated
    } else {
        val scale = MAX_IMAGE_DIMENSION.toFloat() / largestDimension
        Bitmap.createScaledBitmap(
            rotated,
            (rotated.width * scale).roundToInt().coerceAtLeast(1),
            (rotated.height * scale).roundToInt().coerceAtLeast(1),
            true,
        )
    }

    if (rotated !== this) recycle()
    if (scaled !== rotated) rotated.recycle()
    return scaled
}
