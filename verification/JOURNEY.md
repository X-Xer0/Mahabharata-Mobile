# Emulator journey — COMPLETED

Device: AVD `medium_phone` (1080×2400, API 36 google_apis_playstore, x86_64).
Close to the Realme 5 Pro panel (1080×2340, Android 11). App minSdk 26 /
targetSdk 35, so API-30 behaviour is covered by API-level review (no
API-31+ calls ungated; edge-to-edge via enableEdgeToEdge + systemBarsPadding).
Debug APK journey first, then the signed release APK re-verified on a clean
install. Screenshots in `shots/` (numbered in journey order).

## Results

1. ✅ Install + first launch — Preparing screen with progress
   (`01-first-launch.png`); 57 MB book copied and page count verified (3,723).
2. ✅ Home — Continue card with real cover thumbnail, volume list, landmarks,
   bottom nav (`02-home.png`, `26-release-home.png`).
3. ✅ Original mode — cover painting rendered exactly as printed
   (`03-reader-cover.png`, `27-release-reader.png`).
4. ✅ Next button and swipe-left turn pages (`04-page2.png`, `08-swipe-page1248.png`).
5. ✅ Jump sheet — typed 1247 → Volume 5 Gita opening page, exact facsimile
   (`05-gita-original.png`); out-of-range input rejected by validation.
6. ✅ Text mode at 1247 — the book's own words (`06-gita-text.png`).
7. ✅ Summary mode at 1247 — heading + Style-A paragraph on parchment leaf
   (`07-gita-summary.png`).
8. ✅ Bookmark 1247 — ribbon fills; badge count 1 on Library tab; Bookmarks
   tab lists it with heading (`20-bookmarks.png`).
9. ✅ Search "Kurukshetra" (Original words) — 136 matching pages, highlighted
   snippets (`10-search.png`); hit opens Text mode at the right page
   (`11-search-hit-text.png`). "Droupadi" likewise (`19-search-fixed-field.png`).
10. ✅ Library Contents — all ten volumes with front/story/back ranges
    (`13-library-contents.png`).
11. ✅ People — 483 entries with notes + page chips (`14-library-people.png`).
12. ✅ Family — 13-name main line Soma … Janamejaya with bridge note
    (`21-family.png`).
13. ✅ Gita — chapter 1, Sanskrit + transliteration + English, chapter chips
    (`15-gita-tab.png`).
14. ✅ Settings + Evening lamp — theme switches instantly; chrome darkens,
    printed pages unchanged (`16-settings.png`, `17-lamp-reader.png`).
15. ✅ Persistence — relaunch resumes last page (15, then 3723), mode, theme
    and bookmark (`18-relaunch-lamp-home.png`, `24-…`, `25-…`).
16. ✅ Zoom — double-tap zooms to 2.5× with hi-res re-render (`09-zoom.png`);
    double-tap again returns to fit.
17. ✅ Empty-text state — page 1 in Text mode explains the missing text layer
    and offers Original (`24-page1-text-empty.png`).
18. ✅ Final page — PDF 3723 (Penguin imprint) exact; Next disabled
    (`25-final-page-3723.png`).
19. ✅ Release APK — clean install (debug uninstalled first), fresh state,
    cover renders post-R8 (`26-release-home.png`, `27-release-reader.png`).

## Bugs found by the journey (all fixed and re-verified)

- **AAPT strips `.gz` from assets** — `gita.json.gz` shipped as `gita.json`;
  first build crashed after Preparing. Loader now handles both forms and
  detects gzip magic; companion loaders can no longer crash the book.
- **Continue-card overlap** — Button stacked over the card text (Box
  children). Wrapped in a Column.
- **Invisible text-field input** — fields sat on the dark surround with dark
  ink. Fields now use leaf container colours in both themes.
- **Invisible "Transliteration" label** in Gita (onSurface on dark bg).
  Now onBackground.
- **Lint error** — unused BoxWithConstraintsScope; replaced with Box.
