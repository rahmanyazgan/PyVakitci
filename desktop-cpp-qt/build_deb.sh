#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_NAME="pyvakitci"
VERSION="1.8"
ARCH="$(dpkg --print-architecture)"
PKG_NAME="${APP_NAME}-cpp_${VERSION}_${ARCH}.deb"
STAGE_DIR="$(mktemp -d)"
chmod 755 "$STAGE_DIR"
trap 'rm -rf "$STAGE_DIR"' EXIT

# Eksik derleme bagimliliklarini otomatik kur (Ubuntu/Debian)
if ! command -v cmake >/dev/null 2>&1 || ! command -v g++ >/dev/null 2>&1 || \
   ! find /usr/lib /usr/share -maxdepth 5 \( -name "Qt6Config.cmake" -o -name "Qt5Config.cmake" \) 2>/dev/null | grep -q . || \
   ! find /usr/lib /usr/share -maxdepth 5 \( -name "Qt6MultimediaConfig.cmake" -o -name "Qt5MultimediaConfig.cmake" \) 2>/dev/null | grep -q .; then
    echo "Eksik derleme bagimliliklari kuruluyor..."
    SUDO=""
    [ "$(id -u)" -ne 0 ] && SUDO="sudo"
    $SUDO apt-get update
    $SUDO apt-get install -y build-essential cmake qt6-base-dev qt6-multimedia-dev libgl-dev
fi

# Farkli makineden/Windows'tan kopyalanmis eski CMake cache'ini temizle
if [ -f "$SCRIPT_DIR/build/CMakeCache.txt" ] && ! grep -q "CMAKE_HOME_DIRECTORY:INTERNAL=$SCRIPT_DIR$" "$SCRIPT_DIR/build/CMakeCache.txt"; then
    rm -rf "$SCRIPT_DIR/build"
fi

# Release derleme
cmake -S "$SCRIPT_DIR" -B "$SCRIPT_DIR/build" -DCMAKE_BUILD_TYPE=Release
cmake --build "$SCRIPT_DIR/build" -j"$(nproc)"

BIN_PATH="$SCRIPT_DIR/build/PyVakitci"
if [ ! -f "$BIN_PATH" ]; then
    echo "Hata: Derlenen binary bulunamadi: $BIN_PATH" >&2
    exit 1
fi

# Qt5 / Qt6 calisma zamani bagimliliklarini otomatik belirle
if ldd "$BIN_PATH" | grep -q "libQt6"; then
    QT_DEPENDS="libqt6widgets6, libqt6network6, libqt6sql6, libqt6sql6-sqlite, libqt6multimedia6"
else
    QT_DEPENDS="libqt5widgets5, libqt5network5, libqt5sql5, libqt5sql5-sqlite, libqt5multimedia5, libqt5multimedia5-plugins"
fi

# Dizin yapisi
install -d "$STAGE_DIR/DEBIAN" \
           "$STAGE_DIR/opt/$APP_NAME/sounds" \
           "$STAGE_DIR/usr/bin" \
           "$STAGE_DIR/usr/share/applications" \
           "$STAGE_DIR/usr/share/pixmaps"

# Uygulama dosyalari
install -m 755 "$BIN_PATH" "$STAGE_DIR/opt/$APP_NAME/PyVakitci"
install -m 644 "$SCRIPT_DIR"/sounds/*.mp3 "$STAGE_DIR/opt/$APP_NAME/sounds/"
install -m 644 "$SCRIPT_DIR/default_settings.ini" "$STAGE_DIR/opt/$APP_NAME/"
for lic in GPLv3_TR.html GPLv3_EN.html; do
    if [ -f "$SCRIPT_DIR/$lic" ]; then
        install -m 644 "$SCRIPT_DIR/$lic" "$STAGE_DIR/opt/$APP_NAME/"
    elif [ -f "$SCRIPT_DIR/../$lic" ]; then
        install -m 644 "$SCRIPT_DIR/../$lic" "$STAGE_DIR/opt/$APP_NAME/"
    fi
done
install -m 644 "$SCRIPT_DIR/resources/pyvakitci.png" "$STAGE_DIR/usr/share/pixmaps/$APP_NAME.png"

# Baslatici komut (/usr/bin/pyvakitci)
cat > "$STAGE_DIR/usr/bin/$APP_NAME" << 'EOF'
#!/bin/sh
exec /opt/pyvakitci/PyVakitci "$@"
EOF
chmod 755 "$STAGE_DIR/usr/bin/$APP_NAME"

# Masaustu menusu girdisi
cat > "$STAGE_DIR/usr/share/applications/$APP_NAME.desktop" << 'EOF'
[Desktop Entry]
Type=Application
Name=PyVakitci
Comment=Diyanet namaz vakitleri ve ezan programi
Exec=/usr/bin/pyvakitci
Icon=pyvakitci
Terminal=false
Categories=Utility;
StartupWMClass=PyVakitci
EOF
chmod 644 "$STAGE_DIR/usr/share/applications/$APP_NAME.desktop"

# Debian paket metadatasi
cat > "$STAGE_DIR/DEBIAN/control" << EOF
Package: $APP_NAME
Version: $VERSION
Section: utils
Priority: optional
Architecture: $ARCH
Maintainer: Rahman Yazgan <rahmanyazgan@gmail.com>
Depends: $QT_DEPENDS, gstreamer1.0-plugins-base, gstreamer1.0-plugins-good, gstreamer1.0-plugins-ugly
Recommends: playerctl
Description: Diyanet namaz vakitleri ve ezan programi (C++/Qt)
 Diyanet Isleri Baskanligi verilerine gore tum dunya ulke, sehir ve ilceleri
 icin namaz vakitlerini, ezan/sela seslerini ve hava durumunu gosterir.
EOF

# .deb paketini olustur
dpkg-deb --build --root-owner-group "$STAGE_DIR" "$SCRIPT_DIR/$PKG_NAME"
echo "Olusturuldu: $SCRIPT_DIR/$PKG_NAME"
echo "Kurmak icin: sudo apt install ./$PKG_NAME"
