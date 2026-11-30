package com.nanomechanic.app.ui.scanner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.YuvImage
import androidx.camera.core.ImageProxy
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

fun ImageProxy.toBitmapCompat(): Bitmap = when (format) {
    ImageFormat.JPEG -> decodeJpegPlane()
    ImageFormat.YUV_420_888 -> decodeYuv420()
    PixelFormat.RGBA_8888 -> decodeRgba()
    else -> error("Unsupported camera capture format: $format")
}

private fun ImageProxy.decodeJpegPlane(): Bitmap {
    val buffer = planes.firstOrNull()?.buffer ?: error("The JPEG capture has no planes")
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    return requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size)) {
        "The JPEG capture could not be decoded"
    }
}

private fun ImageProxy.decodeYuv420(): Bitmap {
    val chromaWidth = (width + 1) / 2
    val chromaHeight = (height + 1) / 2
    val nv21 = ByteArray(width * height + chromaWidth * chromaHeight * 2)
    val yPlane = planes[0]
    val yBuffer = yPlane.buffer.duplicate()
    for (row in 0 until height) {
        val rowStart = row * yPlane.rowStride
        if (yPlane.pixelStride == 1) {
            yBuffer.position(rowStart)
            yBuffer.get(nv21, row * width, width)
        } else {
            for (column in 0 until width) {
                nv21[row * width + column] = yBuffer.get(rowStart + column * yPlane.pixelStride)
            }
        }
    }

    val uBuffer = planes[1].buffer.duplicate()
    val vBuffer = planes[2].buffer.duplicate()
    val uPlane = planes[1]
    val vPlane = planes[2]
    var offset = width * height
    for (row in 0 until chromaHeight) {
        for (column in 0 until chromaWidth) {
            val uIndex = row * uPlane.rowStride + column * uPlane.pixelStride
            val vIndex = row * vPlane.rowStride + column * vPlane.pixelStride
            nv21[offset] = vBuffer.get(vIndex)
            nv21[offset + 1] = uBuffer.get(uIndex)
            offset += 2
        }
    }

    val output = ByteArrayOutputStream()
    val compressed = YuvImage(nv21, ImageFormat.NV21, width, height, null)
        .compressToJpeg(Rect(0, 0, width, height), 90, output)
    check(compressed) { "The YUV capture could not be converted" }
    val bytes = output.toByteArray()
    return requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size)) {
        "The converted capture could not be decoded"
    }
}

private fun ImageProxy.decodeRgba(): Bitmap {
    val plane = planes.firstOrNull() ?: error("The RGBA capture has no planes")
    val buffer = plane.buffer.duplicate()
    val rowBytes = width * 4
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    if (plane.rowStride == rowBytes) {
        bitmap.copyPixelsFromBuffer(buffer)
    } else {
        val pixels = ByteArray(rowBytes * height)
        for (row in 0 until height) {
            buffer.position(row * plane.rowStride)
            buffer.get(pixels, row * rowBytes, rowBytes)
        }
        bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(pixels))
    }
    return bitmap
}
