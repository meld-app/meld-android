<p align="center">
  <img src="Assets/MELDLogo.png" alt="MELD Logo" width="144" />
</p>

<h1 align="center">MELD for Android</h1>
<p align="center"><strong>TRANSFORM • CONVERT • ORGANIZE — 100% Local &amp; Offline</strong></p>

<p align="center">
  <a href="https://github.com/meld-app/meld-android/releases"><img src="https://img.shields.io/github/v/release/meld-app/meld-android?color=FF6B4A&style=for-the-badge" alt="Release v2.2.0" /></a>
  <a href="https://github.com/meld-app/meld-android/actions/workflows/release-apk.yml"><img src="https://github.com/meld-app/meld-android/actions/workflows/release-apk.yml/badge.svg" alt="Release Android APK CI" /></a>
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.0" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=for-the-badge" alt="Jetpack Compose Material 3" />
  <img src="https://img.shields.io/badge/Offline-100%25-1F8A5B?style=for-the-badge" alt="Offline 100%" />
  <a href="LICENSE"><img src="https://img.shields.io/github/license/meld-app/meld-android?color=2E64E5&style=for-the-badge" alt="MIT License" /></a>
</p>

Native Android application (`2.2.0`) built with **Kotlin 2.0**, **Jetpack Compose (Material 3)**, and **Android SDK 26–35**, delivering fast, zero-cloud file workflows across **PDF**, **PPTX Slides**, **Images**, **Audio**, **Tables**, and **Archives** with zero uploads and zero telemetry.

---

## Download Signed APK (`v2.2.0`) & Verify SHA-256

1. Download [**`MELD-v2.2.0-Android.apk`**](https://github.com/meld-app/meld-android/releases/download/v2.2.0/MELD-v2.2.0-Android.apk) and its checksum [`MELD-v2.2.0-Android.apk.sha256`](https://github.com/meld-app/meld-android/releases/download/v2.2.0/MELD-v2.2.0-Android.apk.sha256) from [**GitHub Releases**](https://github.com/meld-app/meld-android/releases/tag/v2.2.0).
2. Verify file integrity and APK signing certificate locally:
   ```bash
   sha256sum -c MELD-v2.2.0-Android.apk.sha256

   apksigner verify --print-certs MELD-v2.2.0-Android.apk
   # Expected Signer #1 DN: CN=MELD for Android, OU=Mobile Studio, O=MELD, C=US
   # Expected Cert SHA-256: 26448b78d839b7e8259d952fa65302e4edd61d3530eb1a2735497bc5464c1585
   ```

---

## Complete Feature Suite (43 Actions across `Convert` & `Tools`)

### 📄 PDF Studio (`15` actions)
| Action | Mode | Description |
| :--- | :--- | :--- |
| **PDF to PNG** | `Convert` | Renders all PDF pages into a `.zip` bundle of lossless PNGs, or exports a chosen single page (`1..N`). |
| **PDF to JPG** | `Convert` | Renders all PDF pages into a `.zip` bundle of JPEG images, or exports a chosen single page (`1..N`). |
| **PDF to Markdown** | `Convert` | Extracts per-page document text (uncompressed/`FlateDecode` streams, `TJ` arrays, `/ToUnicode` CMaps & Android 15 `PdfRenderer`) and headings into `.md`. |
| **PDF to HTML5** | `Convert` | Builds a dark-mode standalone HTML5 reader with extracted page text and embedded visual page cards. |
| **PDF to Word** | `Convert` | Generates valid OpenXML Microsoft Word `.docx` packages with extracted per-page text and visual page fallback. |
| **Word to PDF** | `Convert` | Basic offline `.docx` to PDF conversion; complex layouts are not fully matched. |
| **PDF to Text** | `Convert` | Extracts per-page plain text and document metadata summaries into `.txt`. |
| **Compress** | `Tools` | Downsamples & re-encodes PDF pages to a target KB budget. |
| **Handout** | `Tools` | Builds **2-up**, **3-up (study layout with ruled note lines)**, or **4-up** sheets. |
| **Split** | `Tools` | Extracts custom page ranges (`start..end`) into a standalone PDF with interactive visual page thumbnails. |
| **Lock & Stamp** | `Tools` | Stamps diagonal security watermarks & flattens PDF pages. |
| **Redact** | `Tools` | Applies custom black redaction zone rects across all pages or a chosen page (`1..N`) & permanently flattens pages. |
| **Merge PDFs** | `Tools` | Combines **2+** PDFs in a customizable batch queue while preserving page aspect ratios. |
| **Sanitize PDF** | `Tools` | Strips author, producer & XMP metadata via clean raster rebuilding or lossless Rust native pass. |
| **Organize PDF** | `Tools` | Reorders, rotates (`0°/90°/180°/270°`), or deletes pages losslessly via Rust `lopdf` (`nativeOrganizePdf`) with thumbnail preview. |
| **Sign PDF** | `Tools` | Draw a signature stroke on canvas or type initials and place onto any chosen page (`1..N`) or all pages. |

### 📽️ PPTX & Slides Studio (`9` actions)
Pure-Kotlin OOXML parser & Canvas/PDF renderer with embedded/mapped font resolution and lossless source preservation.

| Action | Mode | Description |
| :--- | :--- | :--- |
| **PPTX to PDF** | `Convert` | Preserves slide dimensions, shapes, tables & embedded or mapped fonts into a vector PDF. |
| **Slide to PNG** | `Convert` | Renders all slides into a `.zip` bundle of high-res PNGs, or exports a chosen single slide (`1..N`), without modifying the deck. |
| **Slide to JPG** | `Convert` | Saves all slides into a `.zip` bundle of high-res JPEG images, or exports a chosen single slide (`1..N`). |
| **PPTX to Markdown** | `Convert` | Extracts headings, bullets, GFM tables & speaker notes. |
| **PPTX to HTML5** | `Convert` | Builds a standalone offline dark-mode HTML5 reader with visual slide cards, bullets, tables & collapsible speaker notes. |
| **PPTX to Word** | `Convert` | Generates editable OpenXML `.docx` documents with headings, bullets, tables & speaker notes. |
| **PPTX to Text** | `Convert` | Pulls structured plain text & speaker notes from every slide. |
| **Slide Handout** | `Tools` | Arranges **2**, **3 (with note lines)**, or **4** slides per printable sheet. |
| **Sanitize PPTX** | `Tools` | Strips author metadata & speaker notes while keeping slide entries intact. |

### 🖼️ Image Studio (`12` actions)
| Action | Mode | Description |
| :--- | :--- | :--- |
| **To JPG / To PNG / To WebP** | `Convert` | High-speed lossy & lossless format conversions across PNG, JPG, WebP, BMP, TIFF, and `.heic`/`.heif` (API 28+). |
| **To BMP / To TIFF** | `Convert` | Uncompressed 24-bit Windows Bitmap (BMP) & RGB TIFF encoders. |
| **Image to PDF** | `Convert` | Combines **1–12** queued photos cleanly onto a multi-page print-ready A4 PDF. |
| **Remove BG** | `Tools` | Edge-seeded BFS flood-fill background removal with tolerance slider, contour feathering, and enclosed-interior protection. |
| **Compress Img** | `Tools` | Binary-search JPEG quality & resolution downscaler with KB target slider. |
| **Resize & Frame** | `Tools` | Scales resolution (`25%–200%`) with optional Dark Studio Border framing. |
| **Photo Collage** | `Tools` | Combines **1–9** queued photos into adaptive `2×1`, `2×2`, `3×2`, or `3×3` studio grids. |
| **Strip EXIF** | `Tools` | Wipes GPS location & camera EXIF metadata cleanly (lossless container strip for JPG/PNG/WebP; clean re-encode for `.heic`/`.heif`). |
| **QR Studio** | `Tools` | Offline ISO QR matrix encoder rendering `960×960` PNG cards. |

### 🎵 Audio, Tables & Archives (`7` actions)
| Action | Mode | Description |
| :--- | :--- | :--- |
| **Waveform PNG** | `Tools` | Streams audio into a `1920×600` studio gradient waveform banner. |
| **Speed 2x** | `Tools` | Doubles playback speed (`2.0x`) offline into standard PCM WAV. |
| **Table to PDF** | `Convert` | Renders CSV/TSV sheets into paginated vector A4 table PDFs. |
| **Table to MD** | `Convert` | Formats CSV/TSV spreadsheet rows into clean Markdown tables. |
| **Table to JSON** | `Convert` | Parses spreadsheet rows into structured JSON. |
| **Zip Archive** | `Tools` | Bundles **1+** queued files of any supported type into a deduplicated `.zip` archive. |
| **Unzip Archive** | `Tools` | Inspects archive entries & extracts all files or a single entry cleanly with Zip-Slip path protection and bounded size guards. |

---

## Architecture, Personalization & Safeguards

- **On-Device Processing:** All engines (`DocumentEngine`, `ImageEngine`, `MediaEngine`, `PptxEngine`) run locally on `Dispatchers.IO` with bounded bitmap decoding, streaming buffers, and a `100 MB` import guard.
- **Modularized Compose UI Architecture:** Organized into focused screen modules under `ui/screens/` (`StudioHomeScreen`, `AllToolsScreen`, `SettingsScreen`, `TaskScreen`, `ResultScreen`, `HomeBottomSheets`, `NavigationChrome`, `ToolIcons`), `ui/screens/tasks/` (`PdfAndDocumentTaskControls`, `PdfOrganizerAndSignControls`, `ImageAndUtilityTaskControls`, `BatchAndBannerControls`, `ResultInspectorSheet`), and stateless execution helper `ui/MeldToolExecutor.kt`, with frame-isolated `State<Float>` stage animations (`rememberLoopPhaseState`) in `MeldToolAnimations.kt`.
- **16 KB-Aligned Rust Native Core (`rust/meld-native`):** Optional JNI library (`libmeld_native.so`) provides lossless structural PDF `Merge`, `Split`, `Organize`, and `Sanitize` (preserving vector text/fonts without rasterizing), zero-re-encode JPEG/PNG/WebP EXIF stripping, and off-heap `Remove BG` — with automatic pure-Kotlin fallbacks on JVM tests or unsupported ABIs.
- **Scoped Output & Sharing:** Temporary outputs stay inside cache `outputs/` exposed strictly via `FileProvider` (`outputs/` path scope); auto-saving to Downloads is opt-in and persisted in `meld_prefs`.
- **Adaptive Warm Neo-Brutalist UI & Theme Mode:** Supports `System / Light / Dark` theme switching (`MeldThemeMode` in `Preferences -> Appearance`), warm stationery light & dark (`values-night`) palettes, bottom dock / landscape Navigation Rail, adaptive tool grids, `200%` accessibility font scaling, and externalized `strings.xml` resources.
- **Active-File Compatibility Filter & Customizable Home:** Filter `All Tools` to actions compatible with the active file via the `For .EXT (N)` chip alongside mode/category/search filters; pin, swap, reorder, add/remove, or reset both Top 3 Bento Quick Tools and up to 8 Home Shortcuts (`HomeLayoutConfig`, persisted in `meld_prefs`).
- **Result Screen Pro Tools:** Inspect outputs offline with the `Output Inspector` modal (`ResultOutputInspectorSheet` for text/Markdown/JSON/HTML, ZIP entries, PDF pages, PPTX slides, and images), 1-tap `Copy text`, inline `Rename`, `Open` (Open With system viewer via `FileProvider`), `Share`, `Save`, `Keep going` tool chaining, and pinned status/error banners.
- **Persistent Recent Outputs & One-Tap Cache Wipe:** Persists up to **12** recent outputs (`ConversionResult.MAX_RECENT_ITEMS`) in `meld_prefs` while pruning deleted cache files across restarts, with a `"View all (N)"` modal history sheet supporting open, share, and single-item delete — paired with live `outputs/` + `imports/` storage tracking and a 1-tap wipe in `Preferences -> PRIVACY`.
- **Live Multi-Page & Batch Progress:** Reports real-time unit progress across multi-page PDF, multi-slide PPTX, and multi-image batch conversions.
- **Localization & Quality Gates:** English (`values/strings.xml`) & Spanish (`values-es/strings.xml`) resources verified with format-specifier parity tests, zero-error `lintDebug` CI gating in `.github/workflows/release-apk.yml`, `66` JVM unit tests, `25` `androidTest` instrumentation & Compose UI tests, and `3` Rust `cargo test` specs.

---

## Build & Verify

```bash
# Test and build the optional 16 KB-aligned Rust native core (libmeld_native.so)
cargo test --manifest-path rust/meld-native/Cargo.toml
./scripts/build-rust-android.sh

# Run Android Lint, all JVM unit tests, and build the debug APK
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew lintDebug testDebugUnitTest assembleDebug --offline --console=plain

# Run on-device instrumentation & Compose UI tests (connected device or emulator)
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew connectedDebugAndroidTest --offline --console=plain

# Install on a connected device or emulator
./gradlew installDebug
```

---

## Governance, Rules & Authority

**MELD for Android** operates under the [**MELD Organization Governance Charter**](https://github.com/meld-app/.github/blob/main/GOVERNANCE.md):

- **Governance & Release Authority (`GOVERNANCE.md`):** [`GOVERNANCE.md`](GOVERNANCE.md) — Lead Architect & Code Owner [`@omrajput14`](https://github.com/omrajput14), protected `main` ruleset policy, and signed APK release controls.
- **Code Ownership (`.github/CODEOWNERS`):** [`.github/CODEOWNERS`](.github/CODEOWNERS) — Designates `@omrajput14` across all repository paths.
- **Contributing (`CONTRIBUTING.md`):** [`CONTRIBUTING.md`](CONTRIBUTING.md) — Local Android lint/unit-test checklists and PR workflow.
- **Security Policy (`SECURITY.md`):** [`SECURITY.md`](SECURITY.md) — Zero-cloud sandbox guarantees (`INTERNET`-less manifest, `FileProvider` scope, flatten-on-redact) and vulnerability disclosure.
- **Privacy Policy (`PRIVACY.md`):** [`PRIVACY.md`](PRIVACY.md) — Local-only processing & 1-tap cache control.
