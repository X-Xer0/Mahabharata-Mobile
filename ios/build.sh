#!/bin/bash
# Run prepare.sh and xcodegen first. This never reads an Apple signing identity.
set -euo pipefail
cd "$(dirname "$0")"
xcodebuild -quiet -project Mahabharata.xcodeproj -scheme Mahabharata \
    -configuration Release -destination 'generic/platform=iOS' \
    -derivedDataPath build/device CODE_SIGNING_ALLOWED=NO build
out="$PWD/build"
app="$out/device/Build/Products/Release-iphoneos/Mahabharata.app"
xcrun lipo -verify_arch arm64 "$app/Mahabharata"
test "$(plutil -extract DTPlatformName raw -o - "$app/Info.plist")" = iphoneos
test ! -e "$app/embedded.mobileprovision"
for resource in Book/*; do cmp "$resource" "$app/$resource"; done
stage=$(mktemp -d)
mkdir -p "$stage/Payload"
ditto "$app" "$stage/Payload/Mahabharata.app"
(cd "$stage" && zip -qry Mahabharata-3723-unsigned.ipa Payload)
mv "$stage/Mahabharata-3723-unsigned.ipa" "$out/"
cd "$out"
shasum -a 256 Mahabharata-3723-unsigned.ipa | tee Mahabharata-3723-unsigned.ipa.sha256
