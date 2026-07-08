package com.scanline.app.data

import android.graphics.Bitmap

/**
 * One scanned page. Holds the source bitmap (already downscaled on import) plus the
 * per-page rotation and the active scan filter. Displayed width/height account for rotation.
 */
data class Page(
    val id: Long,
    val name: String,
    val original: Bitmap,
    val rotation: Int = 0,
    val filter: ScanFilter = ScanFilter.ORIGINAL
) {
    val width: Int get() = if (rotation % 180 == 0) original.width else original.height
    val height: Int get() = if (rotation % 180 == 0) original.height else original.width
}
