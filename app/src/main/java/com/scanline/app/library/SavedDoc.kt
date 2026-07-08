package com.scanline.app.library

/** A document saved in the on-device library. Files live under filesDir/library. */
data class SavedDoc(
    val id: String,
    val name: String,
    val createdAt: Long,
    val pageCount: Int,
    val sizeBytes: Long,
    val pdfPath: String,
    val thumbPath: String
)
