# The Mahabharata · 3723 Pages — Android app

Personal Android reader for the complete Continuity book: all **3,723 PDF
pages** of Bibek Debroy's Mahabharata translation (Penguin Books), served
**word for word** (the PDF's own text layer, searchable) and **picture for
picture** (the untouched source PDF, rendered on-device page by page).
Built for a Realme 5 Pro (Android 11) and newer. Fully offline; no
permissions, no account, no network.

Design follows the web reader's faith (`mahabharata_reader/assets/style.css`):
parchment leaf on a dark surround, deep maroon, muted saffron-gold, calm
serif, lotus ornament, and the adapted "lamp" dark theme.

## Reading modes (per page, remembered)

- **Original** — the printed page exactly as published: cover paintings,
  family trees, maps, tables, endnotes, blanks. Swipe / tap edges / buttons
  to turn pages; pinch or double-tap to zoom (re-renders sharper).
- **Text** — the book's own words for that page, reflowed in a large serif.
  Painting/tree/map pages have no text layer; the app says so and offers
  Original instead of inventing words.
- **Summary** — the Continuity project's one-paragraph Style-A summary for
  that page (all 3,723, page-bound, ≤200 words).

Plus: full-text search over all 2,202,361 words, summaries and the ledger;
bookmarks; per-volume progress; contents with verified front/story/back
ranges; the public ledger (483 people, 186 places, 347 timeline entries,
13-name main line); and the Bhagavad Gita reader (Sanskrit + transliteration
+ English/Hindi, 18 chapters / 700 verses) linked to its printed pages
(PDF 1247–1279).

## How the book gets onto the phone

The untouched 57 MB source PDF is bundled in the APK
(`app/src/main/assets/mahabharata.pdf`, stored uncompressed). On first
launch the app copies it to internal storage with a progress screen and
verifies it holds exactly 3,723 pages. After that, pages render live with
Android `PdfRenderer` — there are no pre-rendered page images to go stale
or blur on zoom.

## Build

```bash
cd mahabharata_android
node tools/extract_text.js     # pdftotext -raw -> assets/pages.txt.gz (3,723 pages)
node tools/convert_data.js     # web reader data -> gzipped JSON assets
cp "../The Mahabharata Set of 10 Volumes.pdf" app/src/main/assets/mahabharata.pdf
node tools/verify_assets.js    # counts + verbatim checks (must PASS)

./gradlew :app:testDebugUnitTest :app:assembleRelease
# signed personal release APK: app/build/outputs/apk/release/app-release.apk
```

Release signing is personal and never committed: create your own keystore
and a gitignored `keystore.properties` beside it, e.g.

```properties
storeFile=release.keystore
storePassword=<yours>
keyAlias=<yours>
keyPassword=<yours>
```

```bash
keytool -genkeypair -keystore release.keystore -alias <yours> \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass <yours> -keypass <yours> -dname "CN=..."
```

Without `keystore.properties`, `:app:assembleRelease` produces an unsigned
APK (sign it yourself before installing). The downloadable Release APK was
signed with the author's personal key, which is **not** in this repo.
`local.properties` (also gitignored) points AGP at your local SDK
(`sdk.dir=...`). The 57 MB source book PDF is likewise not in the repo —
copy your own copy to `app/src/main/assets/mahabharata.pdf` to build
(the APK in Releases already contains it).

## Install on the Realme 5 Pro

1. Copy the APK to the phone (USB / local transfer).
2. Allow "install via USB / unknown apps" for the file manager or browser
   used, then open the APK and install. No permissions are requested.
3. Open "Mahabharata · 3723 Pages" — first launch places the book
   (a few seconds), then the cover page opens.

## Verification performed for this build

- `tools/verify_assets.js`: 3,723 summaries verbatim vs the web reader,
  ledger 483/186/347 + main line, Gita 18/700, 3,723 text pages (3,623 with
  a text layer), bundled PDF byte-identical to the source (md5 match).
- Unit tests (`BookTest`) for volume/page mapping over all 3,723 pages.
- Emulator journey on a 1080×2400 API-36 AVD (install, first-launch copy,
  Original/Text/Summary at the Gita pages, search, bookmark, ledger jump,
  theme switch) — see `verification/` notes in the delivery report.
