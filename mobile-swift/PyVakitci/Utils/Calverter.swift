import Foundation

public struct Calverter {
    private static let islamicMonths = [
        "Muharrem", "Safer", "Rebiülevvel", "Rebiülahir",
        "Cemaziyelevvel", "Cemaziyelahir", "Recep", "Şaban",
        "Ramazan", "Şevval", "Zilkade", "Zilhicce"
    ]

    public static let islamicMonthsByLanguage: [String: [String]] = [
        "tr": islamicMonths,
        "en": ["Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qa'dah", "Dhu al-Hijjah"],
        "de": ["Muharram", "Safar", "Rabi al-awwal", "Rabi al-thani", "Dschumada al-ula", "Dschumada al-achira", "Radschab", "Schaban", "Ramadan", "Schauwal", "Dhu l-qada", "Dhu l-hiddscha"],
        "zh": ["穆哈兰姆月", "色法尔月", "赖比尔·敖外鲁月", "赖比尔·阿希尔月", "主马达·敖外鲁月", "主马达·阿希尔月", "赖哲卜月", "舍尔邦月", "莱麦丹月", "闪瓦鲁月", "都尔喀尔德月", "都尔黑哲月"],
        "ja": ["ムハッラム", "サファル", "ラビー・アル＝アッワル", "ラビー・アッ＝サーニー", "ジュマーダー・アル＝ウーラー", "ジュマーダー・アル＝アーヒラ", "ラジャブ", "シャアバーン", "ラマダーン", "シャッワール", "ズー・アル＝カアダ", "ズー・アル＝ヒッジャ"],
        "ru": ["Мухаррам", "Сафар", "Раби аль-авваль", "Раби ас-сани", "Джумада аль-уля", "Джумада ас-сани", "Раджаб", "Шаабан", "Рамадан", "Шавваль", "Зуль-каада", "Зуль-хиджа"],
        "hi": ["मुहर्रम", "सफ़र", "रबीउल अव्वल", "रबीउल आख़िर", "जमादिउल अव्वल", "जमादिउल आख़िर", "रजब", "शाबान", "रमज़ान", "शव्वाल", "ज़िलक़ादा", "ज़िलहिज्जा"],
        "it": ["Muharram", "Safar", "Rabi' al-awwal", "Rabi' al-thani", "Jumada al-awwal", "Jumada al-thani", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qa'dah", "Dhu al-Hijjah"],
        "es": ["Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Yumada al-Awwal", "Yumada al-Thani", "Rayab", "Sha'ban", "Ramadán", "Shawwal", "Du al-Qa'dah", "Du al-Hiyyah"],
        "fr": ["Mouharram", "Safar", "Rabi' al-awwal", "Rabi' ath-thani", "Joumada al-oula", "Joumada ath-thania", "Rajab", "Chaabane", "Ramadan", "Chawwal", "Dhou al-qi'da", "Dhou al-hijja"],
        "bn": ["মহররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি", "জমাদিউল আউয়াল", "জমাদিউস সানি", "রজব", "শাবান", "রমজান", "শাওয়াল", "জিলকদ", "জিলহজ"],
        "pt": ["Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha'ban", "Ramadã", "Shawwal", "Dhu al-Qa'dah", "Dhu al-Hijjah"],
        "nb": ["Muharram", "Safar", "Rabi al-awwal", "Rabi al-thani", "Jumada al-awwal", "Jumada al-thani", "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhu al-qadah", "Dhu al-hijjah"],
        "sv": ["Muharram", "Safar", "Rabi al-awwal", "Rabi al-thani", "Jumada al-awwal", "Jumada al-thani", "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhu al-qada", "Dhu al-hijja"],
        "nl": ["Muharram", "Safar", "Rabi al-awwal", "Rabi al-thani", "Jumada al-awwal", "Jumada al-thani", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qa'dah", "Dhu al-Hijjah"],
        "az": ["Məhərrəm", "Səfər", "Rəbiüləvvəl", "Rəbiülaxır", "Cəmadiyələvvəl", "Cəmadiyəlaxır", "Rəcəb", "Şaban", "Ramazan", "Şəvval", "Zilqədə", "Zilhiccə"],
        "id": ["Muharam", "Safar", "Rabiulawal", "Rabiulakhir", "Jumadilawal", "Jumadilakhir", "Rajab", "Syakban", "Ramadan", "Syawal", "Zulkaidah", "Zulhijah"],
        "ko": ["무하람", "사파르", "라비 알아왈", "라비 알타니", "주마다 알아왈", "주마다 알타니", "라잡", "샤반", "라마단", "샤왈", "두 알카다", "두 알히자"]
    ]

    public static func getHijriDate(date: Date = Date(), language: String? = nil) -> String {
        let cal = Calendar.current
        let y = cal.component(.year, from: date)
        let m = cal.component(.month, from: date)
        let d = cal.component(.day, from: date)

        let jd = gregorianToJd(year: y, month: m, day: d)
        let (hYear, hMonth, hDay) = jdToIslamic(jd: jd)

        let lang = language ?? LocalizationManager.shared.currentLanguage
        let months = islamicMonthsByLanguage[lang] ?? islamicMonths
        let mIndex = max(0, min(11, hMonth - 1))
        let monthName = months[mIndex]
        return "\(hDay) \(monthName) \(hYear)"
    }

    public static func getHijriDate(from date: Date) -> String {
        return getHijriDate(date: date, language: nil)
    }

    public static func localizeHijriDate(_ hijriDate: String, language: String? = nil) -> String {
        let lang = language ?? LocalizationManager.shared.currentLanguage
        guard let targetMonths = islamicMonthsByLanguage[lang] else { return hijriDate }
        for (idx, trMonth) in islamicMonths.enumerated() {
            if hijriDate.contains(trMonth) {
                return hijriDate.replacingOccurrences(of: trMonth, with: targetMonths[idx])
            }
        }
        return hijriDate
    }

    private static func gregorianToJd(year: Int, month: Int, day: Int) -> Double {
        var y = Double(year)
        var m = Double(month)
        let d = Double(day)

        if m <= 2 {
            y -= 1
            m += 12
        }
        let a = floor(y / 100.0)
        let b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716.0)) + floor(30.6001 * (m + 1.0)) + d + b - 1524.5
    }

    private static let islamicEpoch: Double = 1948439.5

    private static func jdToIslamic(jd: Double) -> (year: Int, month: Int, day: Int) {
        let jdFloor = floor(jd) + 0.5
        let year = Int(floor((30.0 * (jdFloor - islamicEpoch) + 10646.0) / 10631.0))
        let monthVal = ceil((jdFloor - (29.0 + islamicToJd(year: year, month: 1, day: 1))) / 29.5) + 1.0
        let month = Int(min(12.0, monthVal))
        let day = Int(jdFloor - islamicToJd(year: year, month: month, day: 1)) + 1
        return (year, month, day)
    }

    private static func islamicToJd(year: Int, month: Int, day: Int) -> Double {
        return Double(day) +
            ceil(29.5 * Double(month - 1)) +
            Double(year - 1) * 354.0 +
            floor((3.0 + (11.0 * Double(year))) / 30.0) +
            islamicEpoch - 1.0
    }
}

