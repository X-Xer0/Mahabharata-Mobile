# Mahabharata for iPhone

The iPhone reader runs on iOS 16 or later. It includes the same original
PDF, text, summaries, ledger and Gita as the Android reader. The app uses
SwiftUI, UIKit and Core Graphics and reads the book directly from its bundle.

## Sign and install

1. Download [Mahabharata-3723-unsigned.ipa](https://github.com/X-Xer0/Mahabharata-Mobile/releases/download/ios-v1.0/Mahabharata-3723-unsigned.ipa)
   from the [iPhone release](https://github.com/X-Xer0/Mahabharata-Mobile/releases/tag/ios-v1.0).
   Opening the unsigned download in Files alone cannot install it.
2. One option is [Sideloadly](https://sideloadly.io/) on macOS or Windows.
   Connect your iPhone by USB, select it in the signing tool, load the IPA
   and sign it with your Apple account. Follow the tool’s installation prompts.
3. If prompted on the iPhone, trust your developer profile under **Settings →
   General → VPN & Device Management** and follow Apple’s instructions for
   [Developer Mode](https://developer.apple.com/documentation/xcode/enabling-developer-mode-on-a-device).
4. Open **Mahabharata**. Reading works offline. With a free Apple account,
   [refresh the signature every seven days](https://sideloadly.io/).
   Keep the same account and app identifier when refreshing to preserve your place.

## Build on macOS

Install Xcode with an iOS simulator and [XcodeGen](https://github.com/yonaskolb/XcodeGen).
From the repository root, place your original PDF at
`app/src/main/assets/mahabharata.pdf` and run

```sh
cd ios
./prepare.sh
xcodegen generate
open Mahabharata.xcodeproj
```

Alternatively run `./prepare.sh /absolute/path/to/Mahabharata-3723.apk`
with the [Android v1.0 release](https://github.com/X-Xer0/Mahabharata-Mobile/releases/tag/v1.0).
The script verifies the APK and PDF checksums and expands the four shared
data files into the ignored `ios/Book` directory. It preserves blank PDF pages.

Choose the **Mahabharata** scheme and an iPhone simulator. Run tests with
**Product → Test** on a fresh simulator. To install directly from Xcode,
select your signing team and a unique bundle identifier for the app target.

To package an unsigned device build, run `./build.sh` after generating the
project. This writes `build/Mahabharata-3723-unsigned.ipa` and its SHA-256
checksum. The [GitHub Actions workflow](../.github/workflows/iphone.yml)
also builds the device package and runs data and UI tests in the simulator.
