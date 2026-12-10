import Foundation

public struct CurrentWeather: Codable, Equatable {
    public let temperature: Double
    public let apparentTemperature: Double
    public let weatherDescription: String
    public let weatherCode: Int
    public let humidity: Int
    public let windSpeed: Double
    public let isDay: Bool

    public init(
        temperature: Double,
        apparentTemperature: Double,
        weatherDescription: String,
        weatherCode: Int,
        humidity: Int,
        windSpeed: Double,
        isDay: Bool = true
    ) {
        self.temperature = temperature
        self.apparentTemperature = apparentTemperature
        self.weatherDescription = weatherDescription
        self.weatherCode = weatherCode
        self.humidity = humidity
        self.windSpeed = windSpeed
        self.isDay = isDay
    }
}

public struct DailyForecast: Identifiable, Codable, Equatable {
    public var id: String { date }
    public let date: String
    public let dayName: String
    public let minTemp: Double
    public let maxTemp: Double
    public let weatherCode: Int
    public let description: String
    public let precipitationProbability: Int
    public let windSpeedMax: Double

    public init(
        date: String,
        dayName: String,
        minTemp: Double,
        maxTemp: Double,
        weatherCode: Int,
        description: String,
        precipitationProbability: Int = 0,
        windSpeedMax: Double = 0.0
    ) {
        self.date = date
        self.dayName = dayName
        self.minTemp = minTemp
        self.maxTemp = maxTemp
        self.weatherCode = weatherCode
        self.description = description
        self.precipitationProbability = precipitationProbability
        self.windSpeedMax = windSpeedMax
    }
}

public struct WeatherData: Codable, Equatable {
    public let current: CurrentWeather
    public let daily: [DailyForecast]
    public let fetchedDate: String?
    public let fetchedTime: String?

    public init(current: CurrentWeather, daily: [DailyForecast], fetchedDate: String? = nil, fetchedTime: String? = nil) {
        self.current = current
        self.daily = daily
        self.fetchedDate = fetchedDate
        self.fetchedTime = fetchedTime
    }

    public func remainingDaysCount(from today: String = TimeUtil.getTodayString()) -> Int {
        daily.filter { $0.date >= today }.count
    }

    public func resolvedForDate(_ today: String = TimeUtil.getTodayString()) -> WeatherData? {
        guard !daily.isEmpty else { return nil }

        if fetchedDate == today {
            return WeatherData(current: current, daily: daily, fetchedDate: fetchedDate, fetchedTime: fetchedTime)
        }

        let target = daily.first(where: { $0.date >= today }) ?? daily[daily.count - 1]
        let avgTemp = (target.minTemp + target.maxTemp) / 2.0
        let hour = Calendar.current.component(.hour, from: Date())
        let adaptedCurrent = CurrentWeather(
            temperature: avgTemp,
            apparentTemperature: avgTemp,
            weatherDescription: target.description,
            weatherCode: target.weatherCode,
            humidity: current.humidity,
            windSpeed: target.windSpeedMax > 0 ? target.windSpeedMax : current.windSpeed,
            isDay: hour >= 6 && hour < 19
        )
        return WeatherData(current: adaptedCurrent, daily: daily, fetchedDate: fetchedDate, fetchedTime: fetchedTime)
    }

    public static func defaultSample() -> WeatherData {
        WeatherData(
            current: CurrentWeather(
                temperature: 17.0,
                apparentTemperature: 16.0,
                weatherDescription: "Parçalı Bulutlu",
                weatherCode: 2,
                humidity: 65,
                windSpeed: 14.0,
                isDay: true
            ),
            daily: [
                DailyForecast(date: "2026-10-29", dayName: "Bugün", minTemp: 12.0, maxTemp: 18.0, weatherCode: 2, description: "Parçalı Bulutlu"),
                DailyForecast(date: "2026-10-30", dayName: "Cuma", minTemp: 11.0, maxTemp: 17.0, weatherCode: 3, description: "Çok Bulutlu"),
                DailyForecast(date: "2026-10-31", dayName: "Cumartesi", minTemp: 10.0, maxTemp: 16.0, weatherCode: 61, description: "Hafif Yağmurlu", precipitationProbability: 40),
                DailyForecast(date: "2026-11-01", dayName: "Pazar", minTemp: 9.0, maxTemp: 15.0, weatherCode: 0, description: "Açık"),
                DailyForecast(date: "2026-11-02", dayName: "Pazartesi", minTemp: 11.0, maxTemp: 18.0, weatherCode: 1, description: "Az Bulutlu")
            ]
        )
    }
}
