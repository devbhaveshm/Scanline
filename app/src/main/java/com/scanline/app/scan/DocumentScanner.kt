package com.scanline.app.scan

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.google.mlkit.vision.documentscanner.GmsDocumentScanner
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning

/**
 * Configures Google's on-device ML Kit Document Scanner. It provides the full capture
 * experience — live edge detection, auto-capture, corner correction, and enhancement —
 * then returns clean page images that we feed into the existing Scanline pipeline.
 */
object SmartScan {

    private val options: GmsDocumentScannerOptions by lazy {
        GmsDocumentScannerOptions.Builder()
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .setGalleryImportAllowed(true)
            .setPageLimit(20)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .build()
    }

    fun client(): GmsDocumentScanner = GmsDocumentScanning.getClient(options)
}

/** Unwraps the Activity from a Compose Context so we can request the scan IntentSender. */
fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
