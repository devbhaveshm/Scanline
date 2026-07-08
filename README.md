# Scanline — Android

Native Android port of the Scanline image-to-PDF scanner. Kotlin + Jetpack Compose,
Material 3, single-activity. Implemented: **Module 1 — Capture & Scan**, **Module 2 —
Export & Share**, **Module 3 — Smart Scan**, **Module 5 — Free OCR**, and **Module 6 —
Saved Library**.

## First-run tour

A swipeable onboarding tour introduces Smart Scan, filters, convert & share, and OCR /
Library on first launch. It shows once (remembered via SharedPreferences) and can be
replayed anytime from the **?** button in the top bar. Code: `onboarding/`.

## What's in Module 6 — Saved Library

Scans now persist, so nothing is lost after you share.

- Every converted PDF is automatically saved to an on-device library (the finished PDF
  plus a thumbnail and metadata under `filesDir/library`). Nothing leaves the phone.
- A **Library** screen (folder icon, top-right) lists saved scans with thumbnail, page
  count, size, and date. Tap to **open**; per-row **Share**, **Rename**, and **Delete**.
- Dependency-free persistence: a small JSON manifest (`index.json`) via `org.json` — no
  database, no extra libraries.

Code: `library/SavedDoc.kt` (model), `library/LibraryStore.kt` (JSON manifest + file I/O),
`library/LibraryScreen.kt` (UI). Navigation between Capture and Library is simple
state-based routing in `MainActivity`, sharing one `CaptureViewModel`.

## What's in Module 5 — Free OCR

On-device text recognition via Google **ML Kit** (Latin, bundled model — runs offline,
nothing leaves the phone), given away free where other apps paywall it.

- **Searchable PDF** — flip the toggle before converting and Scanline embeds an invisible
  text layer over each page, so the exported PDF is searchable and its text is selectable
  in any viewer.
- **Extract text** — the text icon on any page runs OCR and opens a sheet with the
  recognised text, plus **Copy** and **Share** (paste a bill number, forward an address).

Code: `ocr/Ocr.kt` (recognition + positioned lines for the searchable layer) and
`ocr/TextActions.kt` (copy / share). The searchable layer is drawn in `PdfBuilder`.

> Dependency: `com.google.mlkit:text-recognition` (bundled model adds a few MB to the APK
> but needs no network). Pinned in `gradle/libs.versions.toml`.

## What's in Module 3 — Smart Scan

- **One-tap document scanning** via Google's on-device **ML Kit Document Scanner**:
  live edge detection, auto-capture, corner correction, and enhancement in a
  full-screen flow — the "table stakes" scanner experience.
- Scanned pages return as clean images straight into the existing pipeline, so every
  Scanline filter, reorder, and the PDF export/share all work on them unchanged.
- Runs on-device (no upload), keeping the privacy-first stance. Requires Google Play
  services; on devices without it, the app falls back to Import / Camera gracefully.

Config lives in `scan/DocumentScanner.kt`. The scanner is launched via an
`IntentSender` result contract from `CaptureScreen`.

> Dependency: `com.google.android.gms:play-services-mlkit-document-scanner`
> (pinned in `gradle/libs.versions.toml`; bump to the latest version on first sync).

## What's in Module 2 — Export & Share

- **Convert to PDF** — the page list is rendered into a real multi-page PDF using
  Android's native `PdfDocument` (no third-party dependency). Each page keeps its
  rotation and scan filter, fit to A4 (portrait/landscape auto), on white.
- **Open** — opens the finished PDF in the device's PDF viewer.
- **Share on WhatsApp** — one tap sends the PDF straight to WhatsApp (falls back to
  WhatsApp Business, then to the general share sheet if neither is installed).
- **Share to other apps** — the standard Android share sheet (Gmail, Drive, Telegram…).

Files: `pdf/PdfBuilder.kt` (the PDF engine) and `pdf/PdfActions.kt` (open / share
intents). A result sheet appears after conversion with the file name and size.

## What's in Module 1

- **Capture** — import images via the Android Photo Picker (multi-select, no runtime
  permission needed) or take a photo with the camera (`TakePicture` + `FileProvider`).
- **Scan filters** — Original, Enhance, Magic Color, Grayscale, B&W. Real on-device
  bitmap processing in `ImageProcessor`, ported 1:1 from the web prototype.
- **Page list** — processed thumbnails, page index, dimensions + active filter, rotate,
  reorder (move up/down), delete.
- **Scanner identity** — ink-slate panels, monospace metadata, and the teal "scanner
  light" that sweeps the drop zone and the logo.

## Project structure

```
app/src/main/java/com/scanline/app/
├── MainActivity.kt            # single activity, sets up Compose + theme
├── data/
│   ├── Page.kt                # a scanned page (bitmap + rotation + filter)
│   └── ScanFilter.kt          # the five scan modes
├── imaging/
│   └── ImageProcessor.kt      # downscale, rotate, and pixel-level filters
├── pdf/
│   ├── PdfBuilder.kt          # pages -> multi-page PDF (native PdfDocument)
│   └── PdfActions.kt          # open / share / share-to-WhatsApp intents
├── scan/
│   └── DocumentScanner.kt     # ML Kit Smart Scan config + activity helper
├── ocr/
│   ├── Ocr.kt                 # ML Kit text recognition -> PageText (+ line boxes)
│   └── TextActions.kt         # copy / share extracted text
├── library/
│   ├── SavedDoc.kt            # saved-document model
│   ├── LibraryStore.kt        # on-device persistence (JSON manifest + files)
│   └── LibraryScreen.kt       # saved scans list: open / share / rename / delete
├── onboarding/
│   ├── OnboardingPrefs.kt     # "seen" flag (SharedPreferences)
│   └── OnboardingScreen.kt    # first-run swipeable tour (+ replay via ? button)
├── capture/
│   ├── CaptureViewModel.kt    # StateFlow page list + filter + export state
│   └── CaptureScreen.kt       # the full capture + export/share UI
└── ui/theme/                  # Scanline palette, type, Material3 dark scheme
```

## Requirements

- Android Studio (Ladybug / 2024.2 or newer recommended)
- JDK 17
- Android SDK 34
- minSdk 24, targetSdk 34

## Getting started

1. Open the project folder in Android Studio (`File → Open`).
2. On first sync, Android Studio provisions the Gradle wrapper and downloads
   dependencies. If you build from the command line first, run `gradle wrapper`
   once to create `gradle/wrapper/gradle-wrapper.jar` (it is intentionally not
   committed here), then `./gradlew assembleDebug`.
3. Run on a device or emulator (API 24+).

## Before publishing to Google Play

- Bump `compileSdk`/`targetSdk` to **35** (Android 15) — the current minimum for new
  submissions. (API 36 becomes required Aug 31, 2026, so consider going straight to 36.)
- Build an **AAB**: `./gradlew bundleRelease` (Play requires App Bundles, not APKs).
- Complete Play App Signing, developer identity verification, the Data Safety form
  (trivial here — nothing is collected), a privacy policy, and store assets.

## Roadmap

- **Module 4 — Redaction**: black out sensitive info before sharing.
- **Module 7 — Export options**: page size (A4/Letter/Fit), margins, quality slider.
- **Module 8 — Extras**: encrypted vault, ID-card mode, QR reader, re-edit saved docs.
