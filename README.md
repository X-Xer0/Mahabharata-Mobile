<h1 align="center">Mahabharata Mobile</h1>

<p align="center">Read all 3,723 pages of Bibek Debroy’s <em>Mahabharata</em> offline on iPhone and Android.</p>

<p align="center">
  <a href="#quick-start">Quick start</a> &nbsp;·&nbsp;
  <a href="#reading-modes">Reading</a> &nbsp;·&nbsp;
  <a href="#build-from-source">Build</a>
</p>

![Three iPhone screens showing Home, the illustrated cover in Original mode and the Bhagavad Gita in the Evening lamp theme](docs/iphone/reader.webp)

## Quick start

- **iPhone (iOS 16+)** — [Download the unsigned IPA](https://github.com/X-Xer0/Mahabharata-Mobile/releases/download/ios-v1.0/Mahabharata-3723-unsigned.ipa) and [sign it for your iPhone](ios/README.md).
- **Android 8+** — [Download the signed APK](https://github.com/X-Xer0/Mahabharata-Mobile/releases/download/v1.1/Mahabharata-3723.apk) and open it on your phone.

Both downloads include all ten volumes. The reader works offline without
an account and saves your place and bookmarks on the device.

## Reading modes

Open **Original** to see the printed page, including paintings, maps and
family trees. Swipe to turn the page or pinch to zoom. Pages without a text
layer are best viewed in Original.

Switch to **Text** to fit the book’s words to your screen, or **Summary**
for a one-paragraph retelling. Both views below show page 1247, where the
Bhagavad Gita begins in Volume 5.

![The opening of the Bhagavad Gita on page 1247 in Text mode on the left and Summary mode on the right](docs/iphone/text-and-summary.webp)

Search the book, summaries and ledger for people, places and events.
The Gita reader pairs Sanskrit verses with transliteration and an English
or Hindi translation, with a link back to the printed book.

### Reading on Android

- Tap the middle of a page for full screen. Tap again or press Back to restore
  the controls. Swipe sideways to turn pages. Original also supports edge taps
  and double-tap zoom. Tap the page number to jump, scrub or choose a volume.
- The music note in the reader and Gita toggles *Dawn*, a quiet offline loop
  created with Sound. Adjust the volume in Settings. Music starts off, softens
  during narration and stops outside the reading screens.
- In Gita, tap the chapter title to choose a chapter. Select Sanskrit, हिन्दी
  or English, then press play beside a verse. The reader follows the voice
  through the chapter. Stopping and playing again starts at the current verse.
  The settings icon opens speed, translation and transliteration options.

Sanskrit uses the bundled [sntts neural voice](https://huggingface.co/gnumanth/sntts)
with [ONNX Runtime](https://onnxruntime.ai/). Hindi and English use the
highest-rated matching offline Android voices, preferring Indian voices at equal
quality. Hindi falls back to sntts. If English is unavailable, install an offline
English voice in your phone’s text-to-speech settings. These are synthesized
readings. Pronunciation and preparation time vary with the voice and hardware.
The app has no Internet permission.

## Build from source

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

The repository excludes the 57 MB source PDF. Before building, place your
copy at `app/src/main/assets/mahabharata.pdf`. That folder already contains
the compressed text, summaries, ledger and Gita data. The scripts in
[tools](tools) can rebuild the text and summaries when their source files
are present beside the repository.

## Project layout

See [DESIGN.md](DESIGN.md) for the Android design notes. The iPhone screenshots
above come from the [iPhone 16 Pro simulator run](https://github.com/X-Xer0/Mahabharata-Mobile/actions/runs/50493083988) for iOS v1.0.

```
Mahabharata-Mobile/
├── app/             # Android app: Kotlin + Jetpack Compose source and assets
├── ios/             # iPhone app, tests and self-sign IPA build scripts
├── docs/iphone/     # iPhone previews for this README
├── gradle/          # Gradle wrapper files
├── tools/           # Node scripts that build and verify the data assets
├── verification/    # notes from on-device/emulator checks
├── build.gradle.kts
└── settings.gradle.kts
```

This repository has no LICENSE file.
