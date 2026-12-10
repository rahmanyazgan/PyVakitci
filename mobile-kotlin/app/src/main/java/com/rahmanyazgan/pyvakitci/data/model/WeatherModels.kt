package com.rahmanyazgan.pyvakitci.data.model

data class CurrentWeather(
    val temperature: Double,
    val apparentTemperature: Double,
    val weatherDescription: String,
    val weatherCode: Int,
    val humidity: Int,
    val windSpeed: Double,
    val isDay: Boolean = true,
    val iconRes: String = "sunny"
)

data class DailyForecast(
    val date: String,
    val dayName: String,
    val minTemp: Double,
    val maxTemp: Double,
    val weatherCode: Int,
    val description: String,
    val precipitationProbability: Int = 0,
    val windSpeedMax: Double = 0.0
)

data class WeatherData(
    val current: CurrentWeather,
    val daily: List<DailyForecast>,
    val fetchedDate: String = "",
    val fetchedTime: String = ""
)

