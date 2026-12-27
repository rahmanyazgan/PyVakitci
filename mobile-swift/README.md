# PyVakitci iOS (Swift / SwiftUI — v1.8)

Diyanet İşleri Başkanlığı namaz vakitlerini, ezan seslerini, 24 saatlik döner kadranı, canlı hava durumunu ve kıble pusulasını sunan modern iOS uygulaması.

## Özellikler
- **3 Arayüz Modu & 5 Renk Teması:** Vakit Saati (24 saatlik canlı kadran), Cam Kartlar (dinamik gökyüzü & hilal) ve Modern Kartlar modları; Varsayılan, Koyu, Gece Mavisi, Zümrüt ve Kehribar temaları.
- **18 Dil Desteği:** Azərbaycan dili, Bahasa Indonesia, Deutsch, English, Español, Français, Italiano, Nederlands, Norsk, Português, Svenska, Türkçe, Русский, हिन्दी, বাংলা, 中文, 日本語, 한국어 (otomatik sistem dili algılama, yerelleştirilmiş Hicri/Miladi tarih ve hava durumu).
- **Kıble Pusulası:** `CoreLocation` manyetik pusula sensörleri ve Büyük Çember kerte hattı ile Kâbe yönü takibi *(deneyseldir, e-Diyanet uygulamasını dikkate alınız)*.
- **Canlı Hava Durumu:** Open-Meteo ile anlık durum ve 5 günlük tahmin.
- **Ezan, Dua, Sela & Uyarı Sesleri:** Dahili makam ezan sesleri (`AVFoundation`), erken uyarı ve `UserNotifications` bildirimleri. Aynı anda yalnızca tek ses oynatılır: vakit veya uyarı girdiğinde harici önizleme anında durdurularak vakit sesi çalınır; otomatik ezan/dua/uyarı akışı harici önizleme ile kesilemez.
- **Çevrimdışı Çalışma:** Çekilen aylık vakitlerin yerel önbelleklenmesi.

## Nasıl Çalıştırılır?
- **Xcode:** `PyVakitci.xcodeproj` dosyasını Xcode ile açıp doğrudan simülatörde veya gerçek cihazda çalıştırabilirsiniz.
- **Swift Package Manager:** `Package.swift` üzerinden SPM entegrasyonu desteklenmektedir.
