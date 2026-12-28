# PyVakitci (v1.8)

Diyanet İşleri Başkanlığı verilerine göre tüm dünya ülke, şehir ve ilçeleri için namaz vakitlerini gösteren, çoklu platform destekli açık kaynak (GPL v3) namaz vakti uygulamasıdır.

---

## Proje Yapısı

| Klasör | Platform / Teknoloji | Açıklama |
| :--- | :--- | :--- |
| [`desktop-python-qt/`](desktop-python-qt/) | **Windows, Linux & macOS** (Python 3 + PyQt5) | Ana masaüstü Python sürümü (tek çapraz platform kod tabanı) |
| [`desktop-cpp-qt/`](desktop-cpp-qt/) | **Windows, Linux & macOS** (C++17 / Qt 5–6) | Yerel derlenen çapraz platform C++ Qt masaüstü sürümü ([detay](desktop-cpp-qt/README.md)) |
| [`mobile-kotlin/`](mobile-kotlin/) | **Android** (Kotlin / Jetpack Compose) | Android mobil sürümü ([detay](mobile-kotlin/README.md)) |
| [`mobile-swift/`](mobile-swift/) | **iOS** (Swift / SwiftUI) | iOS mobil sürümü ([detay](mobile-swift/README.md)) |

---

## Özellikler

- **Diyanet Namaz Vakitleri:** Tüm ülke, şehir ve ilçeler için haftalık, aylık ve yıllık vakit tablolarını birleştirerek yerel SQLite veritabanında saklar; yıl sonu geçişlerinde mevcut yılın kalan ve geçmiş günlerini korur (sonrasında çevrimdışı çalışır).
- **4 Arayüz Modu:** **Vakit Saati** (24 saatlik canlı kadran), **Cam Kartlar** (dinamik gökyüzü ve hilal), **Modern Kartlar** ve **Klasik Görünüm**.
- **5 Renk Teması:** Varsayılan, Koyu, Zümrüt, Gece Mavisi ve Kehribar.
- **18 Dil Desteği:** Azərbaycan dili, Bahasa Indonesia, Deutsch, English, Español, Français, Italiano, Nederlands, Norsk, Português, Svenska, Türkçe, Русский, हिन्दी, বাংলা, 中文, 日本語, 한국어.
- **Canlı Hava Durumu:** Open-Meteo üzerinden seçili konum için anlık hava durumu, 5 günlük tahmin ve saatlik otomatik yenileme (Auto Sync) düğmesi.
- **Ezan, Dua, Sela ve Erken Uyarı:** Her vakit için ayrı ezan açma/kapama, ezan sonrası dua, Cuma selası dakika ayarı, vakit öncesi erken uyarı, özel ses dosyası seçimi, önizleme oynatma; masaüstünde uygulamaya özel ses seviyesi kontrolü, mobilde cihazın sistem ses seviyesini dinamik olarak takip etme.
- **Medya Duraklatma ve Tek Kanal Ezan Kontrolü:** Ezan veya sela okunurken sistemde çalan medyayı (Spotify, tarayıcı, VLC, Winamp vb.) sesini kısmak yerine otomatik duraklatır. Mobil sürümlerde (Android & iOS) aynı anda yalnızca tek ses oynatılır: vakit ezanı, dua veya erken uyarı girdiğinde harici önizleme anında durdurulup vakit sesi çalınır; otomatik vakit sesleri harici önizleme ile kesilemez. Android sürümünde ezan ön plan servisiyle kesintisiz çalar; ezan okunurken uygulama kapatılamaz ve yalnızca bildirimdeki **"Ezanı Durdur"** düğmesinden susturulabilir.
- **Mobil Özellikler (Android & iOS):** Ana ekran namaz vakti widget'ı ve sensör tabanlı kıble pusulası.
- **Otomatik Başlatma:** Sistem açılışında otomatik çalışır (Windows Başlangıç kısayolu / Linux `~/.config/autostart/pyvakitci.desktop`).
- **Sistem Tepsisi ve Hicri Takvim:** Görev çubuğu/sistem tepsisi simgesiyle arka planda gizli çalışma, Hicri tarih ve dini gün/gece hatırlatmaları.

---

## Ekran Görüntüleri

<p align="center">
  <img src="images/preview.gif" alt="PyVakitci Ekran Görüntüleri" width="520" />
</p>

<details>
<summary>Tüm Ekran Görüntülerini Göster (12 Görsel)</summary>

| | | |
| :---: | :---: | :---: |
| <img src="images/tema1.png" width="230" alt="Klasik Görünüm" /> | <img src="images/tema1a_hava.png" width="230" alt="Hava Durumu" /> | <img src="images/tema1b_diller.png" width="230" alt="Çoklu Dil Desteği" /> |
| <img src="images/tema1c_aylik_vakitler.png" width="230" alt="Aylık Vakitler" /> | <img src="images/tema2_modern_kartlar.png" width="230" alt="Modern Kartlar" /> | <img src="images/tema3_vakit_saati.png" width="230" alt="Vakit Saati" /> |
| <img src="images/tema4_cam_kartlar_zumrut.png" width="230" alt="Cam Kartlar (Zümrüt)" /> | <img src="images/tema4b_hava_durumu.png" width="230" alt="Cam Kartlar - Hava Durumu" /> | <img src="images/tema4c.png" width="230" alt="Ayarlar - Genel" /> |
| <img src="images/tema4d.png" width="230" alt="Ayarlar - Bölgesel" /> | <img src="images/tema4e.png" width="230" alt="Ayarlar - Ses Dosyaları" /> | <img src="images/tema4f.png" width="230" alt="Bağlantılar" /> |

</details>

---

## Kurulum ve Çalıştırma

### Linux (Ubuntu / Debian / Linux Mint)

#### Yöntem 1: `.deb` Paketi Oluşturup Kurma (Önerilen)

`build_deb.sh` betiği uygulamayı `/opt/pyvakitci` altına kuracak, uygulama menüsüne ikon ekleyecek ve tüm bağımlılıkları `apt` ile otomatik kuracak şekilde `.deb` paketi üretir:

```bash
cd desktop-python-qt
chmod +x build_deb.sh
./build_deb.sh
sudo apt install ./pyvakitci_1.8_all.deb
```

Kurulumdan sonra uygulama menüsünden **PyVakitci** olarak veya terminalden `pyvakitci` komutuyla çalıştırabilirsiniz. Kaldırmak için: `sudo apt remove pyvakitci`.

#### Yöntem 2: Kaynak Koddan Doğrudan Çalıştırma

Arayüz, internet bağlantısı ve `.mp3` ezan/sela seslerinin çalınabilmesi için aşağıdaki sistem paketlerini kurun:

```bash
sudo apt update
sudo apt install python3 python3-pyqt5 python3-pyqt5.qtmultimedia \
    gstreamer1.0-plugins-base gstreamer1.0-plugins-good gstreamer1.0-plugins-ugly \
    python3-requests python3-bs4
```

**Paketlerin görevleri:**
- `python3-pyqt5`, `python3-pyqt5.qtmultimedia`: Grafik arayüz (PyQt5) ve ses oynatıcı (`QMediaPlayer`).
- `gstreamer1.0-plugins-base`, `gstreamer1.0-plugins-good`, `gstreamer1.0-plugins-ugly`: `.mp3` ses dosyalarının (ezan, sela, dua, besmele, uyarı) çalınabilmesi için GStreamer ses kodekleri.
- `python3-requests`, `python3-bs4`: Diyanet namaz vakitleri ve şehir/ilçe verilerini çekmek için HTTP/HTML kütüphaneleri.

**İsteğe bağlı (Önerilen) paketler:**
- **Medya duraklatma için (`playerctl`):** Ezan okunurken Spotify, VLC, Chrome/Firefox vb. oynatıcıları duraklatmak için:
  ```bash
  sudo apt install playerctl
  ```
  *(Kurulu değilse uygulama sistemde hazır bulunan `dbus-send` üzerinden MPRIS2 ile otomatik duraklatmayı dener.)*
- **Sistem tepsisi ikonu (GNOME):** Ubuntu'da varsayılan olarak gelir; sistem tepsisi görünmüyorsa `gnome-shell-extension-appindicator` paketinin kurulu ve etkin olduğundan emin olun.

#### Diğer Linux Dağıtımları

- **Fedora:**
  ```bash
  sudo dnf install python3-qt5 qt5-qtmultimedia gstreamer1-plugins-good gstreamer1-plugins-ugly-free python3-requests python3-beautifulsoup4 playerctl
  ```
- **Arch Linux / Manjaro:**
  ```bash
  sudo pacman -S python-pyqt5 qt5-multimedia gst-plugins-good gst-plugins-ugly python-requests python-beautifulsoup4 playerctl
  ```
- **`pip` / Sanal Ortam (`venv`) kullanıyorsanız:**
  ```bash
  pip install PyQt5 requests beautifulsoup4
  ```
  *(MP3 oynatma için yukarıdaki `gstreamer1.0-plugins-*` sistem kodekleri yine de gereklidir.)*

##### Çalıştırma (Linux)

```bash
cd desktop-python-qt
python3 Program.pyw
```

İsterseniz çalıştırma izni vererek doğrudan da başlatabilirsiniz:

```bash
chmod +x desktop-python-qt/Program.pyw
./desktop-python-qt/Program.pyw
```

---

### macOS

#### `.dmg` Paketi Oluşturma (`build_dmg.sh`)

- **Python (PyQt5) sürümü:**
  ```bash
  pip3 install PyQt5 requests beautifulsoup4 pyinstaller
  cd desktop-python-qt
  ./build_dmg.sh
  ```
  Çıktı: `desktop-python-qt/pyvakitci_1.8_<arch>.dmg`

- **C++ (Qt) sürümü:**
  ```bash
  brew install cmake qt
  cd desktop-cpp-qt
  ./build_dmg.sh
  ```
  Çıktı: `desktop-cpp-qt/pyvakitci-cpp_1.8_<arch>.dmg`

Oluşan `.dmg` dosyasını açıp **PyVakitci.app** uygulamasını **Applications** klasörüne sürükleyerek kurabilirsiniz.

---

### Windows

#### 1. Gerekli Paketlerin Kurulumu

Python 3 kurulu sistemde:

```powershell
pip install PyQt5 requests beautifulsoup4
```

#### 2. Çalıştırma (Windows)

- `desktop-python-qt/Program.pyw` dosyasına çift tıklayarak penceresiz (`pythonw.exe`) başlatabilirsiniz.
- Alternatif olarak terminalden:
  ```powershell
  cd desktop-python-qt
  python Program.pyw
  ```

#### 3. Kurulum Paketi Oluşturma (Inno Setup)

Windows kurulum sihirbazı (`pyvakitci-1.8-kurulum.exe`) oluşturmak için:

1. Sisteminize **Inno Setup**'ı indirip kurun ([jrsoftware.org](https://jrsoftware.org/isinfo.php)).
2. Önce derlenmiş uygulama dosyalarını hazırlayın (`desktop-cpp-qt/build.bat` ile C++ sürümünü veya `setup/build_exe_pyinstaller.py` / `setup/build_exe_cxfreeze.py` ile Python `.exe` çıktısını).
3. [`setup/pyvakitci.iss`](setup/pyvakitci.iss) dosyasını **Inno Setup Compiler** ile açın; gerekirse `OutputDir`, `LicenseFile` ve `[Files]` altındaki dizin yollarını kendi bilgisayarınıza göre güncelleyin.
4. **Build → Compile** (`Ctrl+F9`) ile derleyerek kurulum paketini oluşturun.

---

### Android (Kotlin / Jetpack Compose)

- **Tek Tıkla Release APK (`build_apk.bat`):**
  ```powershell
  cd mobile-kotlin
  .\build_apk.bat
  ```
  Çıktı: `release/com.rahmanyazgan.pyvakitci.apk`
- **Gradle / Android Studio:** `mobile-kotlin/` klasörünü Android Studio ile açabilir veya terminalden `./gradlew assembleDebug` / `./gradlew assembleRelease` ile derleyebilirsiniz. Detaylar için [`mobile-kotlin/README.md`](mobile-kotlin/README.md) dosyasına bakın.

---

## Notlar

- Aylık namaz vakitlerinin ilk kez indirilmesi ve güncellenmesi için internet bağlantısı gereklidir; indirilen veriler `~/.PyVakitci-1.8/pyvakitci.db` altında saklanır.
- Windows'ta C++ sürümünü çalıştırırken eksik DLL (`VCRUNTIME140.dll` vb.) hatası alırsanız gerekirse **Microsoft Visual C++ Redistributable 2015–2022 (x64)** paketini ([`release/vc_redist.x64.exe`](release/vc_redist.x64.exe)) kurun.
- Saatler ileri veya geri alındığında programdaki namaz vakitlerini takvimle karşılaştırınız.
- Mobil sürümlerdeki kıble pusulası deneyseldir, e-Diyanet uygulamasını dikkate alınız.

## Lisans

Bu proje [GNU General Public License v3.0 (GPL v3)](LICENSE) ile lisanslanmıştır.
