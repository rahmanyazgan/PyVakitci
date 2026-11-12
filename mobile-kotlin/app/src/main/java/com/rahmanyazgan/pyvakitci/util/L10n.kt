package com.rahmanyazgan.pyvakitci.util

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * PyVakitci Mobil çoklu dil (i18n) yöneticisi.
 *
 * Desteklenen diller: tr (varsayılan), en, de, zh, ja, ru.
 * [lang] bir Compose state'idir; değiştiğinde onu okuyan tüm composable'lar
 * otomatik olarak yeniden çizilir (uygulamayı yeniden başlatmaya gerek yoktur).
 *
 * Lisans kuralı: Türkçe -> GPLv3_TR.html, diğer tüm diller -> GPLv3_EN.html
 */
object L10n {

    /** Dil kodu -> yerel dil adı (sıralama çeviri tablosundaki sütun sırasıyla aynıdır). */
    val SUPPORTED: LinkedHashMap<String, String> = linkedMapOf(
        "tr" to "Türkçe",
        "en" to "English",
        "de" to "Deutsch",
        "zh" to "中文",
        "ja" to "日本語",
        "ru" to "Русский",
        "hi" to "हिन्दी",
        "it" to "Italiano",
        "es" to "Español",
        "fr" to "Français",
        "bn" to "বাংলা",
        "pt" to "Português",
    )

    private val CODES = SUPPORTED.keys.toList()

    private const val PREFS_NAME = "pyvakitci_mobile_prefs"
    const val KEY_LANGUAGE = "language"

    var lang: String by mutableStateOf("tr")
        private set

    @Volatile
    private var initialized = false

    /** Kayıtlı dili yükler; kayıt yoksa sistem dilini algılar. */
    fun init(context: Context) {
        if (initialized) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        lang = normalize(sp.getString(KEY_LANGUAGE, null) ?: detectSystemLanguage())
        initialized = true
    }

    /** Dili değiştirir ve kalıcı olarak kaydeder. */
    fun setLanguage(context: Context, code: String) {
        val c = normalize(code)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LANGUAGE, c).apply()
        lang = c
        initialized = true
    }

    fun detectSystemLanguage(): String {
        val sys = Locale.getDefault().language.lowercase(Locale.ROOT)
        return if (sys in CODES) sys else "tr"
    }

    private fun normalize(code: String): String {
        val c = code.lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
        return if (c in CODES) c else "tr"
    }

    fun locale(): Locale = when (lang) {
        "tr" -> Locale("tr", "TR")
        "en" -> Locale.US
        "de" -> Locale.GERMANY
        "zh" -> Locale.SIMPLIFIED_CHINESE
        "ja" -> Locale.JAPAN
        "ru" -> Locale("ru", "RU")
        else -> Locale("tr", "TR")
    }

    /** Lisans dosyası: Türkçe için GPLv3_TR.html, diğer tüm dillerde GPLv3_EN.html */
    fun licenseAssetFile(): String = if (lang == "tr") "GPLv3_TR.html" else "GPLv3_EN.html"

    fun t(key: String): String {
        val row = TABLE[key] ?: return key
        val idx = CODES.indexOf(lang).coerceAtLeast(0)
        return row.getOrNull(idx) ?: row[0]
    }

    fun f(key: String, vararg args: Any?): String =
        try { String.format(locale(), t(key), *args) } catch (_: Exception) { t(key) }

    fun upper(s: String): String = s.uppercase(locale())

    private val TR_PRAYER_KEYS = mapOf(
        "imsak" to "p_imsak", "sabah" to "p_sabah", "güneş" to "p_gunes", "gunes" to "p_gunes",
        "öğle" to "p_ogle", "ogle" to "p_ogle", "ikindi" to "p_ikindi",
        "akşam" to "p_aksam", "aksam" to "p_aksam", "yatsı" to "p_yatsi", "yatsi" to "p_yatsi",
        "dua" to "p_dua", "sela" to "p_sela", "cuma" to "p_sela"
    )

    /** Dahili Türkçe vakit adını (İmsak, Öğle, ...) seçili dile çevirir. */
    fun prayerFromTr(name: String): String {
        val k = name.trim().lowercase(Locale("tr", "TR"))
        return TR_PRAYER_KEYS[k]?.let { t(it) } ?: name
    }

    /** Open-Meteo hava durumu kodunu seçili dile çevirir. */
    fun weather(code: Int): String = t(
        when (code) {
            0 -> "wc_0"
            1 -> "wc_1"
            2 -> "wc_2"
            3 -> "wc_3"
            45, 48 -> "wc_fog"
            51, 53, 55 -> "wc_drizzle"
            61, 63 -> "wc_rain"
            65 -> "wc_heavy_rain"
            71, 73, 75 -> "wc_snow"
            80, 81, 82 -> "wc_showers"
            95, 96, 99 -> "wc_storm"
            else -> "wc_clear"
        }
    )

    /** Yerleşik ses dosyası adını seçili dile çevirir; bilinmiyorsa null döner. */
    fun soundName(raw: String): String? {
        val key = "snd_$raw"
        return if (TABLE.containsKey(key)) t(key) else null
    }

    // Sütun sırası: tr, en, de, zh, ja, ru
    private val TABLE: Map<String, Array<String>> = mapOf(
        // Alt menü
        "nav_vakit" to arrayOf("Vakit", "Times", "Zeiten", "时间", "時刻", "Время", "समय", "Orari", "Horarios", "Horaires", "ওয়াক্ত", "Horários"),
        "nav_hava" to arrayOf("Hava", "Weather", "Wetter", "天气", "天気", "Погода", "मौसम", "Meteo", "Clima", "Météo", "আবহাওয়া", "Tempo"),
        "nav_kible" to arrayOf("Kıble", "Qibla", "Qibla", "朝向", "キブラ", "Кибла", "क़िबला", "Qibla", "Alquibla", "Qibla", "কিবলা", "Qibla"),
        "nav_sesler" to arrayOf("Sesler", "Sounds", "Töne", "声音", "サウンド", "Звуки", "ध्वनि", "Suoni", "Sonidos", "Sons", "শব্দ", "Sons"),
        "nav_ayarlar" to arrayOf("Ayarlar", "Settings", "Einstellungen", "设置", "設定", "Настройки", "सेटिंग्स", "Impostazioni", "Ajustes", "Paramètres", "সেটিংস", "Configurações"),

        // Vakit adları
        "p_imsak" to arrayOf("İmsak", "Fajr", "Fadschr", "晨礼", "ファジュル", "Фаджр", "फ़ज्र", "Fajr", "Fajr", "Fajr", "ফজর", "Fajr"),
        "p_sabah" to arrayOf("Sabah", "Fajr", "Fadschr", "晨礼", "ファジュル", "Фаджр", "फ़ज्र", "Fajr", "Fajr", "Fajr", "ফজর", "Fajr"),
        "p_gunes" to arrayOf("Güneş", "Sunrise", "Sonnenaufgang", "日出", "日の出", "Восход", "सूर्योदय", "Alba", "Amanecer", "Lever du soleil", "সূর্যোদয়", "Nascer do Sol"),
        "p_ogle" to arrayOf("Öğle", "Dhuhr", "Dhuhr", "晌礼", "ズフル", "Зухр", "ज़ुहर", "Dhuhr", "Dhuhr", "Dhuhr", "যোহর", "Dhuhr"),
        "p_ikindi" to arrayOf("İkindi", "Asr", "Asr", "晡礼", "アスル", "Аср", "असर", "Asr", "Asr", "Asr", "আসর", "Asr"),
        "p_aksam" to arrayOf("Akşam", "Maghrib", "Maghrib", "昏礼", "マグリブ", "Магриб", "मग़रिब", "Maghrib", "Maghrib", "Maghrib", "মাগরিব", "Maghrib"),
        "p_yatsi" to arrayOf("Yatsı", "Isha", "Ischa", "宵礼", "イシャー", "Иша", "इशा", "Isha", "Isha", "Isha", "ইশা", "Isha"),
        "p_dua" to arrayOf("Dua", "Dua", "Dua", "杜阿", "ドゥアー", "Дуа", "अज़ान की दुआ", "Supplica dopo l'Adhan", "Súplica tras el Adhan", "Invocation après l'Adhan", "আজানের দোয়া", "Súplica após o Adhan"),
        "p_sela" to arrayOf("Sela", "Sala", "Sala", "赞礼", "サラー", "Сала", "जुमा सला", "Salat del Venerdì", "Sala del Viernes", "Prière du Vendredi", "জুমার সালাত", "Sela de Sexta-feira"),

        // Kalan süre
        "rem_imsak" to arrayOf("Sabah'a Kalan", "Until Fajr", "Bis Fadschr", "距晨礼还有", "ファジュルまで", "До Фаджра", "फ़ज्र में %s शेष", "%s al Fajr", "%s para Fajr", "%s avant Fajr", "ফজরের বাকি %s", "%s para Fajr", "فجر کے لیے %s باقی"),
        "rem_gunes" to arrayOf("Güneş'e Kalan", "Until Sunrise", "Bis Sonnenaufgang", "距日出还有", "日の出まで", "До восхода", "सूर्योदय में %s शेष", "%s all'Alba", "%s para Amanecer", "%s avant Lever", "সূর্যোদয়ের বাকি %s", "%s para Nascer do Sol", "طلوع آفتاب کے لیے %s باقی"),
        "rem_ogle" to arrayOf("Öğle'ye Kalan", "Until Dhuhr", "Bis Dhuhr", "距晌礼还有", "ズフルまで", "До Зухра", "ज़ुहर में %s शेष", "%s al Dhuhr", "%s para Dhuhr", "%s avant Dhuhr", "যোহরের বাকি %s", "%s para Dhuhr", "ظہر کے لیے %s باقی"),
        "rem_ikindi" to arrayOf("İkindi'ye Kalan", "Until Asr", "Bis Asr", "距晡礼还有", "アスルまで", "До Асра", "असर में %s शेष", "%s all'Asr", "%s para Asr", "%s avant Asr", "আসরের বাকি %s", "%s para Asr", "عصر کے لیے %s باقی"),
        "rem_aksam" to arrayOf("Akşam'a Kalan", "Until Maghrib", "Bis Maghrib", "距昏礼还有", "マグリブまで", "До Магриба", "मग़रिब में %s शेष", "%s al Maghrib", "%s para Maghrib", "%s avant Maghrib", "মাগরিবের বাকি %s", "%s para Maghrib", "مغرب کے لیے %s باقی"),
        "rem_yatsi" to arrayOf("Yatsı'ya Kalan", "Until Isha", "Bis Ischa", "距宵礼还有", "イシャーまで", "До Иши", "इशा में %s शेष", "%s all'Isha", "%s para Isha", "%s avant Isha", "ইশার বাকি %s", "%s para Isha", "عشاء کے لیے %s باقی"),

        // Ana ekran
        "h_time_of" to arrayOf("%s VAKTİ", "%s TIME", "%s-ZEIT", "%s时间", "%sの時間", "ВРЕМЯ: %s", "%s के लिए नमाज़ का समय", "Orari delle preghiere per %s", "Horarios de oración para %s", "Horaires des prières pour %s", "%s এর জন্য নামাজের সময়সূচি", "Horários de oração para %s", "%s کے اوقاتِ نماز"),
        "h_source" to arrayOf("Kaynak: diyanet.gov.tr", "Source: diyanet.gov.tr", "Quelle: diyanet.gov.tr", "来源：diyanet.gov.tr", "出典: diyanet.gov.tr", "Источник: diyanet.gov.tr", "स्रोत: diyanet.gov.tr", "Fonte: diyanet.gov.tr", "Fuente: diyanet.gov.tr", "Source : diyanet.gov.tr", "উৎস: diyanet.gov.tr", "Fonte: diyanet.gov.tr", "ماخذ: diyanet.gov.tr"),

        // Hava durumu
        "w_feels" to arrayOf("Hissedilen", "Feels like", "Gefühlt", "体感", "体感", "Ощущается", "महसूस: %s°", "Percepita: %s°", "Sensación: %s°", "Ressentie : %s°", "অনুভূত: %s°", "Sensação: %s°", "محسوس: %s°"),
        "w_humidity" to arrayOf("Nem", "Humidity", "Luftfeuchte", "湿度", "湿度", "Влажность", "आर्द्रता: %s%%", "Umidità: %s%%", "Humedad: %s%%", "Humidité : %s%%", "আর্দ্রতা: %s%%", "Umidade: %s%%", "نمی: %s%%"),
        "w_wind" to arrayOf("Rüzgar", "Wind", "Wind", "风速", "風速", "Ветер", "हवा: %s %s", "Vento: %s %s", "Viento: %s %s", "Vent : %s %s", "বাতাস: %s %s", "Vento: %s %s", "ہوا: %s %s"),
        "w_wind_unit" to arrayOf("km/s", "km/h", "km/h", "公里/时", "km/h", "км/ч", "km/h", "km/h", "km/h", "km/h", "কিমি/ঘণ্টা", "km/h"),
        "w_forecast" to arrayOf("5 Günlük Hava Tahmini", "5-Day Forecast", "5-Tage-Vorhersage", "5天天气预报", "5日間の天気予報", "Прогноз на 5 дней", "दैनिक पूर्वानुमान", "Previsioni Giornaliere", "Pronóstico Diario", "Prévisions Quotidiennes", "দৈনিক পূর্বাভাস", "Previsão Diária"),
        "wc_0" to arrayOf("Açık ve Güneşli", "Clear and Sunny", "Klar und sonnig", "晴朗", "快晴", "Ясно и солнечно", "साफ़ आसमान", "Cielo sereno", "Cielo despejado", "Ciel dégagé", "পরিষ্কার আকাশ", "Céu limpo"),
        "wc_1" to arrayOf("Çoğunlukla Açık", "Mostly Clear", "Überwiegend klar", "大部晴朗", "おおむね晴れ", "Преимущественно ясно", "अधिकांशतः साफ़", "Prevalentemente sereno", "Mayormente despejado", "Généralement dégagé", "বেশিরভাগ পরিষ্কার", "Predominantemente limpo"),
        "wc_2" to arrayOf("Parçalı Bulutlu", "Partly Cloudy", "Teilweise bewölkt", "局部多云", "晴れ時々曇り", "Переменная облачность", "आंशिक रूप से बादल", "Parzialmente nuvoloso", "Parcialmente nublado", "Partiellement nuageux", "আংশিক মেঘলা", "Parcialmente nublado"),
        "wc_3" to arrayOf("Bulutlu", "Cloudy", "Bewölkt", "多云", "曇り", "Облачно", "घने बादल", "Coperto", "Nublado", "Couvert", "মেঘাচ্ছন্ন", "Nublado"),
        "wc_fog" to arrayOf("Sisli", "Foggy", "Neblig", "有雾", "霧", "Туман", "कोहरा", "Nebbia", "Niebla", "Brouillard", "কুয়াশা", "Nevoeiro"),
        "wc_drizzle" to arrayOf("Çiseleyen Yağmur", "Drizzle", "Nieselregen", "毛毛雨", "霧雨", "Морось", "बूंदाबांदी", "Pioggerella", "Llovizna", "Bruine", "ঝিরিঝিরি বৃষ্টি", "Garoa"),
        "wc_rain" to arrayOf("Yağmurlu", "Rainy", "Regnerisch", "有雨", "雨", "Дождь", "बारिश", "Pioggia", "Lluvia", "Pluie", "বৃষ্টি", "Chuva"),
        "wc_heavy_rain" to arrayOf("Kuvvetli Yağmur", "Heavy Rain", "Starkregen", "大雨", "大雨", "Сильный дождь", "भारी बारिश", "Pioggia forte", "Lluvia intensa", "Forte pluie", "ভারী বৃষ্টি", "Chuva forte"),
        "wc_snow" to arrayOf("Kar Yağışlı", "Snowy", "Schneefall", "有雪", "雪", "Снег", "बर्फ़बारी", "Neve", "Nieve", "Neige", "তুষারপাত", "Neve"),
        "wc_showers" to arrayOf("Sağanak Yağış", "Showers", "Regenschauer", "阵雨", "にわか雨", "Ливень", "बौछारें", "Rovesci", "Chubascos", "Averses", "বর্ষণ", "Pancadas de chuva"),
        "wc_storm" to arrayOf("Gök Gürültülü Fırtına", "Thunderstorm", "Gewitter", "雷暴", "雷雨", "Гроза", "गरज के साथ तूफ़ान", "Temporale", "Tormenta", "Orage", "বজ্রঝড়", "Tempestade"),
        "wc_clear" to arrayOf("Açık", "Clear", "Klar", "晴", "晴れ", "Ясно", "साफ़ आसमान", "Cielo sereno", "Cielo despejado", "Ciel dégagé", "পরিষ্কার আকাশ", "Céu limpo"),

        // Kıble
        "q_title" to arrayOf("Kıble Pusulası", "Qibla Compass", "Qibla-Kompass", "基卜拉罗盘", "キブラコンパス", "Компас Киблы", "क़िबला कम्पास", "Bussola Qibla", "Brújula Alquibla", "Boussole Qibla", "কিবলা কম্পাস", "Bússola Qibla"),
        "q_live_gps" to arrayOf("Canlı GPS", "Live GPS", "Live-GPS", "实时GPS", "ライブGPS", "GPS онлайн", "लाइव जीपीएस", "GPS in tempo reale", "GPS en Vivo", "GPS en direct", "লাইভ জিপিএস", "GPS em Tempo Real"),
        "q_saved_loc" to arrayOf("Kayıtlı Konum", "Saved Location", "Gespeicherter Ort", "已保存位置", "保存済みの位置", "Сохранённое место", "सहेजा गया स्थान", "Posizione salvata", "Ubicación Guardada", "Position enregistrée", "সংরক্ষিত অবস্থান", "Localização Salva"),
        "q_live_gps_loc" to arrayOf("Canlı GPS Konumu", "Live GPS Location", "Live-GPS-Standort", "实时GPS位置", "ライブGPS位置", "Текущее GPS-местоположение", "लाइव जीपीएस स्थान", "Posizione GPS in tempo reale", "Ubicación GPS en Vivo", "Position GPS en direct", "লাইভ জিপিএস অবস্থান", "Localização GPS em Tempo Real"),
        "q_coord" to arrayOf("Koordinat: %.4f° K, %.4f° D", "Coordinates: %.4f° N, %.4f° E", "Koordinaten: %.4f° N, %.4f° O", "坐标：北纬 %.4f°，东经 %.4f°", "座標: 北緯 %.4f°, 東経 %.4f°", "Координаты: %.4f° с. ш., %.4f° в. д.", "स्थान: %s, %s", "Posizione: %s, %s", "Ubicación: %s, %s", "Position : %s, %s", "অবস্থান: %s, %s", "Localização: %s, %s", "مقام: %s، %s"),
        "q_banner" to arrayOf("✦ KIBLEYE YÖNELDİNİZ ✦", "✦ YOU ARE FACING THE QIBLA ✦", "✦ SIE SIND ZUR QIBLA AUSGERICHTET ✦", "✦ 您已面向基卜拉 ✦", "✦ キブラの方向を向いています ✦", "✦ ВЫ ОБРАЩЕНЫ К КИБЛЕ ✦", "क़िबला: %d° (%s)", "Qibla: %d° (%s)", "Alquibla: %d° (%s)", "Qibla : %d° (%s)", "কিবলা: %d° (%s)", "Qibla: %d° (%s)", "قبلہ: %d° (%s)"),
        "q_on_dir" to arrayOf("Kıble Yönündesiniz", "You Are Facing the Qibla", "Sie sind zur Qibla ausgerichtet", "您正面向基卜拉", "キブラの方向です", "Вы смотрите на Киблу", "क़िबला दिशा पर", "In Direzione Qibla", "En Dirección a la Alquibla", "Dans la direction de la Qibla", "কিবলার দিকে", "Na Direção da Qibla"),
        "q_angle" to arrayOf("Kıble Açısı: %d°", "Qibla Angle: %d°", "Qibla-Winkel: %d°", "基卜拉角度：%d°", "キブラ角度: %d°", "Угол Киблы: %d°", "क़िबला कोण: %d°", "Angolo Qibla: %d°", "Ángulo de Alquibla: %d°", "Angle de la Qibla : %d°", "কিবলা কোণ: %d°", "Ângulo da Qibla: %d°", "زاویہ قبلہ: %d°"),
        "q_desc_aligned" to arrayOf("Cihaz şu an tam Kâbe istikametindedir.", "Your device is pointing exactly toward the Kaaba.", "Ihr Gerät zeigt jetzt genau in Richtung Kaaba.", "设备现在正对克尔白方向。", "端末は現在カアバの方向を正確に向いています。", "Устройство направлено точно на Каабу.", "फ़ोन क़िबला की दिशा में संरेखित है!", "Telefono allineato con la Qibla!", "¡El teléfono está orientado hacia la Alquibla!", "Téléphone aligné avec la Qibla !", "ফোনটি কিবলার দিকে সারিবদ্ধ হয়েছে!", "Telefone alinhado com a Qibla!"),
        "q_desc_turn" to arrayOf("Cihazı yatay tutup altın ibre tepeye gelene kadar dönünüz.", "Hold your device flat and turn until the golden needle points up.", "Halten Sie das Gerät waagerecht und drehen Sie es, bis die goldene Nadel nach oben zeigt.", "请将设备水平放置并转动，直到金色指针指向上方。", "端末を水平に持ち、金色の針が上を向くまで回してください。", "Держите устройство горизонтально и поворачивайте, пока золотая стрелка не укажет вверх.", "फ़ोन को हरी रेखा के साथ संरेखित होने तक घुमाएं", "Ruota il telefono finché non si allinea con la linea verde", "Gire su teléfono hasta alinearlo con la línea verde", "Tournez votre téléphone pour l'aligner avec la ligne verte", "সবুজ লাইনের সাথে না মেলা পর্যন্ত ফোনটি ঘোরান", "Gire o telefone até alinhar com a linha verde"),
        "q_verify_gps" to arrayOf("Konumumu GPS ile Doğrula", "Verify My Location via GPS", "Standort per GPS bestätigen", "通过GPS验证我的位置", "GPSで現在地を確認", "Уточнить местоположение по GPS", "जीपीएस निर्देशांक चयनित ज़िले से भिन्न हैं। क्या आप अपडेट करना चाहते हैं?", "Le coordinate GPS differiscono dal distretto selezionato. Vuoi aggiornare?", "Las coordenadas GPS difieren del distrito seleccionado. ¿Desea actualizar?", "Les coordonnées GPS diffèrent du district sélectionné. Mettre à jour ?", "জিপিএস স্থানাঙ্ক নির্বাচিত জেলা থেকে ভিন্ন। আপনি কি আপডেট করতে চান?", "As coordenadas GPS diferem do distrito selecionado. Deseja atualizar?"),

        // Ses ayarları
        "a_title" to arrayOf("Ezan ve Vakit Sesleri", "Adhan & Prayer Sounds", "Adhan- und Gebetstöne", "宣礼与礼拜声音", "アザーンと礼拝の音", "Азан и звуки намаза", "ध्वनि सेटिंग्स", "Impostazioni Audio", "Ajustes de Sonido", "Paramètres Audio", "শব্দ সেটিংস", "Configurações de Áudio"),
        "a_adhan_of" to arrayOf("%s Ezanı", "%s Adhan", "%s-Adhan", "%s宣礼", "%sのアザーン", "Азан (%s)", "%s अज़ान", "Adhan di %s", "Adhan de %s", "Adhan de %s", "%s আজান", "Adhan de %s", "اذانِ %s"),
        "a_custom" to arrayOf("Özel Ses", "Custom Sound", "Eigener Ton", "自定义声音", "カスタム音", "Свой звук", "कस्टम ध्वनि", "Suono Personalizzato", "Sonido Personalizado", "Son Personnalisé", "কাস্টম শব্দ", "Som Personalizado"),
        "a_warn_title" to arrayOf("Vakit Öncesi Uyarı Sesi", "Pre-Prayer Warning Sound", "Vorwarnton vor dem Gebet", "礼拜前提醒音", "礼拝前の警告音", "Предупреждающий звук", "समय से पूर्व चेतावनी", "Avviso Anticipato", "Aviso Previo", "Avertissement Préalable", "সময়পূর্ব সতর্কতা", "Aviso Prévio"),
        "a_warn_desc" to arrayOf("Vakitten %d dk önce", "%d min before prayer", "%d Min. vor dem Gebet", "礼拜前 %d 分钟", "礼拝の %d 分前", "За %d мин до намаза", "समय से %d मिनट पहले ध्वनि बजाएं", "Riproduci suono %d min prima", "Reproducir sonido %d min antes", "Jouer le son %d min avant", "ওয়াক্তের %d মিনিট আগে শব্দ বাজান", "Tocar som %d min antes", "وقت سے %d منٹ پہلے آواز چلائیں"),
        "a_volume" to arrayOf("Ses Seviyesi", "Volume", "Lautstärke", "音量", "音量", "Громкость", "ध्वनि स्तर", "Volume Audio", "Volumen de Sonido", "Volume Audio", "শব্দের মাত্রা", "Volume do Som"),
        "a_vibration" to arrayOf("Vakitlerde Titreşim", "Vibrate at Prayer Times", "Vibration zu Gebetszeiten", "礼拜时振动", "礼拝時刻に振動", "Вибрация во время намаза", "कंपन", "Vibrazione", "Vibración", "Vibration", "কম্পন", "Vibração"),
        "a_battery_title" to arrayOf("Kesintisiz Ezan İzni (Pil Optimizasyonu)", "Uninterrupted Adhan (Battery Optimization)", "Ununterbrochener Adhan (Akku-Optimierung)", "不间断宣礼（电池优化）", "途切れないアザーン（バッテリー最適化）", "Непрерывный азан (оптимизация батареи)", "निर्बाध अज़ान अनुमति (बैटरी अनुकूलन)", "Permesso Adhan Ininterrotto (Ottimizzazione Batteria)", "Permiso de Adhan Ininterrumpido (Optimización de Batería)", "Autorisation Adhan Ininterrompu (Optimisation Batterie)", "নিরবচ্ছিন্ন আজানের অনুমতি (ব্যাটারি অপ্টিমাইজেশন)", "Permissão de Adhan Ininterrupto (Otimização de Bateria)"),
        "a_battery_ok" to arrayOf("Pil kısıtlaması yok. Alarmlar ekran kapalıyken kesintisiz çalacaktır.", "No battery restriction. Alarms will play uninterrupted even with the screen off.", "Keine Akku-Beschränkung. Alarme werden auch bei ausgeschaltetem Bildschirm zuverlässig abgespielt.", "无电池限制。即使屏幕关闭，闹钟也会不间断播放。", "バッテリー制限はありません。画面オフでもアラームは途切れず鳴ります。", "Ограничений батареи нет. Сигналы будут звучать даже при выключенном экране.", "कोई बैटरी प्रतिबंध नहीं। स्क्रीन बंद होने पर भी अलार्म बजेंगे।", "Nessuna restrizione batteria. Gli allarmi suoneranno anche a schermo spento.", "Sin restricción de batería. Las alarmas sonarán incluso con pantalla apagada.", "Aucune restriction de batterie. Les alarmes sonneront écran éteint.", "কোনো ব্যাটারি সীমাবদ্ধতা নেই। স্ক্রিন বন্ধ থাকলেও অ্যালার্ম বাজবে।", "Sem restrição de bateria. Os alarmes soarão mesmo com a tela desligada."),
        "a_battery_need" to arrayOf("Telefonunuz arka planda ezan ve bildirimleri geciktirmemesi için pil kısıtlamasını kaldırın.", "Remove the battery restriction so your phone does not delay the adhan and notifications in the background.", "Entfernen Sie die Akku-Beschränkung, damit Ihr Telefon Adhan und Benachrichtigungen im Hintergrund nicht verzögert.", "请取消电池限制，以免手机在后台延迟宣礼和通知。", "バックグラウンドでアザーンや通知が遅れないよう、バッテリー制限を解除してください。", "Снимите ограничение батареи, чтобы телефон не задерживал азан и уведомления в фоне.", "बैटरी प्रतिबंध हटाएं ताकि फ़ोन पृष्ठभूमि में अज़ान में देरी न करे।", "Rimuovi la restrizione batteria affinché il telefono non ritardi l'adhan in background.", "Elimine la restricción de batería para que el teléfono no retrase el adhan en segundo plano.", "Désactivez la restriction de batterie pour éviter tout retard d'adhan en arrière-plan.", "ব্যাটারি সীমাবদ্ধতা সরান যাতে ফোন ব্যাকগ্রাউন্ডে আজান দিতে দেরি না করে।", "Remova a restrição de bateria para que o telefone não atrase o adhan em segundo plano."),
        "a_allow" to arrayOf("İzin Ver", "Allow", "Erlauben", "允许", "許可", "Разрешить", "अनुमति दें", "Consenti", "Permitir", "Autoriser", "অনুমতি দিন", "Permitir"),
        "a_pick" to arrayOf("Ses Dosyası Seç", "Choose Sound File", "Tondatei wählen", "选择声音文件", "音声ファイルを選択", "Выбрать звуковой файл", "ध्वनि फ़ाइल चुनें", "Scegli File Audio", "Elegir Archivo de Audio", "Choisir un Fichier Audio", "শব্দ ফাইল নির্বাচন করুন", "Escolher Arquivo de Áudio"),
        "a_reset" to arrayOf("Varsayılana Dön", "Reset to Default", "Auf Standard zurücksetzen", "恢复默认", "デフォルトに戻す", "Сбросить", "डिफ़ॉल्ट पर रीसेट करें", "Ripristina Predefiniti", "Restablecer Valores Predeterminados", "Rétablir par Défaut", "ডিফল্টে রিসেট করুন", "Restaurar Padrão"),
        "a_play" to arrayOf("Oynat", "Play", "Abspielen", "播放", "再生", "Воспроизвести", "चलाएं", "Riproduci", "Reproducir", "Lire", "বাজান", "Reproduzir"),
        "a_enabled" to arrayOf("Etkin", "Enabled", "Aktiv", "已启用", "有効", "Включено", "सक्षम", "Abilitato", "Activado", "Activé", "সক্রিয়", "Ativado"),

        // Yerleşik ses adları
        "snd_sabah_saba" to arrayOf("Sabah (Saba Makamı)", "Fajr (Saba Maqam)", "Fadschr (Maqam Saba)", "晨礼（萨巴调式）", "ファジュル（サバ旋法）", "Фаджр (макам Саба)", "फ़ज्र (सबा मक़ाम)", "Fajr (Maqam Saba)", "Fajr (Maqam Saba)", "Fajr (Maqam Saba)", "ফজর (সাবা মোকাম)", "Fajr (Maqam Saba)"),
        "snd_ogle_rast" to arrayOf("Öğle (Rast Makamı)", "Dhuhr (Rast Maqam)", "Dhuhr (Maqam Rast)", "晌礼（拉斯特调式）", "ズフル（ラスト旋法）", "Зухр (макам Раст)", "ज़ुहर (रास्त मक़ाम)", "Dhuhr (Maqam Rast)", "Dhuhr (Maqam Rast)", "Dhuhr (Maqam Rast)", "যোহর (রাস্ত মোকাম)", "Dhuhr (Maqam Rast)"),
        "snd_ikindi_hicaz" to arrayOf("İkindi (Hicaz Makamı)", "Asr (Hijaz Maqam)", "Asr (Maqam Hidschas)", "晡礼（希贾兹调式）", "アスル（ヒジャーズ旋法）", "Аср (макам Хиджаз)", "असर (हिजाज़ मक़ाम)", "Asr (Maqam Hijaz)", "Asr (Maqam Hijaz)", "Asr (Maqam Hijaz)", "আসর (হিজাজ মোকাম)", "Asr (Maqam Hijaz)"),
        "snd_aksam_segah" to arrayOf("Akşam (Segah Makamı)", "Maghrib (Segah Maqam)", "Maghrib (Maqam Segah)", "昏礼（塞加调式）", "マグリブ（セガー旋法）", "Магриб (макам Сегях)", "मग़रिब (सेगाह मक़ाम)", "Maghrib (Maqam Segah)", "Maghrib (Maqam Segah)", "Maghrib (Maqam Segah)", "মাগরিব (সেগাহ মোকাম)", "Maghrib (Maqam Segah)"),
        "snd_yatsi_ussak" to arrayOf("Yatsı (Uşşak Makamı)", "Isha (Ushshaq Maqam)", "Ischa (Maqam Uschschak)", "宵礼（乌沙克调式）", "イシャー（ウッシャーク旋法）", "Иша (макам Ушшак)", "इशा (उश्शाक़ मक़ाम)", "Isha (Maqam Ushshaq)", "Isha (Maqam Ushshaq)", "Isha (Maqam Ushshaq)", "ইশা (উশাক মোকাম)", "Isha (Maqam Ushshaq)"),
        "snd_ezan_duasi" to arrayOf("Ezan Duası", "Adhan Supplication", "Adhan-Bittgebet", "宣礼后祈祷", "アザーン後のドゥアー", "Дуа после азана", "अज़ान की दुआ", "Supplica dopo l'Adhan", "Súplica tras el Adhan", "Invocation après l'Adhan", "আজানের দোয়া", "Súplica após o Adhan"),
        "snd_sela" to arrayOf("Cuma Selası", "Friday Sala", "Freitags-Sala", "主麻赞礼", "金曜日のサラー", "Пятничная сала", "जुमा सला", "Salat del Venerdì", "Sala del Viernes", "Prière du Vendredi", "জুমার সালাত", "Sela de Sexta-feira"),
        "snd_uyari" to arrayOf("Kısa Uyarı Sesi", "Short Alert Sound", "Kurzer Warnton", "短提示音", "短い警告音", "Короткий сигнал", "लघु चेतावनी ध्वनि", "Segnale di Avviso Breve", "Sonido de Aviso Breve", "Son d'Alerte Bref", "সংক্ষিপ্ত সতর্কবার্তা শব্দ", "Som de Alerta Curto"),

        // Ayarlar
        "s_title" to arrayOf("Bölgesel ve Genel Ayarlar", "Regional & General Settings", "Regionale und allgemeine Einstellungen", "地区与常规设置", "地域と一般設定", "Региональные и общие настройки", "सेटिंग्स", "Impostazioni", "Ajustes", "Paramètres", "সেটিংস", "Configurações"),
        "s_location" to arrayOf("Konum Seçimi", "Location", "Standortauswahl", "位置选择", "位置の選択", "Выбор местоположения", "स्थान", "Posizione", "Ubicación", "Emplacement", "অবস্থান", "Localização"),
        "s_loading" to arrayOf("Yükleniyor...", "Loading...", "Wird geladen...", "加载中...", "読み込み中...", "Загрузка...", "लोड हो रहा है...", "Caricamento in corso...", "Cargando...", "Chargement...", "লোড হচ্ছে...", "Carregando..."),
        "s_country" to arrayOf("Ülke", "Country", "Land", "国家", "国", "Страна", "देश", "Paese", "País", "Pays", "দেশ", "País"),
        "s_city" to arrayOf("Şehir", "City", "Stadt", "城市", "都市", "Город", "शहर", "Città", "Ciudad", "Ville", "শহর", "Cidade"),
        "s_district" to arrayOf("İlçe", "District", "Bezirk", "区县", "地区", "Район", "ज़िला", "Distretto", "Distrito", "District", "জেলা", "Distrito"),
        "s_save_loc" to arrayOf("Konumu Kaydet ve Vakitleri Güncelle", "Save Location & Update Times", "Standort speichern und Zeiten aktualisieren", "保存位置并更新时间", "位置を保存して時刻を更新", "Сохранить и обновить время", "स्थान सहेजें", "Salva Posizione", "Guardar Ubicación", "Enregistrer l'Emplacement", "অবস্থান সংরক্ষণ করুন", "Salvar Localização"),
        "s_saved" to arrayOf("Konum kaydedildi!", "Location saved!", "Standort gespeichert!", "位置已保存！", "位置を保存しました！", "Местоположение сохранено!", "सहेजा गया", "Salvato", "Guardado", "Enregistré", "সংরক্ষিত হয়েছে", "Salvo"),
        "s_ui_mode" to arrayOf("Arayüz Modu", "Interface Mode", "Oberflächenmodus", "界面模式", "表示モード", "Режим интерфейса", "इंटरफ़ेस मोड", "Modalità Interfaccia", "Modo de Interfaz", "Mode d'Interface", "ইন্টারফেস মোড", "Modo de Interface"),
        "mode_saat" to arrayOf("Kadranlı Vakit Saati (Varsayılan)", "Dial Prayer Clock (Default)", "Zifferblatt-Gebetsuhr (Standard)", "表盘礼拜时钟（默认）", "ダイヤル式礼拝時計（デフォルト）", "Циферблат намаза (по умолчанию)", "डायल प्रार्थना घड़ी (डिफ़ॉल्ट)", "Orologio a Quadrante (Predefinito)", "Reloj de Esfera (Predeterminado)", "Horloge à Cadran (Par défaut)", "ডায়াল ওয়াক্ত ঘড়ি (ডিফল্ট)", "Relógio com Mostrador (Padrão)"),
        "mode_gokyuzu" to arrayOf("Dinamik Gökyüzü Modu", "Dynamic Sky Mode", "Dynamischer Himmelsmodus", "动态天空模式", "ダイナミックスカイモード", "Динамическое небо", "गतिशील आकाश मोड", "Modalità Cielo Dinamico", "Modo Cielo Dinámico", "Mode Ciel Dynamique", "গতিশীল আকাশ মোড", "Modo Céu Dinâmico"),
        "mode_kartlar" to arrayOf("Modern Kartlar Modu", "Modern Cards Mode", "Moderner Kartenmodus", "现代卡片模式", "モダンカードモード", "Современные карточки", "कार्ड ग्रिड मोड", "Modalità Griglia di Schede", "Modo Cuadrícula de Tarjetas", "Mode Grille de Cartes", "কার্ড গ্রিড মোড", "Modo Grade de Cartões"),
        "s_theme" to arrayOf("Renk Teması", "Color Theme", "Farbthema", "颜色主题", "カラーテーマ", "Цветовая тема", "थीम", "Tema", "Tema", "Thème", "থিম", "Tema"),
        "th_varsayilan" to arrayOf("Açık Tema (Varsayılan)", "Light Theme (Default)", "Helles Thema (Standard)", "浅色主题（默认）", "ライトテーマ（デフォルト）", "Светлая тема (по умолчанию)", "डिफ़ॉल्ट (फ़िरोज़ी)", "Predefinito (Turchese)", "Predeterminado (Turquesa)", "Par défaut (Turquoise)", "ডিফল্ট (ফিরোজা)", "Padrão (Turquesa)"),
        "th_koyu" to arrayOf("Modern Koyu Tema", "Modern Dark Theme", "Modernes dunkles Thema", "现代深色主题", "モダンダークテーマ", "Современная тёмная тема", "डार्क", "Scuro", "Oscuro", "Sombre", "অন্ধকার", "Escuro"),
        "th_gece_mavisi" to arrayOf("Gece Mavisi", "Midnight Blue", "Mitternachtsblau", "午夜蓝", "ミッドナイトブルー", "Полночный синий", "मध्यरात्रि नीला", "Blu Notte", "Azul Noche", "Bleu Nuit", "মধ্যরাতের নীল", "Azul Noturno"),
        "th_zumrut" to arrayOf("Zümrüt Yeşili", "Emerald Green", "Smaragdgrün", "翡翠绿", "エメラルドグリーン", "Изумрудный", "पन्ना", "Smeraldo", "Esmeralda", "Émeraude", "পান্না", "Esmeralda"),
        "th_kehribar" to arrayOf("Sıcak Kehribar", "Warm Amber", "Warmes Bernstein", "暖琥珀色", "ウォームアンバー", "Тёплый янтарь", "एम्बर", "Ambra", "Ámbar", "Ambre", "অ্যাম্বার", "Âmbar"),
        "s_language" to arrayOf("Dil / Language", "Language", "Sprache", "语言", "言語", "Язык", "भाषा", "Lingua", "Idioma", "Langue", "ভাষা", "Idioma"),
        "s_license" to arrayOf("Lisans (GPL v3)", "License (GPL v3)", "Lizenz (GPL v3)", "许可证 (GPL v3)", "ライセンス (GPL v3)", "Лицензия (GPL v3)", "लाइसेंस (GPL v3)", "Licenza (GPL v3)", "Licencia (GPL v3)", "Licence (GPL v3)", "লাইসেন্স (GPL v3)", "Licença (GPL v3)", "لائسنس (GPL v3)"),
        "s_close" to arrayOf("Kapat", "Close", "Schließen", "关闭", "閉じる", "Закрыть", "बंद करें", "Chiudi", "Cerrar", "Fermer", "বন্ধ করুন", "Fechar"),
        "s_footer" to arrayOf("PyVakitci Mobil v1.8 • Diyanet İşleri Başkanlığı", "PyVakitci Mobile v1.8 • Presidency of Religious Affairs (Diyanet)", "PyVakitci Mobil v1.8 • Präsidium für Religionsangelegenheiten (Diyanet)", "PyVakitci 移动版 v1.8 • 土耳其宗教事务局 (Diyanet)", "PyVakitci モバイル v1.8 • トルコ宗務庁 (Diyanet)", "PyVakitci Mobile v1.8 • Управление по делам религии (Diyanet)", "PyVakitci मोबाइल v1.8 • धार्मिक मामलों की अध्यक्षता (Diyanet)", "PyVakitci Mobile v1.8 • Presidenza degli Affari Religiosi (Diyanet)", "PyVakitci Móvil v1.8 • Presidencia de Asuntos Religiosos (Diyanet)", "PyVakitci Mobile v1.8 • Présidence des Affaires Religieuses (Diyanet)", "PyVakitci মোবাইল v1.8 • ধর্ম বিষয়ক অধিদপ্তর (Diyanet)", "PyVakitci Móvel v1.8 • Presidência de Assuntos Religiosos (Diyanet)", "PyVakitci موبائل v1.8 • پریذیڈنسی آف ریلیجس افیئرز (دیانت)"),

        // Bildirimler
        "n_channel" to arrayOf("Ezan ve Vakit Bildirimleri", "Adhan & Prayer Notifications", "Adhan- und Gebetsbenachrichtigungen", "宣礼与礼拜通知", "アザーンと礼拝の通知", "Уведомления об азане и намазе", "अज़ान और नमाज़ सूचनाएं", "Notifiche Adhan e Preghiera", "Notificaciones de Adhan y Oración", "Notifications d'Adhan et de Prière", "আজান ও নামাজের বিজ্ঞপ্তি", "Notificações de Adhan e Oração"),
        "n_channel_desc" to arrayOf("Vakit girdiğinde ve vakit öncesi uyarı bildirimleri", "Notifications at and before prayer times", "Benachrichtigungen zu und vor den Gebetszeiten", "礼拜时间及礼拜前提醒通知", "礼拝時刻と礼拝前の通知", "Уведомления о наступлении и приближении времени намаза", "नमाज़ के समय और उससे पहले की सूचनाएं", "Notifiche all'orario di preghiera e di preavviso", "Notificaciones al momento de la oración y de aviso previo", "Notifications à l'heure des prières et avant l'heure", "নামাজের সময়ে এবং তার আগের সতর্কবার্তা বিজ্ঞপ্তি", "Notificações na hora da oração e de aviso prévio"),
        "n_prayer_title" to arrayOf("%s Vakti Girdi", "It's %s time", "Es ist Zeit für %s", "%s时间到了", "%sの時間になりました", "Наступило время: %s", "नमाज़ का समय: %s", "Orario di Preghiera: %s", "Hora de Oración: %s", "Heure de Prière : %s", "নামাজের ওয়াক্ত: %s", "Hora de Oração: %s", "وقتِ نماز: %s"),
        "n_prayer_text" to arrayOf("%s | Saat: %s", "%s | Time: %s", "%s | Uhrzeit: %s", "%s | 时间：%s", "%s | 時刻: %s", "%s | Время: %s", "%s नमाज़ का समय शुरू हो गया है (%s)", "È entrato l'orario della preghiera di %s (%s)", "Ha comenzado el horario de la oración de %s (%s)", "L'heure de la prière de %s a commencé (%s)", "%s নামাজের ওয়াক্ত শুরু হয়েছে (%s)", "O horário da oração de %s começou (%s)", "%s کی نماز کا وقت شروع ہو گیا ہے (%s)"),
        "n_warn_title" to arrayOf("Vakit Yaklaşıyor", "Prayer Time Approaching", "Gebetszeit naht", "礼拜时间即将到来", "礼拝時刻が近づいています", "Приближается время намаза", "नमाज़ का समय निकट है", "Orario di Preghiera Imminente", "Hora de Oración Próxima", "Heure de Prière Approchante", "নামাজের ওয়াক্ত আসন্ন", "Hora de Oração se Aproximando"),
        "n_warn_text" to arrayOf("%1\$s vaktine %2\$d dakika kaldı.", "%2\$d minutes left until %1\$s.", "Noch %2\$d Minuten bis %1\$s.", "距%1\$s还有 %2\$d 分钟。", "%1\$sまであと%2\$d分です。", "До времени «%1\$s» осталось %2\$d мин.", "%s में %d मिनट शेष (%s)", "%d min rimanenti a %s (%s)", "Faltan %d min para %s (%s)", "Il reste %d min avant %s (%s)", "%s এর আর %d মিনিট বাকি (%s)", "Restam %d min para %s (%s)", "%s میں %d منٹ باقی (%s)"),
        "n_stop" to arrayOf("Sesi Durdur", "Stop Sound", "Ton stoppen", "停止声音", "音を停止", "Остановить звук", "ध्वनि रोकें", "Interrompi Suono", "Detener Sonido", "Arrêter le Son", "শব্দ বন্ধ করুন", "Parar Som"),

        // Widget
        "wg_tap_load" to arrayOf("Vakitleri yüklemek için dokunun", "Tap to load prayer times", "Tippen, um Gebetszeiten zu laden", "点击加载礼拜时间", "タップして礼拝時刻を読み込む", "Нажмите, чтобы загрузить время намаза", "नमाज़ के समय लोड करने के लिए टैप करें", "Tocca per caricare gli orari di preghiera", "Toque para cargar los horarios de oración", "Appuyez pour charger les horaires de prière", "নামাজের সময়সূচি লোড করতে ট্যাপ করুন", "Toque para carregar os horários de oração")
    )
}

