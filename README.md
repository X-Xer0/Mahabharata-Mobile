<h1 align="center">Mahabharata Mobile</h1>

<p align="center">An offline Android and iPhone reader for all 3,723 pages of Bibek Debroy's Mahabharata translation.</p>

---

[Quick start](#quick-start) · [Reading modes](#reading-modes) · [Project layout](#project-layout)

---

This is a personal app for reading the complete ten-volume set on a
phone, offline and without an account. Pages can be read exactly as printed,
as extracted text, or through a short summary for each page. The app also
includes full-text search, bookmarks, a people/places/timeline ledger, and a
Bhagavad Gita reader linked to its printed pages. See [DESIGN.md](DESIGN.md)
for the design notes behind it.

## Quick start

| Phone | Download | Installation |
| --- | --- | --- |
| iPhone with iOS 16 or later | [Unsigned IPA](https://github.com/X-Xer0/Mahabharata-Mobile/releases/download/ios-v1.0/Mahabharata-3723-unsigned.ipa) | [Sign and install on your iPhone](ios/README.md) |
| Android 8 or later | [Signed APK](https://github.com/X-Xer0/Mahabharata-Mobile/releases/download/v1.0/Mahabharata-3723.apk) | Open the file on the phone and allow installation if prompted. |

Both downloads include the book. The iPhone app needs your own signature before
it will open. Reading progress and bookmarks are separate on each device.

### Build for iPhone

See [the iPhone guide](ios/README.md) for Xcode build and test instructions.

### Build for Android

You need an Android SDK configured for Gradle (for example `local.properties`
pointing at your SDK) and JDK 17, as set in `app/build.gradle.kts`. Then run
the unit tests and build a debug APK:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`;
copy it to a phone with Android 8.0 (API 26) or newer and install it. Release
builds use a personal keystore in a gitignored `keystore.properties`; without
it, `:app:assembleRelease` produces an unsigned APK.

Gotcha: the 57 MB source book PDF is not in this repository. For the full
reader, copy your own copy to `app/src/main/assets/mahabharata.pdf` before
building. The gzipped text, summary, ledger, and Gita data files are already
in that folder, and the scripts in [tools](tools) can rebuild pages and
summaries only when their source files are present beside the repo.

## Reading modes

- **Original**: each printed page rendered from the PDF itself, with swipe,
  tap, and button page turns and pinch or double-tap zoom
- **Text**: the PDF text layer for that page, reflowed in a large serif;
  artwork and map pages have little or no text layer, and the app says so
  instead of inventing words
- **Summary**: a short, page-bound summary for every one of the 3,723 pages

Search covers the full text, the summaries, and the ledger. Bookmarks and
per-volume progress are remembered on the device.

## Project layout

```
Mahabharata-Mobile/
├── app/             # Android app: Kotlin + Jetpack Compose source and assets
├── ios/             # iPhone app, tests and self-sign IPA build scripts
├── gradle/          # Gradle wrapper files
├── tools/           # Node scripts that build and verify the data assets
├── verification/    # notes from on-device/emulator checks
├── build.gradle.kts
└── settings.gradle.kts
```

This repository has no LICENSE file.
