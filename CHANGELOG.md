# Changelog

All notable changes to **MELD for Android** are documented in this file.

## [Unreleased]

### Added
- Basic offline Word (`.docx`) to PDF conversion. Complex layouts are not fully matched.
- Optional AES-256 password for `Lock & Stamp`, using `pdfbox-android`.

### Security
- Word to PDF rejects XML DOCTYPE/ENTITY declarations and limits unpacked file size.

## [2.2.0] - 2026-12-23

### Added
- **Visual PDF Page Organizer (`Organize PDF`, Rust `lopdf` + Kotlin):** Losslessly reorder, rotate (`0°/90°/180°/270°`), duplicate, or delete PDF pages in `rust/meld-native` (`organize_pdf` via JNI `nativeOrganizePdf`) preserving vector text and fonts, paired with serialized `PdfRenderer` page thumbnails and pure-Kotlin fallback (`DocumentEngine.organizePdfPages`).
- **Sign PDF (`Sign PDF`):** Interactive finger-draw vector signature `Canvas` pad (`Undo` / `Clear`), optional typed signature caption, live page placement preview (`Bottom right`, `Bottom center`, `Bottom left`), and single-page or all-pages scope (`DocumentEngine.signPdf`).
- **Unzip Archive (`Unzip Archive`) & Inspector Extraction:** Zip-Slip-safe canonical path validation and bounded extraction (`<= 500` entries, `<= 100 MB` streamed) in `MediaEngine.extractZipSafely` / `extractSingleZipEntry`, live entry inspection in `UnzipTaskControls`, per-entry `Extract` buttons in `ResultOutputInspectorSheet`, multi-file Downloads folder export, and `application/zip` `ACTION_VIEW` routing.
- **`.heic` / `.heif` Photo Input Support:** Enabled across image converters, compression, resize, collage, background removal, QR scan, and EXIF stripping (`ImageDecoder` decode on API 28+, clean `.jpg` output when stripping EXIF on `.heic`/`.heif`).
- **Per-Page Redact & Intent Routing:** Added `1..N` page preview and `All pages` vs `Page N only` scope in `Redact`, `ACTION_VIEW` system file opening for all supported extensions (`PR #47`), one-tap compatible `Use sample` pills, and multi-token search across keywords & extensions.

### Changed
- **Modular Executor & Controls:** Extracted stateless tool dispatch and sample helpers from `MeldViewModel` into `ui/MeldToolExecutor.kt` and placed organizer/signature composables in `ui/screens/tasks/PdfOrganizerAndSignControls.kt`.
- **Responsive UI & Accessibility Hardening (`PR #48`):** Fixed 12 responsive layout, font-scale (`200%`), keyboard/IME padding, BiDi filename isolation, locale number grouping, and TalkBack semantics edge cases across Studio Home, Catalog, Task, and Result screens.
- **Test Coverage:** Expanded test suite to `66` JVM unit tests, `25` `androidTest` instrumentation & Compose UI tests, and `3` Rust `cargo test` specs.

## [2.1.1] - 2026-12-23

### Added
- **16 KB-Aligned Rust Native Core (`rust/meld-native`, `libmeld_native.so`):** Optional JNI core (`MeldNativeBridge`) providing lossless structural PDF `Merge`, `Split`, and `Sanitize` via `lopdf` (preserving vector text and fonts without rasterizing), zero-re-encode JPEG/PNG/WebP EXIF stripping, and off-heap `Remove BG` — with automatic pure-Kotlin fallbacks on JVM tests or unsupported ABIs.
- **Result Screen Pro Tools:** `Open` (Open With external viewer via `FileProvider`), 1-tap `Copy text` for text outputs, `Output Inspector` modal (`ResultOutputInspectorSheet` for text/Markdown/JSON/HTML, ZIP entries, PDF pages, PPTX slides, and images), inline `Rename` dialog, and pinned confirmation/error banners.
- **Recent Outputs History Sheet (12 Max):** Persists up to **12** recent outputs in `meld_prefs` with a `"View all (N)"` modal bottom sheet supporting open, share, and single-item delete.
- **Compatibility Filter, Split Thumbnails & Theme Mode:** Active-file `For .EXT (N)` compatibility filter chip on `All Tools`, scrollable `LazyRow` all-page Split-PDF thumbnail strip, Clear Cache confirmation `AlertDialog`, and persisted `System / Light / Dark` theme switcher (`MeldThemeMode`) in Preferences.
- **Governance & Repository Standards:** Added `.github/CODEOWNERS`, `GOVERNANCE.md`, `CONTRIBUTING.md`, `PRIVACY.md`, `SECURITY.md`, issue/PR templates, and badged `README.md`.

### Changed
- **Modular UI & Callback Architecture:** Split monolithic Home/Task/Result screen files into focused modules under `ui/screens/` and `ui/screens/tasks/`, and bundled `MeldAppRoot` callbacks into `@Immutable MeldActions`.
- **Animation Performance:** Converted `MeldToolAnimations.kt` stage loops to `rememberLoopPhaseState(): State<Float>` and deferred `ResultShowcaseCard` `idleBob` so animations read phase in Draw/Layer/Layout scopes without recomposing static siblings every frame.
- **Accessibility & Reliability:** Added accessibility semantics, shared input styling, `48.dp` minimum touch targets, Bento card min-height fixes, and active task cancellation support.
- **Test Coverage:** Expanded test suite to `58` JVM unit tests, `16` `androidTest` instrumentation & Compose UI tests (including `200%` font-scale and touch-target verification), and `3` Rust `cargo test` specs.

## [2.1.0] - 2026-11-19

### Added
- **PPTX & Slides Studio (9 actions):** Pure-Kotlin OOXML parser & Canvas/PDF renderer with font preservation, `PPTX to PDF`, multi-slide/single-slide `Slide to PNG` & `Slide to JPG`, `PPTX to Markdown`, `PPTX to HTML5`, `PPTX to Word (.docx)`, `PPTX to Text`, `Slide Handout` (2/3/4-up), and lossless `Sanitize PPTX`.
- **PDF Studio Upgrades:** Real per-page PDF text extraction (`PdfTextExtractor` + Android 15 `PdfRenderer`) across `PDF to Markdown`, `PDF to HTML5` (with visual page cards), `PDF to Word`, and `PDF to Text`; multi-page `.zip` / single-page `PDF to PNG` & `PDF to JPG`; interactive visual page thumbnails in `Split PDF`; real multi-file batch queue in `Merge PDFs`.
- **Image & Archive Studio Upgrades:** `1–12` photo batch queue in `Image to PDF`; `1–9` photo queue in `Photo Collage`; multi-file deduplicated `Zip Archive`; edge-seeded BFS flood-fill `Remove BG` with contour feathering and enclosed-interior protection.
- **Personalization, Accessibility & Quality:** Customizable Studio Home layout (`HomeLayoutConfig` in `meld_prefs`), persistent recent outputs + live storage tracking & 1-tap cache wipe in `Preferences -> PRIVACY`, live multi-page/batch progress bar, warm neo-brutalist dark mode (`values-night`), adaptive landscape Navigation Rail & multi-column tool grids, 200% font-scale accessibility, English & Spanish (`values-es`) localization with parity tests, `androidTest` instrumentation & Compose UI suite, and CI `lintDebug` + release verification.

## [2.1.0-beta.2]

- Tactile Studio visual polish, version synchronization from `BuildConfig`, and security/workflow audit fixes.

## [2.1.0-beta.1]

- Initial native Kotlin & Jetpack Compose implementation of **MELD for Android** across PDF, Image, Audio, Table, and Archive workflows.
