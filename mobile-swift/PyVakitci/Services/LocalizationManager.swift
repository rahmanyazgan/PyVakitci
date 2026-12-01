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
        ("pt", "Português"),
        ("nb", "Norsk"),
        ("sv", "Svenska"),
        ("nl", "Nederlands"),
        ("az", "Azərbaycan dili"),
        ("id", "Bahasa Indonesia"),
        ("ko", "한국어")
    ]

    private let keyLanguage = "pyvakitci_language"

    @Published public var currentLanguage: String {
        didSet {
            UserDefaults.standard.set(currentLanguage, forKey: keyLanguage)
        }
    }

    public static func resolveLanguageCode(_ code: String) -> String {
        let lower = code.lowercased()
        switch lower {
        case "no", "nn": return "nb"
        case "in": return "id"
        default: return lower
        }
    }

    private init() {
        let valid = LocalizationManager.supportedLanguages.map { $0.code }
        if let saved = UserDefaults.standard.string(forKey: "pyvakitci_language") {
            let resolved = LocalizationManager.resolveLanguageCode(saved)
            self.currentLanguage = valid.contains(resolved) ? resolved : "tr"
        } else {
            let sys = LocalizationManager.resolveLanguageCode(Locale.current.languageCode ?? "tr")
            self.currentLanguage = valid.contains(sys) ? sys : "tr"
        }
    }

    public func setLanguage(_ lang: String) {
        let resolved = LocalizationManager.resolveLanguageCode(lang)
        let valid = LocalizationManager.supportedLanguages.map { $0.code }
        let target = valid.contains(resolved) ? resolved : "tr"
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
        case "hi": return Locale(identifier: "hi_IN")
        case "it": return Locale(identifier: "it_IT")
        case "es": return Locale(identifier: "es_ES")
        case "fr": return Locale(identifier: "fr_FR")
        case "bn": return Locale(identifier: "bn_BD")
        case "pt": return Locale(identifier: "pt_BR")
        case "nb": return Locale(identifier: "nb_NO")
        case "sv": return Locale(identifier: "sv_SE")
        case "nl": return Locale(identifier: "nl_NL")
        case "az": return Locale(identifier: "az_AZ")
        case "id": return Locale(identifier: "id_ID")
        case "ko": return Locale(identifier: "ko_KR")
        default: return Locale(identifier: "tr_TR")
        }
    }

    public func localizedDayName(for dateStr: String, fallback: String) -> String {
        let df = DateFormatter()
        df.dateFormat = "yyyy-MM-dd"
        guard let date = df.date(from: dateStr) else { return fallback }
        let dayFmt = DateFormatter()
        dayFmt.locale = currentLocale
        dayFmt.dateFormat = "EEEE"
        return dayFmt.string(from: date).capitalized(with: currentLocale)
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
        "nav_vakit": ["tr": "Vakit", "en": "Times", "de": "Zeiten", "zh": "时间", "ja": "時刻", "ru": "Время", "hi": "समय", "it": "Orari", "es": "Horarios", "fr": "Horaires", "bn": "ওয়াক্ত", "pt": "Horários", "nb": "Tider", "sv": "Tider", "nl": "Tijden", "az": "Vaxt", "id": "Waktu", "ko": "시간"],
        "nav_hava": ["tr": "Hava", "en": "Weather", "de": "Wetter", "zh": "天气", "ja": "天気", "ru": "Погода", "hi": "मौसम", "it": "Meteo", "es": "Clima", "fr": "Météo", "bn": "আবহাওয়া", "pt": "Tempo", "nb": "Vær", "sv": "Väder", "nl": "Weer", "az": "Hava", "id": "Cuaca", "ko": "날씨"],
        "nav_kible": ["tr": "Kıble", "en": "Qibla", "de": "Qibla", "zh": "朝向", "ja": "キブラ", "ru": "Кибла", "hi": "क़िबला", "it": "Qibla", "es": "Alquibla", "fr": "Qibla", "bn": "কিবলা", "pt": "Qibla", "nb": "Qibla", "sv": "Qibla", "nl": "Qibla", "az": "Qiblə", "id": "Kiblat", "ko": "키블라"],
        "nav_sesler": ["tr": "Sesler", "en": "Sounds", "de": "Töne", "zh": "声音", "ja": "サウンド", "ru": "Звуки", "hi": "ध्वनि", "it": "Suoni", "es": "Sonidos", "fr": "Sons", "bn": "শব্দ", "pt": "Sons", "nb": "Lyder", "sv": "Ljud", "nl": "Geluiden", "az": "Səslər", "id": "Suara", "ko": "소리"],
        "nav_ayarlar": ["tr": "Ayarlar", "en": "Settings", "de": "Einstellungen", "zh": "设置", "ja": "設定", "ru": "Настройки", "hi": "सेटिंग्स", "it": "Impostazioni", "es": "Ajustes", "fr": "Paramètres", "bn": "সেটিংস", "pt": "Configurações", "nb": "Innstillinger", "sv": "Inställningar", "nl": "Instellingen", "az": "Ayarlar", "id": "Pengaturan", "ko": "설정"],

        // Vakit İsimleri
        "p_imsak": ["tr": "İmsak", "en": "Fajr", "de": "Fadschr", "zh": "晨礼", "ja": "ファジュル", "ru": "Фаджр", "hi": "फ़ज्र", "it": "Fajr", "es": "Fajr", "fr": "Fajr", "bn": "ফজর", "pt": "Fajr", "nb": "Fajr", "sv": "Fajr", "nl": "Fajr", "az": "İmsak", "id": "Subuh", "ko": "파즈르"],
        "p_gunes": ["tr": "Güneş", "en": "Sunrise", "de": "Sonnenaufgang", "zh": "日出", "ja": "日の出", "ru": "Восход", "hi": "सूर्योदय", "it": "Alba", "es": "Amanecer", "fr": "Lever du soleil", "bn": "সূর্যোদয়", "pt": "Nascer do Sol", "nb": "Soloppgang", "sv": "Soluppgång", "nl": "Zonsopgang", "az": "Günəş", "id": "Terbit", "ko": "일출"],
        "p_ogle": ["tr": "Öğle", "en": "Dhuhr", "de": "Dhuhr", "zh": "晌礼", "ja": "ズフル", "ru": "Зухр", "hi": "ज़ुहर", "it": "Dhuhr", "es": "Dhuhr", "fr": "Dhuhr", "bn": "যোহর", "pt": "Dhuhr", "nb": "Dhuhr", "sv": "Dhuhr", "nl": "Dhuhr", "az": "Zöhr", "id": "Zuhur", "ko": "주흐르"],
        "p_ikindi": ["tr": "İkindi", "en": "Asr", "de": "Asr", "zh": "晡礼", "ja": "アスル", "ru": "Аср", "hi": "असर", "it": "Asr", "es": "Asr", "fr": "Asr", "bn": "আসর", "pt": "Asr", "nb": "Asr", "sv": "Asr", "nl": "Asr", "az": "Əsr", "id": "Asar", "ko": "아스르"],
        "p_aksam": ["tr": "Akşam", "en": "Maghrib", "de": "Maghrib", "zh": "昏礼", "ja": "マグリブ", "ru": "Магриб", "hi": "मग़रिब", "it": "Maghrib", "es": "Maghrib", "fr": "Maghrib", "bn": "মাগরিব", "pt": "Maghrib", "nb": "Maghrib", "sv": "Maghrib", "nl": "Maghrib", "az": "Məğrib", "id": "Magrib", "ko": "마그립"],
        "p_yatsi": ["tr": "Yatsı", "en": "Isha", "de": "Ischa", "zh": "宵礼", "ja": "イシャー", "ru": "Иша", "hi": "इशा", "it": "Isha", "es": "Isha", "fr": "Isha", "bn": "ইশা", "pt": "Isha", "nb": "Isha", "sv": "Isha", "nl": "Isha", "az": "İşa", "id": "Isya", "ko": "이샤"],
        "p_dua": ["tr": "Ezan Duası", "en": "Adhan Supplication", "de": "Adhan-Bittgebet", "zh": "宣礼后祈祷", "ja": "アザーン後のドゥアー", "ru": "Дуа после азана", "hi": "अज़ान की दुआ", "it": "Supplica dopo l'Adhan", "es": "Súplica tras el Adhan", "fr": "Invocation après l'Adhan", "bn": "আজানের দোয়া", "pt": "Súplica após o Adhan", "nb": "Bønn etter adhan", "sv": "Bön efter adhan", "nl": "Smeekbede na adhan", "az": "Azan duası", "id": "Doa Setelah Azan", "ko": "아잔 후 두아"],
        "p_sela": ["tr": "Cuma Selası", "en": "Friday Sala", "de": "Freitags-Sala", "zh": "主麻赞礼", "ja": "金曜日のサラー", "ru": "Пятничная сала", "hi": "जुमा सला", "it": "Salat del Venerdì", "es": "Sala del Viernes", "fr": "Prière du Vendredi", "bn": "জুমার সালাত", "pt": "Sela de Sexta-feira", "nb": "Fredagssala", "sv": "Fredagssala", "nl": "Vrijdagssala", "az": "Cümə səlası", "id": "Sela Jumat", "ko": "금요 살라"],

        // Kalan Süre
        "rem_time": ["tr": "Kalan Süre", "en": "Remaining Time", "de": "Verbleibende Zeit", "zh": "剩余时间", "ja": "残り時間", "ru": "Оставшееся время", "hi": "शेष समय", "it": "Tempo Rimanente", "es": "Tiempo Restante", "fr": "Temps Restant", "bn": "বাকি সময়", "pt": "Tempo Restante", "nb": "Gjenstående tid", "sv": "Återstående tid", "nl": "Resterende tijd", "az": "Qalan vaxt", "id": "Sisa Waktu", "ko": "남은 시간"],
        "rem_imsak": ["tr": "İmsak'a Kalan", "en": "Until Fajr", "de": "Bis Fadschr", "zh": "距晨礼还有", "ja": "ファジュルまで", "ru": "До Фаджра", "hi": "फ़ज्र तक शेष", "it": "Al Fajr", "es": "Para Fajr", "fr": "Avant Fajr", "bn": "ফজর পর্যন্ত বাকি", "pt": "Para Fajr", "nb": "Til Fajr", "sv": "Till Fajr", "nl": "Tot Fajr", "az": "İmsaka qalan", "id": "Menuju Subuh", "ko": "파즈르까지"],
        "rem_gunes": ["tr": "Güneş'e Kalan", "en": "Until Sunrise", "de": "Bis Sonnenaufgang", "zh": "距日出还有", "ja": "日の出まで", "ru": "До восхода", "hi": "सूर्योदय तक शेष", "it": "All'Alba", "es": "Para Amanecer", "fr": "Avant Lever", "bn": "সূর্যোদয় পর্যন্ত বাকি", "pt": "Para Nascer do Sol", "nb": "Til Soloppgang", "sv": "Till Soluppgång", "nl": "Tot Zonsopgang", "az": "Günəşə qalan", "id": "Menuju Terbit", "ko": "일출까지"],
        "rem_ogle": ["tr": "Öğle'ye Kalan", "en": "Until Dhuhr", "de": "Bis Dhuhr", "zh": "距晌礼还有", "ja": "ズフルまで", "ru": "До Зухра", "hi": "ज़ुहर तक शेष", "it": "Al Dhuhr", "es": "Para Dhuhr", "fr": "Avant Dhuhr", "bn": "যোহর পর্যন্ত বাকি", "pt": "Para Dhuhr", "nb": "Til Dhuhr", "sv": "Till Dhuhr", "nl": "Tot Dhuhr", "az": "Zöhrə qalan", "id": "Menuju Zuhur", "ko": "주흐르까지"],
        "rem_ikindi": ["tr": "İkindi'ye Kalan", "en": "Until Asr", "de": "Bis Asr", "zh": "距晡礼还有", "ja": "アスルまで", "ru": "До Асра", "hi": "असर तक शेष", "it": "All'Asr", "es": "Para Asr", "fr": "Avant Asr", "bn": "আসর পর্যন্ত বাকি", "pt": "Para Asr", "nb": "Til Asr", "sv": "Till Asr", "nl": "Tot Asr", "az": "Əsrə qalan", "id": "Menuju Asar", "ko": "아스르까지"],
        "rem_aksam": ["tr": "Akşam'a Kalan", "en": "Until Maghrib", "de": "Bis Maghrib", "zh": "距昏礼还有", "ja": "マグリブまで", "ru": "До Магриба", "hi": "मग़रिब तक शेष", "it": "Al Maghrib", "es": "Para Maghrib", "fr": "Avant Maghrib", "bn": "মাগরিব পর্যন্ত বাকি", "pt": "Para Maghrib", "nb": "Til Maghrib", "sv": "Till Maghrib", "nl": "Tot Maghrib", "az": "Məğribə qalan", "id": "Menuju Magrib", "ko": "마그립까지"],
        "rem_yatsi": ["tr": "Yatsı'ya Kalan", "en": "Until Isha", "de": "Bis Ischa", "zh": "距宵礼还有", "ja": "イシャーまで", "ru": "До Иши", "hi": "इशा तक शेष", "it": "All'Isha", "es": "Para Isha", "fr": "Avant Isha", "bn": "ইশা পর্যন্ত বাকি", "pt": "Para Isha", "nb": "Til Isha", "sv": "Till Isha", "nl": "Tot Isha", "az": "İşaya qalan", "id": "Menuju Isya", "ko": "이샤까지"],

        // Ana Ekran
        "h_time_of": ["tr": "%@ VAKTİ", "en": "%@ TIME", "de": "%@-ZEIT", "zh": "%@时间", "ja": "%@の時間", "ru": "ВРЕМЯ: %@", "hi": "%@ का समय", "it": "ORA DI %@", "es": "HORA DE %@", "fr": "HEURE DE %@", "bn": "%@ এর সময়", "pt": "HORA DE %@", "nb": "%@-TID", "sv": "%@-TID", "nl": "%@-TIJD", "az": "%@ VAXTI", "id": "WAKTU %@", "ko": "%@ 시간"],
        "h_source": ["tr": "Kaynak: diyanet.gov.tr", "en": "Source: diyanet.gov.tr", "de": "Quelle: diyanet.gov.tr", "zh": "来源：diyanet.gov.tr", "ja": "出典: diyanet.gov.tr", "ru": "Источник: diyanet.gov.tr", "hi": "स्रोत: diyanet.gov.tr", "it": "Fonte: diyanet.gov.tr", "es": "Fuente: diyanet.gov.tr", "fr": "Source : diyanet.gov.tr", "bn": "উৎস: diyanet.gov.tr", "pt": "Fonte: diyanet.gov.tr", "nb": "Kilde: diyanet.gov.tr", "sv": "Källa: diyanet.gov.tr", "nl": "Bron: diyanet.gov.tr", "az": "Mənbə: diyanet.gov.tr", "id": "Sumber: diyanet.gov.tr", "ko": "출처: diyanet.gov.tr"],

        // Hava Durumu
        "w_feels": ["tr": "Hissedilen", "en": "Feels like", "de": "Gefühlt", "zh": "体感", "ja": "体感", "ru": "Ощущается", "hi": "महसूस", "it": "Percepita", "es": "Sensación", "fr": "Ressenti", "bn": "অনুভূত", "pt": "Sensação", "nb": "Føles som", "sv": "Känns som", "nl": "Gevoelstemp.", "az": "Hiss edilən", "id": "Terasa", "ko": "체감"],
        "w_humidity": ["tr": "Nem", "en": "Humidity", "de": "Luftfeuchte", "zh": "湿度", "ja": "湿度", "ru": "Влажность", "hi": "आर्द्रता", "it": "Umidità", "es": "Humedad", "fr": "Humidité", "bn": "আর্দ্রতা", "pt": "Umidade", "nb": "Luftfuktighet", "sv": "Luftfuktighet", "nl": "Luchtvochtigheid", "az": "Rütubət", "id": "Kelembapan", "ko": "습도"],
        "w_wind": ["tr": "Rüzgar", "en": "Wind", "de": "Wind", "zh": "风速", "ja": "風速", "ru": "Ветер", "hi": "हवा", "it": "Vento", "es": "Viento", "fr": "Vent", "bn": "বাতাস", "pt": "Vento", "nb": "Vind", "sv": "Vind", "nl": "Wind", "az": "Külək", "id": "Angin", "ko": "바람"],
        "w_wind_unit": ["tr": "km/s", "en": "km/h", "de": "km/h", "zh": "公里/时", "ja": "km/h", "ru": "км/ч", "hi": "km/h", "it": "km/h", "es": "km/h", "fr": "km/h", "bn": "কিমি/ঘণ্টা", "pt": "km/h", "nb": "km/t", "sv": "km/h", "nl": "km/u", "az": "km/s", "id": "km/j", "ko": "km/h"],
        "w_forecast": ["tr": "5 Günlük Hava Tahmini", "en": "5-Day Forecast", "de": "5-Tage-Vorhersage", "zh": "5天天气预报", "ja": "5日間の天気予報", "ru": "Прогноз на 5 дней", "hi": "दैनिक पूर्वानुमान", "it": "Previsioni Giornaliere", "es": "Pronóstico Diario", "fr": "Prévisions Quotidiennes", "bn": "দৈনিক পূর্বাভাস", "pt": "Previsão Diária", "nb": "5-dagersvarsel", "sv": "5-dagarsprognos", "nl": "5-daagse verwachting", "az": "5 günlük hava proqnozu", "id": "Prakiraan 5 Hari", "ko": "5일간 일기예보"],
        "wc_0": ["tr": "Açık ve Güneşli", "en": "Clear and Sunny", "de": "Klar und sonnig", "zh": "晴朗", "ja": "快晴", "ru": "Ясно и солнечно", "hi": "साफ़ आसमान", "it": "Cielo sereno", "es": "Cielo despejado", "fr": "Ciel dégagé", "bn": "পরিষ্কার আকাশ", "pt": "Céu limpo", "nb": "Klart og solrikt", "sv": "Klart och soligt", "nl": "Helder en zonnig", "az": "Açıq və günəşli", "id": "Cerah", "ko": "맑고 화창함"],
        "wc_1": ["tr": "Çoğunlukla Açık", "en": "Mostly Clear", "de": "Überwiegend klar", "zh": "大部晴朗", "ja": "おおむね晴れ", "ru": "Преимущественно ясно", "hi": "अधिकांशतः साफ़", "it": "Prevalentemente sereno", "es": "Mayormente despejado", "fr": "Généralement dégagé", "bn": "বেশিরভাগ পরিষ্কার", "pt": "Predominantemente limpo", "nb": "Stort sett klart", "sv": "Mestadels klart", "nl": "Overwegend helder", "az": "Əsasən açıq", "id": "Sebagian Besar Cerah", "ko": "대체로 맑음"],
        "wc_2": ["tr": "Parçalı Bulutlu", "en": "Partly Cloudy", "de": "Teilweise bewölkt", "zh": "局部多云", "ja": "晴れ時々曇り", "ru": "Переменная облачность", "hi": "आंशिक रूप से बादल", "it": "Parzialmente nuvoloso", "es": "Parcialmente nublado", "fr": "Partiellement nuageux", "bn": "আংশিক মেঘলা", "pt": "Parcialmente nublado", "nb": "Delvis skyet", "sv": "Halvklart", "nl": "Gedeeltelijk bewolkt", "az": "Dəyişkən buludlu", "id": "Berawan Sebagian", "ko": "구름 조금"],
        "wc_3": ["tr": "Bulutlu", "en": "Cloudy", "de": "Bewölkt", "zh": "多云", "ja": "曇り", "ru": "Облачно", "hi": "घने बादल", "it": "Coperto", "es": "Nublado", "fr": "Couvert", "bn": "মেঘাচ্ছন্ন", "pt": "Nublado", "nb": "Overskyet", "sv": "Molnigt", "nl": "Bewolkt", "az": "Buludlu", "id": "Berawan", "ko": "흐림"],
        "wc_fog": ["tr": "Sisli", "en": "Foggy", "de": "Neblig", "zh": "有雾", "ja": "霧", "ru": "Туман", "hi": "कोहरा", "it": "Nebbia", "es": "Niebla", "fr": "Brouillard", "bn": "কুয়াশা", "pt": "Nevoeiro", "nb": "Tåke", "sv": "Dimma", "nl": "Mistig", "az": "Dumanlı", "id": "Berkabut", "ko": "안개"],
        "wc_drizzle": ["tr": "Çiseleyen Yağmur", "en": "Drizzle", "de": "Nieselregen", "zh": "毛毛雨", "ja": "霧雨", "ru": "Морось", "hi": "बूंदाबांदी", "it": "Pioggerella", "es": "Llovizna", "fr": "Bruine", "bn": "ঝিরিঝিরি বৃষ্টি", "pt": "Garoa", "nb": "Yr", "sv": "Duggregn", "nl": "Motregen", "az": "Çiskinli yağış", "id": "Gerimis", "ko": "이슬비"],
        "wc_rain": ["tr": "Yağmurlu", "en": "Rainy", "de": "Regnerisch", "zh": "有雨", "ja": "雨", "ru": "Дождь", "hi": "बारिश", "it": "Pioggia", "es": "Lluvia", "fr": "Pluie", "bn": "বৃষ্টি", "pt": "Chuva", "nb": "Regn", "sv": "Regn", "nl": "Regenachtig", "az": "Yağışlı", "id": "Hujan", "ko": "비"],
        "wc_heavy_rain": ["tr": "Kuvvetli Yağmur", "en": "Heavy Rain", "de": "Starkregen", "zh": "大雨", "ja": "大雨", "ru": "Сильный дождь", "hi": "भारी बारिश", "it": "Pioggia forte", "es": "Lluvia intensa", "fr": "Forte pluie", "bn": "ভারী বৃষ্টি", "pt": "Chuva forte", "nb": "Kraftig regn", "sv": "Kraftigt regn", "nl": "Zware regen", "az": "Güclü yağış", "id": "Hujan Lebat", "ko": "폭우"],
        "wc_snow": ["tr": "Kar Yağışlı", "en": "Snowy", "de": "Schneefall", "zh": "有雪", "ja": "雪", "ru": "Снег", "hi": "बर्फ़बारी", "it": "Neve", "es": "Nieve", "fr": "Neige", "bn": "তুষারপাত", "pt": "Neve", "nb": "Snø", "sv": "Snö", "nl": "Sneeuw", "az": "Qarlı", "id": "Bersalju", "ko": "눈"],
        "wc_showers": ["tr": "Sağanak Yağış", "en": "Showers", "de": "Regenschauer", "zh": "阵雨", "ja": "にわか雨", "ru": "Ливень", "hi": "बौछारें", "it": "Rovesci", "es": "Chubascos", "fr": "Averses", "bn": "বর্ষণ", "pt": "Pancadas de chuva", "nb": "Regnbyger", "sv": "Regnskurar", "nl": "Buien", "az": "Leysan yağış", "id": "Hujan Sesaat", "ko": "소나기"],
        "wc_storm": ["tr": "Gök Gürültülü Fırtına", "en": "Thunderstorm", "de": "Gewitter", "zh": "雷暴", "ja": "雷雨", "ru": "Гроза", "hi": "गरज के साथ तूफ़ान", "it": "Temporale", "es": "Tormenta", "fr": "Orage", "bn": "বজ্রঝড়", "pt": "Tempestade", "nb": "Tordenvær", "sv": "Åskväder", "nl": "Onweer", "az": "Şimşəkli fırtına", "id": "Badai Petir", "ko": "뇌우"],
        "wc_clear": ["tr": "Açık", "en": "Clear", "de": "Klar", "zh": "晴", "ja": "晴れ", "ru": "Ясно", "hi": "साफ़ आसमान", "it": "Cielo sereno", "es": "Cielo despejado", "fr": "Ciel dégagé", "bn": "পরিষ্কার আকাশ", "pt": "Céu limpo", "nb": "Klart", "sv": "Klart", "nl": "Helder", "az": "Açıq", "id": "Cerah", "ko": "맑음"],

        // Kıble
        "q_title": ["tr": "Kıble Pusulası", "en": "Qibla Compass", "de": "Qibla-Kompass", "zh": "基卜拉罗盘", "ja": "キブラコンパス", "ru": "Компас Киблы", "hi": "क़िबला कम्पास", "it": "Bussola Qibla", "es": "Brújula Alquibla", "fr": "Boussole Qibla", "bn": "কিবলা কম্পাস", "pt": "Bússola Qibla", "nb": "Qibla-kompass", "sv": "Qibla-kompass", "nl": "Qibla-kompas", "az": "Qiblə kompası", "id": "Kompas Kiblat", "ko": "키블라 나침반"],
        "q_coord": ["tr": "Koordinat: %.4f° K, %.4f° D", "en": "Coordinates: %.4f° N, %.4f° E", "de": "Koordinaten: %.4f° N, %.4f° O", "zh": "坐标：北纬 %.4f°，东经 %.4f°", "ja": "座標: 北緯 %.4f°, 東経 %.4f°", "ru": "Координаты: %.4f° с. ш., %.4f° в. д.", "hi": "निर्देशांक: %.4f° उ, %.4f° पू", "it": "Coordinate: %.4f° N, %.4f° E", "es": "Coordenadas: %.4f° N, %.4f° E", "fr": "Coordonnées : %.4f° N, %.4f° E", "bn": "স্থানাঙ্ক: %.4f° উ, %.4f° পূ", "pt": "Coordenadas: %.4f° N, %.4f° L", "nb": "Koordinater: %.4f° N, %.4f° Ø", "sv": "Koordinater: %.4f° N, %.4f° Ö", "nl": "Coördinaten: %.4f° N, %.4f° O", "az": "Koordinat: %.4f° Şm, %.4f° Şq", "id": "Koordinat: %.4f° LU, %.4f° BT", "ko": "좌표: 북위 %.4f°, 동경 %.4f°"],
        "q_banner": ["tr": "✦ KIBLEYE YÖNELDİNİZ ✦", "en": "✦ YOU ARE FACING THE QIBLA ✦", "de": "✦ SIE SIND ZUR QIBLA AUSGERICHTET ✦", "zh": "✦ 您已面向基卜拉 ✦", "ja": "✦ キブラの方向を向いています ✦", "ru": "✦ ВЫ ОБРАЩЕНЫ К КИБЛЕ ✦", "hi": "✦ आप क़िबला की दिशा में हैं ✦", "it": "✦ SEI RIVOLTO VERSO LA QIBLA ✦", "es": "✦ ESTÁS ORIENTADO A LA ALQUIBLA ✦", "fr": "✦ VOUS ÊTES FACE À LA QIBLA ✦", "bn": "✦ আপনি কিবলার দিকে মুখ করে আছেন ✦", "pt": "✦ VOCÊ ESTÁ VOLTADO PARA A QIBLA ✦", "nb": "✦ DU ER VENDT MOT QIBLA ✦", "sv": "✦ DU ÄR VÄND MOT QIBLA ✦", "nl": "✦ U KIJKT RICHTING QIBLA ✦", "az": "✦ QİBLƏYƏ YÖNƏLDİNİZ ✦", "id": "✦ ANDA MENGHADAP KIBLAT ✦", "ko": "✦ 키블라 방향을 향하고 있습니다 ✦"],
        "q_on_dir": ["tr": "Kıble Yönündesiniz", "en": "You Are Facing the Qibla", "de": "Sie sind zur Qibla ausgerichtet", "zh": "您正面向基卜拉", "ja": "キブラの方向です", "ru": "Вы смотрите на Киблу", "hi": "क़िबला दिशा पर", "it": "In Direzione Qibla", "es": "En Dirección a la Alquibla", "fr": "Dans la direction de la Qibla", "bn": "কিবলার দিকে", "pt": "Na Direção da Qibla", "nb": "Du er vendt mot Qibla", "sv": "Du är vänd mot Qibla", "nl": "U kijkt richting Qibla", "az": "Qiblə istiqamətindəsiniz", "id": "Anda Menghadap Kiblat", "ko": "키블라 방향입니다"],
        "q_angle": ["tr": "Kıble Açısı: %d°", "en": "Qibla Angle: %d°", "de": "Qibla-Winkel: %d°", "zh": "基卜拉角度：%d°", "ja": "キブラ角度: %d°", "ru": "Угол Киблы: %d°", "hi": "क़िबला कोण: %d°", "it": "Angolo Qibla: %d°", "es": "Ángulo de Alquibla: %d°", "fr": "Angle de la Qibla : %d°", "bn": "কিবলা কোণ: %d°", "pt": "Ângulo da Qibla: %d°", "nb": "Qibla-vinkel: %d°", "sv": "Qibla-vinkel: %d°", "nl": "Qibla-hoek: %d°", "az": "Qiblə bucağı: %d°", "id": "Sudut Kiblat: %d°", "ko": "키블라 각도: %d°"],
        "q_desc_aligned": ["tr": "Cihaz şu an tam Kâbe istikametindedir.", "en": "Your device is pointing exactly toward the Kaaba.", "de": "Ihr Gerät zeigt jetzt genau in Richtung Kaaba.", "zh": "设备现在正对克尔白方向。", "ja": "端末は現在カアバの方向を正確に向いています。", "ru": "Устройство направлено точно на Каабу.", "hi": "फ़ोन क़िबला की दिशा में संरेखित है!", "it": "Telefono allineato con la Qibla!", "es": "¡El teléfono está orientado hacia la Alquibla!", "fr": "Téléphone aligné avec la Qibla !", "bn": "ফোনটি কিবলার দিকে সারিবদ্ধ হয়েছে!", "pt": "Telefone alinhado com a Qibla!", "nb": "Enheten din peker nøyaktig mot Kaba.", "sv": "Din enhet pekar exakt mot Kaba.", "nl": "Uw apparaat wijst precies richting de Kaäba.", "az": "Cihazınız hazırda tam Kəbə istiqamətindədir.", "id": "Perangkat Anda tepat mengarah ke Kakbah.", "ko": "기기가 정확히 카바 방향을 가리키고 있습니다."],
        "q_desc_turn": ["tr": "Cihazı yatay tutup altın ibre tepeye gelene kadar dönünüz.", "en": "Hold your device flat and turn until the golden needle points up.", "de": "Halten Sie das Gerät waagerecht und drehen Sie es, bis die goldene Nadel nach oben zeigt.", "zh": "请将设备水平放置并转动，直到金色指针指向上方。", "ja": "端末を水平に持ち、金色の針が上を向くまで回してください。", "ru": "Держите устройство горизонтально и поворачивайте, пока золотая стрелка не укажет вверх.", "hi": "फ़ोन को हरी रेखा के साथ संरेखित होने तक घुमाएं", "it": "Ruota il telefono finché non si allinea con la linea verde", "es": "Gire su teléfono hasta alinearlo con la línea verde", "fr": "Tournez votre téléphone pour l'aligner avec la ligne verte", "bn": "সবুজ লাইনের সাথে না মেলা পর্যন্ত ফোনটি ঘোরান", "pt": "Gire o telefone até alinhar com a linha verde", "nb": "Hold enheten vannrett og snu til den gylne nålen peker oppover.", "sv": "Håll enheten vågrätt och vrid tills den gyllene nålen pekar uppåt.", "nl": "Houd uw apparaat vlak en draai tot de gouden naald omhoog wijst.", "az": "Cihazı üfüqi tutun və qızılı əqrəb yuxarı gələnə qədər dönün.", "id": "Pegang perangkat secara datar dan putar hingga jarum emas mengarah ke atas.", "ko": "기기를 수평으로 들고 금색 바늘이 위를 향할 때까지 돌리세요."],
        "q_heading": ["tr": "Pusula Açısı: %d°", "en": "Compass Heading: %d°", "de": "Kompasskurs: %d°", "zh": "罗盘方位：%d°", "ja": "コンパス方位: %d°", "ru": "Направление компаса: %d°", "hi": "कम्पास कोण: %d°", "it": "Angolo bussola: %d°", "es": "Rumbo de la brújula: %d°", "fr": "Cap de la boussole : %d°", "bn": "কম্পাস কোণ: %d°", "pt": "Rumo da bússola: %d°", "nb": "Kompasskurs: %d°", "sv": "Kompasskurs: %d°", "nl": "Kompaskoers: %d°", "az": "Kompas istiqaməti: %d°", "id": "Arah Kompas: %d°", "ko": "나침반 방위: %d°"],
        "q_accuracy": ["tr": "Doğruluk: ±%d°", "en": "Accuracy: ±%d°", "de": "Genauigkeit: ±%d°", "zh": "精度：±%d°", "ja": "精度: ±%d°", "ru": "Точность: ±%d°", "hi": "सटीकता: ±%d°", "it": "Precisione: ±%d°", "es": "Precisión: ±%d°", "fr": "Précision : ±%d°", "bn": "নির্ভুলতা: ±%d°", "pt": "Precisão: ±%d°", "nb": "Nøyaktighet: ±%d°", "sv": "Noggrannhet: ±%d°", "nl": "Nauwkeurigheid: ±%d°", "az": "Dəqiqlik: ±%d°", "id": "Akurasi: ±%d°", "ko": "정확도: ±%d°"],
        "q_need_calibration": ["tr": "Pusula kalibrasyonu gerekli. Telefonunuzu 8 şeklinde hareket ettiriniz.", "en": "Compass calibration required. Move your phone in a figure 8.", "de": "Kompasskalibrierung erforderlich. Bewegen Sie das Telefon in einer 8.", "zh": "需要校准罗盘。请画8字移动手机。", "ja": "コンパスの調整が必要です。端末を8の字に動かしてください。", "ru": "Требуется калибровка компаса. Опишите телефоном восьмёрку.", "hi": "कम्पास कैलिब्रेशन आवश्यक है। फ़ोन को 8 के आकार में घुमाएं।", "it": "Calibrazione della bussola richiesta. Muovi il telefono disegnando un 8.", "es": "Se requiere calibración de brújula. Mueva su teléfono en forma de 8.", "fr": "Étalonnage de la boussole requis. Bougez votre téléphone en formant un 8.", "bn": "কম্পাস ক্যালিব্রেশন প্রয়োজন। ফোনটিকে ৮ আকারে ঘোরান।", "pt": "Calibração da bússola necessária. Mova o telefone em forma de 8.", "nb": "Kompasskalibrering kreves. Beveg telefonen i et 8-tall.", "sv": "Kompasskalibrering krävs. Rör telefonen i en åtta.", "nl": "Kompaskalibratie vereist. Beweeg uw telefoon in een 8-vorm.", "az": "Kompas kalibrlənməsi tələb olunur. Telefonunuzu 8 formasında hərəkət etdirin.", "id": "Kalibrasi kompas diperlukan. Gerakkan ponsel membentuk angka 8.", "ko": "나침반 보정이 필요합니다. 휴대전화를 8자 모양으로 움직여 주세요."],
        "q_live_gps": ["tr": "Canlı GPS", "en": "Live GPS", "de": "Live-GPS", "zh": "实时GPS", "ja": "ライブGPS", "ru": "GPS онлайн", "hi": "लाइव जीपीएस", "it": "GPS in tempo reale", "es": "GPS en Vivo", "fr": "GPS en direct", "bn": "লাইভ জিপিএস", "pt": "GPS em Tempo Real", "nb": "Direkte GPS", "sv": "Live-GPS", "nl": "Live GPS", "az": "Canlı GPS", "id": "GPS Langsung", "ko": "실시간 GPS"],
        "q_saved_loc": ["tr": "Kayıtlı Konum", "en": "Saved Location", "de": "Gespeicherter Ort", "zh": "已保存位置", "ja": "保存済みの位置", "ru": "Сохранённое место", "hi": "सहेजा गया स्थान", "it": "Posizione salvata", "es": "Ubicación Guardada", "fr": "Position enregistrée", "bn": "সংরক্ষিত অবস্থান", "pt": "Localização Salva", "nb": "Lagret sted", "sv": "Sparad plats", "nl": "Opgeslagen locatie", "az": "Yadda saxlanmış məkan", "id": "Lokasi Tersimpan", "ko": "저장된 위치"],
        "q_verify_gps": ["tr": "Konumumu GPS ile Doğrula", "en": "Verify My Location via GPS", "de": "Standort per GPS bestätigen", "zh": "通过GPS验证我的位置", "ja": "GPSで現在地を確認", "ru": "Уточнить местоположение по GPS", "hi": "जीपीएस से स्थान सत्यापित करें", "it": "Verifica posizione via GPS", "es": "Verificar ubicación por GPS", "fr": "Vérifier ma position par GPS", "bn": "জিপিএস দিয়ে অবস্থান যাচাই করুন", "pt": "Verificar localização via GPS", "nb": "Bekreft posisjon med GPS", "sv": "Bekräfta plats med GPS", "nl": "Locatie verifiëren via GPS", "az": "Məkanımı GPS ilə təsdiqlə", "id": "Verifikasi Lokasi via GPS", "ko": "GPS로 위치 확인"],

        // Bildirimler
        "n_warn_title": ["tr": "Vakit Yaklaşıyor", "en": "Prayer Time Approaching", "de": "Gebetszeit naht", "zh": "礼拜时间即将到来", "ja": "礼拝時刻が近づいています", "ru": "Приближается время намаза", "hi": "नमाज़ का समय निकट है", "it": "Orario di Preghiera Imminente", "es": "Hora de Oración Próxima", "fr": "Heure de Prière Approchante", "bn": "নামাজের ওয়াক্ত আসন্ন", "pt": "Hora de Oração se Aproximando", "nb": "Bønnetid nærmer seg", "sv": "Bönetid närmar sig", "nl": "Gebedstijd nadert", "az": "Namaz vaxtı yaxınlaşır", "id": "Waktu Salat Mendekat", "ko": "예배 시간이 다가옵니다"],
        "n_warn_text": ["tr": "%@ vaktine %d dakika kaldı.", "en": "%2$d minutes left until %1$@.", "de": "Noch %2$d Minuten bis %1$@.", "zh": "距%1$@还有 %2$d 分钟。", "ja": "%1$@まであと%2$d分です。", "ru": "До времени «%1$@» осталось %2$d мин.", "hi": "%1$@ में %2$d मिनट शेष हैं।", "it": "%2$d min rimanenti a %1$@.", "es": "Faltan %2$d min para %1$@.", "fr": "Il reste %2$d min avant %1$@.", "bn": "%1$@ এর %2$d মিনিট বাকি।", "pt": "Restam %2$d min para %1$@.", "nb": "%2$d minutter igjen til %1$@.", "sv": "%2$d minuter kvar till %1$@.", "nl": "Nog %2$d minuten tot %1$@.", "az": "%1$@ vaxtına %2$d dəqiqə qaldı.", "id": "%2$d menit lagi menuju %1$@.", "ko": "%1$@까지 %2$d분 남았습니다."],
        "n_prayer_title": ["tr": "%@ Vakti Girdi", "en": "It's %@ time", "de": "Es ist Zeit für %@", "zh": "%@时间到了", "ja": "%@の時間になりました", "ru": "Наступило время: %@", "hi": "%@ का समय हो गया है", "it": "È l'ora di %@", "es": "Es la hora de %@", "fr": "C'est l'heure de %@", "bn": "%@ এর সময় হয়েছে", "pt": "É hora de %@", "nb": "Det er tid for %@", "sv": "Det är dags för %@", "nl": "Het is tijd voor %@", "az": "%@ vaxtı girdi", "id": "Waktu %@ telah tiba", "ko": "%@ 시간이 되었습니다"],
        "n_prayer_text": ["tr": "%@ | Saat: %@", "en": "%@ | Time: %@", "de": "%@ | Uhrzeit: %@", "zh": "%@ | 时间：%@", "ja": "%@ | 時刻: %@", "ru": "%@ | Время: %@", "hi": "%@ | समय: %@", "it": "%@ | Ora: %@", "es": "%@ | Hora: %@", "fr": "%@ | Heure : %@", "bn": "%@ | সময়: %@", "pt": "%@ | Hora: %@", "nb": "%@ | Tid: %@", "sv": "%@ | Tid: %@", "nl": "%@ | Tijd: %@", "az": "%@ | Saat: %@", "id": "%@ | Waktu: %@", "ko": "%@ | 시각: %@"],

        // Ses Ayarları
        "a_title": ["tr": "Ezan ve Vakit Sesleri", "en": "Adhan & Prayer Sounds", "de": "Adhan- und Gebetstöne", "zh": "宣礼与礼拜声音", "ja": "アザーンと礼拝の音", "ru": "Азан и звуки намаза", "hi": "ध्वनि सेटिंग्स", "it": "Impostazioni Audio", "es": "Ajustes de Sonido", "fr": "Paramètres Audio", "bn": "শব্দ সেটিংস", "pt": "Configurações de Áudio", "nb": "Adhan og bønnetoner", "sv": "Adhan och bönetoner", "nl": "Adhan- en gebedsgeluiden", "az": "Azan və vaxt səsləri", "id": "Suara Azan & Salat", "ko": "아잔 및 예배 소리"],
        "a_volume": ["tr": "Ses Seviyesi", "en": "Volume", "de": "Lautstärke", "zh": "音量", "ja": "音量", "ru": "Громкость", "hi": "ध्वनि स्तर", "it": "Volume Audio", "es": "Volumen de Sonido", "fr": "Volume Audio", "bn": "শব্দের মাত্রা", "pt": "Volume do Som", "nb": "Lydstyrke", "sv": "Volym", "nl": "Volume", "az": "Səs səviyyəsi", "id": "Volume", "ko": "음량"],
        "a_vibration": ["tr": "Vakitlerde Titreşim", "en": "Vibrate at Prayer Times", "de": "Vibration zu Gebetszeiten", "zh": "礼拜时振动", "ja": "礼拝時刻に振動", "ru": "Вибрация во время намаза", "hi": "कंपन", "it": "Vibrazione", "es": "Vibración", "fr": "Vibration", "bn": "কম্পন", "pt": "Vibração", "nb": "Vibrer ved bønnetider", "sv": "Vibrera vid bönetider", "nl": "Trillen bij gebedstijden", "az": "Vaxtlarda titrəmə", "id": "Getar saat Waktu Salat", "ko": "예배 시간에 진동"],
        "a_ezan_duasi": ["tr": "Ezandan Sonra Ezan Duası Çal", "en": "Play Adhan Supplication After", "de": "Nach Adhan Bittgebet abspielen", "zh": "宣礼后播放祈祷词", "ja": "アザーン後にドゥアーを再生", "ru": "Читать дуа после азана", "hi": "अज़ान के बाद दुआ बजाएं", "it": "Riproduci Supplica dopo l'Adhan", "es": "Reproducir Súplica tras el Adhan", "fr": "Jouer l'Invocation après l'Adhan", "bn": "আজানের পর দোয়া বাজান", "pt": "Tocar Súplica após o Adhan", "nb": "Spill bønn etter adhan", "sv": "Spela bön efter adhan", "nl": "Smeekbede na adhan afspelen", "az": "Azandan sonra azan duası oxut", "id": "Putar Doa Setelah Azan", "ko": "아잔 후 두아 재생"],
        "a_sound_mode": ["tr": "Ses Modu", "en": "Sound Mode", "de": "Tonmodus", "zh": "声音模式", "ja": "サウンドモード", "ru": "Режим звука", "hi": "ध्वनि मोड", "it": "Modalità Suono", "es": "Modo de Sonido", "fr": "Mode Sonore", "bn": "শব্দ মোড", "pt": "Modo de Som", "nb": "Lydmodus", "sv": "Ljudläge", "nl": "Geluidsmodus", "az": "Səs rejimi", "id": "Mode Suara", "ko": "소리 모드"],
        "mode_ezan": ["tr": "Ezan", "en": "Adhan", "de": "Adhan", "zh": "宣礼", "ja": "アザーン", "ru": "Азан", "hi": "अज़ान", "it": "Adhan", "es": "Adhan", "fr": "Adhan", "bn": "আজান", "pt": "Adhan", "nb": "Adhan", "sv": "Adhan", "nl": "Adhan", "az": "Azan", "id": "Azan", "ko": "아잔"],
        "mode_bip": ["tr": "Bip Sesi", "en": "Beep", "de": "Signalton", "zh": "提示音", "ja": "ビープ音", "ru": "Сигнал", "hi": "बीप", "it": "Beep", "es": "Pitido", "fr": "Bip", "bn": "বীপ", "pt": "Bipe", "nb": "Pip", "sv": "Pip", "nl": "Piep", "az": "Siqnal", "id": "Bip", "ko": "비프음"],
        "mode_sessiz": ["tr": "Sessiz", "en": "Silent", "de": "Stumm", "zh": "静音", "ja": "消音", "ru": "Без звука", "hi": "मौन", "it": "Silenzioso", "es": "Silencioso", "fr": "Silencieux", "bn": "নীরব", "pt": "Silencioso", "nb": "Stille", "sv": "Tyst", "nl": "Stil", "az": "Səssiz", "id": "Senyap", "ko": "무음"],
        "a_warn_title": ["tr": "Vakit Öncesi Uyarı Sesi", "en": "Pre-Prayer Warning Sound", "de": "Vorwarnton vor dem Gebet", "zh": "礼拜前提醒音", "ja": "礼拝前の警告音", "ru": "Предупреждающий звук", "hi": "समय से पूर्व चेतावनी", "it": "Avviso Anticipato", "es": "Aviso Previo", "fr": "Avertissement Préalable", "bn": "সময়পূর্ব সতর্কতা", "pt": "Aviso Prévio", "nb": "Varsellyd før bønn", "sv": "Varningsljud före bön", "nl": "Waarschuwing voor gebed", "az": "Vaxtdan əvvəl xəbərdarlıq səsi", "id": "Suara Pengingat Sebelum Salat", "ko": "예배 전 알림음"],
        "a_warn_desc": ["tr": "Vakitten %d dk önce", "en": "%d min before prayer", "de": "%d Min. vor dem Gebet", "zh": "礼拜前 %d 分钟", "ja": "礼拝の %d 分前", "ru": "За %d мин до намаза", "hi": "समय से %d मिनट पहले", "it": "%d min prima", "es": "%d min antes", "fr": "%d min avant", "bn": "ওয়াক্তের %d মিনিট আগে", "pt": "%d min antes", "nb": "%d min før bønn", "sv": "%d min före bön", "nl": "%d min voor gebed", "az": "Vaxtdan %d dəq əvvəl", "id": "%d menit sebelum waktu salat", "ko": "예배 %d분 전"],

        // Ayarlar
        "s_title": ["tr": "Bölgesel ve Genel Ayarlar", "en": "Regional & General Settings", "de": "Regionale und allgemeine Einstellungen", "zh": "地区与常规设置", "ja": "地域と一般設定", "ru": "Региональные и общие настройки", "hi": "सेटिंग्स", "it": "Impostazioni", "es": "Ajustes", "fr": "Paramètres", "bn": "সেটিংস", "pt": "Configurações", "nb": "Regionale og generelle innstillinger", "sv": "Regionala och allmänna inställningar", "nl": "Regionale en algemene instellingen", "az": "Regional və ümumi ayarlar", "id": "Pengaturan Regional & Umum", "ko": "지역 및 일반 설정"],
        "s_location": ["tr": "Konum Seçimi", "en": "Location", "de": "Standortauswahl", "zh": "位置选择", "ja": "位置の選択", "ru": "Выбор местоположения", "hi": "स्थान", "it": "Posizione", "es": "Ubicación", "fr": "Emplacement", "bn": "অবস্থান", "pt": "Localização", "nb": "Sted", "sv": "Plats", "nl": "Locatie", "az": "Məkan seçimi", "id": "Lokasi", "ko": "위치 선택"],
        "s_loading": ["tr": "Yükleniyor...", "en": "Loading...", "de": "Wird geladen...", "zh": "加载中...", "ja": "読み込み中...", "ru": "Загрузка...", "hi": "लोड हो रहा है...", "it": "Caricamento in corso...", "es": "Cargando...", "fr": "Chargement...", "bn": "লোড হচ্ছে...", "pt": "Carregando...", "nb": "Laster...", "sv": "Laddar...", "nl": "Laden...", "az": "Yüklənir...", "id": "Memuat...", "ko": "불러오는 중..."],
        "s_country": ["tr": "Ülke", "en": "Country", "de": "Land", "zh": "国家", "ja": "国", "ru": "Страна", "hi": "देश", "it": "Paese", "es": "País", "fr": "Pays", "bn": "দেশ", "pt": "País", "nb": "Land", "sv": "Land", "nl": "Land", "az": "Ölkə", "id": "Negara", "ko": "국가"],
        "s_city": ["tr": "Şehir", "en": "City", "de": "Stadt", "zh": "城市", "ja": "都市", "ru": "Город", "hi": "शहर", "it": "Città", "es": "Ciudad", "fr": "Ville", "bn": "শহর", "pt": "Cidade", "nb": "By", "sv": "Stad", "nl": "Stad", "az": "Şəhər", "id": "Kota", "ko": "도시"],
        "s_district": ["tr": "İlçe", "en": "District", "de": "Bezirk", "zh": "区县", "ja": "地区", "ru": "Район", "hi": "ज़िला", "it": "Distretto", "es": "Distrito", "fr": "District", "bn": "জেলা", "pt": "Distrito", "nb": "Distrikt", "sv": "Distrikt", "nl": "District", "az": "Rayon", "id": "Kecamatan", "ko": "지역"],
        "s_save_loc": ["tr": "Konumu Kaydet ve Vakitleri Güncelle", "en": "Save Location & Update Times", "de": "Standort speichern und Zeiten aktualisieren", "zh": "保存位置并更新时间", "ja": "位置を保存して時刻を更新", "ru": "Сохранить и обновить время", "hi": "स्थान सहेजें", "it": "Salva Posizione", "es": "Guardar Ubicación", "fr": "Enregistrer l'Emplacement", "bn": "অবস্থান সংরক্ষণ করুন", "pt": "Salvar Localização", "nb": "Lagre sted og oppdater tider", "sv": "Spara plats och uppdatera tider", "nl": "Locatie opslaan en tijden bijwerken", "az": "Məkanı yadda saxla və vaxtları yenilə", "id": "Simpan Lokasi & Perbarui Waktu", "ko": "위치 저장 및 시간 업데이트"],
        "s_saved": ["tr": "Konum başarıyla kaydedildi!", "en": "Location saved successfully!", "de": "Standort erfolgreich gespeichert!", "zh": "位置保存成功！", "ja": "位置を保存しました！", "ru": "Местоположение сохранено!", "hi": "सहेजा गया", "it": "Salvato", "es": "Guardado", "fr": "Enregistré", "bn": "সংরক্ষিত হয়েছে", "pt": "Salvo", "nb": "Stedet ble lagret!", "sv": "Platsen har sparats!", "nl": "Locatie succesvol opgeslagen!", "az": "Məkan uğurla yadda saxlanıldı!", "id": "Lokasi berhasil disimpan!", "ko": "위치가 성공적으로 저장되었습니다!"],
        "s_ui_mode": ["tr": "Arayüz Modu", "en": "Interface Mode", "de": "Oberflächenmodus", "zh": "界面模式", "ja": "表示モード", "ru": "Режим интерфейса", "hi": "इंटरफ़ेस मोड", "it": "Modalità Interfaccia", "es": "Modo de Interfaz", "fr": "Mode d'Interface", "bn": "ইন্টারফেস মোড", "pt": "Modo de Interface", "nb": "Grensesnittmodus", "sv": "Gränssnittsläge", "nl": "Interfacemodus", "az": "İnterfeys rejimi", "id": "Mode Tampilan", "ko": "인터페이스 모드"],
        "mode_saat": ["tr": "Vakit Saati", "en": "Prayer Clock", "de": "Gebetsuhr", "zh": "礼拜时钟", "ja": "礼拝時計", "ru": "Часы намаза", "hi": "प्रार्थना घड़ी", "it": "Orologio di Preghiera", "es": "Reloj de Oración", "fr": "Horloge de Prière", "bn": "নামাজের ঘড়ি", "pt": "Relógio de Oração", "nb": "Bønneklokke", "sv": "Böneklocka", "nl": "Gebedsklok", "az": "Namaz saatı", "id": "Jam Salat", "ko": "예배 시계"],
        "mode_gokyuzu": ["tr": "Dinamik Gökyüzü", "en": "Dynamic Sky", "de": "Dynamischer Himmel", "zh": "动态天空", "ja": "ダイナミックスカイ", "ru": "Динамическое небо", "hi": "गतिशील आकाश", "it": "Cielo Dinamico", "es": "Cielo Dinámico", "fr": "Ciel Dynamique", "bn": "গতিশীল আকাশ", "pt": "Céu Dinâmico", "nb": "Dynamisk himmel", "sv": "Dynamisk himmel", "nl": "Dynamische hemel", "az": "Dinamik səma", "id": "Langit Dinamis", "ko": "다이내믹 스카이"],
        "mode_kartlar": ["tr": "Modern Kartlar", "en": "Modern Cards", "de": "Moderne Karten", "zh": "现代卡片", "ja": "モダンカード", "ru": "Современные карточки", "hi": "आधुनिक कार्ड", "it": "Schede Moderne", "es": "Tarjetas Modernas", "fr": "Cartes Modernes", "bn": "আধুনিক কার্ড", "pt": "Cartões Modernos", "nb": "Moderne kort", "sv": "Moderna kort", "nl": "Moderne kaarten", "az": "Müasir kartlar", "id": "Kartu Modern", "ko": "모던 카드"],
        "s_theme": ["tr": "Renk Teması", "en": "Color Theme", "de": "Farbthema", "zh": "颜色主题", "ja": "カラーテーマ", "ru": "Цветовая тема", "hi": "रंग थीम", "it": "Tema Colore", "es": "Tema de Color", "fr": "Thème de Couleur", "bn": "রঙের থিম", "pt": "Tema de Cor", "nb": "Fargetema", "sv": "Färgtema", "nl": "Kleurthema", "az": "Rəng teması", "id": "Tema Warna", "ko": "색상 테마"],
        "th_varsayilan": ["tr": "Varsayılan", "en": "Default", "de": "Standard", "zh": "默认", "ja": "デフォルト", "ru": "По умолчанию", "hi": "डिफ़ॉल्ट", "it": "Predefinito", "es": "Predeterminado", "fr": "Par défaut", "bn": "ডিফল্ট", "pt": "Padrão", "nb": "Standard", "sv": "Standard", "nl": "Standaard", "az": "Standart", "id": "Bawaan", "ko": "기본값"],
        "th_koyu": ["tr": "Koyu", "en": "Dark", "de": "Dunkel", "zh": "深色", "ja": "ダーク", "ru": "Тёмная", "hi": "डार्क", "it": "Scuro", "es": "Oscuro", "fr": "Sombre", "bn": "ডার্ক", "pt": "Escuro", "nb": "Mørk", "sv": "Mörk", "nl": "Donker", "az": "Tünd", "id": "Gelap", "ko": "다크"],
        "th_gece_mavisi": ["tr": "Gece Mavisi", "en": "Midnight Blue", "de": "Mitternachtsblau", "zh": "午夜蓝", "ja": "ミッドナイトブルー", "ru": "Полуночный синий", "hi": "गहरा नीला", "it": "Blu Notte", "es": "Azul Medianoche", "fr": "Bleu Nuit", "bn": "মিডনাইট ব্লু", "pt": "Azul Meia-Noite", "nb": "Midnattsblå", "sv": "Midnattsblå", "nl": "Nachtblauw", "az": "Gecə mavisi", "id": "Biru Tengah Malam", "ko": "미드나잇 블루"],
        "th_zumrut": ["tr": "Zümrüt", "en": "Emerald", "de": "Smaragd", "zh": "翡翠绿", "ja": "エメラルド", "ru": "Изумрудный", "hi": "पन्ना", "it": "Smeraldo", "es": "Esmeralda", "fr": "Émeraude", "bn": "পান্না", "pt": "Esmeralda", "nb": "Smaragd", "sv": "Smaragd", "nl": "Smaragd", "az": "Zümrüd", "id": "Zamrud", "ko": "에메랄드"],
        "th_kehribar": ["tr": "Kehribar", "en": "Amber", "de": "Bernstein", "zh": "琥珀色", "ja": "アンバー", "ru": "Янтарный", "hi": "एम्बर", "it": "Ambra", "es": "Ámbar", "fr": "Ambre", "bn": "অ্যাম্বার", "pt": "Âmbar", "nb": "Rav", "sv": "Bärnsten", "nl": "Amber", "az": "Kəhrəba", "id": "Ambar", "ko": "앰버"],
        "s_language": ["tr": "Dil / Language", "en": "Language", "de": "Sprache", "zh": "语言", "ja": "言語", "ru": "Язык", "hi": "भाषा", "it": "Lingua", "es": "Idioma", "fr": "Langue", "bn": "ভাষা", "pt": "Idioma", "nb": "Språk", "sv": "Språk", "nl": "Taal", "az": "Dil", "id": "Bahasa", "ko": "언어"],
        "s_license": ["tr": "Lisans (GPL v3)", "en": "License (GPL v3)", "de": "Lizenz (GPL v3)", "zh": "许可证 (GPL v3)", "ja": "ライセンス (GPL v3)", "ru": "Лицензия (GPL v3)", "hi": "लाइसेंस (GPL v3)", "it": "Licenza (GPL v3)", "es": "Licencia (GPL v3)", "fr": "Licence (GPL v3)", "bn": "লাইসেন্স (GPL v3)", "pt": "Licença (GPL v3)", "nb": "Lisens (GPL v3)", "sv": "Licens (GPL v3)", "nl": "Licentie (GPL v3)", "az": "Lisenziya (GPL v3)", "id": "Lisensi (GPL v3)", "ko": "라이선스 (GPL v3)"],
        "s_close": ["tr": "Kapat", "en": "Close", "de": "Schließen", "zh": "关闭", "ja": "閉じる", "ru": "Закрыть", "hi": "बंद करें", "it": "Chiudi", "es": "Cerrar", "fr": "Fermer", "bn": "বন্ধ করুন", "pt": "Fechar", "nb": "Lukk", "sv": "Stäng", "nl": "Sluiten", "az": "Bağla", "id": "Tutup", "ko": "닫기"],
        "s_footer": ["tr": "PyVakitci iOS v1.8 • Diyanet İşleri Başkanlığı", "en": "PyVakitci iOS v1.8 • Presidency of Religious Affairs (Diyanet)", "de": "PyVakitci iOS v1.8 • Diyanet", "zh": "PyVakitci iOS v1.8 • 土耳其宗教事务局 (Diyanet)", "ja": "PyVakitci iOS v1.8 • トルコ宗務庁 (Diyanet)", "ru": "PyVakitci iOS v1.8 • Diyanet", "hi": "PyVakitci मोबाइल v1.8 • धार्मिक मामलों की अध्यक्षता (Diyanet)", "it": "PyVakitci Mobile v1.8 • Presidenza degli Affari Religiosi (Diyanet)", "es": "PyVakitci Móvil v1.8 • Presidencia de Asuntos Religiosos (Diyanet)", "fr": "PyVakitci Mobile v1.8 • Présidence des Affaires Religieuses (Diyanet)", "bn": "PyVakitci মোবাইল v1.8 • ধর্ম বিষয়ক অধিদপ্তর (Diyanet)", "pt": "PyVakitci Móvel v1.8 • Presidência de Assuntos Religiosos (Diyanet)", "nb": "PyVakitci iOS v1.8 • Diyanet", "sv": "PyVakitci iOS v1.8 • Diyanet", "nl": "PyVakitci iOS v1.8 • Diyanet", "az": "PyVakitci iOS v1.8 • Diyanət İşləri Başqanlığı", "id": "PyVakitci iOS v1.8 • Diyanet", "ko": "PyVakitci iOS v1.8 • 튀르키예 종무청 (Diyanet)"]
    ]
}
