package com.rahmanyazgan.pyvakitci.data.remote

import com.rahmanyazgan.pyvakitci.data.model.CurrentWeather
import com.rahmanyazgan.pyvakitci.data.model.DailyForecast
import com.rahmanyazgan.pyvakitci.data.model.WeatherData
import com.rahmanyazgan.pyvakitci.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

class WeatherApiService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun fetchWeather(lat: Double, lon: Double): WeatherData? = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&daily=weather_code,temperature_2m_max,temperature_2m_min&forecast_days=14&timezone=auto"
        val request = Request.Builder().url(url).build()

        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: return@withContext null
                    val root = JSONObject(body)

                    val curObj = root.optJSONObject("current")
                    val temp = curObj?.optDouble("temperature_2m", 0.0) ?: 0.0
                    val appTemp = curObj?.optDouble("apparent_temperature", temp) ?: temp
                    val hum = curObj?.optInt("relative_humidity_2m", 0) ?: 0
                    val wcode = curObj?.optInt("weather_code", 0) ?: 0
                    val wind = curObj?.optDouble("wind_speed_10m", 0.0) ?: 0.0

                    val curDesc = getWeatherDescription(wcode)

                    val dailyList = mutableListOf<DailyForecast>()
                    val dailyObj = root.optJSONObject("daily")
                    if (dailyObj != null) {
                        val times = dailyObj.optJSONArray("time")
                        val maxs = dailyObj.optJSONArray("temperature_2m_max")
                        val mins = dailyObj.optJSONArray("temperature_2m_min")
                        val codes = dailyObj.optJSONArray("weather_code")

                        val count = times?.length() ?: 0
                        val dayFormat = SimpleDateFormat("EEEE", Locale("tr"))
                        val parseFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

                        for (i in 0 until count) {
                            val dStr = times?.optString(i) ?: continue
                            val minT = mins?.optDouble(i) ?: 0.0
                            val maxT = maxs?.optDouble(i) ?: 0.0
                            val code = codes?.optInt(i) ?: 0

                            var dayName = dStr
                            try {
                                val parsed = parseFormat.parse(dStr)
                                if (parsed != null) {
                                    dayName = dayFormat.format(parsed)
                                }
                            } catch (_: Exception) {}

                            dailyList.add(
                                DailyForecast(
                                    date = dStr,
                                    dayName = dayName.replaceFirstChar { it.uppercase(Locale("tr", "TR")) },
                                    minTemp = minT,
                                    maxTemp = maxT,
                                    weatherCode = code,
                                    description = getWeatherDescription(code)
                                )
                            )
                        }
                    }

                    return@withContext WeatherData(
                        current = CurrentWeather(
                            temperature = temp,
                            apparentTemperature = appTemp,
                            weatherDescription = curDesc,
                            weatherCode = wcode,
                            humidity = hum,
                            windSpeed = wind
                        ),
                        daily = dailyList,
                        fetchedDate = TimeUtil.getTodayString()
                    )
                }
            }
        } catch (_: Exception) {
            return@withContext null
        }

        null
    }

    private fun getWeatherDescription(code: Int): String {
        return when (code) {
            0 -> "Açık ve Güneşli"
            1 -> "Çoğunlukla Açık"
            2 -> "Parçalı Bulutlu"
            3 -> "Bulutlu"
            45, 48 -> "Sisli"
            51, 53, 55 -> "Çiseleyen Yağmur"
            61, 63 -> "Yağmurlu"
            65 -> "Kuvvetli Yağmur"
            71, 73, 75 -> "Kar Yağışlı"
            80, 81, 82 -> "Sağanak Yağış"
            95, 96, 99 -> "Gök Gürültülü Fırtına"
            else -> "Açık"
        }
    }
}

