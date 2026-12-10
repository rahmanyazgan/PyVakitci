package com.rahmanyazgan.pyvakitci.data.model

data class PrayerTimes(
    val date: String,          // YYYY-MM-DD
    val hijriDate: String,     // e.g. "17 Cemaziyelevvel 1448"
    val imsak: String,         // "05:58"
    val gunes: String,         // "07:24"
    val ogle: String,          // "12:53"
    val ikindi: String,        // "15:44"
    val aksam: String,         // "18:12"
    val yatsi: String          // "19:32"
) {
    fun toList(): List<Pair<String, String>> = listOf(
        "İmsak" to imsak,
        "Güneş" to gunes,
        "Öğle" to ogle,
        "İkindi" to ikindi,
        "Akşam" to aksam,
        "Yatsı" to yatsi
    )

    companion object {
        fun defaultSample(): PrayerTimes {
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Calendar.getInstance().time)
            return PrayerTimes(
                date = today,
                hijriDate = com.rahmanyazgan.pyvakitci.util.Calverter.getHijriDate(today),
                imsak = "05:58",
                gunes = "07:24",
                ogle = "12:53",
                ikindi = "15:44",
                aksam = "18:12",
                yatsi = "19:32"
            )
        }
    }
}

/**
 * [title] is the internal Turkish key; [localizedTitle] and [uppercaseTitle]
 * return localized labels for display.
 */
enum class PrayerKind(val title: String, private val nameKey: String, private val remainingKey: String) {
    IMSAK("Sabah", "p_sabah", "rem_imsak"),
    GUNES("Güneş", "p_gunes", "rem_gunes"),
    OGLE("Öğle", "p_ogle", "rem_ogle"),
    IKINDI("İkindi", "p_ikindi", "rem_ikindi"),
    AKSAM("Akşam", "p_aksam", "rem_aksam"),
    YATSI("Yatsı", "p_yatsi", "rem_yatsi");

    val localizedTitle: String
        get() = com.rahmanyazgan.pyvakitci.util.L10n.t(nameKey)

    val uppercaseTitle: String
        get() = com.rahmanyazgan.pyvakitci.util.L10n.upper(localizedTitle)

    fun getRemainingSuffix(): String = com.rahmanyazgan.pyvakitci.util.L10n.t(remainingKey)
}

data class ActivePrayerInfo(
    val currentPrayer: PrayerKind,
    val nextPrayer: PrayerKind,
    val remainingSeconds: Long,
    val remainingFormatted: String
)

