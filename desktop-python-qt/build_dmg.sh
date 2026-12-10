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
DMG_NAME="pyvakitci_${VERSION}_${ARCH}.dmg"
STAGE_DIR="$(mktemp -d)"
trap 'rm -rf "$STAGE_DIR"' EXIT

PYTHON_BIN="${PYTHON:-python3}"
if ! "$PYTHON_BIN" -m PyInstaller --version >/dev/null 2>&1; then
    echo "Hata: PyInstaller bulunamadi. Kurmak icin: $PYTHON_BIN -m pip install pyinstaller" >&2
    exit 1
fi

# PNG -> .icns ikon uretimi
ICON_ARGS=()
ICON_SRC="$SCRIPT_DIR/images/cami.png"
if [ -f "$ICON_SRC" ] && command -v sips >/dev/null && command -v iconutil >/dev/null; then
    ICONSET="$STAGE_DIR/${APP_NAME}.iconset"
    mkdir -p "$ICONSET"
    for sz in 16 32 128 256 512; do
        sips -z "$sz" "$sz" "$ICON_SRC" --out "$ICONSET/icon_${sz}x${sz}.png" >/dev/null
        sips -z "$((sz * 2))" "$((sz * 2))" "$ICON_SRC" --out "$ICONSET/icon_${sz}x${sz}@2x.png" >/dev/null
    done
    ICNS_PATH="$STAGE_DIR/${APP_NAME}.icns"
    iconutil -c icns "$ICONSET" -o "$ICNS_PATH"
    ICON_ARGS=(--icon "$ICNS_PATH")
fi

# PyInstaller ile .app bundle olustur
"$PYTHON_BIN" -m PyInstaller \
    --noconfirm \
    --clean \
    --windowed \
    --onedir \
    --name "$APP_NAME" \
    --osx-bundle-identifier "$BUNDLE_ID" \
    --distpath "$STAGE_DIR/dist" \
    --workpath "$STAGE_DIR/work" \
    --specpath "$STAGE_DIR" \
    --exclude-module tkinter \
    --exclude-module unittest \
    --exclude-module pydoc \
    "${ICON_ARGS[@]}" \
    "$SCRIPT_DIR/Program.pyw"

APP_BUNDLE="$STAGE_DIR/dist/${APP_NAME}.app"
if [ ! -d "$APP_BUNDLE" ]; then
    echo "Hata: .app bundle olusturulamadi: $APP_BUNDLE" >&2
    exit 1
fi

# Kaynak dosyalari (sesler, ayarlar, lisanslar)
mkdir -p "$APP_BUNDLE/Contents/Resources/sounds"
cp "$SCRIPT_DIR"/sounds/*.mp3 "$APP_BUNDLE/Contents/Resources/sounds/"
cp "$SCRIPT_DIR/default_settings.ini" "$APP_BUNDLE/Contents/Resources/"
cp "$SCRIPT_DIR/GPLv3_TR.html" "$SCRIPT_DIR/GPLv3_EN.html" "$APP_BUNDLE/Contents/Resources/"

# Surum bilgilerini Info.plist'e yaz
PLIST="$APP_BUNDLE/Contents/Info.plist"
/usr/libexec/PlistBuddy -c "Set :CFBundleShortVersionString $VERSION" "$PLIST" 2>/dev/null || \
    /usr/libexec/PlistBuddy -c "Add :CFBundleShortVersionString string $VERSION" "$PLIST"
/usr/libexec/PlistBuddy -c "Set :CFBundleVersion $VERSION" "$PLIST" 2>/dev/null || \
    /usr/libexec/PlistBuddy -c "Add :CFBundleVersion string $VERSION" "$PLIST"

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
