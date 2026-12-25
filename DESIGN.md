# The Mahabharata — 3723 Pages (personal Android app)

Android 8.0+ reader, originally built for a Realme 5 Pro (Android 11 / API 30).
Purpose: carry the **exact original book** — all 3,723 PDF pages of Bibek Debroy's
translation (Penguin Books; Bhandarkar critical edition), word for word and
picture for picture — on the phone, offline, in the calm Vedic-book style of the
Continuity web reader (parchment + deep maroon + muted saffron-gold, serif,
two themes: parchment light / lamp dark).

## Fidelity contract (the point of the app)

1. **Original mode is the book itself.** The untouched 57 MB source PDF
   (`The Mahabharata Set of 10 Volumes.pdf`, 3,723 pages) is bundled in the APK
   and every page is rendered live with Android `PdfRenderer` at screen
   resolution (higher on zoom). No re-typesetting, no reflow, no recoloring:
   cover paintings, family trees, maps, classification tables, endnotes and
   blanks are exactly as printed.
2. **Text mode is the PDF's own text layer**, extracted page by page with
   `pdftotext -raw` (3,723 segments, form-feed split). Words are the book's
   words in reading order. Painting/blank pages have (near-)empty text layers —
   the app says so and points to Original mode instead of inventing text.
   Printed line-break hyphens remain visible in Text mode; Original is exact.
3. **Summary mode** carries the project's finished work: the one-paragraph
   Style-A summary for every one of the 3,723 pages (≤200 words each,
   page-bound, PDF spellings), converted losslessly from `mahabharata_reader/data/vol01..10.js`.
4. **Ledger** ships as built: 483 people, 186 places, 347 timeline entries,
   13-name main line (Soma … Janamejaya), each entry linking to its PDF pages.
5. **Bhagavad Gita** ships as built in the web reader (18 chapters, 700 verses;
   Sanskrit Devanagari + transliteration + English/Hindi), with a jump to the
   printed Gita pages (PDF 1247–1279) in Original mode.

## Approaches considered

- **Pre-rendered page images** (3,723 WebPs): ~0.7–1 GB on device, lossy,
  slow first install. Rejected — the source PDF is only 57 MB.
- **Bundled PDF + on-device rendering (chosen):** lossless
  pictures at any zoom, one file to verify (3,723 pages). Cost: one-time
  57 MB copy to internal storage on first launch, and a serialized render
  pipeline (PdfRenderer is single-threaded) — handled with an LRU bitmap
  cache, neighbor prefetch, and zoom-aware re-rendering.
- **WebView over the existing HTML reader:** summaries only, not the original
  pages; rejected by the brief ("picture to picture").

## Architecture (single-module Kotlin + Jetpack Compose, Material 3)

Manual wiring, no DI framework — a personal app should build fast and stay
inspectable. Layers are packages, not modules:

- `domain/` — pure models: `VolumeInfo` (10 volumes, PDF/story ranges),
  `PageSummary`, ledger + Gita models, search result models.
- `data/` — `PdfBook` (asset copy + `PdfRenderer` + bitmap LRU cache),
  `TextStore` (gzipped per-page texts, full-text search),
  `SummaryStore`, `LedgerStore`, `GitaStore` (gzipped JSON from the web
  reader data), `Prefs` (SharedPreferences: last page, bookmarks, theme…).
- `ui/` — `MainActivity` (single activity, state-routed screens),
  `theme/` (parchment/lamp schemes lifted from the web reader's CSS tokens),
  `screens/` (Home, Reader, Search, Library hub, Gita, Settings),
  `components/` (lotus ornament, zoomable page image, chips, sheets).

Reader modes per page: **Original | Text | Summary**, remembered across
sessions. Page turning: swipe, tap edges, buttons, volume-aware slider/jump.
Zoom: pinch + double-tap with hi-res re-render. No network permission, no
accounts, no tracking — the book never leaves the phone.

### Reading and audio in Android 1.1

The root activity owns immersive mode and restores bars on exit. A single tap
in the reading area toggles controls. Text, Summary and Gita observe gestures
after child controls, leaving scrolling and selection to Compose. Original
uses a fitted bitmap with pan bounds based on the displayed aspect ratio.

The reader and Gita share one audio focus owner. A local Ogg Vorbis loop
plays at the chosen level, with lower gain during narration. Playback stops
when the app is hidden. A route disconnect or focus loss silences both
sources. No service, account or cloud synthesis is required.

The Sanskrit model and Hindi fallback are loaded on demand from an uncompressed
APK asset. Synthesis runs on a worker, one phrase ahead of playback. Android
TTS handles available offline English and Hindi voices. For model provenance
and licensing, see [the notice](app/src/main/assets/sntts/NOTICE.txt).
The universal APK includes four ABIs. Only the matching native libraries
are extracted during installation.

## Performance budget (Realme 5 Pro)

- Page bitmap at fit-width ≈ 1080×1398 ARGB (~6 MB); cache capped ≈ 26 MB
  (≈4 pages standard, neighbors first). Hi-res zoom render capped at 1920 px
  wide and evicts standard copies.
- All rendering + searching off the main thread; stale render requests
  cancelled; prefetch ±1 page only after the visible page settles.
- First launch copies 57 MB once (~seconds, with progress); subsequent
  launches open the copied file directly and restore the last page.

## Verification (must all pass before shipping)

1. Pipeline smoke: 3,723 text segments; 3,723 summaries (no gaps/dupes);
   ledger 483/186/347/13; Gita 18/700; PDF `pdfinfo` = 3,723 pages.
2. `gradlew :app:assembleRelease` + `lintRelease` clean; unit tests for
   volume/page mapping and search offsets.
3. Emulator journey (API 35 x86_64, 1080×2340): install, first-launch copy,
   open PDF 1247 (printed Gita), swipe/zoom, Text/Summary modes, search a
   word, bookmark, ledger jump, theme switch — with screenshots inspected.
4. APK audit: size, `aapt` badging (label/sdk/permissions = none sensitive),
   signature; APK hash recorded in the delivery report.
