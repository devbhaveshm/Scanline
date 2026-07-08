package com.scanline.app.data

/** The scan modes offered in the filter bar. Mirrors the web prototype. */
enum class ScanFilter(val label: String, val hint: String) {
    ORIGINAL("Original", "No processing — keeps the photo exactly as shot."),
    ENHANCE("Enhance", "Auto-corrects brightness & contrast like a real scanner."),
    MAGIC("Magic Color", "Whitens the background and pops ink — best for colour docs."),
    GRAYSCALE("Grayscale", "Clean, smaller files, good for text."),
    BW("B&W", "High-contrast black on white for the sharpest text scans.")
}
