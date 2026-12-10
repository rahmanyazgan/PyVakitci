# PyVakitci - C++ Qt Sürümü (v1.8)

PyVakitci uygulamasının Python (PyQt5) sürümündeki tüm özellikleri, algoritmaları, görsel efektleri ve canlı hava durumu sistemi birebir C++17 ve modern Qt (Qt 5 / Qt 6 uyumlu) mimarisine taşınmıştır. Tek kaynak kod tabanı ile **Windows, Linux ve macOS** desteklidir.

## Özellikler

1. **⏱️ Vakit Saati (Kadran & Canlı):** 24 saatlik dairesel kadran, nefes alan aktif vakit ışık yayları, saniye hassasiyetinde canlı ibre, merkez HUD ve mini vakit kartları.
2. **🌙 Cam Kartlar (Dinamik Gökyüzü & Hilal):** Namaz vaktine göre değişen gökyüzü renk gradyanları, parıldayan yıldızlar, güneş/hilal simgesi.
3. **📋 Modern Kartlar & 🏛️ Klasik Görünüm:** Alternatif arayüz tasarımları.
4. **🌤️ Canlı Hava Durumu (2. Sekme):** Open-Meteo REST API, 81 il dahili koordinat haritası, anlık sıcaklık, hissedilen, nem, rüzgâr ve 5 günlük detaylı tahmin tablosu.
5. **⚙️ 2 Sekmeli Ayarlar (3. Sekme):** `Genel Ayarlar` ve `Bölgesel Ayarlar` alt sekmeleri, 18 dil desteği (Azərbaycan dili, Bahasa Indonesia, Deutsch, English, Español, Français, Italiano, Nederlands, Norsk, Português, Svenska, Türkçe, Русский, हिन्दी, বাংলা, 中文, 日本語, 한국어), otomatik başlatma (Windows Kayıt Defteri / Linux XDG autostart) ve aktif medya duraklatma (Windows Core Audio + Winamp / Linux MPRIS2).
6. **🎵 Ses Yönetimi:** Ezan, sela, dua ve erken uyarı sesleri, ses seviyesi ayarı ve oynat/durdur önizleme butonları.
7. **🎨 5 Renk Teması:** Varsayılan, Koyu, Zümrüt, Gece Mavisi ve Kehribar.

---

## Linux Derleme ve Çalıştırma

### 1. Gerekli Paketlerin Kurulumu

**Ubuntu / Debian / Linux Mint (Qt 5 — önerilen):**
```bash
sudo apt update
sudo apt install build-essential cmake \
    qtbase5-dev qtmultimedia5-dev libqt5multimedia5-plugins \
    libqt5sql5-sqlite gstreamer1.0-plugins-base gstreamer1.0-plugins-good gstreamer1.0-plugins-ugly
```

*(Qt 6 ile derlemek isterseniz `qt6-base-dev qt6-multimedia-dev libqt6sql6-sqlite` paketlerini kurabilirsiniz. Ezan sırasında medya duraklatma için isteğe bağlı `sudo apt install playerctl` önerilir; kurulu değilse `dbus-send` / MPRIS2 kullanılır.)*

**Fedora:**
```bash
sudo dnf install gcc-c++ cmake qt5-qtbase-devel qt5-qtmultimedia-devel gstreamer1-plugins-good gstreamer1-plugins-ugly-free playerctl
```

**Arch Linux / Manjaro:**
```bash
sudo pacman -S base-devel cmake qt5-base qt5-multimedia gst-plugins-good gst-plugins-ugly playerctl
```

### 2. Derleme ve Çalıştırma (Linux)

```bash
cd desktop-cpp-qt
cmake -S . -B build -DCMAKE_BUILD_TYPE=Release
cmake --build build -j$(nproc)
./build/PyVakitci
```

### 3. `.deb` Paketi Oluşturma ve Kurma (Ubuntu / Debian / Mint)

Derleyip `/opt/pyvakitci` altına kurulan, menü girişli `.deb` paketi üretmek için:

```bash
cd desktop-cpp-qt
chmod +x build_deb.sh
./build_deb.sh
sudo apt install ./pyvakitci-cpp_1.8_$(dpkg --print-architecture).deb
```

Kurulumdan sonra uygulama menüsünden **PyVakitci** veya terminalden `pyvakitci` komutuyla başlatabilirsiniz. Kaldırmak için: `sudo apt remove pyvakitci`.

---

## macOS Derleme ve `.dmg` Paketi Oluşturma

Homebrew ile `cmake` ve `qt` kurduktan sonra `build_dmg.sh` betiği uygulamayı derler, `PyVakitci.app` paketini oluşturup `macdeployqt` ile Qt bağımlılıklarını gömer ve `.dmg` dosyası üretir:

```bash
brew install cmake qt
cd desktop-cpp-qt
./build_dmg.sh
```

Çıktı: `desktop-cpp-qt/pyvakitci-cpp_1.8_$(uname -m).dmg` — Açıp **PyVakitci.app** uygulamasını **Applications** klasörüne sürükleyerek kurabilirsiniz.

---

## Windows Derleme ve Çalıştırma

### Yöntem 1: Otomatik Tek Tıkla Derleme (`build.bat`)
`build.bat` dosyasını çift tıklayarak ya da terminalden çalıştırabilirsiniz:
```cmd
build.bat
```
*(Eğer Qt farklı bir dizinde kuruluysa yolu parametre olarak verebilirsiniz: `build.bat C:\Qt\5.15.2\msvc2019_64`)*

**Bu komut dosyası:**
1. Visual Studio MSVC derleyici ortamını otomatik yükler.
2. `build/` klasörünü açıp CMake ile Release modunda derler.
3. Çıktıyı `dist/` klasöründe toplar ve `windeployqt` ile minimal bağımlılıkları kopyalar.
4. Tek çalıştırılabilir taşınabilir **`dist/PyVakitci_TekDosya.exe`** dosyasını üretir.

### Yöntem 2: Qt Creator ile
1. Qt Creator'ı açın.
2. `desktop-cpp-qt/CMakeLists.txt` veya `desktop-cpp-qt/PyVakitci.pro` dosyasını açın.
3. Kurulu Qt Kitinizi seçin ve **Ctrl + R** ile çalıştırın.
