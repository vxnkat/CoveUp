package com.vxnkat.coveup.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import java.io.File
import kotlin.math.hypot
import kotlin.math.max

/** One scanned page: the photo, four corners (0..1 of the picture: TL, TR, BR, BL), a filter and a rotation. */
class ScanPage(
    val file: File,
    val corners: List<Float> = DEFAULT_CORNERS,
    val filter: Int = 0,   // 0 original, 1 brighten, 2 document
    val rot: Int = 0,      // quarter turns
) {
    fun copy(corners: List<Float> = this.corners, filter: Int = this.filter, rot: Int = this.rot) =
        ScanPage(file, corners, filter, rot)

    companion object {
        val DEFAULT_CORNERS = listOf(0.06f, 0.06f, 0.94f, 0.06f, 0.94f, 0.94f, 0.06f, 0.94f)
    }
}

object Scan {
    /** 4 x 5 colour matrix for each filter (null = untouched). Same layout for Android and Compose. */
    fun matrixArray(filter: Int): FloatArray? = when (filter) {
        1 -> {
            val c = 1.3f
            val t = 128f * (1f - c) + 40f
            floatArrayOf(c, 0f, 0f, 0f, t, 0f, c, 0f, 0f, t, 0f, 0f, c, 0f, t, 0f, 0f, 0f, 1f, 0f)
        }
        2 -> {
            val c = 1.9f
            val t = 128f * (1f - c) + 40f
            // grey first, then strong contrast
            val g = floatArrayOf(
                0.299f * c, 0.587f * c, 0.114f * c, 0f, t,
                0.299f * c, 0.587f * c, 0.114f * c, 0f, t,
                0.299f * c, 0.587f * c, 0.114f * c, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            )
            g
        }
        else -> null
    }

    private fun rotate(src: Bitmap, quarter: Int): Bitmap {
        val q = ((quarter % 4) + 4) % 4
        if (q == 0) return src
        val m = Matrix()
        m.postRotate(q * 90f)
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    }

    /** The picture as it will be cropped from (rotated), small enough for the screen. */
    fun preview(vault: Vault, page: ScanPage, maxDim: Int): Bitmap? {
        val src = vault.decode(Uri.fromFile(page.file), maxDim) ?: return null
        return rotate(src, page.rot)
    }

    /** Crops the page flat from its four corners and applies the filter. */
    fun render(vault: Vault, page: ScanPage, maxDim: Int): Bitmap? {
        val src = preview(vault, page, maxDim) ?: return null
        val w = src.width.toFloat()
        val h = src.height.toFloat()
        val p = FloatArray(8) { i -> page.corners[i] * (if (i % 2 == 0) w else h) }
        fun d(a: Int, b: Int) = hypot(p[a * 2] - p[b * 2], p[a * 2 + 1] - p[b * 2 + 1])
        var outW = max(d(0, 1), d(3, 2))
        var outH = max(d(0, 3), d(1, 2))
        if (outW < 8f || outH < 8f) return src
        val scale = maxDim / max(outW, outH)
        if (scale < 1f) {
            outW *= scale
            outH *= scale
        }
        val dst = floatArrayOf(0f, 0f, outW, 0f, outW, outH, 0f, outH)
        val m = Matrix()
        if (!m.setPolyToPoly(p, 0, dst, 0, 4)) return src
        val out = Bitmap.createBitmap(outW.toInt().coerceAtLeast(1), outH.toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val arr = matrixArray(page.filter)
        if (arr != null) paint.colorFilter = ColorMatrixColorFilter(ColorMatrix(arr))
        canvas.drawBitmap(src, m, paint)
        src.recycle()
        return out
    }
}
