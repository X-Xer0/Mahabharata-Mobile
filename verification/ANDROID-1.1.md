# Android 1.1 verification

## Device journey

The main test device was a Realme RMX1971 on Android 11, 1080 × 2340 at
480 dpi. The SHA-256 of the installed 1.0 app matched the previous release.
An in-place installation of the signed update retained the Evening lamp
theme and current page 9. No reader data was cleared.

- **Original** — Tapped the centre, observed both sets of bars disappear,
  then tapped again to restore them. Tested double-tap zoom and reset on
  page 14. The PDF remained white in Evening lamp.
- **Summary** — Opened the page jump sheet, entered 14 and submitted from
  the keyboard. Compared the introduction in normal and immersive modes
  in both themes. The heading, mode tabs and page controls were aligned.
  Android Back restored controls without leaving the page.
- **Text** — Scrolled page 14 in immersive mode, restored the controls and
  verified the same passage remained visible. Swiped to page 13 and back.
  The map offered a link to Original in place of missing text.
- **Search and library** — Searched for Kurukshetra, checked highlighted
  results and inspected Contents, People and Places. Opened Settings from
  the reader and returned with Back. Restored the original theme.
- **Gita** — Checked the chapter selector, reading options, immersive mode
  and the active verse highlight. Started Sanskrit with music enabled,
  switched to Hindi and then English, and observed scrolling to subsequent
  verses. Stopped both sources. The phone's previous media level was
  restored. Android audio logs confirmed local PCM playback and a
  connection to the phone's speech engine.

An Android 16 x86-64 emulator also installed and cold-started the 1.1
candidate. The emulator check was limited to startup, before the final
spacing adjustments. It did not cover a full reading journey. There was
no physical device test at the minimum API 26. Voice quality varies, and
these tests do not establish correct pronunciation of every verse.

## Repeatable checks

Run `node tools/verify_assets.js` with the companion web reader present.
It compares all summaries, checks ledger counts and text layers, checks
the three narration texts in each of the 700 Gita verses and verifies the
model and vocabulary against their SHA-256 digests.

Run `./gradlew :app:testDebugUnitTest :app:lintRelease :app:assembleRelease`
with JDK 17 and the local signing configuration. Check the APK using
`apksigner verify --print-certs`, `zipalign -c -P 16 4` and
`aapt dump badging`. Compare the certificate with the previous APK and
the packaged assets with their source files. The distribution hash is
recorded in the GitHub release.

## Final package

The Realme's installed APK matched the signed build by SHA-256. Rechecked
the page 14 tap cycle, PDF footnote spacing, jump sheet, Kurukshetra search
with the keyboard open, all six library tab labels and the Gita options sheet.
The final Gradle run passed seven unit tests. Release lint reported zero
errors and eight warnings about dependency updates and a redundant resource
folder qualifier.
