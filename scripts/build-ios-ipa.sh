#!/usr/bin/env bash
set -euo pipefail

MODE="${1:-release}"
case "$MODE" in
  debug|Debug)
    CONFIG="Debug"
    SUFFIX="debug"
    ;;
  release|Release)
    CONFIG="Release"
    SUFFIX="release"
    ;;
  *)
    echo "Usage: $0 [debug|release]" >&2
    exit 1
    ;;
esac

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DERIVED_DIR="$ROOT_DIR/build/ios${CONFIG}"
STAGE_DIR="$ROOT_DIR/build/ipa-stage-${SUFFIX}"
OUT_DIR="$ROOT_DIR/build/outputs/ipa"

VERSION=$(grep -E '^yummytv\.versionName=' "$ROOT_DIR/gradle.properties" | cut -d= -f2- | tr -d '[:space:]')
BUILD_CODE=$(grep -E '^yummytv\.versionCode=' "$ROOT_DIR/gradle.properties" | cut -d= -f2- | tr -d '[:space:]')
OUT_IPA="$OUT_DIR/YummyTV-${VERSION}-${SUFFIX}-unsigned.ipa"

echo "==> Building ${CONFIG} YummyTV.app (iosArm64, unsigned)..."
xcodebuild \
  -project "$ROOT_DIR/iosApp/iosApp.xcodeproj" \
  -scheme iosApp \
  -configuration "$CONFIG" \
  -destination 'generic/platform=iOS' \
  -derivedDataPath "$DERIVED_DIR" \
  CODE_SIGNING_ALLOWED=NO \
  CODE_SIGNING_REQUIRED=NO \
  CODE_SIGN_IDENTITY="" \
  build

APP_PATH="$DERIVED_DIR/Build/Products/${CONFIG}-iphoneos/YummyTV.app"
if [[ ! -d "$APP_PATH" ]]; then
  echo "ERROR: Built app not found at $APP_PATH" >&2
  exit 1
fi

echo "==> Packaging $OUT_IPA..."
rm -rf "$STAGE_DIR"
mkdir -p "$STAGE_DIR/Payload" "$OUT_DIR"
cp -R "$APP_PATH" "$STAGE_DIR/Payload/YummyTV.app"
/usr/libexec/PlistBuddy -c "Set :CFBundleShortVersionString $VERSION" "$STAGE_DIR/Payload/YummyTV.app/Info.plist"
/usr/libexec/PlistBuddy -c "Set :CFBundleVersion $BUILD_CODE" "$STAGE_DIR/Payload/YummyTV.app/Info.plist"
rm -f "$OUT_IPA"
(cd "$STAGE_DIR" && zip -qry "$OUT_IPA" Payload)

echo "==> Done:"
ls -lh "$OUT_IPA"
shasum -a 256 "$OUT_IPA"
