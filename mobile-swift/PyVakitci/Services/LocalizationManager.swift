import Foundation
import SwiftUI

public class LocalizationManager: ObservableObject {
    public static let shared = LocalizationManager()

    public static let supportedLanguages: [(code: String, name: String)] = [
        ("tr", "Türkçe"),
        ("en", "English"),
        ("de", "Deutsch"),
        ("zh", "中文"),
        ("ja", "日本語"),
        ("ru", "Русский"),
        ("hi", "हिन्दी"),
        ("it", "Italiano"),
        ("es", "Español"),
        ("fr", "Français"),
        ("bn", "বাংলা"),
        ("pt", "Português")
    ]

    private let keyLanguage = "pyvakitci_language"

    @Published public var currentLanguage: String {
        didSet {
            UserDefaults.standard.set(currentLanguage, forKey: keyLanguage)
        }
    }

    private init() {
        if let saved = UserDefaults.standard.string(forKey: "pyvakitci_language") {
            self.currentLanguage = saved
        } else {
            let sys = Locale.current.languageCode?.lowercased() ?? "tr"
            let valid = LocalizationManager.supportedLanguages.map { $0.code }
            self.currentLanguage = valid.contains(sys) ? sys : "tr"
        }
    }

    public func setLanguage(_ lang: String) {
        let valid = LocalizationManager.supportedLanguages.map { $0.code }
        let target = valid.contains(lang) ? lang : "tr"
        if self.currentLanguage != target {
            self.currentLanguage = target
        }
    }

    /// Lisans dosyası: Türkçe -> GPLv3_TR.html, diğer tüm diller -> GPLv3_EN.html
    public func getLicenseFileName() -> String {
        return currentLanguage == "tr" ? "GPLv3_TR.html" : "GPLv3_EN.html"
    }

    public func tr(_ key: String) -> String {
        if let row = translations[key] {
            return row[currentLanguage] ?? row["tr"] ?? key
        }
        return key
    }

    public func f(_ key: String, _ args: CVarArg...) -> String {
        let format = tr(key)
        return String(format: format, locale: currentLocale, arguments: args)
    }

    public var currentLocale: Locale {
        switch currentLanguage {
        case "tr": return Locale(identifier: "tr_TR")
        case "en": return Locale(identifier: "en_US")
        case "de": return Locale(identifier: "de_DE")
        case "zh": return Locale(identifier: "zh_CN")
        case "ja": return Locale(identifier: "ja_JP")
        case "ru": return Locale(identifier: "ru_RU")
        default: return Locale(identifier: "tr_TR")
        }
    }

    public func prayerFromTr(_ trName: String) -> String {
        let clean = trName.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        switch clean {
        case "imsak", "sabah": return tr("p_imsak")
        case "güneş", "gunes": return tr("p_gunes")
        case "öğle", "ogle": return tr("p_ogle")
        case "ikindi": return tr("p_ikindi")
        case "akşam", "aksam": return tr("p_aksam")
        case "yatsı", "yatsi": return tr("p_yatsi")
        case "dua": return tr("p_dua")
        case "sela", "cuma": return tr("p_sela")
        default: return trName
        }
    }

    public func weatherDescription(code: Int) -> String {
        switch code {
        case 0: return tr("wc_0")
        case 1: return tr("wc_1")
        case 2: return tr("wc_2")
        case 3: return tr("wc_3")
        case 45, 48: return tr("wc_fog")
        case 51, 53, 55: return tr("wc_drizzle")
        case 61, 63: return tr("wc_rain")
        case 65: return tr("wc_heavy_rain")
        case 71, 73, 75: return tr("wc_snow")
        case 80, 81, 82: return tr("wc_showers")
        case 95, 96, 99: return tr("wc_storm")
        default: return tr("wc_clear")
        }
    }

    private let translations: [String: [String: String]] = [
        // Tab Bar
        "nav_vakit": ["tr": "Vakit", "en": "Times", "de": "Zeiten", "zh": "时间", "ja": "時刻", "ru": "Время", "hi": "समय", "it": "Orari", "es": "Horarios", "fr": "Horaires", "bn": "ওয়াক্ত", "pt": "Horários"],
        "nav_hava": ["tr": "Hava", "en": "Weather", "de": "Wetter", "zh": "天气", "ja": "天気", "ru": "Погода", "hi": "मौसम", "it": "Meteo", "es": "Clima", "fr": "Météo", "bn": "আবহাওয়া", "pt": "Tempo"],
        "nav_kible": ["tr": "Kıble", "en": "Qibla", "de": "Qibla", "zh": "朝向", "ja": "キブラ", "ru": "Кибла", "hi": "क़िबला", "it": "Qibla", "es": "Alquibla", "fr": "Qibla", "bn": "কিবলা", "pt": "Qibla"],
        "nav_sesler": ["tr": "Sesler", "en": "Sounds", "de": "Töne", "zh": "声音", "ja": "サウンド", "ru": "Звуки", "hi": "ध्वनि", "it": "Suoni", "es": "Sonidos", "fr": "Sons", "bn": "শব্দ", "pt": "Sons"],
        "nav_ayarlar": ["tr": "Ayarlar", "en": "Settings", "de": "Einstellungen", "zh": "设置", "ja": "設定", "ru": "Настройки", "hi": "सेटिंग्स", "it": "Impostazioni", "es": "Ajustes", "fr": "Paramètres", "bn": "সেটিংস", "pt": "Configurações"],

        // Vakit İsimleri
        "p_imsak": ["tr": "İmsak", "en": "Fajr", "de": "Fadschr", "zh": "晨礼", "ja": "ファジュル", "ru": "Фаджр", "hi": "फ़ज्र", "it": "Fajr", "es": "Fajr", "fr": "Fajr", "bn": "ফজর", "pt": "Fajr"],
        "p_gunes": ["tr": "Güneş", "en": "Sunrise", "de": "Sonnenaufgang", "zh": "日出", "ja": "日の出", "ru": "Восход", "hi": "सूर्योदय", "it": "Alba", "es": "Amanecer", "fr": "Lever du soleil", "bn": "সূর্যোদয়", "pt": "Nascer do Sol"],
        "p_ogle": ["tr": "Öğle", "en": "Dhuhr", "de": "Dhuhr", "zh": "晌礼", "ja": "ズフル", "ru": "Зухр", "hi": "ज़ुहर", "it": "Dhuhr", "es": "Dhuhr", "fr": "Dhuhr", "bn": "যোহর", "pt": "Dhuhr"],
        "p_ikindi": ["tr": "İkindi", "en": "Asr", "de": "Asr", "zh": "晡礼", "ja": "アスル", "ru": "Аср", "hi": "असर", "it": "Asr", "es": "Asr", "fr": "Asr", "bn": "আসর", "pt": "Asr"],
        "p_aksam": ["tr": "Akşam", "en": "Maghrib", "de": "Maghrib", "zh": "昏礼", "ja": "マグリブ", "ru": "Магриб", "hi": "मग़रिब", "it": "Maghrib", "es": "Maghrib", "fr": "Maghrib", "bn": "মাগরিব", "pt": "Maghrib"],
        "p_yatsi": ["tr": "Yatsı", "en": "Isha", "de": "Ischa", "zh": "宵礼", "ja": "イシャー", "ru": "Иша", "hi": "इशा", "it": "Isha", "es": "Isha", "fr": "Isha", "bn": "ইশা", "pt": "Isha"],
        "p_dua": ["tr": "Ezan Duası", "en": "Adhan Supplication", "de": "Adhan-Bittgebet", "zh": "宣礼后祈祷", "ja": "アザーン後のドゥアー", "ru": "Дуа после азана", "hi": "अज़ान की दुआ", "it": "Supplica dopo l'Adhan", "es": "Súplica tras el Adhan", "fr": "Invocation après l'Adhan", "bn": "আজানের দোয়া", "pt": "Súplica após o Adhan"],
        "p_sela": ["tr": "Cuma Selası", "en": "Friday Sala", "de": "Freitags-Sala", "zh": "主麻赞礼", "ja": "金曜日のサラー", "ru": "Пятничная сала", "hi": "जुमा सला", "it": "Salat del Venerdì", "es": "Sala del Viernes", "fr": "Prière du Vendredi", "bn": "জুমার সালাত", "pt": "Sela de Sexta-feira"],

        // Kalan Süre
        "rem_imsak": ["tr": "İmsak'a Kalan", "en": "Until Fajr", "de": "Bis Fadschr", "zh": "距晨礼还有", "ja": "ファジュルまで", "ru": "До Фаджра", "hi": "फ़ज्र में %s शेष", "it": "%s al Fajr", "es": "%s para Fajr", "fr": "%s avant Fajr", "bn": "ফজরের বাকি %s", "pt": "%s para Fajr"],
        "rem_gunes": ["tr": "Güneş'e Kalan", "en": "Until Sunrise", "de": "Bis Sonnenaufgang", "zh": "距日出还有", "ja": "日の出まで", "ru": "До восхода", "hi": "सूर्योदय में %s शेष", "it": "%s all'Alba", "es": "%s para Amanecer", "fr": "%s avant Lever", "bn": "সূর্যোদয়ের বাকি %s", "pt": "%s para Nascer do Sol"],
        "rem_ogle": ["tr": "Öğle'ye Kalan", "en": "Until Dhuhr", "de": "Bis Dhuhr", "zh": "距晌礼还有", "ja": "ズフルまで", "ru": "До Зухра", "hi": "ज़ुहर में %s शेष", "it": "%s al Dhuhr", "es": "%s para Dhuhr", "fr": "%s avant Dhuhr", "bn": "যোহরের বাকি %s", "pt": "%s para Dhuhr"],
        "rem_ikindi": ["tr": "İkindi'ye Kalan", "en": "Until Asr", "de": "Bis Asr", "zh": "距晡礼还有", "ja": "アスルまで", "ru": "До Асра", "hi": "असर में %s शेष", "it": "%s all'Asr", "es": "%s para Asr", "fr": "%s avant Asr", "bn": "আসরের বাকি %s", "pt": "%s para Asr"],
        "rem_aksam": ["tr": "Akşam'a Kalan", "en": "Until Maghrib", "de": "Bis Maghrib", "zh": "距昏礼还有", "ja": "マグリブまで", "ru": "До Магриба", "hi": "मग़रिब में %s शेष", "it": "%s al Maghrib", "es": "%s para Maghrib", "fr": "%s avant Maghrib", "bn": "মাগরিবের বাকি %s", "pt": "%s para Maghrib"],
        "rem_yatsi": ["tr": "Yatsı'ya Kalan", "en": "Until Isha", "de": "Bis Ischa", "zh": "距宵礼还有", "ja": "イシャーまで", "ru": "До Иши", "hi": "इशा में %s शेष", "it": "%s all'Isha", "es": "%s para Isha", "fr": "%s avant Isha", "bn": "ইশার বাকি %s", "pt": "%s para Isha"],

        // Ana Ekran
        "h_time_of": ["tr": "%@ VAKTİ", "en": "%@ TIME", "de": "%@-ZEIT", "zh": "%@时间", "ja": "%@の時間", "ru": "ВРЕМЯ: %@", "hi": "%s के लिए नमाज़ का समय", "it": "Orari delle preghiere per %s", "es": "Horarios de oración para %s", "fr": "Horaires des prières pour %s", "bn": "%s এর জন্য নামাজের সময়সূচি", "pt": "Horários de oração para %s"],
        "h_source": ["tr": "Kaynak: diyanet.gov.tr", "en": "Source: diyanet.gov.tr", "de": "Quelle: diyanet.gov.tr", "zh": "来源：diyanet.gov.tr", "ja": "出典: diyanet.gov.tr", "ru": "Источник: diyanet.gov.tr", "hi": "स्रोत: diyanet.gov.tr", "it": "Fonte: diyanet.gov.tr", "es": "Fuente: diyanet.gov.tr", "fr": "Source : diyanet.gov.tr", "bn": "উৎস: diyanet.gov.tr", "pt": "Fonte: diyanet.gov.tr"],

        // Hava Durumu
        "w_feels": ["tr": "Hissedilen", "en": "Feels like", "de": "Gefühlt", "zh": "体感", "ja": "体感", "ru": "Ощущается", "hi": "महसूस: %s°", "it": "Percepita: %s°", "es": "Sensación: %s°", "fr": "Ressentie : %s°", "bn": "অনুভূত: %s°", "pt": "Sensação: %s°"],
        "w_humidity": ["tr": "Nem", "en": "Humidity", "de": "Luftfeuchte", "zh": "湿度", "ja": "湿度", "ru": "Влажность", "hi": "आर्द्रता: %s%%", "it": "Umidità: %s%%", "es": "Humedad: %s%%", "fr": "Humidité : %s%%", "bn": "আর্দ্রতা: %s%%", "pt": "Umidade: %s%%"],
        "w_wind": ["tr": "Rüzgar", "en": "Wind", "de": "Wind", "zh": "风速", "ja": "風速", "ru": "Ветер", "hi": "हवा: %s %s", "it": "Vento: %s %s", "es": "Viento: %s %s", "fr": "Vent : %s %s", "bn": "বাতাস: %s %s", "pt": "Vento: %s %s"],
        "w_wind_unit": ["tr": "km/s", "en": "km/h", "de": "km/h", "zh": "公里/时", "ja": "km/h", "ru": "км/ч", "hi": "km/h", "it": "km/h", "es": "km/h", "fr": "km/h", "bn": "কিমি/ঘণ্টা", "pt": "km/h"],
        "w_forecast": ["tr": "5 Günlük Hava Tahmini", "en": "5-Day Forecast", "de": "5-Tage-Vorhersage", "zh": "5天天气预报", "ja": "5日間の天気予報", "ru": "Прогноз на 5 дней", "hi": "दैनिक पूर्वानुमान", "it": "Previsioni Giornaliere", "es": "Pronóstico Diario", "fr": "Prévisions Quotidiennes", "bn": "দৈনিক পূর্বাভাস", "pt": "Previsão Diária"],
        "wc_0": ["tr": "Açık ve Güneşli", "en": "Clear and Sunny", "de": "Klar und sonnig", "zh": "晴朗", "ja": "快晴", "ru": "Ясно и солнечно", "hi": "साफ़ आसमान", "it": "Cielo sereno", "es": "Cielo despejado", "fr": "Ciel dégagé", "bn": "পরিষ্কার আকাশ", "pt": "Céu limpo"],
        "wc_1": ["tr": "Çoğunlukla Açık", "en": "Mostly Clear", "de": "Überwiegend klar", "zh": "大部晴朗", "ja": "おおむね晴れ", "ru": "Преимущественно ясно", "hi": "अधिकांशतः साफ़", "it": "Prevalentemente sereno", "es": "Mayormente despejado", "fr": "Généralement dégagé", "bn": "বেশিরভাগ পরিষ্কার", "pt": "Predominantemente limpo"],
        "wc_2": ["tr": "Parçalı Bulutlu", "en": "Partly Cloudy", "de": "Teilweise bewölkt", "zh": "局部多云", "ja": "晴れ時々曇り", "ru": "Переменная облачность", "hi": "आंशिक रूप से बादल", "it": "Parzialmente nuvoloso", "es": "Parcialmente nublado", "fr": "Partiellement nuageux", "bn": "আংশিক মেঘলা", "pt": "Parcialmente nublado"],
        "wc_3": ["tr": "Bulutlu", "en": "Cloudy", "de": "Bewölkt", "zh": "多云", "ja": "曇り", "ru": "Облачно", "hi": "घने बादल", "it": "Coperto", "es": "Nublado", "fr": "Couvert", "bn": "মেঘাচ্ছন্ন", "pt": "Nublado"],
        "wc_fog": ["tr": "Sisli", "en": "Foggy", "de": "Neblig", "zh": "有雾", "ja": "霧", "ru": "Туман", "hi": "कोहरा", "it": "Nebbia", "es": "Niebla", "fr": "Brouillard", "bn": "কুয়াশা", "pt": "Nevoeiro"],
        "wc_drizzle": ["tr": "Çiseleyen Yağmur", "en": "Drizzle", "de": "Nieselregen", "zh": "毛毛雨", "ja": "霧雨", "ru": "Морось", "hi": "बूंदाबांदी", "it": "Pioggerella", "es": "Llovizna", "fr": "Bruine", "bn": "ঝিরিঝিরি বৃষ্টি", "pt": "Garoa"],
        "wc_rain": ["tr": "Yağmurlu", "en": "Rainy", "de": "Regnerisch", "zh": "有雨", "ja": "雨", "ru": "Дождь", "hi": "बारिश", "it": "Pioggia", "es": "Lluvia", "fr": "Pluie", "bn": "বৃষ্টি", "pt": "Chuva"],
        "wc_heavy_rain": ["tr": "Kuvvetli Yağmur", "en": "Heavy Rain", "de": "Starkregen", "zh": "大雨", "ja": "大雨", "ru": "Сильный дождь", "hi": "भारी बारिश", "it": "Pioggia forte", "es": "Lluvia intensa", "fr": "Forte pluie", "bn": "ভারী বৃষ্টি", "pt": "Chuva forte"],
        "wc_snow": ["tr": "Kar Yağışlı", "en": "Snowy", "de": "Schneefall", "zh": "有雪", "ja": "雪", "ru": "Снег", "hi": "बर्फ़बारी", "it": "Neve", "es": "Nieve", "fr": "Neige", "bn": "তুষারপাত", "pt": "Neve"],
        "wc_showers": ["tr": "Sağanak Yağış", "en": "Showers", "de": "Regenschauer", "zh": "阵雨", "ja": "にわか雨", "ru": "Ливень", "hi": "बौछारें", "it": "Rovesci", "es": "Chubascos", "fr": "Averses", "bn": "বর্ষণ", "pt": "Pancadas de chuva"],
        "wc_storm": ["tr": "Gök Gürültülü Fırtına", "en": "Thunderstorm", "de": "Gewitter", "zh": "雷暴", "ja": "雷雨", "ru": "Гроза", "hi": "गरज के साथ तूफ़ान", "it": "Temporale", "es": "Tormenta", "fr": "Orage", "bn": "বজ্রঝড়", "pt": "Tempestade"],
        "wc_clear": ["tr": "Açık", "en": "Clear", "de": "Klar", "zh": "晴", "ja": "晴れ", "ru": "Ясно", "hi": "साफ़ आसमान", "it": "Cielo sereno", "es": "Cielo despejado", "fr": "Ciel dégagé", "bn": "পরিষ্কার আকাশ", "pt": "Céu limpo"],

        // Kıble
        "q_title": ["tr": "Kıble Pusulası", "en": "Qibla Compass", "de": "Qibla-Kompass", "zh": "基卜拉罗盘", "ja": "キブラコンパス", "ru": "Компас Киблы", "hi": "क़िबला कम्पास", "it": "Bussola Qibla", "es": "Brújula Alquibla", "fr": "Boussole Qibla", "bn": "কিবলা কম্পাস", "pt": "Bússola Qibla"],
        "q_coord": ["tr": "Koordinat: %.4f° K, %.4f° D", "en": "Coordinates: %.4f° N, %.4f° E", "de": "Koordinaten: %.4f° N, %.4f° O", "zh": "坐标：北纬 %.4f°，东经 %.4f°", "ja": "座標: 北緯 %.4f°, 東経 %.4f°", "ru": "Координаты: %.4f° с. ш., %.4f° в. д.", "hi": "स्थान: %s, %s", "it": "Posizione: %s, %s", "es": "Ubicación: %s, %s", "fr": "Position : %s, %s", "bn": "অবস্থান: %s, %s", "pt": "Localização: %s, %s"],
        "q_banner": ["tr": "✦ KIBLEYE YÖNELDİNİZ ✦", "en": "✦ YOU ARE FACING THE QIBLA ✦", "de": "✦ SIE SIND ZUR QIBLA AUSGERICHTET ✦", "zh": "✦ 您已面向基卜拉 ✦", "ja": "✦ キブラの方向を向いています ✦", "ru": "✦ ВЫ ОБРАЩЕНЫ К КИБЛЕ ✦", "hi": "क़िबला: %d° (%s)", "it": "Qibla: %d° (%s)", "es": "Alquibla: %d° (%s)", "fr": "Qibla : %d° (%s)", "bn": "কিবলা: %d° (%s)", "pt": "Qibla: %d° (%s)"],
        "q_on_dir": ["tr": "Kıble Yönündesiniz", "en": "You Are Facing the Qibla", "de": "Sie sind zur Qibla ausgerichtet", "zh": "您正面向基卜拉", "ja": "キブラの方向です", "ru": "Вы смотрите на Киблу", "hi": "क़िबला दिशा पर", "it": "In Direzione Qibla", "es": "En Dirección a la Alquibla", "fr": "Dans la direction de la Qibla", "bn": "কিবলার দিকে", "pt": "Na Direção da Qibla"],
        "q_angle": ["tr": "Kıble Açısı: %d°", "en": "Qibla Angle: %d°", "de": "Qibla-Winkel: %d°", "zh": "基卜拉角度：%d°", "ja": "キブラ角度: %d°", "ru": "Угол Киблы: %d°", "hi": "क़िबला कोण: %d°", "it": "Angolo Qibla: %d°", "es": "Ángulo de Alquibla: %d°", "fr": "Angle de la Qibla : %d°", "bn": "কিবলা কোণ: %d°", "pt": "Ângulo da Qibla: %d°"],
        "q_desc_aligned": ["tr": "Cihaz şu an tam Kâbe istikametindedir.", "en": "Your device is pointing exactly toward the Kaaba.", "de": "Ihr Gerät zeigt jetzt genau in Richtung Kaaba.", "zh": "设备现在正对克尔白方向。", "ja": "端末は現在カアバの方向を正確に向いています。", "ru": "Устройство направлено точно на Каабу.", "hi": "फ़ोन क़िबला की दिशा में संरेखित है!", "it": "Telefono allineato con la Qibla!", "es": "¡El teléfono está orientado hacia la Alquibla!", "fr": "Téléphone aligné avec la Qibla !", "bn": "ফোনটি কিবলার দিকে সারিবদ্ধ হয়েছে!", "pt": "Telefone alinhado com a Qibla!"],
        "q_desc_turn": ["tr": "Cihazı yatay tutup altın ibre tepeye gelene kadar dönünüz.", "en": "Hold your device flat and turn until the golden needle points up.", "de": "Halten Sie das Gerät waagerecht und drehen Sie es, bis die goldene Nadel nach oben zeigt.", "zh": "请将设备水平放置并转动，直到金色指针指向上方。", "ja": "端末を水平に持ち、金色の針が上を向くまで回してください。", "ru": "Держите устройство горизонтально и поворачивайте, пока золотая стрелка не укажет вверх.", "hi": "फ़ोन को हरी रेखा के साथ संरेखित होने तक घुमाएं", "it": "Ruota il telefono finché non si allinea con la linea verde", "es": "Gire su teléfono hasta alinearlo con la línea verde", "fr": "Tournez votre téléphone pour l'aligner avec la ligne verte", "bn": "সবুজ লাইনের সাথে না মেলা পর্যন্ত ফোনটি ঘোরান", "pt": "Gire o telefone até alinhar com a linha verde"],
        "q_heading": ["tr": "Pusula Açısı: %d°", "en": "Compass Heading: %d°", "de": "Kompasskurs: %d°", "zh": "罗盘方位：%d°", "ja": "コンパス方位: %d°", "ru": "Направление компаса: %d°", "hi": "कम्पास कोण: %d°", "it": "Angolo bussola: %d°", "es": "Rumbo de la brújula: %d°", "fr": "Cap de la boussole : %d°", "bn": "কম্পাস কোণ: %d°", "pt": "Rumo da bússola: %d°"],
        "q_accuracy": ["tr": "Doğruluk: ±%d°", "en": "Accuracy: ±%d°", "de": "Genauigkeit: ±%d°", "zh": "精度：±%d°", "ja": "精度: ±%d°", "ru": "Точность: ±%d°", "hi": "सटीकता: ±%d°", "it": "Precisione: ±%d°", "es": "Precisión: ±%d°", "fr": "Précision : ±%d°", "bn": "নির্ভুলতা: ±%d°", "pt": "Precisão: ±%d°"],
        "q_need_calibration": ["tr": "Pusula kalibrasyonu gerekli. Telefonunuzu 8 şeklinde hareket ettiriniz.", "en": "Compass calibration required. Move your phone in a figure 8.", "de": "Kompasskalibrierung erforderlich. Bewegen Sie das Telefon in einer 8.", "zh": "需要校准罗盘。请画8字移动手机。", "ja": "コンパスの調整が必要です。端末を8の字に動かしてください。", "ru": "Требуется калибровка компаса. Опишите телефоном восьмёрку.", "hi": "कम्पास कैलिब्रेशन आवश्यक है। फ़ोन को 8 के आकार में घुमाएं।", "it": "Calibrazione della bussola richiesta. Muovi il telefono disegnando un 8.", "es": "Se requiere calibración de brújula. Mueva su teléfono en forma de 8.", "fr": "Étalonnage de la boussole requis. Bougez votre téléphone en formant un 8.", "bn": "কম্পাস ক্যালিব্রেশন প্রয়োজন। ফোনটিকে ৮ আকারে ঘোরান।", "pt": "Calibração da bússola necessária. Mova o telefone em forma de 8."],
        "q_live_gps": ["tr": "Canlı GPS", "en": "Live GPS", "de": "Live-GPS", "zh": "实时GPS", "ja": "ライブGPS", "ru": "GPS онлайн", "hi": "लाइव जीपीएस", "it": "GPS in tempo reale", "es": "GPS en Vivo", "fr": "GPS en direct", "bn": "লাইভ জিপিএস", "pt": "GPS em Tempo Real"],
        "q_saved_loc": ["tr": "Kayıtlı Konum", "en": "Saved Location", "de": "Gespeicherter Ort", "zh": "已保存位置", "ja": "保存済みの位置", "ru": "Сохранённое место", "hi": "सहेजा गया स्थान", "it": "Posizione salvata", "es": "Ubicación Guardada", "fr": "Position enregistrée", "bn": "সংরক্ষিত অবস্থান", "pt": "Localização Salva"],
        "q_verify_gps": ["tr": "Konumumu GPS ile Doğrula", "en": "Verify My Location via GPS", "de": "Standort per GPS bestätigen", "zh": "通过GPS验证我的位置", "ja": "GPSで現在地を確認", "ru": "Уточнить местоположение по GPS", "hi": "जीपीएस निर्देशांक चयनित ज़िले से भिन्न हैं। क्या आप अपडेट करना चाहते हैं?", "it": "Le coordinate GPS differiscono dal distretto selezionato. Vuoi aggiornare?", "es": "Las coordenadas GPS difieren del distrito seleccionado. ¿Desea actualizar?", "fr": "Les coordonnées GPS diffèrent du district sélectionné. Mettre à jour ?", "bn": "জিপিএস স্থানাঙ্ক নির্বাচিত জেলা থেকে ভিন্ন। আপনি কি আপডেট করতে চান?", "pt": "As coordenadas GPS diferem do distrito selecionado. Deseja atualizar?"],

        // Bildirimler
        "n_warn_title": ["tr": "Vakit Yaklaşıyor", "en": "Prayer Time Approaching", "de": "Gebetszeit naht", "zh": "礼拜时间即将到来", "ja": "礼拝時刻が近づいています", "ru": "Приближается время намаза", "hi": "नमाज़ का समय निकट है", "it": "Orario di Preghiera Imminente", "es": "Hora de Oración Próxima", "fr": "Heure de Prière Approchante", "bn": "নামাজের ওয়াক্ত আসন্ন", "pt": "Hora de Oração se Aproximando"],
        "n_warn_text": ["tr": "%@ vaktine %d dakika kaldı.", "en": "%2$d minutes left until %1$@.", "de": "Noch %2$d Minuten bis %1$@.", "zh": "距%1$@还有 %2$d 分钟。", "ja": "%1$@まであと%2$d分です。", "ru": "До времени «%1$@» осталось %2$d мин.", "hi": "%s में %d मिनट शेष (%s)", "it": "%d min rimanenti a %s (%s)", "es": "Faltan %d min para %s (%s)", "fr": "Il reste %d min avant %s (%s)", "bn": "%s এর আর %d মিনিট বাকি (%s)", "pt": "Restam %d min para %s (%s)"],
        "n_prayer_title": ["tr": "%@ Vakti Girdi", "en": "It's %@ time", "de": "Es ist Zeit für %@", "zh": "%@时间到了", "ja": "%@の時間になりました", "ru": "Наступило время: %@", "hi": "नमाज़ का समय: %s", "it": "Orario di Preghiera: %s", "es": "Hora de Oración: %s", "fr": "Heure de Prière : %s", "bn": "নামাজের ওয়াক্ত: %s", "pt": "Hora de Oração: %s"],
        "n_prayer_text": ["tr": "%@ | Saat: %@", "en": "%@ | Time: %@", "de": "%@ | Uhrzeit: %@", "zh": "%@ | 时间：%@", "ja": "%@ | 時刻: %@", "ru": "%@ | Время: %@", "hi": "%s नमाज़ का समय शुरू हो गया है (%s)", "it": "È entrato l'orario della preghiera di %s (%s)", "es": "Ha comenzado el horario de la oración de %s (%s)", "fr": "L'heure de la prière de %s a commencé (%s)", "bn": "%s নামাজের ওয়াক্ত শুরু হয়েছে (%s)", "pt": "O horário da oração de %s começou (%s)"],

        // Ses Ayarları
        "a_title": ["tr": "Ezan ve Vakit Sesleri", "en": "Adhan & Prayer Sounds", "de": "Adhan- und Gebetstöne", "zh": "宣礼与礼拜声音", "ja": "アザーンと礼拝の音", "ru": "Азан и звуки намаза", "hi": "ध्वनि सेटिंग्स", "it": "Impostazioni Audio", "es": "Ajustes de Sonido", "fr": "Paramètres Audio", "bn": "শব্দ সেটিংস", "pt": "Configurações de Áudio"],
        "a_volume": ["tr": "Ses Seviyesi", "en": "Volume", "de": "Lautstärke", "zh": "音量", "ja": "音量", "ru": "Громкость", "hi": "ध्वनि स्तर", "it": "Volume Audio", "es": "Volumen de Sonido", "fr": "Volume Audio", "bn": "শব্দের মাত্রা", "pt": "Volume do Som"],
        "a_vibration": ["tr": "Vakitlerde Titreşim", "en": "Vibrate at Prayer Times", "de": "Vibration zu Gebetszeiten", "zh": "礼拜时振动", "ja": "礼拝時刻に振動", "ru": "Вибрация во время намаза", "hi": "कंपन", "it": "Vibrazione", "es": "Vibración", "fr": "Vibration", "bn": "কম্পন", "pt": "Vibração"],
        "a_ezan_duasi": ["tr": "Ezandan Sonra Ezan Duası Çal", "en": "Play Adhan Supplication After", "de": "Nach Adhan Bittgebet abspielen", "zh": "宣礼后播放祈祷词", "ja": "アザーン後にドゥアーを再生", "ru": "Читать дуа после азана", "hi": "अज़ान के बाद दुआ बजाएं", "it": "Riproduci Supplica dopo l'Adhan", "es": "Reproducir Súplica tras el Adhan", "fr": "Jouer l'Invocation après l'Adhan", "bn": "আজানের পর দোয়া বাজান", "pt": "Tocar Súplica após o Adhan"],
        "a_sound_mode": ["tr": "Ses Modu", "en": "Sound Mode", "de": "Tonmodus", "zh": "声音模式", "ja": "サウンドモード", "ru": "Режим звука", "hi": "ध्वनि मोड", "it": "Modalità Suono", "es": "Modo de Sonido", "fr": "Mode Sonore", "bn": "শব্দ মোড", "pt": "Modo de Som"],
        "mode_ezan": ["tr": "Ezan", "en": "Adhan", "de": "Adhan", "zh": "宣礼", "ja": "アザーン", "ru": "Азан", "hi": "अज़ान", "it": "Adhan", "es": "Adhan", "fr": "Adhan", "bn": "আজান", "pt": "Adhan"],
        "mode_bip": ["tr": "Bip Sesi", "en": "Beep", "de": "Signalton", "zh": "提示音", "ja": "ビープ音", "ru": "Сигнал", "hi": "बीप", "it": "Beep", "es": "Pitido", "fr": "Bip", "bn": "বীপ", "pt": "Bipe"],
        "mode_sessiz": ["tr": "Sessiz", "en": "Silent", "de": "Stumm", "zh": "静音", "ja": "消音", "ru": "Без звука", "hi": "मौन", "it": "Silenzioso", "es": "Silencioso", "fr": "Silencieux", "bn": "নীরব", "pt": "Silencioso"],
        "a_warn_title": ["tr": "Vakit Öncesi Uyarı Sesi", "en": "Pre-Prayer Warning Sound", "de": "Vorwarnton vor dem Gebet", "zh": "礼拜前提醒音", "ja": "礼拝前の警告音", "ru": "Предупреждающий звук", "hi": "समय से पूर्व चेतावनी", "it": "Avviso Anticipato", "es": "Aviso Previo", "fr": "Avertissement Préalable", "bn": "সময়পূর্ব সতর্কতা", "pt": "Aviso Prévio"],
        "a_warn_desc": ["tr": "Vakitten %d dk önce", "en": "%d min before prayer", "de": "%d Min. vor dem Gebet", "zh": "礼拜前 %d 分钟", "ja": "礼拝の %d 分前", "ru": "За %d мин до намаза", "hi": "समय से %d मिनट पहले ध्वनि बजाएं", "it": "Riproduci suono %d min prima", "es": "Reproducir sonido %d min antes", "fr": "Jouer le son %d min avant", "bn": "ওয়াক্তের %d মিনিট আগে শব্দ বাজান", "pt": "Tocar som %d min antes"],

        // Ayarlar
        "s_title": ["tr": "Bölgesel ve Genel Ayarlar", "en": "Regional & General Settings", "de": "Regionale und allgemeine Einstellungen", "zh": "地区与常规设置", "ja": "地域と一般設定", "ru": "Региональные и общие настройки", "hi": "सेटिंग्स", "it": "Impostazioni", "es": "Ajustes", "fr": "Paramètres", "bn": "সেটিংস", "pt": "Configurações"],
        "s_location": ["tr": "Konum Seçimi", "en": "Location", "de": "Standortauswahl", "zh": "位置选择", "ja": "位置の選択", "ru": "Выбор местоположения", "hi": "स्थान", "it": "Posizione", "es": "Ubicación", "fr": "Emplacement", "bn": "অবস্থান", "pt": "Localização"],
        "s_loading": ["tr": "Yükleniyor...", "en": "Loading...", "de": "Wird geladen...", "zh": "加载中...", "ja": "読み込み中...", "ru": "Загрузка...", "hi": "लोड हो रहा है...", "it": "Caricamento in corso...", "es": "Cargando...", "fr": "Chargement...", "bn": "লোড হচ্ছে...", "pt": "Carregando..."],
        "s_country": ["tr": "Ülke", "en": "Country", "de": "Land", "zh": "国家", "ja": "国", "ru": "Страна", "hi": "देश", "it": "Paese", "es": "País", "fr": "Pays", "bn": "দেশ", "pt": "País"],
        "s_city": ["tr": "Şehir", "en": "City", "de": "Stadt", "zh": "城市", "ja": "都市", "ru": "Город", "hi": "शहर", "it": "Città", "es": "Ciudad", "fr": "Ville", "bn": "শহর", "pt": "Cidade"],
        "s_district": ["tr": "İlçe", "en": "District", "de": "Bezirk", "zh": "区县", "ja": "地区", "ru": "Район", "hi": "ज़िला", "it": "Distretto", "es": "Distrito", "fr": "District", "bn": "জেলা", "pt": "Distrito"],
        "s_save_loc": ["tr": "Konumu Kaydet ve Vakitleri Güncelle", "en": "Save Location & Update Times", "de": "Standort speichern und Zeiten aktualisieren", "zh": "保存位置并更新时间", "ja": "位置を保存して時刻を更新", "ru": "Сохранить и обновить время", "hi": "स्थान सहेजें", "it": "Salva Posizione", "es": "Guardar Ubicación", "fr": "Enregistrer l'Emplacement", "bn": "অবস্থান সংরক্ষণ করুন", "pt": "Salvar Localização"],
        "s_saved": ["tr": "Konum başarıyla kaydedildi!", "en": "Location saved successfully!", "de": "Standort erfolgreich gespeichert!", "zh": "位置保存成功！", "ja": "位置を保存しました！", "ru": "Местоположение сохранено!", "hi": "सहेजा गया", "it": "Salvato", "es": "Guardado", "fr": "Enregistré", "bn": "সংরক্ষিত হয়েছে", "pt": "Salvo"],
        "s_ui_mode": ["tr": "Arayüz Modu", "en": "Interface Mode", "de": "Oberflächenmodus", "zh": "界面模式", "ja": "表示モード", "ru": "Режим интерфейса", "hi": "इंटरफ़ेस मोड", "it": "Modalità Interfaccia", "es": "Modo de Interfaz", "fr": "Mode d'Interface", "bn": "ইন্টারফেস মোড", "pt": "Modo de Interface"],
        "mode_saat": ["tr": "Kadranlı Vakit Saati (Varsayılan)", "en": "Dial Prayer Clock (Default)", "de": "Zifferblatt-Gebetsuhr (Standard)", "zh": "表盘礼拜时钟（默认）", "ja": "ダイヤル式礼拝時計（デフォルト）", "ru": "Циферблат намаза (по умолчанию)", "hi": "डायल प्रार्थना घड़ी (डिफ़ॉल्ट)", "it": "Orologio a Quadrante (Predefinito)", "es": "Reloj de Esfera (Predeterminado)", "fr": "Horloge à Cadran (Par défaut)", "bn": "ডায়াল ওয়াক্ত ঘড়ি (ডিফল্ট)", "pt": "Relógio com Mostrador (Padrão)"],
        "mode_gokyuzu": ["tr": "Dinamik Gökyüzü Modu", "en": "Dynamic Sky Mode", "de": "Dynamischer Himmelsmodus", "zh": "动态天空模式", "ja": "ダイナミックスカイモード", "ru": "Динамическое небо", "hi": "गतिशील आकाश मोड", "it": "Modalità Cielo Dinamico", "es": "Modo Cielo Dinámico", "fr": "Mode Ciel Dynamique", "bn": "গতিশীল আকাশ মোড", "pt": "Modo Céu Dinâmico"],
        "mode_kartlar": ["tr": "Modern Kartlar Modu", "en": "Modern Cards Mode", "de": "Moderner Kartenmodus", "zh": "现代卡片模式", "ja": "モダンカードモード", "ru": "Современные карточки", "hi": "कार्ड ग्रिड मोड", "it": "Modalità Griglia di Schede", "es": "Modo Cuadrícula de Tarjetas", "fr": "Mode Grille de Cartes", "bn": "কার্ড গ্রিড মোড", "pt": "Modo Grade de Cartões"],
        "s_theme": ["tr": "Renk Teması", "en": "Color Theme", "de": "Farbthema", "zh": "颜色主题", "ja": "カラーテーマ", "ru": "Цветовая тема", "hi": "थीम", "it": "Tema", "es": "Tema", "fr": "Thème", "bn": "থিম", "pt": "Tema"],
        "th_varsayilan": ["tr": "Açık Tema (Varsayılan)", "en": "Light Theme (Default)", "de": "Helles Thema (Standard)", "zh": "浅色主题（默认）", "ja": "ライトテーマ（デフォルト）", "ru": "Светлая тема (по умолчанию)", "hi": "डिफ़ॉल्ट (फ़िरोज़ी)", "it": "Predefinito (Turchese)", "es": "Predeterminado (Turquesa)", "fr": "Par défaut (Turquoise)", "bn": "ডিফল্ট (ফিরোজা)", "pt": "Padrão (Turquesa)"],
        "th_koyu": ["tr": "Modern Koyu Tema", "en": "Modern Dark Theme", "de": "Modernes dunkles Thema", "zh": "现代深色主题", "ja": "モダンダークテーマ", "ru": "Современная тёмная тема", "hi": "डार्क", "it": "Scuro", "es": "Oscuro", "fr": "Sombre", "bn": "অন্ধকার", "pt": "Escuro"],
        "th_gece_mavisi": ["tr": "Gece Mavisi", "en": "Midnight Blue", "de": "Mitternachtsblau", "zh": "午夜蓝", "ja": "ミッドナイトブルー", "ru": "Полночный синий", "hi": "मध्यरात्रि नीला", "it": "Blu Notte", "es": "Azul Noche", "fr": "Bleu Nuit", "bn": "মধ্যরাতের নীল", "pt": "Azul Noturno"],
        "th_zumrut": ["tr": "Zümrüt Yeşili", "en": "Emerald Green", "de": "Smaragdgrün", "zh": "翡翠绿", "ja": "エメラルドグリーン", "ru": "Изумрудный", "hi": "पन्ना", "it": "Smeraldo", "es": "Esmeralda", "fr": "Émeraude", "bn": "পান্না", "pt": "Esmeralda"],
        "th_kehribar": ["tr": "Sıcak Kehribar", "en": "Warm Amber", "de": "Warmes Bernstein", "zh": "暖琥珀色", "ja": "ウォームアンバー", "ru": "Тёплый янтарь", "hi": "एम्बर", "it": "Ambra", "es": "Ámbar", "fr": "Ambre", "bn": "অ্যাম্বার", "pt": "Âmbar"],
        "s_language": ["tr": "Dil / Language", "en": "Language", "de": "Sprache", "zh": "语言", "ja": "言語", "ru": "Язык", "hi": "भाषा", "it": "Lingua", "es": "Idioma", "fr": "Langue", "bn": "ভাষা", "pt": "Idioma"],
        "s_license": ["tr": "Lisans (GPL v3)", "en": "License (GPL v3)", "de": "Lizenz (GPL v3)", "zh": "许可证 (GPL v3)", "ja": "ライセンス (GPL v3)", "ru": "Лицензия (GPL v3)", "hi": "लाइसेंस (GPL v3)", "it": "Licenza (GPL v3)", "es": "Licencia (GPL v3)", "fr": "Licence (GPL v3)", "bn": "লাইসেন্স (GPL v3)", "pt": "Licença (GPL v3)"],
        "s_close": ["tr": "Kapat", "en": "Close", "de": "Schließen", "zh": "关闭", "ja": "閉じる", "ru": "Закрыть", "hi": "बंद करें", "it": "Chiudi", "es": "Cerrar", "fr": "Fermer", "bn": "বন্ধ করুন", "pt": "Fechar"],
        "s_footer": ["tr": "PyVakitci iOS v1.8 • Diyanet İşleri Başkanlığı", "en": "PyVakitci iOS v1.8 • Presidency of Religious Affairs (Diyanet)", "de": "PyVakitci iOS v1.8 • Diyanet", "zh": "PyVakitci iOS v1.8 • 土耳其宗教事务局 (Diyanet)", "ja": "PyVakitci iOS v1.8 • トルコ宗務庁 (Diyanet)", "ru": "PyVakitci iOS v1.8 • Diyanet", "hi": "PyVakitci मोबाइल v1.8 • धार्मिक मामलों की अध्यक्षता (Diyanet)", "it": "PyVakitci Mobile v1.8 • Presidenza degli Affari Religiosi (Diyanet)", "es": "PyVakitci Móvil v1.8 • Presidencia de Asuntos Religiosos (Diyanet)", "fr": "PyVakitci Mobile v1.8 • Présidence des Affaires Religieuses (Diyanet)", "bn": "PyVakitci মোবাইল v1.8 • ধর্ম বিষয়ক অধিদপ্তর (Diyanet)", "pt": "PyVakitci Móvel v1.8 • Presidência de Assuntos Religiosos (Diyanet)"]
    ]
}
