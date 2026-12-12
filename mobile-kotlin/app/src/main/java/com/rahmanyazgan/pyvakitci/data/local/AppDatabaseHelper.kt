package com.rahmanyazgan.pyvakitci.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.rahmanyazgan.pyvakitci.data.model.CurrentWeather
import com.rahmanyazgan.pyvakitci.data.model.DailyForecast
import com.rahmanyazgan.pyvakitci.data.model.PrayerTimes
import com.rahmanyazgan.pyvakitci.data.model.WeatherData
import com.rahmanyazgan.pyvakitci.util.Calverter
import com.rahmanyazgan.pyvakitci.util.L10n

class AppDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "pyvakitci.db"
        private const val DATABASE_VERSION = 4

        private const val TABLE_PRAYERS = "prayertimes"
        private const val COL_ID = "id"
        private const val COL_DISTRICT_ID = "district_id"
        private const val COL_DATE = "date"
        private const val COL_HIJRI = "hijri_date"
        private const val COL_IMSAK = "imsak"
        private const val COL_GUNES = "gunes"
        private const val COL_OGLE = "ogle"
        private const val COL_IKINDI = "ikindi"
        private const val COL_AKSAM = "aksam"
        private const val COL_YATSI = "yatsi"

        private const val TABLE_WEATHER = "weather"
        private const val COL_FETCHED_DATE = "fetched_date"
        private const val COL_FETCHED_TIME = "fetched_time"
        private const val COL_TEMP = "temperature"
        private const val COL_APP_TEMP = "apparent_temperature"
        private const val COL_WEATHER_DESC = "weather_description"
        private const val COL_WEATHER_CODE = "weather_code"
        private const val COL_HUMIDITY = "humidity"
        private const val COL_WIND_SPEED = "wind_speed"
        private const val COL_IS_DAY = "is_day"

        private const val TABLE_WEATHER_FORECAST = "weather_forecast"
        private const val COL_DAY_NAME = "day_name"
        private const val COL_MIN_TEMP = "min_temp"
        private const val COL_MAX_TEMP = "max_temp"
        private const val COL_PRECIP_PROB = "precipitation_prob"
        private const val COL_FORECAST_WIND = "wind_speed"
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    private fun createPrayersTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_PRAYERS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_DISTRICT_ID TEXT NOT NULL,
                $COL_DATE TEXT NOT NULL,
                $COL_HIJRI TEXT,
                $COL_IMSAK TEXT,
                $COL_GUNES TEXT,
                $COL_OGLE TEXT,
                $COL_IKINDI TEXT,
                $COL_AKSAM TEXT,
                $COL_YATSI TEXT,
                UNIQUE($COL_DISTRICT_ID, $COL_DATE) ON CONFLICT REPLACE
            )
            """.trimIndent()
        )
    }

    private fun createWeatherTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_WEATHER (
                $COL_DISTRICT_ID TEXT PRIMARY KEY,
                $COL_FETCHED_DATE TEXT,
                $COL_FETCHED_TIME TEXT DEFAULT '',
                $COL_TEMP REAL,
                $COL_APP_TEMP REAL,
                $COL_WEATHER_DESC TEXT,
                $COL_WEATHER_CODE INTEGER,
                $COL_HUMIDITY INTEGER,
                $COL_WIND_SPEED REAL,
                $COL_IS_DAY INTEGER DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_WEATHER_FORECAST (
                $COL_DISTRICT_ID TEXT NOT NULL,
                $COL_DATE TEXT NOT NULL,
                $COL_DAY_NAME TEXT,
                $COL_WEATHER_CODE INTEGER,
                $COL_MIN_TEMP REAL,
                $COL_MAX_TEMP REAL,
                $COL_PRECIP_PROB INTEGER DEFAULT 0,
                $COL_FORECAST_WIND REAL DEFAULT 0,
                PRIMARY KEY ($COL_DISTRICT_ID, $COL_DATE),
                FOREIGN KEY ($COL_DISTRICT_ID) REFERENCES $TABLE_WEATHER($COL_DISTRICT_ID) ON DELETE CASCADE
            )
            """.trimIndent()
        )
    }

    private fun tableExists(db: SQLiteDatabase, tableName: String): Boolean {
        db.rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?",
            arrayOf(tableName)
        ).use { return it.moveToFirst() }
    }

    override fun onCreate(db: SQLiteDatabase) {
        createPrayersTable(db)
        createWeatherTables(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) {
            if (tableExists(db, "prayer_times") && !tableExists(db, TABLE_PRAYERS)) {
                db.execSQL("ALTER TABLE prayer_times RENAME TO $TABLE_PRAYERS")
            }
            db.execSQL("DROP TABLE IF EXISTS weather_cache")
            createPrayersTable(db)
        }
        if (oldVersion < 4) {
            db.execSQL("DROP TABLE IF EXISTS $TABLE_WEATHER_FORECAST")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_WEATHER")
            createWeatherTables(db)
        }
    }

    fun savePrayerTimes(districtId: String, list: List<PrayerTimes>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (p in list) {
                val cv = ContentValues().apply {
                    put(COL_DISTRICT_ID, districtId)
                    put(COL_DATE, p.date)
                    put(COL_HIJRI, p.hijriDate)
                    put(COL_IMSAK, p.imsak)
                    put(COL_GUNES, p.gunes)
                    put(COL_OGLE, p.ogle)
                    put(COL_IKINDI, p.ikindi)
                    put(COL_AKSAM, p.aksam)
                    put(COL_YATSI, p.yatsi)
                }
                db.insertWithOnConflict(TABLE_PRAYERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getPrayerTimesForDate(districtId: String, date: String): PrayerTimes? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_PRAYERS,
            null,
            "$COL_DISTRICT_ID = ? AND $COL_DATE = ?",
            arrayOf(districtId, date),
            null, null, null
        )
        cursor.use {
            if (it.moveToFirst()) {
                val rowDate = it.getString(it.getColumnIndexOrThrow(COL_DATE))
                val dbHijri = it.getString(it.getColumnIndexOrThrow(COL_HIJRI))?.trim().orEmpty()
                return PrayerTimes(
                    date = rowDate,
                    hijriDate = dbHijri.ifEmpty { Calverter.getHijriDate(rowDate) },
                    imsak = it.getString(it.getColumnIndexOrThrow(COL_IMSAK)) ?: "",
                    gunes = it.getString(it.getColumnIndexOrThrow(COL_GUNES)) ?: "",
                    ogle = it.getString(it.getColumnIndexOrThrow(COL_OGLE)) ?: "",
                    ikindi = it.getString(it.getColumnIndexOrThrow(COL_IKINDI)) ?: "",
                    aksam = it.getString(it.getColumnIndexOrThrow(COL_AKSAM)) ?: "",
                    yatsi = it.getString(it.getColumnIndexOrThrow(COL_YATSI)) ?: ""
                )
            }
        }
        return null
    }

    fun getMonthlyPrayerTimes(districtId: String): List<PrayerTimes> {
        val result = mutableListOf<PrayerTimes>()
        val db = readableDatabase
        db.query(
            TABLE_PRAYERS,
            null,
            "$COL_DISTRICT_ID = ?",
            arrayOf(districtId),
            null, null, "$COL_DATE ASC"
        ).use {
            while (it.moveToNext()) {
                val rowDate = it.getString(it.getColumnIndexOrThrow(COL_DATE))
                val dbHijri = it.getString(it.getColumnIndexOrThrow(COL_HIJRI))?.trim().orEmpty()
                result.add(
                    PrayerTimes(
                        date = rowDate,
                        hijriDate = dbHijri.ifEmpty { Calverter.getHijriDate(rowDate) },
                        imsak = it.getString(it.getColumnIndexOrThrow(COL_IMSAK)) ?: "",
                        gunes = it.getString(it.getColumnIndexOrThrow(COL_GUNES)) ?: "",
                        ogle = it.getString(it.getColumnIndexOrThrow(COL_OGLE)) ?: "",
                        ikindi = it.getString(it.getColumnIndexOrThrow(COL_IKINDI)) ?: "",
                        aksam = it.getString(it.getColumnIndexOrThrow(COL_AKSAM)) ?: "",
                        yatsi = it.getString(it.getColumnIndexOrThrow(COL_YATSI)) ?: ""
                    )
                )
            }
        }
        return result
    }

    fun getRemainingStoredDaysCount(districtId: String, fromDate: String): Int {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT COUNT(*) FROM $TABLE_PRAYERS WHERE $COL_DISTRICT_ID = ? AND $COL_DATE >= ?",
            arrayOf(districtId, fromDate)
        )
        cursor.use {
            if (it.moveToFirst()) {
                return it.getInt(0)
            }
        }
        return 0
    }

    fun getAllStoredDates(districtId: String): List<String> {
        val dates = mutableListOf<String>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_PRAYERS,
            arrayOf(COL_DATE),
            "$COL_DISTRICT_ID = ?",
            arrayOf(districtId),
            null, null, "$COL_DATE ASC"
        )
        cursor.use {
            while (it.moveToNext()) {
                dates.add(it.getString(0))
            }
        }
        return dates
    }

    fun saveWeatherCache(districtId: String, data: WeatherData) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val weatherCv = ContentValues().apply {
                put(COL_DISTRICT_ID, districtId)
                put(COL_FETCHED_DATE, data.fetchedDate)
                put(COL_FETCHED_TIME, data.fetchedTime)
                put(COL_TEMP, data.current.temperature)
                put(COL_APP_TEMP, data.current.apparentTemperature)
                put(COL_WEATHER_DESC, data.current.weatherDescription)
                put(COL_WEATHER_CODE, data.current.weatherCode)
                put(COL_HUMIDITY, data.current.humidity)
                put(COL_WIND_SPEED, data.current.windSpeed)
                put(COL_IS_DAY, if (data.current.isDay) 1 else 0)
            }
            db.insertWithOnConflict(TABLE_WEATHER, null, weatherCv, SQLiteDatabase.CONFLICT_REPLACE)

            db.delete(TABLE_WEATHER_FORECAST, "$COL_DISTRICT_ID = ?", arrayOf(districtId))
            for (d in data.daily) {
                val forecastCv = ContentValues().apply {
                    put(COL_DISTRICT_ID, districtId)
                    put(COL_DATE, d.date)
                    put(COL_DAY_NAME, d.dayName)
                    put(COL_WEATHER_CODE, d.weatherCode)
                    put(COL_MIN_TEMP, d.minTemp)
                    put(COL_MAX_TEMP, d.maxTemp)
                    put(COL_PRECIP_PROB, d.precipitationProbability)
                    put(COL_FORECAST_WIND, d.windSpeedMax)
                }
                db.insertWithOnConflict(TABLE_WEATHER_FORECAST, null, forecastCv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } catch (_: Exception) {
        } finally {
            db.endTransaction()
        }
    }

    fun loadWeatherCache(districtId: String, today: String): WeatherData? {
        return try {
            val db = readableDatabase
            val (fetchedDate, fetchedTime, baseCurrent) = db.query(
                TABLE_WEATHER,
                null,
                "$COL_DISTRICT_ID = ?",
                arrayOf(districtId),
                null, null, null
            ).use {
                if (!it.moveToFirst()) return null
                val date = it.getString(it.getColumnIndexOrThrow(COL_FETCHED_DATE)) ?: ""
                val time = it.getString(it.getColumnIndexOrThrow(COL_FETCHED_TIME)) ?: ""
                val cur = CurrentWeather(
                    temperature = it.getDouble(it.getColumnIndexOrThrow(COL_TEMP)),
                    apparentTemperature = it.getDouble(it.getColumnIndexOrThrow(COL_APP_TEMP)),
                    weatherDescription = it.getString(it.getColumnIndexOrThrow(COL_WEATHER_DESC)) ?: "",
                    weatherCode = it.getInt(it.getColumnIndexOrThrow(COL_WEATHER_CODE)),
                    humidity = it.getInt(it.getColumnIndexOrThrow(COL_HUMIDITY)),
                    windSpeed = it.getDouble(it.getColumnIndexOrThrow(COL_WIND_SPEED)),
                    isDay = it.getInt(it.getColumnIndexOrThrow(COL_IS_DAY)) != 0
                )
                Triple(date, time, cur)
            }

            val validDaily = mutableListOf<DailyForecast>()
            db.query(
                TABLE_WEATHER_FORECAST,
                null,
                "$COL_DISTRICT_ID = ?",
                arrayOf(districtId),
                null, null, "$COL_DATE ASC"
            ).use {
                while (it.moveToNext()) {
                    val date = it.getString(it.getColumnIndexOrThrow(COL_DATE)) ?: continue
                    val code = it.getInt(it.getColumnIndexOrThrow(COL_WEATHER_CODE))
                    validDaily.add(
                        DailyForecast(
                            date = date,
                            dayName = it.getString(it.getColumnIndexOrThrow(COL_DAY_NAME)) ?: date,
                            minTemp = it.getDouble(it.getColumnIndexOrThrow(COL_MIN_TEMP)),
                            maxTemp = it.getDouble(it.getColumnIndexOrThrow(COL_MAX_TEMP)),
                            weatherCode = code,
                            description = L10n.weather(code),
                            precipitationProbability = it.getInt(it.getColumnIndexOrThrow(COL_PRECIP_PROB)),
                            windSpeedMax = it.getDouble(it.getColumnIndexOrThrow(COL_FORECAST_WIND))
                        )
                    )
                }
            }
            if (validDaily.isEmpty()) return null

            val displayCurrent = if (fetchedDate == today) {
                baseCurrent
            } else {
                val todayForecast = validDaily.firstOrNull { it.date >= today } ?: validDaily.last()
                val avgTemp = (todayForecast.minTemp + todayForecast.maxTemp) / 2.0
                val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                baseCurrent.copy(
                    temperature = avgTemp,
                    apparentTemperature = avgTemp,
                    weatherDescription = todayForecast.description,
                    weatherCode = todayForecast.weatherCode,
                    windSpeed = if (todayForecast.windSpeedMax > 0.0) todayForecast.windSpeedMax else baseCurrent.windSpeed,
                    isDay = hour in 6..18
                )
            }

            WeatherData(
                current = displayCurrent,
                daily = validDaily,
                fetchedDate = fetchedDate,
                fetchedTime = fetchedTime
            )
        } catch (_: Exception) {
            null
        }
    }
}

