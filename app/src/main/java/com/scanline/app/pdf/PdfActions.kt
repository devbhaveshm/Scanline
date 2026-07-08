package com.scanline.app.pdf

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/** Opens the PDF in whatever viewer the device has. */
fun openPdf(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No PDF viewer installed", Toast.LENGTH_SHORT).show()
    }
}

/** Generic share sheet — WhatsApp, Gmail, Drive, Telegram, etc. all appear here. */
fun sharePdf(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share PDF"))
}

/**
 * One-tap share straight to WhatsApp. Tries consumer WhatsApp, then WhatsApp Business,
 * and finally falls back to the generic share sheet if neither is installed.
 */
fun shareToWhatsApp(context: Context, uri: Uri) {
    val base = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
        val intent = Intent(base).setPackage(pkg)
        try {
            context.startActivity(intent)
            return
        } catch (e: ActivityNotFoundException) {
            // try the next package
        }
    }
    Toast.makeText(context, "WhatsApp isn't installed — choose another app", Toast.LENGTH_SHORT).show()
    sharePdf(context, uri)
}
