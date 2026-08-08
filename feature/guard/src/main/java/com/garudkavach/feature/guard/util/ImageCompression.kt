package com.garudkavach.feature.guard.util

import android.graphics.Bitmap
import android.graphics.Matrix
import java.io.ByteArrayOutputStream

private const val MAX_DIMENSION_PX = 1920
private const val TARGET_MAX_BYTES = 1024 * 1024

/**
 * Downscales to [MAX_DIMENSION_PX] on the long edge and re-encodes as JPEG, stepping quality
 * down until under [TARGET_MAX_BYTES] — same target as the web app's `browser-image-compression`
 * config (IMPLEMENTATION_PLAN.md §2), reimplemented with `Bitmap.compress`.
 */
fun compressForUpload(source: Bitmap, rotationDegrees: Int = 0): ByteArray {
    val rotated = if (rotationDegrees != 0) {
        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    } else {
        source
    }

    val longEdge = maxOf(rotated.width, rotated.height)
    val scaled = if (longEdge > MAX_DIMENSION_PX) {
        val scale = MAX_DIMENSION_PX.toFloat() / longEdge
        Bitmap.createScaledBitmap(rotated, (rotated.width * scale).toInt(), (rotated.height * scale).toInt(), true)
    } else {
        rotated
    }

    var quality = 90
    var bytes: ByteArray
    do {
        val stream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, stream)
        bytes = stream.toByteArray()
        quality -= 10
    } while (bytes.size > TARGET_MAX_BYTES && quality > 30)

    return bytes
}
