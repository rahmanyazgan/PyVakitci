#!/usr/bin/env bash
set -euo pipefail

if [ "$(uname -s)" != "Darwin" ]; then
    echo "Hata: Bu script sadece macOS uzerinde calistirilabilir." >&2
    exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_NAME="PyVakitci"
BUNDLE_ID="com.rahmanyazgan.pyvakitci"
VERSION="1.8"
ARCH="$(uname -m)"
DMG_NAME="pyvakitci-cpp_${VERSION}_${ARCH}.dmg"
BUILD_DIR="$SCRIPT_DIR/build-macos"
STAGE_DIR="$(mktemp -d)"
trap 'rm -rf "$STAGE_DIR"' EXIT

# Qt (Homebrew veya PATH) otomatik bul
QT_PREFIX=""
for p in /opt/homebrew/opt/qt /opt/homebrew/opt/qt@6 /opt/homebrew/opt/qt@5 /usr/local/opt/qt /usr/local/opt/qt@6 /usr/local/opt/qt@5; do
    if [ -d "$p/bin" ]; then
        QT_PREFIX="$p"
        export PATH="$p/bin:$PATH"
        break
    fi
done

CMAKE_ARGS=(-S "$SCRIPT_DIR" -B "$BUILD_DIR" -DCMAKE_BUILD_TYPE=Release)
[ -n "$QT_PREFIX" ] && CMAKE_ARGS+=(-DCMAKE_PREFIX_PATH="$QT_PREFIX")

# Release derleme
cmake "${CMAKE_ARGS[@]}"
cmake --build "$BUILD_DIR" -j"$(sysctl -n hw.ncpu)"

BIN_PATH="$BUILD_DIR/$APP_NAME"
if [ ! -f "$BIN_PATH" ]; then
    echo "Hata: Derlenen binary bulunamadi: $BIN_PATH" >&2
    exit 1
fi

# .app bundle dizin yapisi
APP_BUNDLE="$STAGE_DIR/${APP_NAME}.app"
mkdir -p "$APP_BUNDLE/Contents/MacOS" "$APP_BUNDLE/Contents/Resources/sounds"

cp "$BIN_PATH" "$APP_BUNDLE/Contents/MacOS/$APP_NAME"
chmod 755 "$APP_BUNDLE/Contents/MacOS/$APP_NAME"

# Kaynak dosyalari (sesler, ayarlar, lisanslar)
cp "$SCRIPT_DIR"/sounds/*.mp3 "$APP_BUNDLE/Contents/Resources/sounds/"
cp "$SCRIPT_DIR/default_settings.ini" "$APP_BUNDLE/Contents/Resources/"
for lic in GPLv3_TR.html GPLv3_EN.html; do
    if [ -f "$SCRIPT_DIR/$lic" ]; then
        cp "$SCRIPT_DIR/$lic" "$APP_BUNDLE/Contents/Resources/"
    elif [ -f "$SCRIPT_DIR/../$lic" ]; then
        cp "$SCRIPT_DIR/../$lic" "$APP_BUNDLE/Contents/Resources/"
    fi
done

# PNG -> .icns ikon uretimi
ICON_SRC="$SCRIPT_DIR/resources/images/cami.png"
if [ -f "$ICON_SRC" ] && command -v sips >/dev/null && command -v iconutil >/dev/null; then
    ICONSET="$STAGE_DIR/${APP_NAME}.iconset"
    mkdir -p "$ICONSET"
    for sz in 16 32 128 256 512; do
        sips -z "$sz" "$sz" "$ICON_SRC" --out "$ICONSET/icon_${sz}x${sz}.png" >/dev/null
        sips -z "$((sz * 2))" "$((sz * 2))" "$ICON_SRC" --out "$ICONSET/icon_${sz}x${sz}@2x.png" >/dev/null
    done
    iconutil -c icns "$ICONSET" -o "$APP_BUNDLE/Contents/Resources/${APP_NAME}.icns"
fi

# Info.plist
cat > "$APP_BUNDLE/Contents/Info.plist" << EOF
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
    <key>CFBundleDevelopmentRegion</key>
    <string>tr</string>
    <key>CFBundleDisplayName</key>
    <string>${APP_NAME}</string>
    <key>CFBundleExecutable</key>
    <string>${APP_NAME}</string>
    <key>CFBundleIconFile</key>
    <string>${APP_NAME}</string>
    <key>CFBundleIdentifier</key>
    <string>${BUNDLE_ID}</string>
    <key>CFBundleInfoDictionaryVersion</key>
    <string>6.0</string>
    <key>CFBundleName</key>
    <string>${APP_NAME}</string>
    <key>CFBundlePackageType</key>
    <string>APPL</string>
    <key>CFBundleShortVersionString</key>
    <string>${VERSION}</string>
    <key>CFBundleVersion</key>
    <string>${VERSION}</string>
    <key>NSHighResolutionCapable</key>
    <true/>
</dict>
</plist>
EOF

# Qt kutuphanelerini ve eklentilerini .app icine gom
if command -v macdeployqt >/dev/null; then
    macdeployqt "$APP_BUNDLE" -always-overwrite
else
    echo "Uyari: macdeployqt bulunamadi, Qt kutuphaneleri bundle icine gomulmedi." >&2
fi

# Ad-hoc imza (Apple Silicon uyumlulugu)
codesign --force --deep --sign - "$APP_BUNDLE"

# DMG olustur (surukle-birak Applications kisayolu ile)
DMG_STAGE="$STAGE_DIR/dmg"
mkdir -p "$DMG_STAGE"
mv "$APP_BUNDLE" "$DMG_STAGE/"
ln -s /Applications "$DMG_STAGE/Applications"

rm -f "$SCRIPT_DIR/$DMG_NAME"
hdiutil create -volname "$APP_NAME" -srcfolder "$DMG_STAGE" -ov -format UDZO "$SCRIPT_DIR/$DMG_NAME"

echo "Olusturuldu: $SCRIPT_DIR/$DMG_NAME"
