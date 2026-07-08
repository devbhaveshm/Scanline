package com.scanline.app.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import com.scanline.app.data.Page
import com.scanline.app.imaging.ImageProcessor
import com.scanline.app.ocr.PageText
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Turns the working set of pages into a single multi-page PDF using Android's built-in
 * PdfDocument — no third-party dependency. Each page is rendered with its rotation and
 * scan filter already applied, fit onto an A4 sheet (portrait or landscape to match the
 * image) with a small margin, on a white background.
 *
 * When [ocr] contains recognised text for a page, that text is drawn as an invisible
 * layer positioned over the image, so the exported PDF is fully searchable and its text
 * can be selected/copied in any PDF viewer. The OCR bounding boxes are in the same
 * processed-bitmap pixel space used here, so they line up with the drawn image.
 */
object PdfBuilder {

    // A4 at 72 dpi, in points.
    private const val A4_SHORT = 595
    private const val A4_LONG = 842
    private const val MARGIN = 24f

    fun build(
        context: Context,
        pages: List<Page>,
        fileName: String,
        ocr: Map<Long, PageText>? = null
    ): File {
        val doc = PdfDocument()

        pages.forEachIndexed { index, page ->
            val bmp = ImageProcessor.process(page, maxDim = 2000)
            val landscape = bmp.width > bmp.height
            val pw = if (landscape) A4_LONG else A4_SHORT
            val ph = if (landscape) A4_SHORT else A4_LONG

            val info = PdfDocument.PageInfo.Builder(pw, ph, index + 1).create()
            val pdfPage = doc.startPage(info)
            val canvas = pdfPage.canvas
            canvas.drawColor(Color.WHITE)

            val availW = pw - MARGIN * 2
            val availH = ph - MARGIN * 2
            val scale = min(availW / bmp.width, availH / bmp.height)
            val w = bmp.width * scale
            val h = bmp.height * scale
            val left = (pw - w) / 2f
            val top = (ph - h) / 2f
            val dst = RectF(left, top, left + w, top + h)

            canvas.drawBitmap(bmp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))

            ocr?.get(page.id)?.let { pageText ->
                drawSearchableLayer(canvas, pageText, left, top, scale)
            }

            doc.finishPage(pdfPage)
        }

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "$fileName.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    /** Draws each recognised line as transparent (invisible) but real, selectable PDF text. */
    private fun drawSearchableLayer(canvas: Canvas, pageText: PageText, left: Float, top: Float, scale: Float) {
        if (pageText.lines.isEmpty()) return
        val paint = Paint().apply {
            color = Color.TRANSPARENT
            isAntiAlias = true
        }
        for (line in pageText.lines) {
            val box = line.box
            if (line.text.isEmpty()) continue
            val lw = box.width() * scale
            val lh = box.height() * scale
            if (lw <= 0f || lh <= 0f) continue

            paint.textSize = lh
            paint.textScaleX = 1f
            val measured = paint.measureText(line.text)
            if (measured > 0f) paint.textScaleX = lw / measured

            val x = left + box.left * scale
            val baseline = top + box.bottom * scale - lh * 0.15f
            canvas.drawText(line.text, x, baseline, paint)
        }
    }
}
