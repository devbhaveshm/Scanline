package com.scanline.app.ocr

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** One recognized line of text plus its bounding box, in the source bitmap's pixel space. */
data class OcrLine(val text: String, val box: Rect)

/** All recognized text for a page: the flat string (for copy/share) and positioned lines
 *  (for building the invisible searchable-PDF layer). */
data class PageText(val fullText: String, val lines: List<OcrLine>) {
    val isEmpty: Boolean get() = fullText.isBlank()
}

/** On-device text recognition via ML Kit (Latin script, bundled model — works offline, free). */
object Ocr {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun recognize(bitmap: Bitmap): PageText = suspendCancellableCoroutine { cont ->
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val lines = ArrayList<OcrLine>()
                for (block in visionText.textBlocks) {
                    for (line in block.lines) {
                        line.boundingBox?.let { lines.add(OcrLine(line.text, it)) }
                    }
                }
                cont.resume(PageText(visionText.text, lines))
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }
}
