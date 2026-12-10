import Foundation

public class WeatherApiService {
    public static let shared = WeatherApiService()
    private let session: URLSession

    private static let turkishLocale = Locale(identifier: "tr_TR")

    // Fallback coordinates for all 81 provinces in Turkey (matches desktop)
    private static let turkeyCityCoordinates: [String: (Double, Double)] = [
        "ADANA": (37.0000, 35.3213), "ADIYAMAN": (37.7648, 38.2786), "AFYONKARAHİSAR": (38.7507, 30.5567),
        "AĞRI": (39.7191, 43.0503), "AMASYA": (40.6499, 35.8353), "ANKARA": (39.9208, 32.8541),
        "ANTALYA": (36.8841, 30.7056), "ARTVİN": (41.1828, 41.8183), "AYDIN": (37.8560, 27.8416),
        "BALIKESİR": (39.6484, 27.8826), "BİLECİK": (40.1451, 29.9799), "BİNGÖL": (38.8854, 40.4980),
        "BİTLİS": (38.4006, 42.1095), "BOLU": (40.7392, 31.6089), "BURDUR": (37.7203, 30.2908),
        "BURSA": (40.1885, 29.0610), "ÇANAKKALE": (40.1553, 26.4142), "ÇANKIRI": (40.6013, 33.6134),
        "ÇORUM": (40.5506, 34.9556), "DENİZLİ": (37.7765, 29.0864), "DİYARBAKIR": (37.9144, 40.2306),
        "EDİRNE": (41.6818, 26.5623), "ELAZIĞ": (38.6810, 39.2264), "ERZİNCAN": (39.7500, 39.5000),
        "ERZURUM": (39.9000, 41.2700), "ESKİŞEHİR": (39.7767, 30.5206), "GAZİANTEP": (37.0662, 37.3833),
        "GİRESUN": (40.9128, 38.3895), "GÜMÜŞHANE": (40.4386, 39.5086), "HAKKARİ": (37.5833, 43.7333),
        "HATAY": (36.2021, 36.1606), "ISPARTA": (37.7648, 30.5566), "MERSİN": (36.8121, 34.6415),
        "İSTANBUL": (41.0082, 28.9784), "İZMİR": (38.4237, 27.1428), "KARS": (40.6013, 43.0975),
        "KASTAMONU": (41.3887, 33.7827), "KAYSERİ": (38.7312, 35.4787), "KIRKLARELİ": (41.7333, 27.2167),
        "KIRŞEHİR": (39.1425, 34.1709), "KOCAELİ": (40.8533, 29.8815), "KONYA": (37.8667, 32.4833),
        "KÜTAHYA": (39.4167, 29.9833), "MALATYA": (38.3552, 38.3095), "MANİSA": (38.6191, 27.4289),
        "KAHRAMANMARAŞ": (37.5858, 36.9371), "MARDİN": (37.3212, 40.7245), "MUĞLA": (37.2153, 28.3636),
        "MUŞ": (38.9462, 41.7539), "NEVŞEHİR": (38.6939, 34.6857), "NİĞDE": (37.9667, 34.6833),
        "ORDU": (40.9839, 37.8764), "RİZE": (41.0201, 40.5234), "SAKARYA": (40.7569, 30.3783),
        "SAMSUN": (41.2867, 36.3300), "SİİRT": (37.9333, 41.9500), "SİNOP": (42.0231, 35.1531),
        "SİVAS": (39.7477, 37.0179), "TEKİRDAĞ": (40.9833, 27.5167), "TOKAT": (40.3167, 36.5500),
        "TRABZON": (41.0027, 39.7168), "TUNCELİ": (39.1079, 39.5401), "ŞANLIURFA": (37.1591, 38.7969),
        "UŞAK": (38.6823, 29.4082), "VAN": (38.4891, 43.4089), "YOZGAT": (39.8181, 34.8147),
        "ZONGULDAK": (41.4564, 31.7987), "AKSARAY": (38.3687, 34.0370), "BAYBURT": (40.2552, 40.2249),
        "KARAMAN": (37.1759, 33.2287), "KIRIKKALE": (39.8468, 33.5153), "BATMAN": (37.8812, 41.1351),
        "ŞIRNAK": (37.4187, 42.4918), "BARTIN": (41.6344, 32.3375), "ARDAHAN": (41.1105, 42.7022),
        "IĞDIR": (39.9167, 44.0333), "YALOVA": (40.6500, 29.2667), "KARABÜK": (41.2061, 32.6204),
        "KİLİS": (36.7184, 37.1212), "OSMANİYE": (37.0742, 36.2478), "DÜZCE": (40.8438, 31.1565)
    ]

    public init() {
        let config = URLSessionConfiguration.default
        config.timeoutIntervalForRequest = 8
        self.session = URLSession(configuration: config)
    }

    /// Resolves coordinates via Open-Meteo Geocoding with a fallback table for Turkey's 81 provinces.
    public func resolveCoordinates(country: String, city: String, district: String) async -> (Double, Double) {
        let trimmedCountry = country.trimmingCharacters(in: .whitespacesAndNewlines)
        let trimmedCity = city.trimmingCharacters(in: .whitespacesAndNewlines)
        let trimmedDistrict = district.trimmingCharacters(in: .whitespacesAndNewlines)

        var queries: [String] = []
        if !trimmedDistrict.isEmpty && trimmedDistrict.caseInsensitiveCompare(trimmedCity) != .orderedSame {
            queries.append(trimmedDistrict)
        }
        if !trimmedCity.isEmpty {
            queries.append(trimmedCity)
        }
        let isTurkey = trimmedCountry.caseInsensitiveCompare("TÜRKİYE") == .orderedSame || trimmedCountry.caseInsensitiveCompare("TURKIYE") == .orderedSame

        for query in queries {
            guard let encoded = query.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed),
                  let url = URL(string: "https://geocoding-api.open-meteo.com/v1/search?name=\(encoded)&count=5&language=tr&format=json") else {
                continue
            }
            do {
                let (data, response) = try await session.data(from: url)
                if let httpResp = response as? HTTPURLResponse, httpResp.statusCode == 200,
                   let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
                   let results = json["results"] as? [[String: Any]], !results.isEmpty {
                    if isTurkey {
                        for r in results {
                            if (r["country_code"] as? String) == "TR",
                               let lat = r["latitude"] as? Double,
                               let lon = r["longitude"] as? Double {
                                return (lat, lon)
                            }
                        }
                    }
                    if let lat = results[0]["latitude"] as? Double,
                       let lon = results[0]["longitude"] as? Double {
                        return (lat, lon)
                    }
                }
            } catch {
                // fallback to next query or table
            }
        }

        if let coords = Self.turkeyCityCoordinates[trimmedCity.uppercased(with: Self.turkishLocale)] {
            return coords
        }
        if let coords = Self.turkeyCityCoordinates[trimmedDistrict.uppercased(with: Self.turkishLocale)] {
            return coords
        }
        return (41.0082, 28.9784)
    }

    public func fetchWeather(country: String, city: String, district: String) async -> WeatherData? {
        let (lat, lon) = await resolveCoordinates(country: country, city: city, district: district)
        return await fetchWeather(latitude: lat, longitude: lon)
    }

    public func fetchWeather(latitude: Double, longitude: Double) async -> WeatherData? {
        let latStr = String(format: "%.4f", latitude)
        let lonStr = String(format: "%.4f", longitude)
        let urlStr = "https://api.open-meteo.com/v1/forecast?latitude=\(latStr)&longitude=\(lonStr)&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max&timezone=auto&forecast_days=14"
        guard let url = URL(string: urlStr) else {
            return nil
        }

        do {
            let (data, response) = try await session.data(from: url)
            if let httpResp = response as? HTTPURLResponse, httpResp.statusCode == 200,
               let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {

                let currentObj = json["current"] as? [String: Any]
                let temp = (currentObj?["temperature_2m"] as? NSNumber)?.doubleValue ?? 0.0
                let appTemp = (currentObj?["apparent_temperature"] as? NSNumber)?.doubleValue ?? temp
                let humidity = (currentObj?["relative_humidity_2m"] as? NSNumber)?.intValue ?? 0
                let wCode = (currentObj?["weather_code"] as? NSNumber)?.intValue ?? 0
                let wind = (currentObj?["wind_speed_10m"] as? NSNumber)?.doubleValue ?? 0.0
                let isDay = ((currentObj?["is_day"] as? NSNumber)?.intValue ?? 1) != 0
                let desc = getWeatherDescription(wCode)

                var dailyList: [DailyForecast] = []
                if let dailyObj = json["daily"] as? [String: Any],
                   let times = dailyObj["time"] as? [String] {
                    let maxs = dailyObj["temperature_2m_max"] as? [Any] ?? []
                    let mins = dailyObj["temperature_2m_min"] as? [Any] ?? []
                    let codes = dailyObj["weather_code"] as? [Any] ?? []
                    let probs = dailyObj["precipitation_probability_max"] as? [Any] ?? []
                    let winds = dailyObj["wind_speed_10m_max"] as? [Any] ?? []

                    let dayFormat = DateFormatter()
                    dayFormat.locale = LocalizationManager.shared.currentLocale
                    dayFormat.dateFormat = "EEEE"

                    for i in 0..<times.count {
                        let dStr = times[i]
                        let minT = (i < mins.count ? mins[i] as? NSNumber : nil)?.doubleValue ?? 0.0
                        let maxT = (i < maxs.count ? maxs[i] as? NSNumber : nil)?.doubleValue ?? 0.0
                        let code = (i < codes.count ? codes[i] as? NSNumber : nil)?.intValue ?? 0
                        let prob = (i < probs.count ? probs[i] as? NSNumber : nil)?.intValue ?? 0
                        let wmax = (i < winds.count ? winds[i] as? NSNumber : nil)?.doubleValue ?? 0.0

                        var dayName = dStr
                        if let d = TimeUtil.parseDate(dStr) {
                            dayName = dayFormat.string(from: d).capitalized(with: LocalizationManager.shared.currentLocale)
                        }

                        dailyList.append(DailyForecast(
                            date: dStr,
                            dayName: dayName,
                            minTemp: minT,
                            maxTemp: maxT,
                            weatherCode: code,
                            description: getWeatherDescription(code),
                            precipitationProbability: prob,
                            windSpeedMax: wmax
                        ))
                    }
                }

                let timeFmt = DateFormatter()
                timeFmt.dateFormat = "HH:mm"
                let fetchedTime = timeFmt.string(from: Date())

                return WeatherData(
                    current: CurrentWeather(
                        temperature: temp,
                        apparentTemperature: appTemp,
                        weatherDescription: desc,
                        weatherCode: wCode,
                        humidity: humidity,
                        windSpeed: wind,
                        isDay: isDay
                    ),
                    daily: dailyList,
                    fetchedDate: TimeUtil.getTodayString(),
                    fetchedTime: fetchedTime
                )
            }
        } catch {
            // network error: caller keeps cached forecast
        }

        return nil
    }

    private func getWeatherDescription(_ code: Int) -> String {
        LocalizationManager.shared.weatherDescription(code: code)
    }
}
