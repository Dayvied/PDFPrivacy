# CLAUDE.md

Project guidance for AI assistants working in `/Users/david/Android/PDFEditor`.

## Overview
Single-module Jetpack Compose Android app (`:app`, package `com.press.pdfeditor`) for viewing, annotating, signing, and exporting PDFs using Android's `PdfRenderer` and `PdfDocument`.

## Build & Test Commands
- Assemble debug APK: `./gradlew :app:assembleDebug`
- Run unit tests: `./gradlew :app:testDebugUnitTest`
- Run instrumented tests: `./gradlew :app:connectedDebugAndroidTest`
- Compile check (fast): `./gradlew :app:compileDebugKotlin`

## Toolchain & Config
- **SDK**: `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`, Java 17
- **Versions** (`gradle/libs.versions.toml`): AGP `9.4.1`, Kotlin `2.1.10`, Compose BOM `2026.02.01`, KSP `2.1.10-1.0.30`, Hilt `2.60.1`, Room `2.8.5`
- **Gradle properties** (`gradle.properties`): `android.disallowKotlinSourceSets=false` and `ksp.use.k2=false` are required for AGP 9.x + KSP 1 compatibility; `org.gradle.configuration-cache=true` is enabled.

## Active Entry Point & Core PDF Editor Files
- `app/src/main/java/com/press/pdfeditor/PDFEditorApp.kt` — `@HiltAndroidApp` Application class.
- `app/src/main/java/com/press/pdfeditor/MainActivity.kt` — Launches `PdfViewerScreen(viewModel = viewModel())` directly (with commented-out `AppNavigation` sample code).
- `app/src/main/java/com/press/pdfeditor/model/Annotation.kt` — `ToolType` (`VIEW`, `PEN`, `HIGHLIGHTER`, `TEXT`, `BOX_TEXT`, `IMAGE`, `ERASER`) and `sealed class Annotation` (`PathAnnotation`, `TextAnnotation`, `ImageAnnotation`, `BoxTextAnnotation`).
- `app/src/main/java/com/press/pdfeditor/viewmodel/PdfViewModel.kt` — `PdfUiState`, `PdfPageSize`, `PdfRenderer` lifecycle, page bitmap rendering, signature/image file persistence, annotation state/hit-testing/undo, and PDF export (`saveAnnotatedPdf`).
- `app/src/main/java/com/press/pdfeditor/ui/screens/PdfViewerScreen.kt` — Main PDF UI (~1,915 lines). Contains:
  - `PdfViewerScreen` (top bar, bottom toolbars, dialogs, `placeSignature`)
  - `SignaturePickerDialog` & `SignaturePadDialog`
  - `PdfPageView` (page bitmap loading, zoom/pan, gesture handling, overlay rendering)
  - `ResizableAnnotationBox` (drag/resize handles for text, box-text, and image annotations)
  - Path smoothing helpers (`createComposeSmoothPath`, `createAndroidSmoothPath`, `smoothPath`, `detectTwoFingerZoom`)
- `app/src/main/java/com/press/pdfeditor/util/SamplePdfGenerator.kt` — Generates cached 3-page A4 `sample_document.pdf` when no document is loaded.

## Architecture & Invariants
1. **Normalized Coordinates (`0f..1f`)**: All annotation positions, sizes, and path points (`x`, `y`, `width`, `height`, `points`, `strokeWidth`) are stored as fractions of the page's width/height, never raw screen pixels.
2. **Font Size Basis**: `TextAnnotation.fontSize` and `BoxTextAnnotation.fontSize` represent PDF points relative to a `595pt` (A4) page width. `saveAnnotatedPdf` renders pages at `renderScale = 2.5f` and scales text/strokes proportionally.
3. **`PdfRenderer` Thread Safety**: `android.graphics.pdf.PdfRenderer` is single-threaded per document/page. All access to `pdfRenderer` and `parcelFileDescriptor` in `PdfViewModel` must stay synchronized on `rendererLock` and run off the main thread.
4. **Local File Storage**:
   - Signatures are saved as PNGs under `context.filesDir/signatures/`.
   - Picked images are copied to `context.filesDir/images/` via `persistImage`.
   - Opened PDFs and the generated sample PDF live in `context.cacheDir`.
5. **UI State Flow**: `PdfViewModel` exposes `StateFlow<PdfUiState>` with `annotations: Map<Int, List<Annotation>>` keyed by 0-based `pageIndex`.

## Non-PDF / Secondary Code in Repo
The repo also contains template/sample feature code (`navigation/AppNavigation.kt`, `ui/screens/{CardScreen,DashboardLazy,EventItems,FixedItems,MockHome}.kt`, `data/`, `di/`, `user/`, `profile/`, `core/`, `tools/gen_feature.py`, and `com.example.app.core.database.AppDatabase`). Ignore these unless a task explicitly targets them.
