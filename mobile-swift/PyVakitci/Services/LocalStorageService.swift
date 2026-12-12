import Foundation
import SQLite3

public enum PrayerSoundMode: Int, Codable, CaseIterable, Identifiable {
    case adhan = 0
    case beep = 1
    case silent = 2

    public var id: Int { rawValue }

    public var title: String {
        switch self {
        case .adhan: return "Adhan"
        case .beep: return "Beep"
        case .silent: return "Silent"
        }
    }

    public var localizedTitle: String {
        switch self {
        case .adhan: return LocalizationManager.shared.tr("mode_ezan")
        case .beep: return LocalizationManager.shared.tr("mode_bip")
        case .silent: return LocalizationManager.shared.tr("mode_sessiz")
        }
    }
}

public class LocalStorageService {
    public static let shared = LocalStorageService()
    private static let sqliteTransient = unsafeBitCast(-1, to: sqlite3_destructor_type.self)

    private let userDefaults = UserDefaults.standard
    private let dbQueue = DispatchQueue(label: "com.rahmanyazgan.pyvakitci.sqlite")
    private var db: OpaquePointer?

    private let keyLocation = "pyvakitci_saved_location"
    private let legacyKeyPrayers = "pyvakitci_cached_prayers"
    private let legacyKeyWeather = "pyvakitci_cached_weather"
    private let keyWarningSound = "pyvakitci_warning_sound"
    private let keyWarningMinutes = "pyvakitci_warning_minutes"
    private let keyVolume = "pyvakitci_volume"
    private let keyVibration = "pyvakitci_vibration"
    private let keyAdhanSupplication = "pyvakitci_ezan_duasi"
    private let keyLanguage = "pyvakitci_language"
    private let keyTodayPrayerCache = "pyvakitci_today_prayer_cache"

    init() {}

    deinit {
        if let db = db {
            sqlite3_close(db)
        }
    }

    private func openDatabaseIfNeeded() {
        guard db == nil else { return }
        let baseDir = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        try? FileManager.default.createDirectory(at: baseDir, withIntermediateDirectories: true)
        let dbPath = baseDir.appendingPathComponent("pyvakitci.db").path

        var handle: OpaquePointer?
        if sqlite3_open(dbPath, &handle) == SQLITE_OK, let opened = handle {
            self.db = opened
            sqlite3_exec(opened, "PRAGMA foreign_keys = ON;", nil, nil, nil)
            if !tableExists(opened, name: "prayertimes") && tableExists(opened, name: "prayer_times") {
                sqlite3_exec(opened, "ALTER TABLE prayer_times RENAME TO prayertimes;", nil, nil, nil)
            }
            let schemaSQL = """
            DROP TABLE IF EXISTS weather_cache;
            CREATE TABLE IF NOT EXISTS prayertimes (
                district_id TEXT NOT NULL,
                date TEXT NOT NULL,
                hijri_date TEXT NOT NULL,
                imsak TEXT NOT NULL,
                gunes TEXT NOT NULL,
                ogle TEXT NOT NULL,
                ikindi TEXT NOT NULL,
                aksam TEXT NOT NULL,
                yatsi TEXT NOT NULL,
                PRIMARY KEY (district_id, date)
            );
            CREATE TABLE IF NOT EXISTS weather (
                district_id TEXT PRIMARY KEY,
                fetched_date TEXT,
                fetched_time TEXT DEFAULT '',
                temperature REAL,
                apparent_temperature REAL,
                weather_description TEXT,
                weather_code INTEGER,
                humidity INTEGER,
                wind_speed REAL,
                is_day INTEGER DEFAULT 1
            );
            CREATE TABLE IF NOT EXISTS weather_forecast (
                district_id TEXT NOT NULL,
                date TEXT NOT NULL,
                day_name TEXT,
                weather_code INTEGER,
                min_temp REAL,
                max_temp REAL,
                precipitation_prob INTEGER DEFAULT 0,
                wind_speed REAL DEFAULT 0,
                PRIMARY KEY (district_id, date),
                FOREIGN KEY (district_id) REFERENCES weather(district_id) ON DELETE CASCADE
            );
            """
            sqlite3_exec(opened, schemaSQL, nil, nil, nil)
            // Silently add missing columns for older database schemas
            sqlite3_exec(opened, "ALTER TABLE prayertimes ADD COLUMN hijri_date TEXT NOT NULL DEFAULT '';", nil, nil, nil)
            sqlite3_exec(opened, "ALTER TABLE weather ADD COLUMN fetched_time TEXT DEFAULT '';", nil, nil, nil)
            sqlite3_exec(opened, "ALTER TABLE weather ADD COLUMN is_day INTEGER DEFAULT 1;", nil, nil, nil)
            sqlite3_exec(opened, "ALTER TABLE weather_forecast ADD COLUMN precipitation_prob INTEGER DEFAULT 0;", nil, nil, nil)
            sqlite3_exec(opened, "ALTER TABLE weather_forecast ADD COLUMN wind_speed REAL DEFAULT 0;", nil, nil, nil)
        } else if let handle = handle {
            sqlite3_close(handle)
        }
    }

    private func tableExists(_ db: OpaquePointer, name: String) -> Bool {
        var stmt: OpaquePointer?
        defer { sqlite3_finalize(stmt) }
        guard sqlite3_prepare_v2(db, "SELECT 1 FROM sqlite_master WHERE type='table' AND name=?;", -1, &stmt, nil) == SQLITE_OK else {
            return false
        }
        bindText(stmt, 1, name)
        return sqlite3_step(stmt) == SQLITE_ROW
    }

    private func bindText(_ stmt: OpaquePointer?, _ index: Int32, _ value: String) {
        value.withCString { sqlite3_bind_text(stmt, index, $0, -1, Self.sqliteTransient) }
    }

    private func columnText(_ stmt: OpaquePointer?, _ index: Int32) -> String {
        guard let cStr = sqlite3_column_text(stmt, index) else { return "" }
        return String(cString: cStr)
    }

    public func getLanguage() -> String {
        return userDefaults.string(forKey: keyLanguage) ?? "tr"
    }

    public func setLanguage(_ lang: String) {
        userDefaults.set(lang, forKey: keyLanguage)
    }

    public func saveLocation(_ location: SelectedLocation) {
        if let data = try? JSONEncoder().encode(location) {
            userDefaults.set(data, forKey: keyLocation)
        }
    }

    public func loadLocation() -> SelectedLocation {
        if let data = userDefaults.data(forKey: keyLocation),
           let loc = try? JSONDecoder().decode(SelectedLocation.self, from: data) {
            return loc
        }
        return SelectedLocation() // Default: TÜRKİYE / İSTANBUL / İSTANBUL
    }

    public func cacheTodayPrayerTimes(districtId: String, times: PrayerTimes) {
        let encoded = [
            districtId, times.date, times.hijriDate,
            times.imsak, times.gunes, times.ogle, times.ikindi, times.aksam, times.yatsi
        ].joined(separator: "|")
        userDefaults.set(encoded, forKey: keyTodayPrayerCache)
    }

    public func loadCachedTodayPrayerTimes(districtId: String, today: String) -> PrayerTimes? {
        guard let raw = userDefaults.string(forKey: keyTodayPrayerCache) else { return nil }
        let p = raw.split(separator: "|", omittingEmptySubsequences: false).map(String.init)
        guard p.count == 9, p[0] == districtId, p[1] == today else { return nil }
        return PrayerTimes(
            date: p[1], hijriDate: p[2],
            imsak: p[3], gunes: p[4], ogle: p[5],
            ikindi: p[6], aksam: p[7], yatsi: p[8]
        )
    }

    public func savePrayerTimes(districtId: String, times: [PrayerTimes]) {
        guard !times.isEmpty else { return }
        dbQueue.sync {
            openDatabaseIfNeeded()
            guard let db = db else { return }
            guard sqlite3_exec(db, "BEGIN TRANSACTION;", nil, nil, nil) == SQLITE_OK else { return }

            var ok = true
            var delStmt: OpaquePointer?
            if sqlite3_prepare_v2(db, "DELETE FROM prayertimes WHERE district_id = ?;", -1, &delStmt, nil) == SQLITE_OK {
                bindText(delStmt, 1, districtId)
                if sqlite3_step(delStmt) != SQLITE_DONE { ok = false }
            } else {
                ok = false
            }
            sqlite3_finalize(delStmt)

            if ok {
                let insertSQL = """
                INSERT OR REPLACE INTO prayertimes
                (district_id, date, hijri_date, imsak, gunes, ogle, ikindi, aksam, yatsi)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?);
                """
                var insStmt: OpaquePointer?
                if sqlite3_prepare_v2(db, insertSQL, -1, &insStmt, nil) == SQLITE_OK {
                    for t in times {
                        sqlite3_reset(insStmt)
                        sqlite3_clear_bindings(insStmt)
                        bindText(insStmt, 1, districtId)
                        bindText(insStmt, 2, t.date)
                        bindText(insStmt, 3, t.hijriDate)
                        bindText(insStmt, 4, t.imsak)
                        bindText(insStmt, 5, t.gunes)
                        bindText(insStmt, 6, t.ogle)
                        bindText(insStmt, 7, t.ikindi)
                        bindText(insStmt, 8, t.aksam)
                        bindText(insStmt, 9, t.yatsi)
                        if sqlite3_step(insStmt) != SQLITE_DONE {
                            ok = false
                            break
                        }
                    }
                } else {
                    ok = false
                }
                sqlite3_finalize(insStmt)
            }

            sqlite3_exec(db, ok ? "COMMIT;" : "ROLLBACK;", nil, nil, nil)
            if ok {
                userDefaults.removeObject(forKey: "\(legacyKeyPrayers)_\(districtId)")
            }
        }
    }

    public func loadPrayerTimes(districtId: String) -> [PrayerTimes] {
        let rows: [PrayerTimes] = dbQueue.sync {
            openDatabaseIfNeeded()
            guard let db = db else { return [] }
            let sql = """
            SELECT date, hijri_date, imsak, gunes, ogle, ikindi, aksam, yatsi
            FROM prayertimes WHERE district_id = ? ORDER BY date ASC;
            """
            var stmt: OpaquePointer?
            defer { sqlite3_finalize(stmt) }
            guard sqlite3_prepare_v2(db, sql, -1, &stmt, nil) == SQLITE_OK else { return [] }
            bindText(stmt, 1, districtId)

            var result: [PrayerTimes] = []
            while sqlite3_step(stmt) == SQLITE_ROW {
                result.append(PrayerTimes(
                    date: columnText(stmt, 0),
                    hijriDate: columnText(stmt, 1),
                    imsak: columnText(stmt, 2),
                    gunes: columnText(stmt, 3),
                    ogle: columnText(stmt, 4),
                    ikindi: columnText(stmt, 5),
                    aksam: columnText(stmt, 6),
                    yatsi: columnText(stmt, 7)
                ))
            }
            return result
        }
        if !rows.isEmpty {
            return rows
        }

        // Backward compatibility: migrate legacy UserDefaults cache to SQLite
        let legacyKey = "\(legacyKeyPrayers)_\(districtId)"
        if let data = userDefaults.data(forKey: legacyKey),
           let list = try? JSONDecoder().decode([PrayerTimes].self, from: data),
           !list.isEmpty {
            savePrayerTimes(districtId: districtId, times: list)
            return list
        }
        return []
    }

    public func saveWeather(districtId: String, weather: WeatherData) {
        dbQueue.sync {
            openDatabaseIfNeeded()
            guard let db = db else { return }
            guard sqlite3_exec(db, "BEGIN TRANSACTION;", nil, nil, nil) == SQLITE_OK else { return }

            var ok = true
            let weatherSQL = """
            INSERT OR REPLACE INTO weather
            (district_id, fetched_date, fetched_time, temperature, apparent_temperature, weather_description, weather_code, humidity, wind_speed, is_day)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
            """
            var wStmt: OpaquePointer?
            if sqlite3_prepare_v2(db, weatherSQL, -1, &wStmt, nil) == SQLITE_OK {
                bindText(wStmt, 1, districtId)
                bindText(wStmt, 2, weather.fetchedDate ?? "")
                bindText(wStmt, 3, weather.fetchedTime ?? "")
                sqlite3_bind_double(wStmt, 4, weather.current.temperature)
                sqlite3_bind_double(wStmt, 5, weather.current.apparentTemperature)
                bindText(wStmt, 6, weather.current.weatherDescription)
                sqlite3_bind_int(wStmt, 7, Int32(weather.current.weatherCode))
                sqlite3_bind_int(wStmt, 8, Int32(weather.current.humidity))
                sqlite3_bind_double(wStmt, 9, weather.current.windSpeed)
                sqlite3_bind_int(wStmt, 10, weather.current.isDay ? 1 : 0)
                if sqlite3_step(wStmt) != SQLITE_DONE { ok = false }
            } else {
                ok = false
            }
            sqlite3_finalize(wStmt)

            if ok {
                var delStmt: OpaquePointer?
                if sqlite3_prepare_v2(db, "DELETE FROM weather_forecast WHERE district_id = ?;", -1, &delStmt, nil) == SQLITE_OK {
                    bindText(delStmt, 1, districtId)
                    if sqlite3_step(delStmt) != SQLITE_DONE { ok = false }
                } else {
                    ok = false
                }
                sqlite3_finalize(delStmt)
            }

            if ok {
                let forecastSQL = """
                INSERT OR REPLACE INTO weather_forecast
                (district_id, date, day_name, weather_code, min_temp, max_temp, precipitation_prob, wind_speed)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?);
                """
                var fStmt: OpaquePointer?
                if sqlite3_prepare_v2(db, forecastSQL, -1, &fStmt, nil) == SQLITE_OK {
                    for day in weather.daily {
                        sqlite3_reset(fStmt)
                        sqlite3_clear_bindings(fStmt)
                        bindText(fStmt, 1, districtId)
                        bindText(fStmt, 2, day.date)
                        bindText(fStmt, 3, day.dayName)
                        sqlite3_bind_int(fStmt, 4, Int32(day.weatherCode))
                        sqlite3_bind_double(fStmt, 5, day.minTemp)
                        sqlite3_bind_double(fStmt, 6, day.maxTemp)
                        sqlite3_bind_int(fStmt, 7, Int32(day.precipitationProbability))
                        sqlite3_bind_double(fStmt, 8, day.windSpeedMax)
                        if sqlite3_step(fStmt) != SQLITE_DONE {
                            ok = false
                            break
                        }
                    }
                } else {
                    ok = false
                }
                sqlite3_finalize(fStmt)
            }

            sqlite3_exec(db, ok ? "COMMIT;" : "ROLLBACK;", nil, nil, nil)
            if ok {
                userDefaults.removeObject(forKey: "\(legacyKeyWeather)_\(districtId)")
            }
        }
    }

    public func loadWeather(districtId: String) -> WeatherData? {
        let cached: WeatherData? = dbQueue.sync {
            openDatabaseIfNeeded()
            guard let db = db else { return nil }
            let weatherSQL = """
            SELECT fetched_date, fetched_time, temperature, apparent_temperature, weather_description, weather_code, humidity, wind_speed, is_day
            FROM weather WHERE district_id = ?;
            """
            var wStmt: OpaquePointer?
            defer { sqlite3_finalize(wStmt) }
            guard sqlite3_prepare_v2(db, weatherSQL, -1, &wStmt, nil) == SQLITE_OK else { return nil }
            bindText(wStmt, 1, districtId)

            guard sqlite3_step(wStmt) == SQLITE_ROW else { return nil }
            let fetchedStr = columnText(wStmt, 0)
            let fetchedTimeStr = columnText(wStmt, 1)
            let current = CurrentWeather(
                temperature: sqlite3_column_double(wStmt, 2),
                apparentTemperature: sqlite3_column_double(wStmt, 3),
                weatherDescription: columnText(wStmt, 4),
                weatherCode: Int(sqlite3_column_int(wStmt, 5)),
                humidity: Int(sqlite3_column_int(wStmt, 6)),
                windSpeed: sqlite3_column_double(wStmt, 7),
                isDay: sqlite3_column_int(wStmt, 8) != 0
            )

            let forecastSQL = """
            SELECT date, day_name, weather_code, min_temp, max_temp, precipitation_prob, wind_speed
            FROM weather_forecast WHERE district_id = ? ORDER BY date ASC;
            """
            var fStmt: OpaquePointer?
            defer { sqlite3_finalize(fStmt) }
            var daily: [DailyForecast] = []
            if sqlite3_prepare_v2(db, forecastSQL, -1, &fStmt, nil) == SQLITE_OK {
                bindText(fStmt, 1, districtId)
                while sqlite3_step(fStmt) == SQLITE_ROW {
                    let code = Int(sqlite3_column_int(fStmt, 2))
                    daily.append(DailyForecast(
                        date: columnText(fStmt, 0),
                        dayName: columnText(fStmt, 1),
                        minTemp: sqlite3_column_double(fStmt, 3),
                        maxTemp: sqlite3_column_double(fStmt, 4),
                        weatherCode: code,
                        description: LocalizationManager.shared.weatherDescription(code: code),
                        precipitationProbability: Int(sqlite3_column_int(fStmt, 5)),
                        windSpeedMax: sqlite3_column_double(fStmt, 6)
                    ))
                }
            }

            return WeatherData(
                current: current,
                daily: daily,
                fetchedDate: fetchedStr.isEmpty ? nil : fetchedStr,
                fetchedTime: fetchedTimeStr.isEmpty ? nil : fetchedTimeStr
            )
        }
        if let cached = cached {
            return cached
        }

        // Backward compatibility: migrate legacy UserDefaults cache to SQLite
        let legacyKey = "\(legacyKeyWeather)_\(districtId)"
        if let data = userDefaults.data(forKey: legacyKey),
           let weather = try? JSONDecoder().decode(WeatherData.self, from: data) {
            saveWeather(districtId: districtId, weather: weather)
            return weather
        }
        return nil
    }

    public func isWarningSoundEnabled() -> Bool {
        if userDefaults.object(forKey: keyWarningSound) == nil {
            return true
        }
        return userDefaults.bool(forKey: keyWarningSound)
    }

    public func setWarningSoundEnabled(_ enabled: Bool) {
        userDefaults.set(enabled, forKey: keyWarningSound)
    }

    public func getWarningMinutes() -> Int {
        let val = userDefaults.integer(forKey: keyWarningMinutes)
        return val == 0 ? 15 : val
    }

    public func setWarningMinutes(_ minutes: Int) {
        userDefaults.set(minutes, forKey: keyWarningMinutes)
    }

    public func getVolume() -> Double {
        if userDefaults.object(forKey: keyVolume) == nil {
            return 1.0
        }
        return userDefaults.double(forKey: keyVolume)
    }

    public func setVolume(_ vol: Double) {
        userDefaults.set(vol, forKey: keyVolume)
    }

    public func isVibrationEnabled() -> Bool {
        if userDefaults.object(forKey: keyVibration) == nil {
            return true
        }
        return userDefaults.bool(forKey: keyVibration)
    }

    public func setVibrationEnabled(_ enabled: Bool) {
        userDefaults.set(enabled, forKey: keyVibration)
    }

    public func isAdhanSupplicationEnabled() -> Bool {
        if userDefaults.object(forKey: keyAdhanSupplication) == nil {
            return true
        }
        return userDefaults.bool(forKey: keyAdhanSupplication)
    }

    public func setAdhanSupplicationEnabled(_ enabled: Bool) {
        userDefaults.set(enabled, forKey: keyAdhanSupplication)
    }

    public func getPrayerSoundMode(prayerName: String) -> PrayerSoundMode {
        let key = "prayer_sound_mode_\(normalizePrayerName(prayerName))"
        if let val = userDefaults.object(forKey: key) as? Int,
           let mode = PrayerSoundMode(rawValue: val) {
            return mode
        }
        // Backward compatibility: check legacy boolean setting
        let legacyKey = "azan_enabled_\(normalizePrayerName(prayerName))"
        if userDefaults.object(forKey: legacyKey) != nil {
            return userDefaults.bool(forKey: legacyKey) ? .adhan : .silent
        }
        return .adhan
    }

    public func setPrayerSoundMode(prayerName: String, mode: PrayerSoundMode) {
        let key = "prayer_sound_mode_\(normalizePrayerName(prayerName))"
        userDefaults.set(mode.rawValue, forKey: key)
        let legacyKey = "azan_enabled_\(normalizePrayerName(prayerName))"
        userDefaults.set(mode != .silent, forKey: legacyKey)
    }

    public func isPrayerSoundEnabled(prayerName: String) -> Bool {
        return getPrayerSoundMode(prayerName: prayerName) != .silent
    }

    public func setPrayerSoundEnabled(prayerName: String, enabled: Bool) {
        setPrayerSoundMode(prayerName: prayerName, mode: enabled ? .adhan : .silent)
    }

    private func normalizePrayerName(_ name: String) -> String {
        return name.lowercased()
            .replacingOccurrences(of: "ı", with: "i")
            .replacingOccurrences(of: "ö", with: "o")
            .replacingOccurrences(of: "ü", with: "u")
            .replacingOccurrences(of: "ş", with: "s")
            .replacingOccurrences(of: "ç", with: "c")
            .replacingOccurrences(of: "ğ", with: "g")
    }
}

