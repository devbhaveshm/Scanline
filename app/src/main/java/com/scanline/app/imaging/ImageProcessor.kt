package com.scanline.app.imaging

import android.graphics.Bitmap
import android.graphics.Matrix
import com.scanline.app.data.Page
import com.scanline.app.data.ScanFilter
import kotlin.math.min

/**
 * All bitmap work happens here, on-device, off the main thread. The filter maths are a direct
 * port of the Scanline web prototype so the look is identical across platforms.
 */
object ImageProcessor {

    /** Shrink a freshly imported bitmap so we never hold multi-megapixel images in memory. */
    fun downscale(src: Bitmap, maxDim: Int = 2400): Bitmap {
        val longest = maxOf(src.width, src.height)
        if (longest <= maxDim) return src
        val scale = maxDim.toFloat() / longest
        return Bitmap.createScaledBitmap(
            src,
            (src.width * scale).toInt().coerceAtLeast(1),
            (src.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }

    /** Apply rotation + the page's scan filter, capped to [maxDim] on the longest side. */
    fun process(page: Page, maxDim: Int): Bitmap {
        val rotated = if (page.rotation % 360 != 0) {
            val m = Matrix().apply { postRotate(page.rotation.toFloat()) }
            Bitmap.createBitmap(page.original, 0, 0, page.original.width, page.original.height, m, true)
        } else page.original

        val longest = maxOf(rotated.width, rotated.height)
        val base = if (longest > maxDim) {
            val s = maxDim.toFloat() / longest
            Bitmap.createScaledBitmap(
                rotated,
                (rotated.width * s).toInt().coerceAtLeast(1),
                (rotated.height * s).toInt().coerceAtLeast(1),
                true
            )
        } else {
            rotated.copy(rotated.config ?: Bitmap.Config.ARGB_8888, true)
        }

        if (page.filter == ScanFilter.ORIGINAL) return base
        return applyFilter(base, page.filter)
    }

    private fun applyFilter(bmp: Bitmap, filter: ScanFilter): Bitmap {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)

        when (filter) {
            ScanFilter.GRAYSCALE -> for (i in px.indices) {
                val c = px[i]
                val l = lum(c)
                px[i] = argb(alpha(c), l, l, l)
            }

            ScanFilter.BW -> {
                var sum = 0L
                for (c in px) sum += lum(c)
                val mean = (sum / px.size).toInt()
                val thr = min(200, (mean * 0.92 + 20).toInt())
                for (i in px.indices) {
                    val c = px[i]
                    val v = if (lum(c) > thr) 255 else 0
                    px[i] = argb(alpha(c), v, v, v)
                }
            }

            ScanFilter.ENHANCE -> for (i in px.indices) {
                val c = px[i]
                px[i] = argb(
                    alpha(c),
                    clamp((red(c) - 128) * 1.28 + 128 + 12),
                    clamp((green(c) - 128) * 1.28 + 128 + 12),
                    clamp((blue(c) - 128) * 1.28 + 128 + 12)
                )
            }

            ScanFilter.MAGIC -> for (i in px.indices) {
                val c = px[i]
                var r = (red(c) - 128) * 1.42 + 128 + 26
                var g = (green(c) - 128) * 1.42 + 128 + 26
                var b = (blue(c) - 128) * 1.42 + 128 + 26
                val avg = (r + g + b) / 3.0
                r = avg + (r - avg) * 1.18
                g = avg + (g - avg) * 1.18
                b = avg + (b - avg) * 1.18
                px[i] = argb(alpha(c), clamp(r), clamp(g), clamp(b))
            }

            ScanFilter.ORIGINAL -> Unit
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun lum(c: Int) = (0.299 * red(c) + 0.587 * green(c) + 0.114 * blue(c)).toInt()
    private fun alpha(c: Int) = (c ushr 24) and 0xFF
    private fun red(c: Int) = (c ushr 16) and 0xFF
    private fun green(c: Int) = (c ushr 8) and 0xFF
    private fun blue(c: Int) = c and 0xFF
    private fun clamp(v: Double) = v.toInt().coerceIn(0, 255)
    private fun argb(a: Int, r: Int, g: Int, b: Int) = (a shl 24) or (r shl 16) or (g shl 8) or b
}
