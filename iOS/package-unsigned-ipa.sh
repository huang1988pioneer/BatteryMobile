#!/bin/zsh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
BUILD_DIR="$ROOT/build"
xcodebuild -project "$ROOT/BatteryMobile.xcodeproj" -scheme BatteryMobile -configuration Release -sdk iphoneos -derivedDataPath "$BUILD_DIR/DerivedData" CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO build
VERSION=$(/usr/libexec/PlistBuddy -c "Print :CFBundleShortVersionString" "$ROOT/BatteryMobile/Info.plist")
STAGE="$BUILD_DIR/ipa-stage"
rm -rf "$STAGE"
mkdir -p "$STAGE/Payload"
cp -R "$BUILD_DIR/DerivedData/Build/Products/Release-iphoneos/BatteryMobile.app" "$STAGE/Payload/"
rm -f "$BUILD_DIR/BatteryMobile-v${VERSION}-ios-unsigned.ipa"
(cd "$STAGE" && /usr/bin/zip -qry "$BUILD_DIR/BatteryMobile-v${VERSION}-ios-unsigned.ipa" Payload)
plutil -lint "$STAGE/Payload/BatteryMobile.app/Info.plist"
echo "Created $BUILD_DIR/BatteryMobile-v${VERSION}-ios-unsigned.ipa"
