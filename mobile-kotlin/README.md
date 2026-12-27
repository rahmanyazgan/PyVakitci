# PyVakitci Android (Kotlin / Jetpack Compose — v1.8)

Diyanet İşleri Başkanlığı namaz vakitlerini, makam ezan seslerini, 24 saatlik döner kadranı, canlı hava durumunu, ana ekran widget'ını ve kıble pusulasını sunan modern Android uygulaması (`com.rahmanyazgan.pyvakitci`).

## Özellikler
- **3 Arayüz Modu & 5 Renk Teması:** Vakit Saati (24 saatlik canlı kadran), Cam Kartlar (dinamik gökyüzü & hilal) ve Modern Kartlar modları; Varsayılan, Koyu, Gece Mavisi, Zümrüt ve Kehribar temaları.
- **18 Dil Desteği:** Azərbaycan dili, Bahasa Indonesia, Deutsch, English, Español, Français, Italiano, Nederlands, Norsk, Português, Svenska, Türkçe, Русский, हिन्दी, বাংলা, 中文, 日本語, 한국어.
- **Kesintisiz Ezan, Tek Kanal Ses ve Medya Duraklatma:** Ezan başlamadan önce `AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE` ile Spotify ve diğer tüm medya uygulamalarını kısmak yerine duraklatır. Aynı anda yalnızca tek ses kaynağı oynatılır: vakit ezanı, dua veya erken uyarı girdiğinde harici önizleme anında durdurulup vakit sesi çalınır; otomatik vakit sesleri çalarken önizleme butonları doğal akışı kesemez. Ezan ön plan servisi (`EzanPlaybackService`) ile kesintisiz çalar; ezan süresince uygulama kapatılamaz ve yalnızca kalıcı bildirim üzerindeki **"Ezanı Durdur"** düğmesinden susturulabilir.
- **Ezan, Dua, Sela & Erken Uyarı:** Her vakit için ayrı ezan ayarı, ezan sonrası dua, vakit öncesi erken uyarı, özel ses dosyası seçimi ve cihazın sistem ses seviyesini dinamik olarak takip eden oynatma.
- **Ana Ekran Widget'ı & Kıble Pusulası:** Sonraki vakit geri sayım widget'ı ve sensör tabanlı kıble pusulası *(deneyseldir, e-Diyanet uygulamasını dikkate alınız)*.
- **Canlı Hava Durumu & Çevrimdışı Çalışma:** Open-Meteo üzerinden anlık durum/5 günlük tahmin ve aylık namaz vakitlerinin yerel SQLite veritabanında saklanması.

## Nasıl Derlenir ve Çalıştırılır?
- **Android Studio:** `mobile-kotlin/` klasörünü Android Studio ile açıp doğrudan emülatör veya gerçek cihazda çalıştırabilirsiniz.
- **Tek Tıkla Release APK (Windows):**
  ```powershell
  cd mobile-kotlin
  .\build_apk.bat
  ```
  Çıktı: `release/com.rahmanyazgan.pyvakitci.apk`
- **Gradle CLI:**
  ```powershell
  cd mobile-kotlin
  .\gradlew.bat assembleDebug
  ```
