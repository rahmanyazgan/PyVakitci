#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_NAME="pyvakitci"
VERSION="1.8"
ARCH="all"
PKG_NAME="${APP_NAME}_${VERSION}_${ARCH}.deb"
STAGE_DIR="$(mktemp -d)"
chmod 755 "$STAGE_DIR"
trap 'rm -rf "$STAGE_DIR"' EXIT

# Dizin yapisi
install -d "$STAGE_DIR/DEBIAN" \
           "$STAGE_DIR/opt/$APP_NAME/modules" \
           "$STAGE_DIR/opt/$APP_NAME/sounds" \
           "$STAGE_DIR/opt/$APP_NAME/images" \
           "$STAGE_DIR/usr/bin" \
           "$STAGE_DIR/usr/share/applications" \
           "$STAGE_DIR/usr/share/pixmaps" \
           "$STAGE_DIR/usr/share/icons/hicolor/32x32/apps" \
           "$STAGE_DIR/usr/share/metainfo" \
           "$STAGE_DIR/usr/share/doc/$APP_NAME"

# Uygulama dosyalari
install -m 755 "$SCRIPT_DIR/Program.pyw" "$STAGE_DIR/opt/$APP_NAME/Program.pyw"
install -m 644 "$SCRIPT_DIR"/modules/*.py "$STAGE_DIR/opt/$APP_NAME/modules/"
install -m 644 "$SCRIPT_DIR"/sounds/*.mp3 "$STAGE_DIR/opt/$APP_NAME/sounds/"
install -m 644 "$SCRIPT_DIR/images/cami.png" "$SCRIPT_DIR/images/cami.ico" "$STAGE_DIR/opt/$APP_NAME/images/"
install -m 644 "$SCRIPT_DIR/default_settings.ini" "$STAGE_DIR/opt/$APP_NAME/"
install -m 644 "$SCRIPT_DIR/GPLv3_TR.html" "$SCRIPT_DIR/GPLv3_EN.html" "$STAGE_DIR/opt/$APP_NAME/"
install -m 644 "$SCRIPT_DIR/images/pyvakitci.png" "$STAGE_DIR/usr/share/pixmaps/$APP_NAME.png"
install -m 644 "$SCRIPT_DIR/images/pyvakitci.png" "$STAGE_DIR/usr/share/icons/hicolor/32x32/apps/$APP_NAME.png"

# Baslatici komut (/usr/bin/pyvakitci)
cat > "$STAGE_DIR/usr/bin/$APP_NAME" << 'EOF'
#!/bin/sh
exec python3 -B /opt/pyvakitci/Program.pyw "$@"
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

# Debian copyright (lisans) dosyasi
cat > "$STAGE_DIR/usr/share/doc/$APP_NAME/copyright" << 'EOF'
Format: https://www.debian.org/doc/packaging-manuals/copyright-format/1.0/
Upstream-Name: pyvakitci
Upstream-Contact: Rahman Yazgan <rahmanyazgan@gmail.com>

Files: *
Copyright: Rahman Yazgan <rahmanyazgan@gmail.com>
License: GPL-3.0-or-later

License: GPL-3.0-or-later
 On Debian systems, the complete text of the GNU General Public License
 version 3 can be found in `/usr/share/common-licenses/GPL-3'.
EOF
chmod 644 "$STAGE_DIR/usr/share/doc/$APP_NAME/copyright"

# AppStream metainfo (GNOME Software / Discover / AppStream uyumlulugu)
cat > "$STAGE_DIR/usr/share/metainfo/com.rahmanyazgan.$APP_NAME.metainfo.xml" << EOF
<?xml version="1.0" encoding="UTF-8"?>
<component type="desktop-application">
  <id>com.rahmanyazgan.$APP_NAME</id>
  <metadata_license>CC0-1.0</metadata_license>
  <project_license>GPL-3.0-or-later</project_license>
  <name>PyVakitci</name>
  <summary>Diyanet namaz vakitleri ve ezan programi</summary>
  <description>
    <p>
      Diyanet Isleri Baskanligi verilerine gore tum dunya ulke, sehir ve ilceleri
      icin namaz vakitlerini, ezan/sela seslerini ve hava durumunu gosterir.
    </p>
  </description>
  <launchable type="desktop-id">$APP_NAME.desktop</launchable>
  <developer id="com.rahmanyazgan">
    <name>Rahman Yazgan</name>
  </developer>
  <releases>
    <release version="$VERSION" date="$(date +%Y-%m-%d)"/>
  </releases>
</component>
EOF
chmod 644 "$STAGE_DIR/usr/share/metainfo/com.rahmanyazgan.$APP_NAME.metainfo.xml"

# Kurulu boyut (KiB)
INSTALLED_SIZE=$(du -sk --exclude=DEBIAN "$STAGE_DIR" | cut -f1)

# Debian paket metadatasi
cat > "$STAGE_DIR/DEBIAN/control" << EOF
Package: $APP_NAME
Version: $VERSION
Section: utils
Priority: optional
Architecture: $ARCH
Installed-Size: $INSTALLED_SIZE
Maintainer: Rahman Yazgan <rahmanyazgan@gmail.com>
Depends: python3, python3-pyqt5, python3-pyqt5.qtmultimedia, gstreamer1.0-plugins-base, gstreamer1.0-plugins-good, gstreamer1.0-plugins-ugly, python3-requests, python3-bs4
Recommends: playerctl
Description: Diyanet namaz vakitleri ve ezan programi (Python/PyQt5)
 Diyanet Isleri Baskanligi verilerine gore tum dunya ulke, sehir ve ilceleri
 icin namaz vakitlerini, ezan/sela seslerini ve hava durumunu gosterir.
EOF

# .deb paketini olustur
dpkg-deb --build --root-owner-group "$STAGE_DIR" "$SCRIPT_DIR/$PKG_NAME"
echo "Olusturuldu: $SCRIPT_DIR/$PKG_NAME"
echo "Kurmak icin: sudo apt install ./$PKG_NAME"
