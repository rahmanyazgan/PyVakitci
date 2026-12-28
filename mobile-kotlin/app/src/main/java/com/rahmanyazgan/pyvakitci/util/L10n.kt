package com.rahmanyazgan.pyvakitci.util

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Multi-language (i18n) manager for PyVakitci Mobile.
 *
 * Supported languages (18): tr (default), en, de, zh, ja, ru, hi, it, es, fr, bn, pt, nb, sv, nl, az, id, ko.
 * [lang] is a Compose state, so updating it recomposes all readers without restarting the app.
 *
 * License rule: Turkish -> GPLv3_TR.html, all other languages -> GPLv3_EN.html.
 */
object L10n {

    /** Language code -> native display name (sorted alphabetically for the settings picker). */
    val SUPPORTED: LinkedHashMap<String, String> = linkedMapOf(
        "az" to "Azərbaycan dili",
        "id" to "Bahasa Indonesia",
        "de" to "Deutsch",
        "en" to "English",
        "es" to "Español",
        "fr" to "Français",
        "it" to "Italiano",
        "nl" to "Nederlands",
        "nb" to "Norsk",
        "pt" to "Português",
        "sv" to "Svenska",
        "tr" to "Türkçe",
        "ru" to "Русский",
        "hi" to "हिन्दी",
        "bn" to "বাংলা",
        "zh" to "中文",
        "ja" to "日本語",
        "ko" to "한국어",
    )

    /** Fixed column order for the translation [TABLE]. */
    private val CODES = listOf(
        "tr", "en", "de", "zh", "ja", "ru", "hi", "it", "es",
        "fr", "bn", "pt", "nb", "sv", "nl", "az", "id", "ko"
    )

    private const val PREFS_NAME = "pyvakitci_mobile_prefs"
    const val KEY_LANGUAGE = "language"

    var lang: String by mutableStateOf("tr")
        private set

    @Volatile
    private var initialized = false

    /** Loads the persisted language or falls back to the system locale. */
    fun init(context: Context) {
        if (initialized) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        lang = normalize(sp.getString(KEY_LANGUAGE, null) ?: detectSystemLanguage())
        initialized = true
    }

    /** Updates and persists the selected language code. */
    fun setLanguage(context: Context, code: String) {
        val c = normalize(code)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LANGUAGE, c).apply()
        lang = c
        initialized = true
    }

    fun detectSystemLanguage(): String = normalize(Locale.getDefault().language)

    private fun normalize(code: String): String {
        val raw = code.lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
        val c = when (raw) {
            "no", "nn" -> "nb"
            "in" -> "id"
            else -> raw
        }
        return if (c in CODES) c else "tr"
    }

    fun locale(): Locale = when (lang) {
        "tr" -> Locale("tr", "TR")
        "en" -> Locale.US
        "de" -> Locale.GERMANY
        "zh" -> Locale.SIMPLIFIED_CHINESE
        "ja" -> Locale.JAPAN
        "ru" -> Locale("ru", "RU")
        "hi" -> Locale("hi", "IN")
        "it" -> Locale.ITALY
        "es" -> Locale("es", "ES")
        "fr" -> Locale.FRANCE
        "bn" -> Locale("bn", "BD")
        "pt" -> Locale("pt", "BR")
        "nb" -> Locale("nb", "NO")
        "sv" -> Locale("sv", "SE")
        "nl" -> Locale("nl", "NL")
        "az" -> Locale("az", "AZ")
        "id" -> Locale("id", "ID")
        "ko" -> Locale.KOREA
        else -> Locale("tr", "TR")
    }

    /** License asset file: GPLv3_TR.html for Turkish, GPLv3_EN.html for all other languages. */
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

    /** Translates an internal Turkish prayer name (e.g. "İmsak", "Öğle") to the active language. */
    fun prayerName(name: String): String {
        val k = name.trim().lowercase(Locale("tr", "TR"))
        return TR_PRAYER_KEYS[k]?.let { t(it) } ?: name
    }

    /** Translates an Open-Meteo WMO weather code to the active language. */
    fun weather(code: Int): String = t(
        when (code) {
            0 -> "wc_0"
            1 -> "wc_1"
            2 -> "wc_2"
            3 -> "wc_3"
            45 -> "wc_45"
            48 -> "wc_48"
            51 -> "wc_51"
            53 -> "wc_53"
            55 -> "wc_55"
            56, 57 -> "wc_56"
            61 -> "wc_61"
            63 -> "wc_63"
            65 -> "wc_65"
            66, 67 -> "wc_66"
            71 -> "wc_71"
            73 -> "wc_73"
            75 -> "wc_75"
            77 -> "wc_77"
            80 -> "wc_80"
            81 -> "wc_81"
            82 -> "wc_82"
            85 -> "wc_85"
            86 -> "wc_86"
            95 -> "wc_95"
            96 -> "wc_96"
            99 -> "wc_99"
            else -> "wc_0"
        }
    )

    /** Translates a built-in sound resource key, or returns null if unknown. */
    fun soundName(raw: String): String? {
        val key = "snd_$raw"
        return if (TABLE.containsKey(key)) t(key) else null
    }

    // Column order: tr, en, de, zh, ja, ru, hi, it, es, fr, bn, pt, nb, sv, nl, az, id, ko
    private val TABLE: Map<String, Array<String>> = mapOf(
        // Bottom navigation
        "nav_vakit" to arrayOf("Vakit", "Times", "Zeiten", "时间", "時刻", "Время", "समय", "Orari", "Horarios", "Horaires", "ওয়াক্ত", "Horários", "Tider", "Tider", "Tijden", "Vaxt", "Jadwal", "시간"),
        "nav_hava" to arrayOf("Hava", "Weather", "Wetter", "天气", "天気", "Погода", "मौसम", "Meteo", "Clima", "Météo", "আবহাওয়া", "Tempo", "Vær", "Väder", "Weer", "Hava", "Cuaca", "날씨"),
        "nav_kible" to arrayOf("Kıble", "Qibla", "Qibla", "朝向", "キブラ", "Кибла", "क़िबला", "Qibla", "Alquibla", "Qibla", "কিবলা", "Qibla", "Qibla", "Qibla", "Qibla", "Qiblə", "Kiblat", "키블라"),
        "nav_sesler" to arrayOf("Sesler", "Sounds", "Töne", "声音", "サウンド", "Звуки", "ध्वनि", "Suoni", "Sonidos", "Sons", "শব্দ", "Sons", "Lyder", "Ljud", "Geluid", "Səslər", "Suara", "소리"),
        "nav_ayarlar" to arrayOf("Ayarlar", "Settings", "Einstellungen", "设置", "設定", "Настройки", "सेटिंग्स", "Impostazioni", "Ajustes", "Paramètres", "সেটিংস", "Configurações", "Innstillinger", "Inställningar", "Instellingen", "Ayarlar", "Pengaturan", "설정"),

        // Prayer names
        "p_imsak" to arrayOf("İmsak", "Fajr", "Fadschr", "晨礼", "ファジュル", "Фаджр", "फ़ज्र", "Fajr", "Fajr", "Fajr", "ফজর", "Fajr", "Fajr", "Fajr", "Fajr", "İmsak", "Subuh", "파즈르"),
        "p_sabah" to arrayOf("Sabah", "Fajr", "Fadschr", "晨礼", "ファジュル", "Фаджр", "फ़ज्र", "Fajr", "Fajr", "Fajr", "ফজর", "Fajr", "Fajr", "Fajr", "Fajr", "Sübh", "Subuh", "파즈르"),
        "p_gunes" to arrayOf("Güneş", "Sunrise", "Sonnenaufgang", "日出", "日の出", "Восход", "सूर्योदय", "Alba", "Amanecer", "Lever du soleil", "সূর্যোদয়", "Nascer do Sol", "Soloppgang", "Soluppgång", "Zonsopgang", "Günəş", "Terbit", "일출"),
        "p_ogle" to arrayOf("Öğle", "Dhuhr", "Dhuhr", "晌礼", "ズフル", "Зухр", "ज़ुहर", "Dhuhr", "Dhuhr", "Dhuhr", "যোহর", "Dhuhr", "Dhuhr", "Dhuhr", "Dhuhr", "Zöhr", "Dzuhur", "주흐르"),
        "p_ikindi" to arrayOf("İkindi", "Asr", "Asr", "晡礼", "アスル", "Аср", "असर", "Asr", "Asr", "Asr", "আসর", "Asr", "Asr", "Asr", "Asr", "Əsr", "Ashar", "아스르"),
        "p_aksam" to arrayOf("Akşam", "Maghrib", "Maghrib", "昏礼", "マグリブ", "Магриб", "मग़रिब", "Maghrib", "Maghrib", "Maghrib", "মাগরিব", "Maghrib", "Maghrib", "Maghrib", "Maghrib", "Məğrib", "Maghrib", "마그립"),
        "p_yatsi" to arrayOf("Yatsı", "Isha", "Ischa", "宵礼", "イシャー", "Иша", "इशा", "Isha", "Isha", "Isha", "ইশা", "Isha", "Isha", "Isha", "Isha", "İşa", "Isya", "이샤"),
        "p_dua" to arrayOf("Dua", "Dua", "Dua", "杜阿", "ドゥアー", "Дуа", "अज़ान की दुआ", "Supplica dopo l'Adhan", "Súplica tras el Adhan", "Invocation après l'Adhan", "আজানের দোয়া", "Súplica após o Adhan", "Dua", "Dua", "Dua", "Dua", "Doa", "두아"),
        "p_sela" to arrayOf("Sela", "Sala", "Sala", "赞礼", "サラー", "Сала", "जुमा सला", "Salat del Venerdì", "Sala del Viernes", "Prière du Vendredi", "জুমার সালাত", "Sela de Sexta-feira", "Sala", "Sala", "Sala", "Sala", "Sela", "살라"),

        // Remaining time
        "rem_time" to arrayOf("Kalan Süre", "Remaining Time", "Verbleibende Zeit", "剩余时间", "残り時間", "Оставшееся время", "शेष समय", "Tempo Rimanente", "Tiempo Restante", "Temps Restant", "বাকি সময়", "Tempo Restante", "Gjenstående tid", "Återstående tid", "Resterende tijd", "Qalan vaxt", "Sisa Waktu", "남은 시간"),
        "rem_imsak" to arrayOf("İmsak'a Kalan", "Until Fajr", "Bis Fadschr", "距晨礼还有", "ファジュルまで", "До Фаджра", "फ़ज्र तक शेष", "Al Fajr", "Para Fajr", "Avant Fajr", "ফজর পর্যন্ত বাকি", "Para Fajr", "Til Fajr", "Till Fajr", "Tot Fajr", "İmsaka qalan", "Menuju Subuh", "파즈르까지"),
        "rem_gunes" to arrayOf("Güneş'e Kalan", "Until Sunrise", "Bis Sonnenaufgang", "距日出还有", "日の出まで", "До восхода", "सूर्योदय तक शेष", "All'Alba", "Para Amanecer", "Avant Lever", "সূর্যোদয় পর্যন্ত বাকি", "Para Nascer do Sol", "Til soloppgang", "Till soluppgång", "Tot zonsopgang", "Günəşə qalan", "Menuju Terbit", "일출까지"),
        "rem_ogle" to arrayOf("Öğle'ye Kalan", "Until Dhuhr", "Bis Dhuhr", "距晌礼还有", "ズフルまで", "До Зухра", "ज़ुहर तक शेष", "Al Dhuhr", "Para Dhuhr", "Avant Dhuhr", "যোহর পর্যন্ত বাকি", "Para Dhuhr", "Til Dhuhr", "Till Dhuhr", "Tot Dhuhr", "Zöhrə qalan", "Menuju Dzuhur", "주흐르까지"),
        "rem_ikindi" to arrayOf("İkindi'ye Kalan", "Until Asr", "Bis Asr", "距晡礼还有", "アスルまで", "До Асра", "असर तक शेष", "All'Asr", "Para Asr", "Avant Asr", "আসর পর্যন্ত বাকি", "Para Asr", "Til Asr", "Till Asr", "Tot Asr", "Əsrə qalan", "Menuju Ashar", "아스르까지"),
        "rem_aksam" to arrayOf("Akşam'a Kalan", "Until Maghrib", "Bis Maghrib", "距昏礼还有", "マグリブまで", "До Магриба", "मग़रिब तक शेष", "Al Maghrib", "Para Maghrib", "Avant Maghrib", "মাগরিব পর্যন্ত বাকি", "Para Maghrib", "Til Maghrib", "Till Maghrib", "Tot Maghrib", "Məğribə qalan", "Menuju Maghrib", "마그립까지"),
        "rem_yatsi" to arrayOf("Yatsı'ya Kalan", "Until Isha", "Bis Ischa", "距宵礼还有", "イシャーまで", "До Иши", "इशा तक शेष", "All'Isha", "Para Isha", "Avant Isha", "ইশা পর্যন্ত বাকি", "Para Isha", "Til Isha", "Till Isha", "Tot Isha", "İşaya qalan", "Menuju Isya", "이샤까지"),

        // Home screen
        "h_time_of" to arrayOf("%s VAKTİ", "%s TIME", "%s-ZEIT", "%s时间", "%sの時間", "ВРЕМЯ: %s", "%s का समय", "ORA DI %s", "HORA DE %s", "HEURE DE %s", "%s এর সময়", "HORA DE %s", "%s-TID", "%s-TID", "%s-TIJD", "%s VAXTI", "WAKTU %s", "%s 시간"),
        "h_source" to arrayOf("Kaynak: diyanet.gov.tr", "Source: diyanet.gov.tr", "Quelle: diyanet.gov.tr", "来源：diyanet.gov.tr", "出典: diyanet.gov.tr", "Источник: diyanet.gov.tr", "स्रोत: diyanet.gov.tr", "Fonte: diyanet.gov.tr", "Fuente: diyanet.gov.tr", "Source : diyanet.gov.tr", "উৎস: diyanet.gov.tr", "Fonte: diyanet.gov.tr", "Kilde: diyanet.gov.tr", "Källa: diyanet.gov.tr", "Bron: diyanet.gov.tr", "Mənbə: diyanet.gov.tr", "Sumber: diyanet.gov.tr", "출처: diyanet.gov.tr"),
        "monthly_times" to arrayOf("Yıllık Vakitler", "Yearly Times", "Jahreszeiten", "年度时间", "年間時刻", "На год", "वार्षिक समय", "Orari Annuali", "Horarios Anuales", "Horaires Annuels", "বার্ষিক সময়সূচি", "Horários Anuais", "Årstider", "Årstider", "Jaartijden", "İllik Vaxtlar", "Jadwal Tahunan", "연간 시간"),
        "monthly_times_title" to arrayOf("Yıllık Namaz Vakitleri", "Yearly Prayer Times", "Jährliche Gebetszeiten", "年度礼拜时间", "年間礼拝時刻", "Расписание намаза на год", "वार्षिक नमाज़ समय", "Orari di Preghiera Annuali", "Horarios de Oración Anuales", "Horaires de Prière Annuels", "বার্ষিক নামাজের সময়সূচি", "Horários de Oração Anuais", "Årlige bønnetider", "Årliga bönetider", "Jaarlijkse gebedstijden", "İllik Namaz Vaxtları", "Jadwal Salat Tahunan", "연간 예배 시간"),
        "monthly_date" to arrayOf("Tarih", "Date", "Datum", "日期", "日付", "Дата", "तारीख", "Data", "Fecha", "Date", "তারিখ", "Data", "Dato", "Datum", "Datum", "Tarix", "Tanggal", "날짜"),
        "monthly_empty" to arrayOf("Kayıtlı yıllık vakit bulunamadı", "No yearly times found", "Keine jährlichen Zeiten gefunden", "未找到已保存的年度时间", "保存された年間時刻がありません", "Сохранённое расписание на год не найдено", "कोई वार्षिक समय नहीं मिला", "Nessun orario annuale trovato", "No se encontraron horarios anuales", "Aucun horaire annuel trouvé", "কোনো বার্ষিক সময়সূচি পাওয়া যায়নি", "Nenhum horário anual encontrado", "Ingen årlige tider funnet", "Inga årliga tider hittades", "Geen jaarlijkse tijden gevonden", "Yadda saxlanılmış illik vaxt tapılmadı", "Jadwal tahunan tidak ditemukan", "저장된 연간 시간이 없습니다"),

        // Weather
        "w_feels" to arrayOf("Hissedilen", "Feels like", "Gefühlt", "体感", "体感", "Ощущается", "महसूस", "Percepita", "Sensación", "Ressenti", "অনুভূত", "Sensação", "Føles som", "Känns som", "Gevoelstemp.", "Hiss olunan", "Terasa seperti", "체감 온도"),
        "w_humidity" to arrayOf("Nem Oranı", "Humidity", "Feuchtigkeit", "湿度", "湿度", "Влажность", "आर्द्रता", "Umidità", "Humedad", "Humidité", "আর্দ্রতা", "Umidade", "Luftfuktighet", "Luftfuktighet", "Luchtvochtigheid", "Rütubət", "Kelembapan", "습도"),
        "w_wind" to arrayOf("Rüzgâr", "Wind", "Wind", "风速", "風速", "Ветер", "हवा", "Vento", "Viento", "Vent", "বাতাস", "Vento", "Vind", "Vind", "Wind", "Külək", "Angin", "바람"),
        "w_wind_unit" to arrayOf("km/s", "km/h", "km/h", "公里/时", "km/h", "км/ч", "km/h", "km/h", "km/h", "km/h", "কিমি/ঘণ্টা", "km/h", "km/t", "km/h", "km/u", "km/saat", "km/jam", "km/h"),
        "w_forecast" to arrayOf("5 GÜNLÜK TAHMİN", "5-DAY FORECAST", "5-TAGE-PROGNOSE", "5 天天气预报", "5日間天気予報", "ПРОГНОЗ НА 5 ДНЕЙ", "5 दिवसीय पूर्वानुमान", "PREVISIONI A 5 GIORNI", "PRONÓSTICO DE 5 DÍAS", "PRÉVISIONS SUR 5 JOURS", "৫ দিনের পূর্বাভাস", "PREVISÃO DE 5 DIAS", "5-DAGERSVARSEL", "5-DAGARSPROGNOS", "5-DAAGSE VERWACHTING", "5 GÜNLÜK PROQNOZ", "PRAKIRAAN 5 HARI", "5일 일기 예보"),
        "w_today" to arrayOf("Bugün", "Today", "Heute", "今天", "今日", "Сегодня", "आज", "Oggi", "Hoy", "Aujourd'hui", "আজ", "Hoje", "I dag", "Idag", "Vandaag", "Bu gün", "Hari Ini", "오늘"),
        "w_high" to arrayOf("En Yüksek", "High", "Max", "最高", "最高", "Макс", "अधिकतम", "Max", "Máx", "Max", "সর্বোচ্চ", "Máx", "Maks", "Max", "Max", "Maks", "Maks", "최고"),
        "w_low" to arrayOf("En Düşük", "Low", "Min", "最低", "最低", "Мин", "न्यूनतम", "Min", "Mín", "Min", "সর্বনিম্ন", "Mín", "Min", "Min", "Min", "Min", "Min", "최저"),
        "w_refresh" to arrayOf("Yenile", "Refresh", "Aktualisieren", "刷新", "更新", "Обновить", "ताज़ा करें", "Aggiorna", "Actualizar", "Actualiser", "রিফ্রেশ", "Atualizar", "Oppdater", "Uppdatera", "Vernieuwen", "Yenilə", "Muat Ulang", "새로고침"),
        "w_auto_sync" to arrayOf("Oto. Yenile", "Auto Sync", "Auto-Sync", "自动同步", "自動同期", "Автосинк", "ऑटो सिंक", "Auto-Sinc", "Auto-Sinc", "Synchro Auto", "অটো সিঙ্ক", "Sinc. Auto", "Auto-synk", "Autosynk", "Auto-sync", "Avto Yenilə", "Sink. Auto", "자동 동기화"),
        "w_auto_sync_on_tip" to arrayOf("Otomatik yenileme açık (saatte 1). Kapatmak için dokunun.", "Auto-sync enabled (every 1 hour). Tap to disable.", "Auto-Sync aktiv (stündlich). Zum Deaktivieren tippen.", "自动同步已开启（每小时一次）。轻触关闭。", "自動同期オン（1時間ごと）。タップしてオフにします。", "Автосинхронизация включена (раз в час). Нажмите, чтобы выключить.", "ऑटो-सिंक चालू है (हर 1 घंटे)। बंद करने के लिए टैप करें।", "Sincronizzazione automatica attiva (ogni ora). Tocca per disattivare.", "Sincronización automática activa (cada hora). Toca para desactivar.", "Synchronisation auto activée (chaque heure). Touchez pour désactiver.", "অটো-সিঙ্ক চালু আছে (প্রতি ১ ঘণ্টায়)। বন্ধ করতে ট্যাপ করুন।", "Sincronização automática ativada (a cada 1 hora). Toque para desativar.", "Automatisk synkronisering på (hver time). Trykk for å slå av.", "Automatisk synkronisering på (varje timme). Tryck för att stänga av.", "Automatisch synchroniseren aan (elk uur). Tik om uit te schakelen.", "Avtomatik yeniləmə açıqdır (saatda 1 dəfə). Söndürmək üçün toxunun.", "Sinkronisasi otomatis aktif (setiap 1 jam). Ketuk untuk menonaktifkan.", "자동 동기화가 켜졌습니다 (1시간마다). 끄려면 탭하세요."),
        "w_auto_sync_off_tip" to arrayOf("Otomatik yenileme kapalı. Açıldığında hava durumu saatte bir yenilenir.", "Auto-sync disabled. When enabled, weather refreshes every hour.", "Auto-Sync deaktiviert. Wenn aktiv, wird das Wetter stündlich aktualisiert.", "自动同步已关闭。开启后每小时自动刷新天气。", "自動同期オフ。オンにすると1時間ごとに天気を更新します。", "Автосинхронизация выключена. При включении погода обновляется каждый час.", "ऑटो-सिंक बंद है। चालू करने पर मौसम हर घंटे ताज़ा होगा।", "Sincronizzazione automatica disattivata. Se attiva, il meteo si aggiorna ogni ora.", "Sincronización automática desactivada. Al activarla, el clima se actualiza cada hora.", "Synchronisation auto désactivée. Activée, la météo s'actualise chaque heure.", "অটো-সিঙ্ক বন্ধ আছে। চালু করলে প্রতি ঘণ্টায় আবহাওয়া আপডেট হবে।", "Sincronização automática desativada. Quando ativada, o tempo atualiza a cada hora.", "Automatisk synkronisering av. Når på, oppdateres været hver time.", "Automatisk synkronisering av. När den är på uppdateras vädret varje timme.", "Automatisch synchroniseren uit. Indien aan wordt het weer elk uur vernieuwd.", "Avtomatik yeniləmə söndürülüb. Açıldıqda hava saatda bir yenilənir.", "Sinkronisasi otomatis mati. Jika aktif, cuaca diperbarui setiap jam.", "자동 동기화가 꺼졌습니다. 켜면 매시간 날씨가 새로고침됩니다."),
        "w_time" to arrayOf("Saat: %s", "Time: %s", "Uhr: %s", "时间: %s", "時刻: %s", "Время: %s", "समय: %s", "Ora: %s", "Hora: %s", "Heure : %s", "সময়: %s", "Hora: %s", "Kl.: %s", "Tid: %s", "Tijd: %s", "Saat: %s", "Waktu: %s", "시간: %s"),
        "wc_0" to arrayOf("Açık", "Clear sky", "Klarer Himmel", "晴朗", "快晴", "Ясно", "साफ़ आसमान", "Cielo sereno", "Cielo despejado", "Ciel dégagé", "পরিষ্কার আকাশ", "Céu limpo", "Klar himmel", "Klar himmel", "Heldere hemel", "Açıq səma", "Cerah", "맑음"),
        "wc_1" to arrayOf("Az Bulutlu", "Mainly clear", "Überwiegend klar", "大部晴朗", "ほぼ快晴", "Преимущественно ясно", "अधिकांशतः साफ़", "Prevalentemente sereno", "Mayormente despejado", "Principalement dégagé", "বেশিরভাগ পরিষ্কার", "Predominantemente limpo", "Hovedsakelig klart", "Mestadels klart", "Overwegend helder", "Əsasən açıq", "Cerah berawan", "대체로 맑음"),
        "wc_2" to arrayOf("Parçalı Bulutlu", "Partly cloudy", "Teilweise bewölkt", "局部多云", "晴れ時々曇り", "Переменная облачность", "आंशिक रूप से बादल", "Parzialmente nuvoloso", "Parcialmente nublado", "Partiellement nuageux", "আংশিক মেঘলা", "Parcialmente nublado", "Delvis skyet", "Delvis molnigt", "Gedeeltelijk bewolkt", "Dəyişkən buludlu", "Berawan sebagian", "구름 조금"),
        "wc_3" to arrayOf("Çok Bulutlu", "Overcast", "Bedeckt", "阴天", "曇り", "Пасмурно", "घने बादल", "Coperto", "Nublado", "Couvert", "মেঘাচ্ছন্ন", "Encoberto", "Overskyet", "Mulet", "Bewolkt", "Buludlu", "Mendung", "흐림"),
        "wc_45" to arrayOf("Sisli", "Foggy", "Nebel", "有雾", "霧", "Туман", "कोहरा", "Nebbia", "Niebla", "Brouillard", "কুয়াশা", "Nevoeiro", "Tåke", "Dimma", "Mist", "Dumanlı", "Berkabut", "안개"),
        "wc_48" to arrayOf("Kırağılı Sis", "Depositing rime fog", "Raureifnebel", "白霜雾", "着氷性の霧", "Изморозь", "पाला कोहरा", "Nebbia con brina", "Niebla con escarcha", "Brouillard givrant", "হিম কুয়াশা", "Nevoeiro com geada", "Rimtåke", "Rimfrostdimma", "Aanvriezende mist", "Qırovlu duman", "Kabut beku", "서리 안개"),
        "wc_51" to arrayOf("Hafif Çisenti", "Light drizzle", "Leichter Nieselregen", "微毛毛雨", "弱い霧雨", "Легкая морось", "हल्की बूंदाबांदी", "Pioviggine leggera", "Llovizna ligera", "Bruine légère", "হালকা গুঁড়ি গুঁড়ি বৃষ্টি", "Garoa leve", "Lett yr", "Lätt duggregn", "Lichte motregen", "Yüngül çiskin", "Gerimis ringan", "약한 이슬비"),
        "wc_53" to arrayOf("Orta Çisenti", "Moderate drizzle", "Mäßiger Nieselregen", "毛毛雨", "霧雨", "Умеренная морось", "मध्यम बूंदाबांदी", "Pioviggine moderata", "Llovizna moderada", "Bruine modérée", "মাঝারি গুঁড়ি গুঁড়ি বৃষ্টি", "Garoa moderada", "Moderat yr", "Måttligt duggregn", "Matige motregen", "Orta çiskin", "Gerimis sedang", "보통 이슬비"),
        "wc_55" to arrayOf("Yoğun Çisenti", "Dense drizzle", "Dichter Nieselregen", "稠密毛毛雨", "強い霧雨", "Густая морось", "घनी बूंदाबांदी", "Pioviggine fitta", "Llovizna densa", "Bruine dense", "ঘন গুঁড়ি গুঁড়ি বৃষ্টি", "Garoa densa", "Tett yr", "Tätt duggregn", "Dichte motregen", "Sıx çiskin", "Gerimis lebat", "강한 이슬비"),
        "wc_56" to arrayOf("Dondurucu Çisenti", "Freezing drizzle", "Gefrierender Nieselregen", "冻毛毛雨", "着氷性の霧雨", "Замерзающая морось", "बर्फ़ीली बूंदाबांदी", "Pioviggine congelantesi", "Llovizna helada", "Bruine verglaçante", "হিমায়িত গুঁড়ি গুঁড়ি বৃষ্টি", "Garoa congelante", "Underkjølt yr", "Underkylt duggregn", "Aanvriezende motregen", "Dondurucu çiskin", "Gerimis membeku", "어는 이슬비"),
        "wc_61" to arrayOf("Hafif Yağmurlu", "Slight rain", "Leichter Regen", "小雨", "弱い雨", "Небольшой дождь", "हल्की बारिश", "Pioggia debole", "Lluvia ligera", "Pluie légère", "হালকা বৃষ্টি", "Chuva fraca", "Lett regn", "Lätt regn", "Lichte regen", "Yüngül yağış", "Hujan ringan", "약한 비"),
        "wc_63" to arrayOf("Yağmurlu", "Moderate rain", "Mäßiger Regen", "中雨", "雨", "Дождь", "बारिश", "Pioggia moderata", "Lluvia moderada", "Pluie modérée", "বৃষ্টি", "Chuva moderada", "Moderat regn", "Måttligt regn", "Matige regen", "Orta yağış", "Hujan sedang", "보통 비"),
        "wc_65" to arrayOf("Kuvvetli Yağmur", "Heavy rain", "Starker Regen", "大雨", "強い雨", "Сильный дождь", "भारी बारिश", "Pioggia forte", "Lluvia fuerte", "Forte pluie", "ভারী বৃষ্টি", "Chuva forte", "Kraftig regn", "Kraftigt regn", "Zware regen", "Güclü yağış", "Hujan lebat", "강한 비"),
        "wc_66" to arrayOf("Dondurucu Yağmur", "Freezing rain", "Gefrierender Regen", "冻雨", "着氷性の雨", "Ледяной дождь", "बर्फ़ीली बारिश", "Pioggia congelantesi", "Lluvia helada", "Pluie verglaçante", "হিমায়িত বৃষ্টি", "Chuva congelante", "Underkjølt regn", "Underkylt regn", "IJzel", "Dondurucu yağış", "Hujan membeku", "어는 비"),
        "wc_71" to arrayOf("Hafif Kar", "Slight snow", "Leichter Schneefall", "小雪", "弱い雪", "Небольшой снег", "हल्की बर्फबारी", "Neve debole", "Nieve ligera", "Neige légère", "হালকা তুষারপাত", "Neve fraca", "Lett snøfall", "Lätt snöfall", "Lichte sneeuwval", "Yüngül qar", "Salju ringan", "약한 눈"),
        "wc_73" to arrayOf("Kar Yağışlı", "Moderate snow", "Mäßiger Schneefall", "中雪", "雪", "Снегопад", "बर्फबारी", "Nevicata", "Nieve moderada", "Chute de neige", "তুষারপাত", "Neve moderada", "Moderat snøfall", "Måttligt snöfall", "Matige sneeuwval", "Orta qar", "Salju sedang", "보통 눈"),
        "wc_75" to arrayOf("Yoğun Kar", "Heavy snow", "Starker Schneefall", "大雪", "強い雪", "Сильный снегопад", "भारी बर्फबारी", "Forte nevicata", "Nieve intensa", "Forte neige", "ভারী তুষারপাত", "Neve forte", "Kraftig snøfall", "Kraftigt snöfall", "Zware sneeuwval", "Güclü qar", "Salju lebat", "강한 눈"),
        "wc_77" to arrayOf("Kar Taneleri", "Snow grains", "Griesel", "雪粒", "細氷", "Снежные зерна", "बर्फ़ के कण", "Granelli di neve", "Granos de nieve", "Grains de neige", "তুষার কণা", "Grãos de neve", "Snøkorn", "Snökorn", "Sneeuwkorrels", "Qar dənələri", "Butiran salju", "싸락눈"),
        "wc_80" to arrayOf("Hafif Sağanak", "Slight rain showers", "Leichter Schauer", "微阵雨", "にわか雨", "Кратковременный дождь", "हल्की बौछारें", "Rovescio leggero", "Chubascos ligeros", "Averses légères", "হালকা পশলা বৃষ্টি", "Pancadas leves", "Lette regnbyger", "Lätta regnskurar", "Lichte regenbuien", "Yüngül leysan", "Hujan lokal ringan", "약한 소나기"),
        "wc_81" to arrayOf("Orta Sağanak", "Moderate rain showers", "Mäßiger Schauer", "阵雨", "強いにわか雨", "Ливень", "बौछारें", "Rovescio moderato", "Chubascos", "Averses", "পশলা বৃষ্টি", "Pancadas de chuva", "Moderate regnbyger", "Måttliga regnskurar", "Matige regenbuien", "Orta leysan", "Hujan lokal sedang", "보통 소나기"),
        "wc_82" to arrayOf("Şiddetli Sağanak", "Violent rain showers", "Heftiger Schauer", "暴阵雨", "激しいにわか雨", "Сильный ливень", "भीषण बौछारें", "Rovescio violento", "Chubascos violentos", "Violentes averses", "প্রবল বৃষ্টিপাত", "Pancadas violentas", "Kraftige regnbyger", "Kraftiga regnskurar", "Hevige regenbuien", "Güclü leysan", "Hujan lokal sangat lebat", "강한 소나기"),
        "wc_85" to arrayOf("Hafif Kar Sağanağı", "Slight snow showers", "Leichter Schneeschauer", "小阵雪", "にわか雪", "Снежный заряд", "हल्की बर्फ़ीली बौछारें", "Rovescio di neve debole", "Chubascos de nieve ligeros", "Averses de neige légères", "হালকা তুষারঝড়", "Pancadas de neve leves", "Lette snøbyger", "Lätta snöbyar", "Lichte sneeuwbuien", "Yüngül qar leysanı", "Hujan salju ringan", "약한 소낙눈"),
        "wc_86" to arrayOf("Yoğun Kar Sağanağı", "Heavy snow showers", "Starker Schneeschauer", "大阵雪", "激しいにわか雪", "Сильный снежный заряд", "भारी बर्फ़ीली बौछारें", "Rovescio di neve forte", "Chubascos de nieve intensos", "Fortes averses de neige", "ভারী তুষারঝড়", "Pancadas de neve fortes", "Kraftige snøbyger", "Kraftiga snöbyar", "Zware sneeuwbuien", "Güclü qar leysanı", "Hujan salju lebat", "강한 소낙눈"),
        "wc_95" to arrayOf("Gök Gürültülü Fırtına", "Thunderstorm", "Gewitter", "雷阵雨", "雷雨", "Гроза", "गरज के साथ तूफ़ान", "Temporale", "Tormenta eléctrica", "Orage", "বজ্রপাতসহ ঝড়", "Trovoada", "Tordenvær", "Åskväder", "Onweer", "Şimşəkli tufan", "Badai petir", "뇌우"),
        "wc_96" to arrayOf("Dolu Fırtınası", "Thunderstorm with hail", "Gewitter mit Hagel", "雷阵雨伴有冰雹", "雹を伴う雷雨", "Гроза с градом", "ओलों के साथ तूफ़ान", "Temporale con grandine", "Tormenta con granizo", "Orage avec grêle", "শিলাবৃষ্টিসহ ঝড়", "Trovoada com granizo", "Tordenvær med hagl", "Åskväder med hagel", "Onweer met hagel", "Dolu ilə tufan", "Badai petir disertai hujan es", "우박을 동반한 뇌우"),
        "wc_99" to arrayOf("Şiddetli Dolu Fırtınası", "Heavy thunderstorm with hail", "Schweres Hagelgewitter", "强雷阵雨伴有强冰雹", "激しい雹を伴う雷雨", "Сильная гроза с градом", "भारी ओलों के साथ तूफ़ान", "Forte temporale con grandine", "Tormenta severa con granizo", "Violent orage de grêle", "ভারী শিলাবৃষ্টিসহ তীব্র ঝড়", "Trovoada severa com granizo", "Kraftig tordenvær med hagl", "Kraftigt åskväder med hagel", "Zwaar onweer met hagel", "Güclü dolu ilə tufan", "Badai petir hebat disertai hujan es", "강한 우박을 동반한 뇌우"),

        // Qibla
        "q_title" to arrayOf("Kıble Pusulası", "Qibla Compass", "Qibla-Kompass", "基卜拉罗盘", "キブラコンパス", "Компас Киблы", "क़िबला कम्पास", "Bussola Qibla", "Brújula Alquibla", "Boussole Qibla", "কিবলা কম্পাস", "Bússola Qibla", "Qibla-kompass", "Qibla-kompass", "Qibla-kompas", "Qiblə Kompası", "Kompas Kiblat", "키블라 나침반"),
        "q_live_gps" to arrayOf("Canlı GPS", "Live GPS", "Live-GPS", "实时GPS", "ライブGPS", "GPS онлайн", "लाइव जीपीएस", "GPS in tempo reale", "GPS en Vivo", "GPS en direct", "লাইভ জিপিএস", "GPS em Tempo Real", "Sanntids-GPS", "Live-GPS", "Live GPS", "Canlı GPS", "GPS Langsung", "실시간 GPS"),
        "q_saved_loc" to arrayOf("Kayıtlı Konum", "Saved Location", "Gespeicherter Ort", "已保存位置", "保存済みの位置", "Сохранённое место", "सहेजा गया स्थान", "Posizione salvata", "Ubicación Guardada", "Position enregistrée", "সংরক্ষিত অবস্থান", "Localização Salva", "Lagret posisjon", "Sparad plats", "Opgeslagen locatie", "Yadda saxlanılan məkan", "Lokasi Tersimpan", "저장된 위치"),
        "q_live_gps_loc" to arrayOf("Canlı GPS Konumu", "Live GPS Location", "Live-GPS-Standort", "实时GPS位置", "ライブGPS位置", "Текущее GPS-местоположение", "लाइव जीपीएस स्थान", "Posizione GPS in tempo reale", "Ubicación GPS en Vivo", "Position GPS en direct", "লাইভ জিপিএস অবস্থান", "Localização GPS em Tempo Real", "Sanntids GPS-posisjon", "Live GPS-plats", "Live GPS-locatie", "Canlı GPS Məkanı", "Lokasi GPS Langsung", "실시간 GPS 위치"),
        "q_coord" to arrayOf("Koordinat: %.4f° K, %.4f° D", "Coordinates: %.4f° N, %.4f° E", "Koordinaten: %.4f° N, %.4f° O", "坐标：北纬 %.4f°，东经 %.4f°", "座標: 北緯 %.4f°, 東経 %.4f°", "Координаты: %.4f° с. ш., %.4f° в. д.", "निर्देशांक: %.4f° उ, %.4f° पू", "Coordinate: %.4f° N, %.4f° E", "Coordenadas: %.4f° N, %.4f° E", "Coordonnées : %.4f° N, %.4f° E", "স্থানাঙ্ক: %.4f° উ, %.4f° পূ", "Coordenadas: %.4f° N, %.4f° L", "Koordinater: %.4f° N, %.4f° Ø", "Koordinater: %.4f° N, %.4f° Ö", "Coördinaten: %.4f° N, %.4f° O", "Koordinatlar: %.4f° Şm, %.4f° Ş", "Koordinat: %.4f° LU, %.4f° BT", "좌표: 북위 %.4f°, 동경 %.4f°"),
        "q_banner" to arrayOf("✦ KIBLEYE YÖNELDİNİZ ✦", "✦ YOU ARE FACING THE QIBLA ✦", "✦ SIE SIND ZUR QIBLA AUSGERICHTET ✦", "✦ 您已面向基卜拉 ✦", "✦ キブラの方向を向いています ✦", "✦ ВЫ ОБРАЩЕНЫ К КИБЛЕ ✦", "✦ आप क़िबला की दिशा में हैं ✦", "✦ SEI RIVOLTO VERSO LA QIBLA ✦", "✦ ESTÁS ORIENTADO A LA ALQUIBLA ✦", "✦ VOUS ÊTES FACE À LA QIBLA ✦", "✦ আপনি কিবলার দিকে মুখ করে আছেন ✦", "✦ VOCÊ ESTÁ VOLTADO PARA A QIBLA ✦", "✦ DU VENDER MOT QIBLA ✦", "✦ DU ÄR VÄND MOT QIBLA ✦", "✦ U STAAT RICHTING DE QIBLA ✦", "✦ QİBLƏYƏ DOĞRU YÖNƏLDİNİZ ✦", "✦ ANDA MENGHADAP KIBLAT ✦", "✦ 키블라 방향을 향하고 있습니다 ✦"),
        "q_on_dir" to arrayOf("Kıble Yönündesiniz", "You Are Facing the Qibla", "Sie sind zur Qibla ausgerichtet", "您正面向基卜拉", "キブラの方向です", "Вы смотрите на Киблу", "क़िबला दिशा पर", "In Direzione Qibla", "En Dirección a la Alquibla", "Dans la direction de la Qibla", "কিবলার দিকে", "Na Direção da Qibla", "Du vender mot Qibla", "Du är vänd mot Qibla", "U staat richting de Qibla", "Qiblə İstiqamətindəsiniz", "Anda Menghadap Kiblat", "키블라 방향입니다"),
        "q_angle" to arrayOf("Kıble Açısı: %d°", "Qibla Angle: %d°", "Qibla-Winkel: %d°", "基卜拉角度：%d°", "キブラ角度: %d°", "Угол Киблы: %d°", "क़िबला कोण: %d°", "Angolo Qibla: %d°", "Ángulo de Alquibla: %d°", "Angle de la Qibla : %d°", "কিবলা কোণ: %d°", "Ângulo da Qibla: %d°", "Qibla-vinkel: %d°", "Qibla-vinkel: %d°", "Qibla-hoek: %d°", "Qiblə Bucağı: %d°", "Sudut Kiblat: %d°", "키블라 각도: %d°"),
        "q_desc_aligned" to arrayOf("Cihaz şu an tam Kâbe istikametindedir.", "Your device is pointing exactly toward the Kaaba.", "Ihr Gerät zeigt jetzt genau in Richtung Kaaba.", "设备现在正对克尔白方向。", "端末は現在カアバの方向を正確に向いています。", "Устройство направлено точно на Каабу.", "फ़ोन क़िबला की दिशा में संरेखित है!", "Telefono allineato con la Qibla!", "¡El teléfono está orientado hacia la Alquibla!", "Téléphone aligné avec la Qibla !", "ফোনটি কিবলার দিকে সারিবদ্ধ হয়েছে!", "Telefone alinhado com a Qibla!", "Enheten peker nå nøyaktig mot Kaba.", "Din enhet pekar nu exakt mot Kaba.", "Uw apparaat wijst nu precies richting de Kaäba.", "Cihaz hazırda tam Kəbə istiqamətindədir.", "Perangkat Anda kini mengarah tepat ke Kakbah.", "기기가 현재 카바 방향을 정확히 가리키고 있습니다."),
        "q_desc_turn" to arrayOf("Cihazı yatay tutup altın ibre tepeye gelene kadar dönünüz.", "Hold your device flat and turn until the golden needle points up.", "Halten Sie das Gerät waagerecht und drehen Sie es, bis die goldene Nadel nach oben zeigt.", "请将设备水平放置并转动，直到金色指针指向上方。", "端末を水平に持ち、金色の針が上を向くまで回してください。", "Держите устройство горизонтально и поворачивайте, пока золотая стрелка не укажет вверх.", "फ़ोन को हरी रेखा के साथ संरेखित होने तक घुमाएं", "Ruota il telefono finché non si allinea con la linea verde", "Gire su teléfono hasta alinearlo con la línea verde", "Tournez votre téléphone pour l'aligner avec la ligne verte", "সবুজ লাইনের সাথে না মেলা পর্যন্ত ফোনটি ঘোরান", "Gire o telefone até alinhar com a linha verde", "Hold enheten vannrett og snu til den gylne nålen peker oppover.", "Håll enheten plant och vrid tills den gyllene nålen pekar uppåt.", "Houd uw apparaat vlak en draai tot de gouden naald omhoog wijst.", "Cihazı üfüqi tutun və qızılı əqrəb yuxarıya gələnə qədər fırladın.", "Pegang perangkat mendatar dan putar hingga jarum emas menunjuk ke atas.", "기기를 수평으로 들고 황금 바늘이 위쪽을 향할 때까지 돌리세요."),
        "q_verify_gps" to arrayOf("Konumumu GPS ile Doğrula", "Verify My Location via GPS", "Standort per GPS bestätigen", "通过GPS验证我的位置", "GPSで現在地を確認", "Уточнить местоположение по GPS", "जीपीएस से स्थान सत्यापित करें", "Verifica posizione via GPS", "Verificar ubicación por GPS", "Vérifier ma position par GPS", "জিপিএস দিয়ে অবস্থান যাচাই করুন", "Verificar localização via GPS", "Bekreft posisjon med GPS", "Bekräfta min plats via GPS", "Locatie verifiëren via GPS", "Məkanımı GPS ilə Təsdiqlə", "Verifikasi Lokasi via GPS", "GPS로 내 위치 확인"),

        // Audio settings
        "a_title" to arrayOf("Ezan ve Vakit Sesleri", "Adhan & Prayer Sounds", "Adhan- und Gebetstöne", "宣礼与礼拜声音", "アザーンと礼拝の音", "Азан и звуки намаза", "ध्वनि सेटिंग्स", "Impostazioni Audio", "Ajustes de Sonido", "Paramètres Audio", "শব্দ সেটিংস", "Configurações de Áudio", "Adhan og bønnelyder", "Adhan och bönsignaler", "Adhan- en gebedsgeluiden", "Azan və Namaz Səsləri", "Suara Azan & Salat", "아잔 및 예배 소리"),
        "a_adhan_of" to arrayOf("%s Ezanı", "%s Adhan", "%s-Adhan", "%s宣礼", "%sのアザーン", "Азан (%s)", "%s अज़ान", "Adhan di %s", "Adhan de %s", "Adhan de %s", "%s আজান", "Adhan de %s", "%s-adhan", "%s-adhan", "%s-adhan", "%s azanı", "Azan %s", "%s 아잔"),
        "a_custom" to arrayOf("Özel Ses", "Custom Sound", "Eigener Ton", "自定义声音", "カスタム音", "Свой звук", "कस्टम ध्वनि", "Suono Personalizzato", "Sonido Personalizado", "Son Personnalisé", "কাস্টম শব্দ", "Som Personnalizado", "Egendefinert lyd", "Eget ljud", "Aangepast geluid", "Xüsusi səs", "Suara Kustom", "사용자 지정 소리"),
        "a_warn_title" to arrayOf("Vakit Öncesi Uyarı Sesi", "Pre-Prayer Warning Sound", "Vorwarnton vor dem Gebet", "礼拜前提醒音", "礼拝前の警告音", "Предупреждающий звук", "समय से पूर्व चेतावनी", "Avviso Anticipato", "Aviso Previo", "Avertissement Préalable", "সময়পূর্ব সতর্কতা", "Aviso Prévio", "Varsellyd før bønnetid", "Förvarningsljud före bön", "Waarschuwingsgeluid voor gebed", "Namazdan Əvvəl Xəbərdarlıq Səsi", "Suara Pengingat Sebelum Salat", "예배 전 알림 소리"),
        "a_warn_desc" to arrayOf("Vakitten %d dk önce", "%d min before prayer", "%d Min. vor dem Gebet", "礼拜前 %d 分钟", "礼拝の %d 分前", "За %d мин до намаза", "समय से %d मिनट पहले", "%d min prima", "%d min antes", "%d min avant", "ওয়াক্তের %d মিনিট আগে", "%d min antes", "%d min før bønnetid", "%d min före bön", "%d min voor het gebed", "Vaxtdan %d dəq əvvəl", "%d mnt sebelum salat", "예배 %d분 전"),
        "a_volume" to arrayOf("Ses Seviyesi", "Volume", "Lautstärke", "音量", "音量", "Громкость", "ध्वनि स्तर", "Volume Audio", "Volumen de Sonido", "Volume Audio", "শব্দের মাত্রা", "Volume do Som", "Volum", "Volym", "Volume", "Səs səviyyəsi", "Volume", "음량"),
        "a_vibration" to arrayOf("Vakitlerde Titreşim", "Vibrate at Prayer Times", "Vibration zu Gebetszeiten", "礼拜时振动", "礼拝時刻に振動", "Вибрация во время намаза", "कंपन", "Vibrazione", "Vibración", "Vibration", "কম্পন", "Vibração", "Vibrasjon ved bønnetider", "Vibration vid bönetider", "Trillen bij gebedstijden", "Namaz vaxtlarında titrəmə", "Getar Saat Waktu Salat", "예배 시간 진동"),
        "a_battery_title" to arrayOf("Kesintisiz Ezan İzni (Pil Optimizasyonu)", "Uninterrupted Adhan (Battery Optimization)", "Ununterbrochener Adhan (Akku-Optimierung)", "不间断宣礼（电池优化）", "途切れないアザーン（バッテリー最適化）", "Непрерывный азан (оптимизация батареи)", "निर्बाध अज़ान अनुमति (बैटरी अनुकूलन)", "Permesso Adhan Ininterrotto (Ottimizzazione Batteria)", "Permiso de Adhan Ininterrumpido (Optimización de Batería)", "Autorisation Adhan Ininterrompu (Optimisation Batterie)", "নিরবচ্ছিন্ন আজানের অনুমতি (ব্যাটারি অপ্টিমাইজেশন)", "Permissão de Adhan Ininterrupto (Otimização de Bateria)", "Uavbrutt adhan (batterioptimalisering)", "Oavbruten adhan (batterioptimering)", "Ononderbroken adhan (batterijoptimalisatie)", "Fasiləsiz Azan İcazəsi (Batareya Optimallaşdırması)", "Azan Tanpa Gangguan (Optimasi Baterai)", "끊김 없는 아잔 허용 (배터리 최적화)"),
        "a_battery_ok" to arrayOf("Pil kısıtlaması yok. Alarmlar ekran kapalıyken kesintisiz çalacaktır.", "No battery restriction. Alarms will play uninterrupted even with the screen off.", "Keine Akku-Beschränkung. Alarme werden auch bei ausgeschaltetem Bildschirm zuverlässig abgespielt.", "无电池限制。即使屏幕关闭，闹钟也会不间断播放。", "バッテリー制限はありません。画面オフでもアラームは途切れず鳴ります。", "Ограничений батареи нет. Сигналы будут звучать даже при выключенном экране.", "कोई बैटरी प्रतिबंध नहीं। स्क्रीन बंद होने पर भी अलार्म बजेंगे।", "Nessuna restrizione batteria. Gli allarmi suoneranno anche a schermo spento.", "Sin restricción de batería. Las alarmas sonarán incluso con pantalla apagada.", "Aucune restriction de batterie. Les alarmes sonneront écran éteint.", "কোনো ব্যাটারি সীমাবদ্ধতা নেই। স্ক্রিন বন্ধ থাকলেও অ্যালার্ম বাজবে।", "Sem restrição de bateria. Os alarmes soarão mesmo com a tela desligada.", "Ingen batteribegrensning. Alarmer spilles av uavbrutt selv når skjermen er av.", "Ingen batteribegränsning. Larm spelas upp utan avbrott även med skärmen avstängd.", "Geen batterijbeperking. Alarmen spelen ononderbroken af, ook met het scherm uit.", "Batareya məhdudiyyəti yoxdur. Siqnallar ekran sönülü olanda da fasiləsiz çalacaq.", "Tidak ada pembatasan baterai. Alarm akan berbunyi lancar meski layar mati.", "배터리 제한이 없습니다. 화면이 꺼져 있어도 알람이 끊김 없이 울립니다."),
        "a_battery_need" to arrayOf("Telefonunuz arka planda ezan ve bildirimleri geciktirmemesi için pil kısıtlamasını kaldırın.", "Remove the battery restriction so your phone does not delay the adhan and notifications in the background.", "Entfernen Sie die Akku-Beschränkung, damit Ihr Telefon Adhan und Benachrichtigungen im Hintergrund nicht verzögert.", "请取消电池限制，以免手机在后台延迟宣礼和通知。", "バックグラウンドでアザーンや通知が遅れないよう、バッテリー制限を解除してください。", "Снимите ограничение батареи, чтобы телефон не задерживал азан и уведомления в фоне.", "बैटरी प्रतिबंध हटाएं ताकि फ़ोन पृष्ठभूमि में अज़ान में देरी न करे।", "Rimuovi la restrizione batteria affinché il telefono non ritardi l'adhan in background.", "Elimine la restricción de batería para que el teléfono no retrase el adhan en segundo plano.", "Désactivez la restriction de batterie pour éviter tout retard d'adhan en arrière-plan.", "ব্যাটারি সীমাবদ্ধতা সরান যাতে ফোন ব্যাকগ্রাউন্ডে আজান দিতে দেরি না করে।", "Remova a restrição de bateria para que o telefone não atrase o adhan em segundo plano.", "Fjern batteribegrensningen slik at telefonen ikke forsinker adhan og varsler i bakgrunnen.", "Ta bort batteribegränsningen så att telefonen inte fördröjer adhan och aviseringar i bakgrunnen.", "Schakel batterijbeperking uit zodat uw telefoon de adhan en meldingen op de achtergrond niet vertraagt.", "Telefonun arxa planda azan və bildirişləri gecikdirməməsi üçün batareya məhdudiyyətini ləğv edin.", "Nonaktifkan pembatasan baterai agar ponsel tidak menunda azan dan notifikasi di latar belakang.", "백그라운드에서 아잔과 알림이 지연되지 않도록 배터리 제한을 해제해 주세요."),
        "a_allow" to arrayOf("İzin Ver", "Allow", "Erlauben", "允许", "許可", "Разрешить", "अनुमति दें", "Consenti", "Permitir", "Autoriser", "অনুমতি দিন", "Permitir", "Tillat", "Tillåt", "Toestaan", "İcazə ver", "Izinkan", "허용"),
        "a_pick" to arrayOf("Ses Dosyası Seç", "Choose Sound File", "Tondatei wählen", "选择声音文件", "音声ファイルを選択", "Выбрать звуковой файл", "ध्वनि फ़ाइल चुनें", "Scegli File Audio", "Elegir Archivo de Audio", "Choisir un Fichier Audio", "শব্দ ফাইল নির্বাচন করুন", "Escolher Arquivo de Áudio", "Velg lydfil", "Välj ljudfil", "Geluidsbestand kiezen", "Səs faylı seç", "Pilih File Suara", "소리 파일 선택"),
        "a_reset" to arrayOf("Varsayılana Dön", "Reset to Default", "Auf Standard zurücksetzen", "恢复默认", "デフォルトに戻す", "Сбросить", "डिफ़ॉल्ट पर रीसेट करें", "Ripristina Predefiniti", "Restablecer Valores Predeterminados", "Rétablir par Défaut", "ডিফল্টে রিসেট করুন", "Restaurar Padrão", "Tilbakestill til standard", "Återställ till standard", "Standaard herstellen", "Standarta qaytar", "Kembalikan ke Default", "기본값으로 복원"),
        "a_play" to arrayOf("Oynat", "Play", "Abspielen", "播放", "再生", "Воспроизвести", "चलाएं", "Riproduci", "Reproducir", "Lire", "বাজান", "Reproduzir", "Spill av", "Spela", "Afspelen", "Oxut", "Putar", "재생"),
        "a_enabled" to arrayOf("Etkin", "Enabled", "Aktiv", "已启用", "有効", "Включено", "सक्षम", "Abilitato", "Activado", "Activé", "সক্রিয়", "Ativado", "Aktivert", "Aktiverad", "Ingeschakeld", "Aktiv", "Aktif", "활성화됨"),

        // Built-in sound names
        "snd_sabah_saba" to arrayOf("Sabah (Saba Makamı)", "Fajr (Saba Maqam)", "Fadschr (Maqam Saba)", "晨礼（萨巴调式）", "ファジュル（サバ旋法）", "Фаджр (макам Саба)", "फ़ज्र (सबा मक़ाम)", "Fajr (Maqam Saba)", "Fajr (Maqam Saba)", "Fajr (Maqam Saba)", "ফজর (সাবা মোকাম)", "Fajr (Maqam Saba)", "Fajr (Maqam Saba)", "Fajr (Maqam Saba)", "Fajr (Maqam Saba)", "Sübh (Səba məqamı)", "Subuh (Maqam Saba)", "파즈르 (사바 마캄)"),
        "snd_ogle_rast" to arrayOf("Öğle (Rast Makamı)", "Dhuhr (Rast Maqam)", "Dhuhr (Maqam Rast)", "晌礼（拉斯特调式）", "ズフル（ラスト旋法）", "Зухр (макам Раст)", "ज़ुहर (रास्त मक़ाम)", "Dhuhr (Maqam Rast)", "Dhuhr (Maqam Rast)", "Dhuhr (Maqam Rast)", "যোহর (রাস্ত মোকাম)", "Dhuhr (Maqam Rast)", "Dhuhr (Maqam Rast)", "Dhuhr (Maqam Rast)", "Dhuhr (Maqam Rast)", "Zöhr (Rast məqamı)", "Dzuhur (Maqam Rast)", "주흐르 (라스트 마캄)"),
        "snd_ikindi_hicaz" to arrayOf("İkindi (Hicaz Makamı)", "Asr (Hijaz Maqam)", "Asr (Maqam Hidschas)", "晡礼（希贾兹调式）", "アスル（ヒジャーズ旋法）", "Аср (макам Хиджаз)", "असर (हिजाज़ मक़ाम)", "Asr (Maqam Hijaz)", "Asr (Maqam Hijaz)", "Asr (Maqam Hijaz)", "আসর (হিজাজ মোকাম)", "Asr (Maqam Hijaz)", "Asr (Maqam Hijaz)", "Asr (Maqam Hijaz)", "Asr (Maqam Hijaz)", "Əsr (Hicaz məqamı)", "Ashar (Maqam Hijaz)", "아스르 (히자즈 마캄)"),
        "snd_aksam_segah" to arrayOf("Akşam (Segah Makamı)", "Maghrib (Segah Maqam)", "Maghrib (Maqam Segah)", "昏礼（塞加调式）", "マグリブ（セガー旋法）", "Магриб (макам Сегях)", "मग़रिब (सेगाह मक़ाम)", "Maghrib (Maqam Segah)", "Maghrib (Maqam Segah)", "Maghrib (Maqam Segah)", "মাগরিব (সেগাহ মোকাম)", "Maghrib (Maqam Segah)", "Maghrib (Maqam Segah)", "Maghrib (Maqam Segah)", "Maghrib (Maqam Segah)", "Məğrib (Segah məqamı)", "Maghrib (Maqam Segah)", "마그립 (세가 마캄)"),
        "snd_yatsi_ussak" to arrayOf("Yatsı (Uşşak Makamı)", "Isha (Ushshaq Maqam)", "Ischa (Maqam Uschschak)", "宵礼（乌沙克调式）", "イシャー（ウッシャーク旋法）", "Иша (макам Ушшак)", "इशा (उश्शाक़ मक़ाम)", "Isha (Maqam Ushshaq)", "Isha (Maqam Ushshaq)", "Isha (Maqam Ushshaq)", "ইশা (উশাক মোকাম)", "Isha (Maqam Ushshaq)", "Isha (Maqam Ushshaq)", "Isha (Maqam Ushshaq)", "Isha (Maqam Ushshaq)", "İşa (Uşşaq məqamı)", "Isya (Maqam Ushshaq)", "이샤 (우샤크 마캄)"),
        "snd_ezan_duasi" to arrayOf("Ezan Duası", "Adhan Supplication", "Adhan-Bittgebet", "宣礼后祈祷", "アザーン後のドゥアー", "Дуа после азана", "अज़ान की दुआ", "Supplica dopo l'Adhan", "Súplica tras el Adhan", "Invocation après l'Adhan", "আজানের দোয়া", "Súplica após o Adhan", "Bønn etter adhan", "Bön efter adhan", "Smeekbede na de Adhan", "Azan Duası", "Doa Setelah Azan", "아잔 후 두아"),
        "snd_sela" to arrayOf("Cuma Selası", "Friday Sala", "Freitags-Sala", "主麻赞礼", "金曜日のサラー", "Пятничная сала", "जुमा सला", "Salat del Venerdì", "Sala del Viernes", "Prière du Vendredi", "জুমার সালাত", "Sela de Sexta-feira", "Fredags-sala", "Fredagssala", "Vrijdagssala", "Cümə Salası", "Sela Jumat", "금요 살라"),
        "snd_uyari" to arrayOf("Kısa Uyarı Sesi", "Short Alert Sound", "Kurzer Warnton", "短提示音", "短い警告音", "Короткий сигнал", "लघु चेतावनी ध्वनि", "Segnale di Avviso Breve", "Sonido de Aviso Breve", "Son d'Alerte Bref", "সংক্ষিপ্ত সতর্কবার্তা শব্দ", "Som de Alerta Curto", "Kort varsellyd", "Kort varningssignal", "Kort waarschuwingsgeluid", "Qısa Xəbərdarlıq Səsi", "Suara Pengingat Singkat", "짧은 알림음"),

        // Settings
        "s_title" to arrayOf("Bölgesel ve Genel Ayarlar", "Regional & General Settings", "Regionale und allgemeine Einstellungen", "地区与常规设置", "地域と一般設定", "Региональные и общие настройки", "सेटिंग्स", "Impostazioni", "Ajustes", "Paramètres", "সেটিংস", "Configurações", "Regionale og generelle innstillinger", "Regionala och allmänna inställningar", "Regionale en algemene instellingen", "Regional və Ümumi Tənzimləmələr", "Pengaturan Wilayah & Umum", "지역 및 일반 설정"),
        "s_location" to arrayOf("Konum Seçimi", "Location", "Standortauswahl", "位置选择", "位置の選択", "Выбор местоположения", "स्थान", "Posizione", "Ubicación", "Emplacement", "অবস্থান", "Localização", "Posisjon", "Plats", "Locatie", "Məkan seçimi", "Lokasi", "위치 선택"),
        "s_loading" to arrayOf("Yükleniyor...", "Loading...", "Wird geladen...", "加载中...", "読み込み中...", "Загрузка...", "लोड हो रहा है...", "Caricamento in corso...", "Cargando...", "Chargement...", "লোড হচ্ছে...", "Carregando...", "Laster...", "Laddar...", "Laden...", "Yüklənir...", "Memuat...", "불러오는 중..."),
        "s_country" to arrayOf("Ülke", "Country", "Land", "国家", "国", "Страна", "देश", "Paese", "País", "Pays", "দেশ", "País", "Land", "Land", "Land", "Ölkə", "Negara", "국가"),
        "s_city" to arrayOf("Şehir", "City", "Stadt", "城市", "都市", "Город", "शहर", "Città", "Ciudad", "Ville", "শহর", "Cidade", "By", "Stad", "Stad", "Şəhər", "Kota", "도시"),
        "s_district" to arrayOf("İlçe", "District", "Bezirk", "区县", "地区", "Район", "ज़िला", "Distretto", "Distrito", "District", "জেলা", "Distrito", "Distrikt", "Distrikt", "District", "Rayon", "Kecamatan", "지역"),
        "s_save_loc" to arrayOf("Konumu Kaydet ve Vakitleri Güncelle", "Save Location & Update Times", "Standort speichern und Zeiten aktualisieren", "保存位置并更新时间", "位置を保存して時刻を更新", "Сохранить и обновить время", "स्थान सहेजें", "Salva Posizione", "Guardar Ubicación", "Enregistrer l'Emplacement", "অবস্থান সংরক্ষণ করুন", "Salvar Localização", "Lagre posisjon og oppdater tider", "Spara plats och uppdatera tider", "Locatie opslaan en tijden bijwerken", "Məkanı Yadda Saxla və Vaxtları Yenilə", "Simpan Lokasi & Perbarui Jadwal", "위치 저장 및 시간 업데이트"),
        "s_saved" to arrayOf("Konum kaydedildi!", "Location saved!", "Standort gespeichert!", "位置已保存！", "位置を保存しました！", "Местоположение сохранено!", "सहेजा गया", "Salvato", "Guardado", "Enregistré", "সংরক্ষিত হয়েছে", "Salvo", "Posisjon lagret!", "Plats sparad!", "Locatie opgeslagen!", "Məkan yadda saxlanıldı!", "Lokasi tersimpan!", "위치가 저장되었습니다!"),
        "s_ui_mode" to arrayOf("Arayüz Modu", "Interface Mode", "Oberflächenmodus", "界面模式", "表示モード", "Режим интерфейса", "इंटरफ़ेस मोड", "Modalità Interfaccia", "Modo de Interfaz", "Mode d'Interface", "ইন্টারফেস মোড", "Modo de Interface", "Grensesnittmodus", "Gränssnittsläge", "Interfacemodus", "İnterfeys Rejimi", "Mode Tampilan", "인터페이스 모드"),
        "mode_saat" to arrayOf("Vakit Saati", "Prayer Clock", "Gebetsuhr", "礼拜时钟", "礼拝時計", "Часы намаза", "प्रार्थना घड़ी", "Orologio di Preghiera", "Reloj de Oración", "Horloge de Prière", "নামাজের ঘড়ি", "Relógio de Oração", "Bønneklokke", "Böneklocka", "Gebedsklok", "Namaz Saatı", "Jam Salat", "예배 시계"),
        "mode_gokyuzu" to arrayOf("Cam Kartlar", "Glass Cards", "Glaskarten", "玻璃卡片", "グラスカード", "Стеклянные карточки", "ग्लास कार्ड", "Schede Vetro", "Tarjetas de Cristal", "Cartes en Verre", "গ্লাস কার্ড", "Cartões de Vidro", "Glasskort", "Glaskort", "Glaskaarten", "Şüşə Kartlar", "Kartu Kaca", "글래스 카드"),
        "mode_kartlar" to arrayOf("Modern Kartlar", "Modern Cards", "Moderne Karten", "现代卡片", "モダンカード", "Современные карточки", "आधुनिक कार्ड", "Schede Moderne", "Tarjetas Modernas", "Cartes Modernes", "আধুনিক কার্ড", "Cartões Modernos", "Moderne kort", "Moderna kort", "Moderne kaarten", "Müasir Kartlar", "Kartu Modern", "모던 카드"),
        "mode_klasik" to arrayOf("Klasik", "Classic", "Klassisch", "经典", "クラシック", "Классический", "क्लासिक", "Classico", "Clásico", "Classique", "ক্লাসিক", "Clássico", "Klassisk", "Klassisk", "Klassiek", "Klassik", "Klasik", "클래식"),
        "s_theme" to arrayOf("Renk Teması", "Color Theme", "Farbthema", "颜色主题", "カラーテーマ", "Цветовая тема", "रंग थीम", "Tema Colore", "Tema de Color", "Thème de Couleur", "রঙের থিম", "Tema de Cor", "Fargetema", "Färgtema", "Kleurthema", "Rəng Teması", "Tema Warna", "색상 테마"),
        "th_varsayilan" to arrayOf("Varsayılan", "Default", "Standard", "默认", "デフォルト", "По умолчанию", "डिफ़ॉल्ट", "Predefinito", "Predeterminado", "Par défaut", "ডিফল্ট", "Padrão", "Standard", "Standard", "Standaard", "Standart", "Default", "기본"),
        "th_koyu" to arrayOf("Koyu", "Dark", "Dunkel", "深色", "ダーク", "Тёмная", "डार्क", "Scuro", "Oscuro", "Sombre", "ডার্ক", "Escuro", "Mørk", "Mörkt", "Donker", "Tünd", "Gelap", "다크"),
        "th_gece_mavisi" to arrayOf("Gece Mavisi", "Midnight Blue", "Mitternachtsblau", "午夜蓝", "ミッドナイトブルー", "Полуночный синий", "गहरा नीला", "Blu Notte", "Azul Medianoche", "Bleu Nuit", "মিডনাইট ব্লু", "Azul Meia-Noite", "Midnattsblå", "Midnattsblå", "Middernachtblauw", "Gecə Mavisi", "Biru Tengah Malam", "미드나잇 블루"),
        "th_zumrut" to arrayOf("Zümrüt", "Emerald", "Smaragd", "翡翠绿", "エメラルド", "Изумрудный", "पन्ना", "Smeraldo", "Esmeralda", "Émeraude", "পান্না", "Esmeralda", "Smaragd", "Smaragd", "Smaragd", "Zümrüd", "Zamrud", "에메랄드"),
        "th_kehribar" to arrayOf("Kehribar", "Amber", "Bernstein", "琥珀色", "アンバー", "Янтарный", "एम्बर", "Ambra", "Ámbar", "Ambre", "অ্যাম্বার", "Âmbar", "Rav", "Bärnsten", "Amber", "Kəhrəba", "Amber", "앰버"),
        "s_language" to arrayOf("Dil / Language", "Language", "Sprache", "语言", "言語", "Язык", "भाषा", "Lingua", "Idioma", "Langue", "ভাষা", "Idioma", "Språk", "Språk", "Taal", "Dil", "Bahasa", "언어"),
        "s_license" to arrayOf("Lisans (GPL v3)", "License (GPL v3)", "Lizenz (GPL v3)", "许可证 (GPL v3)", "ライセンス (GPL v3)", "Лицензия (GPL v3)", "लाइसेंस (GPL v3)", "Licenza (GPL v3)", "Licencia (GPL v3)", "Licence (GPL v3)", "লাইসেন্স (GPL v3)", "Licença (GPL v3)", "Lisens (GPL v3)", "Licens (GPL v3)", "Licentie (GPL v3)", "Lisenziya (GPL v3)", "Lisensi (GPL v3)", "라이선스 (GPL v3)"),
        "s_close" to arrayOf("Kapat", "Close", "Schließen", "关闭", "閉じる", "Закрыть", "बंद करें", "Chiudi", "Cerrar", "Fermer", "বন্ধ করুন", "Fechar", "Lukk", "Stäng", "Sluiten", "Bağla", "Tutup", "닫기"),
        "s_footer" to arrayOf("PyVakitci Mobil v1.8", "PyVakitci Mobile v1.8", "PyVakitci Mobil v1.8", "PyVakitci 移动版 v1.8", "PyVakitci モバイル v1.8", "PyVakitci Mobile v1.8", "PyVakitci मोबाइल v1.8", "PyVakitci Mobile v1.8", "PyVakitci Móvil v1.8", "PyVakitci Mobile v1.8", "PyVakitci মোবাইল v1.8", "PyVakitci Móvel v1.8", "PyVakitci Mobil v1.8", "PyVakitci Mobil v1.8", "PyVakitci Mobiel v1.8", "PyVakitci Mobil v1.8", "PyVakitci Seluler v1.8", "PyVakitci 모바일 v1.8"),

        // Notifications
        "n_channel" to arrayOf("Ezan ve Vakit Bildirimleri", "Adhan & Prayer Notifications", "Adhan- und Gebetsbenachrichtigungen", "宣礼与礼拜通知", "アザーンと礼拝の通知", "Уведомления об азане и намазе", "अज़ान और नमाज़ सूचनाएं", "Notifiche Adhan e Preghiera", "Notificaciones de Adhan y Oración", "Notifications d'Adhan et de Prière", "আজান ও নামাজের বিজ্ঞপ্তি", "Notificações de Adhan e Oração", "Adhan- og bønnevarsler", "Adhan- och böneaviseringar", "Adhan- en gebedsmeldingen", "Azan və Namaz Bildirişləri", "Notifikasi Azan & Salat", "아잔 및 예배 알림"),
        "n_channel_desc" to arrayOf("Vakit girdiğinde ve vakit öncesi uyarı bildirimleri", "Notifications at and before prayer times", "Benachrichtigungen zu und vor den Gebetszeiten", "礼拜时间及礼拜前提醒通知", "礼拝時刻と礼拝前の通知", "Уведомления о наступлении и приближении времени намаза", "नमाज़ के समय और उससे पहले की सूचनाएं", "Notifiche all'orario di preghiera e di preavviso", "Notificaciones al momento de la oración y de aviso previo", "Notifications à l'heure des prières et avant l'heure", "নামাজের সময়ে এবং তার আগের সতর্কবার্তা বিজ্ঞপ্তি", "Notificações na hora da oração e de aviso prévio", "Varsler ved og før bønnetider", "Aviseringar vid och före bönetider", "Meldingen op en vóór gebedstijden", "Namaz vaxtı daxil olduqda və əvvəlcədən xəbərdarlıq bildirişləri", "Notifikasi saat waktu salat dan pengingat sebelumnya", "예배 시간 및 예배 전 알림"),
        "n_prayer_title" to arrayOf("%s Vakti Girdi", "%s Time", "Es ist Zeit für %s", "%s时间到了", "%sの時間になりました", "Наступило время: %s", "%s का समय हो गया है", "È l'ora di %s", "Es la hora de %s", "C'est l'heure de %s", "%s এর সময় হয়েছে", "É hora de %s", "Tid for %s", "Dags för %s", "Het is tijd voor %s", "%s vaxtı daxil oldu", "Waktunya %s", "%s 시간입니다"),
        "n_prayer_text" to arrayOf("%s | Saat: %s", "%s | Time: %s", "%s | Uhrzeit: %s", "%s | 时间：%s", "%s | 時刻: %s", "%s | Время: %s", "%s | समय: %s", "%s | Ora: %s", "%s | Hora: %s", "%s | Heure : %s", "%s | সময়: %s", "%s | Hora: %s", "%s | Tid: %s", "%s | Tid: %s", "%s | Tijd: %s", "%s | Saat: %s", "%s | Pukul: %s", "%s | 시간: %s"),
        "n_warn_title" to arrayOf("Vakit Yaklaşıyor", "Prayer Time Approaching", "Gebetszeit naht", "礼拜时间即将到来", "礼拝時刻が近づいています", "Приближается время намаза", "नमाज़ का समय निकट है", "Orario di Preghiera Imminente", "Hora de Oración Próxima", "Heure de Prière Approchante", "নামাজের ওয়াক্ত আসন্ন", "Hora de Oração se Aproximando", "Bønnetid nærmer seg", "Bönetid närmar sig", "Gebedstijd nadert", "Namaz Vaxtı Yaxınlaşır", "Waktu Salat Mendekat", "예배 시간이 다가옵니다"),
        "n_warn_text" to arrayOf("%1\$s vaktine %2\$d dakika kaldı.", "%2\$d minutes left until %1\$s.", "Noch %2\$d Minuten bis %1\$s.", "距%1\$s还有 %2\$d 分钟。", "%1\$sまであと%2\$d分です。", "До времени «%1\$s» осталось %2\$d мин.", "%1\$s में %2\$d मिनट शेष हैं।", "%2\$d min rimanenti a %1\$s.", "Faltan %2\$d min para %1\$s.", "Il reste %2\$d min avant %1\$s.", "%1\$s এর %2\$d মিনিট বাকি।", "Restam %2\$d min para %1\$s.", "%2\$d minutter igjen til %1\$s.", "%2\$d minuter kvar till %1\$s.", "Nog %2\$d minuten tot %1\$s.", "%1\$s vaxtına %2\$d dəqiqə qaldı.", "%2\$d menit lagi menuju waktu %1\$s.", "%1\$s까지 %2\$d분 남았습니다."),
        "n_stop" to arrayOf("Sesi Durdur", "Stop Sound", "Ton stoppen", "停止声音", "音を停止", "Остановить звук", "ध्वनि रोकें", "Interrompi Suono", "Detener Sonido", "Arrêter le Son", "শব্দ বন্ধ করুন", "Parar Som", "Stopp lyd", "Stoppa ljud", "Geluid stoppen", "Səsi dayandır", "Hentikan Suara", "소리 중지"),
        "n_stop_ezan" to arrayOf("Ezanı Durdur", "Stop Adhan", "Adhan stoppen", "停止宣礼", "アザーンを停止", "Остановить азан", "अज़ान रोकें", "Interrompi Adhan", "Detener Adhan", "Arrêter l'Adhan", "আজান বন্ধ করুন", "Parar Adhan", "Stopp adhan", "Stoppa adhan", "Adhan stoppen", "Azanı Dayandır", "Hentikan Azan", "아잔 중지"),
        "ezan_close_blocked" to arrayOf("Ezan okunurken uygulama kapatılamaz. Durdurmak için bildirimi kullanın.", "Cannot close the app while Adhan is playing. Use the notification to stop it.", "Die App kann während des Adhans nicht geschlossen werden. Stoppen Sie ihn über die Benachrichtigung.", "宣礼播放期间无法关闭应用，请通过通知停止。", "アザーン再生中はアプリを閉じられません。通知から停止してください。", "Нельзя закрыть приложение во время азана. Остановите его через уведомление.", "अज़ान बजते समय ऐप बंद नहीं किया जा सकता। रोकने के लिए सूचना का उपयोग करें।", "Impossibile chiudere l'app durante l'Adhan. Usa la notifica per interromperlo.", "No se puede cerrar la aplicación durante el Adhan. Usa la notificación para detenerlo.", "Impossible de fermer l'application pendant l'Adhan. Utilisez la notification pour l'arrêter.", "আজান চলাকালীন অ্যাপ বন্ধ করা যাবে না। বন্ধ করতে বিজ্ঞপ্তি ব্যবহার করুন।", "Não é possível fechar o app durante o Adhan. Use a notificação para pará-lo.", "Kan ikke lukke appen mens adhan spilles. Bruk varselet for å stoppe den.", "Kan inte stänga appen medan adhan spelas. Använd aviseringen för att stoppa den.", "Kan de app niet sluiten tijdens de Adhan. Gebruik de melding om te stoppen.", "Azan oxunarkən tətbiq bağlana bilməz. Dayandırmaq üçün bildirişdən istifadə edin.", "Aplikasi tidak dapat ditutup saat azan berkumandang. Gunakan notifikasi untuk menghentikannya.", "아잔이 재생되는 동안 앱을 닫을 수 없습니다. 알림에서 중지하세요."),

        // Widget
        "wg_tap_load" to arrayOf("Vakitleri yüklemek için dokunun", "Tap to load prayer times", "Tippen, um Gebetszeiten zu laden", "点击加载礼拜时间", "タップして礼拝時刻を読み込む", "Нажмите, чтобы загрузить время намаза", "नमाज़ के समय लोड करने के लिए टैप करें", "Tocca per caricare gli orari di preghiera", "Toque para cargar los horarios de oración", "Appuyez pour charger les horaires de prière", "নামাজের সময়সূচি লোড করতে ট্যাপ করুন", "Toque para carregar os horários de oração", "Trykk for å laste bønnetider", "Tryck för att läsa in bönetider", "Tik om gebedstijden te laden", "Namaz vaxtlarını yükləmək üçün toxunun", "Ketuk untuk memuat jadwal salat", "예배 시간을 불러오려면 탭하세요")
    )
}

