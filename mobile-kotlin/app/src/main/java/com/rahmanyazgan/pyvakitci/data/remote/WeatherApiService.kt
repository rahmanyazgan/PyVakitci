package com.rahmanyazgan.pyvakitci.data.remote

import com.rahmanyazgan.pyvakitci.data.model.CurrentWeather
import com.rahmanyazgan.pyvakitci.data.model.DailyForecast
import com.rahmanyazgan.pyvakitci.data.model.WeatherData
import com.rahmanyazgan.pyvakitci.util.L10n
import com.rahmanyazgan.pyvakitci.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class WeatherApiService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    companion object {
        private val TR_LOCALE = Locale("tr", "TR")

        // Fallback coordinates for all 81 Turkish provinces (matching desktop)
        private val TR_CITY_COORDS: Map<String, Pair<Double, Double>> = mapOf(
            "ADANA" to (37.0000 to 35.3213), "ADIYAMAN" to (37.7648 to 38.2786), "AFYONKARAHİSAR" to (38.7507 to 30.5567),
            "AĞRI" to (39.7191 to 43.0503), "AMASYA" to (40.6499 to 35.8353), "ANKARA" to (39.9208 to 32.8541),
            "ANTALYA" to (36.8841 to 30.7056), "ARTVİN" to (41.1828 to 41.8183), "AYDIN" to (37.8560 to 27.8416),
            "BALIKESİR" to (39.6484 to 27.8826), "BİLECİK" to (40.1451 to 29.9799), "BİNGÖL" to (38.8854 to 40.4980),
            "BİTLİS" to (38.4006 to 42.1095), "BOLU" to (40.7392 to 31.6089), "BURDUR" to (37.7203 to 30.2908),
            "BURSA" to (40.1885 to 29.0610), "ÇANAKKALE" to (40.1553 to 26.4142), "ÇANKIRI" to (40.6013 to 33.6134),
            "ÇORUM" to (40.5506 to 34.9556), "DENİZLİ" to (37.7765 to 29.0864), "DİYARBAKIR" to (37.9144 to 40.2306),
            "EDİRNE" to (41.6818 to 26.5623), "ELAZIĞ" to (38.6810 to 39.2264), "ERZİNCAN" to (39.7500 to 39.5000),
            "ERZURUM" to (39.9000 to 41.2700), "ESKİŞEHİR" to (39.7767 to 30.5206), "GAZİANTEP" to (37.0662 to 37.3833),
            "GİRESUN" to (40.9128 to 38.3895), "GÜMÜŞHANE" to (40.4386 to 39.5086), "HAKKARİ" to (37.5833 to 43.7333),
            "HATAY" to (36.2021 to 36.1606), "ISPARTA" to (37.7648 to 30.5566), "MERSİN" to (36.8121 to 34.6415),
            "İSTANBUL" to (41.0082 to 28.9784), "İZMİR" to (38.4237 to 27.1428), "KARS" to (40.6013 to 43.0975),
            "KASTAMONU" to (41.3887 to 33.7827), "KAYSERİ" to (38.7312 to 35.4787), "KIRKLARELİ" to (41.7333 to 27.2167),
            "KIRŞEHİR" to (39.1425 to 34.1709), "KOCAELİ" to (40.8533 to 29.8815), "KONYA" to (37.8667 to 32.4833),
            "KÜTAHYA" to (39.4167 to 29.9833), "MALATYA" to (38.3552 to 38.3095), "MANİSA" to (38.6191 to 27.4289),
            "KAHRAMANMARAŞ" to (37.5858 to 36.9371), "MARDİN" to (37.3212 to 40.7245), "MUĞLA" to (37.2153 to 28.3636),
            "MUŞ" to (38.9462 to 41.7539), "NEVŞEHİR" to (38.6939 to 34.6857), "NİĞDE" to (37.9667 to 34.6833),
            "ORDU" to (40.9839 to 37.8764), "RİZE" to (41.0201 to 40.5234), "SAKARYA" to (40.7569 to 30.3783),
            "SAMSUN" to (41.2867 to 36.3300), "SİİRT" to (37.9333 to 41.9500), "SİNOP" to (42.0231 to 35.1531),
            "SİVAS" to (39.7477 to 37.0179), "TEKİRDAĞ" to (40.9833 to 27.5167), "TOKAT" to (40.3167 to 36.5500),
            "TRABZON" to (41.0027 to 39.7168), "TUNCELİ" to (39.1079 to 39.5401), "ŞANLIURFA" to (37.1591 to 38.7969),
            "UŞAK" to (38.6823 to 29.4082), "VAN" to (38.4891 to 43.4089), "YOZGAT" to (39.8181 to 34.8147),
            "ZONGULDAK" to (41.4564 to 31.7987), "AKSARAY" to (38.3687 to 34.0370), "BAYBURT" to (40.2552 to 40.2249),
            "KARAMAN" to (37.1759 to 33.2287), "KIRIKKALE" to (39.8468 to 33.5153), "BATMAN" to (37.8812 to 41.1351),
            "ŞIRNAK" to (37.4187 to 42.4918), "BARTIN" to (41.6344 to 32.3375), "ARDAHAN" to (41.1105 to 42.7022),
            "IĞDIR" to (39.9167 to 44.0333), "YALOVA" to (40.6500 to 29.2667), "KARABÜK" to (41.2061 to 32.6204),
            "KİLİS" to (36.7184 to 37.1212), "OSMANİYE" to (37.0742 to 36.2478), "DÜZCE" to (40.8438 to 31.1565)
        )
    }

    /** Resolves coordinates via Open-Meteo Geocoding with Turkish province fallback. */
    suspend fun resolveCoordinates(country: String, city: String, district: String): Pair<Double, Double> =
        withContext(Dispatchers.IO) {
            val trimmedCountry = country.trim()
            val trimmedCity = city.trim()
            val trimmedDistrict = district.trim()
            val queries = buildList {
                if (trimmedDistrict.isNotEmpty() && !trimmedDistrict.equals(trimmedCity, ignoreCase = true)) add(trimmedDistrict)
                if (trimmedCity.isNotEmpty()) add(trimmedCity)
            }
            val isTurkey = trimmedCountry.equals("TÜRKİYE", ignoreCase = true) || trimmedCountry.equals("TURKIYE", ignoreCase = true)

            for (query in queries) {
                try {
                    val encoded = URLEncoder.encode(query, "UTF-8").replace("+", "%20")
                    val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=5&language=tr&format=json"
                    val request = Request.Builder().url(url).build()
                    client.newCall(request).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val body = resp.body?.string() ?: return@use
                            val results = JSONObject(body).optJSONArray("results") ?: return@use
                            if (results.length() > 0) {
                                if (isTurkey) {
                                    for (i in 0 until results.length()) {
                                        val r = results.getJSONObject(i)
                                        if (r.optString("country_code") == "TR") {
                                            return@withContext r.getDouble("latitude") to r.getDouble("longitude")
                                        }
                                    }
                                }
                                val r0 = results.getJSONObject(0)
                                return@withContext r0.getDouble("latitude") to r0.getDouble("longitude")
                            }
                        }
                    }
                } catch (_: Exception) {
                }
            }

            TR_CITY_COORDS[trimmedCity.uppercase(TR_LOCALE)]?.let { return@withContext it }
            TR_CITY_COORDS[trimmedDistrict.uppercase(TR_LOCALE)]?.let { return@withContext it }
            41.0082 to 28.9784
        }

    suspend fun fetchWeather(country: String, city: String, district: String): WeatherData? {
        val (lat, lon) = resolveCoordinates(country, city, district)
        return fetchWeather(lat, lon)
    }

    suspend fun fetchWeather(lat: Double, lon: Double): WeatherData? = withContext(Dispatchers.IO) {
        val latStr = String.format(Locale.US, "%.4f", lat)
        val lonStr = String.format(Locale.US, "%.4f", lon)
        val url = "https://api.open-meteo.com/v1/forecast?" +
            "latitude=$latStr&longitude=$lonStr" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max" +
            "&timezone=auto&forecast_days=14"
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
                    val isDay = (curObj?.optInt("is_day", 1) ?: 1) != 0

                    val dailyList = mutableListOf<DailyForecast>()
                    val dailyObj = root.optJSONObject("daily")
                    if (dailyObj != null) {
                        val times = dailyObj.optJSONArray("time")
                        val maxs = dailyObj.optJSONArray("temperature_2m_max")
                        val mins = dailyObj.optJSONArray("temperature_2m_min")
                        val codes = dailyObj.optJSONArray("weather_code")
                        val probs = dailyObj.optJSONArray("precipitation_probability_max")
                        val winds = dailyObj.optJSONArray("wind_speed_10m_max")

                        val count = times?.length() ?: 0
                        val dayFormat = SimpleDateFormat("EEEE", TR_LOCALE)
                        val parseFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

                        for (i in 0 until count) {
                            val dStr = times?.optString(i) ?: continue
                            val minT = if (mins != null && !mins.isNull(i)) mins.optDouble(i, 0.0) else 0.0
                            val maxT = if (maxs != null && !maxs.isNull(i)) maxs.optDouble(i, 0.0) else 0.0
                            val code = if (codes != null && !codes.isNull(i)) codes.optInt(i, 0) else 0
                            val prob = if (probs != null && !probs.isNull(i)) probs.optInt(i, 0) else 0
                            val wmax = if (winds != null && !winds.isNull(i)) winds.optDouble(i, 0.0) else 0.0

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
                                    dayName = dayName.replaceFirstChar { it.uppercase(TR_LOCALE) },
                                    minTemp = minT,
                                    maxTemp = maxT,
                                    weatherCode = code,
                                    description = L10n.weather(code),
                                    precipitationProbability = prob,
                                    windSpeedMax = wmax
                                )
                            )
                        }
                    }

                    val fetchedTime = SimpleDateFormat("HH:mm", Locale.US).format(Calendar.getInstance().time)
                    return@withContext WeatherData(
                        current = CurrentWeather(
                            temperature = temp,
                            apparentTemperature = appTemp,
                            weatherDescription = L10n.weather(wcode),
                            weatherCode = wcode,
                            humidity = hum,
                            windSpeed = wind,
                            isDay = isDay
                        ),
                        daily = dailyList,
                        fetchedDate = TimeUtil.getTodayString(),
                        fetchedTime = fetchedTime
                    )
                }
            }
        } catch (_: Exception) {
            return@withContext null
        }

        null
    }
}
