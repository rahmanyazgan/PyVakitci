import SwiftUI
import UIKit

final class OrientationAppDelegate: NSObject, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        supportedInterfaceOrientationsFor window: UIWindow?
    ) -> UIInterfaceOrientationMask {
        UIDevice.current.userInterfaceIdiom == .pad ? .all : .portrait
    }
}

@main
struct PyVakitciApp: App {
    @UIApplicationDelegateAdaptor(OrientationAppDelegate.self) private var appDelegate
    @Environment(\.scenePhase) private var scenePhase
    @StateObject private var themeManager = ThemeManager()
    @StateObject private var compassService = QiblaCompassService.shared
    @StateObject private var audioPlayer = AudioPlayerService.shared
    @ObservedObject private var loc = LocalizationManager.shared

    @State private var selectedTab = 0
    @State private var location: SelectedLocation
    @State private var prayerTimes: PrayerTimes
    @State private var activePrayerInfo: ActivePrayerInfo
    @State private var currentTimeStr: String = TimeUtil.getCurrentTimeString()
    @State private var currentDayString: String = TimeUtil.getTodayString()

    @State private var weatherData: WeatherData = WeatherData.defaultSample()
    @State private var isWeatherRefreshing: Bool = false
    @State private var isWeatherAutoSyncEnabled: Bool
    @State private var lastAutoWeatherSync: Date = Date()

    @State private var countries: [Country] = []
    @State private var cities: [City] = []
    @State private var districts: [District] = []

    private let timer = Timer.publish(every: 1.0, on: .main, in: .common).autoconnect()

    init() {
        let savedLoc = LocalStorageService.shared.loadLocation()
        let today = TimeUtil.getTodayString()
        let initialTimes = LocalStorageService.shared.loadCachedTodayPrayerTimes(
            districtId: savedLoc.districtId, today: today
        ) ?? PrayerTimes.defaultSample()
        _location = State(initialValue: savedLoc)
        _prayerTimes = State(initialValue: initialTimes)
        _activePrayerInfo = State(initialValue: TimeUtil.calculateActivePrayer(prayerTimes: initialTimes))
        _isWeatherAutoSyncEnabled = State(initialValue: LocalStorageService.shared.isWeatherAutoSyncEnabled())
    }

    var body: some Scene {
        WindowGroup {
            let colors = themeManager.colors

            ZStack(alignment: .bottom) {
                Group {
                    switch selectedTab {
                    case 0:
                        HomeScreen(
                            prayerTimes: prayerTimes,
                            activeInfo: activePrayerInfo,
                            location: location,
                            currentTimeStr: currentTimeStr,
                            interfaceMode: themeManager.interfaceMode,
                            colors: colors
                        )
                    case 1:
                        WeatherScreen(
                            location: location,
                            weatherData: weatherData,
                            colors: colors,
                            isLight: themeManager.currentTheme == "varsayilan",
                            isRefreshing: isWeatherRefreshing,
                            isAutoSyncEnabled: isWeatherAutoSyncEnabled,
                            onToggleAutoSync: { enabled in
                                self.isWeatherAutoSyncEnabled = enabled
                                LocalStorageService.shared.setWeatherAutoSyncEnabled(enabled)
                                if enabled {
                                    self.lastAutoWeatherSync = Date()
                                    self.refreshWeatherOnly()
                                }
                            },
                            onRefresh: {
                                refreshWeatherOnly()
                            }
                        )
                    case 2:
                        QiblaScreen(
                            heading: compassService.heading,
                            relativeQiblaAngle: compassService.relativeQiblaAngle,
                            isAligned: compassService.isAligned,
                            hasGps: compassService.hasGpsFix,
                            latitude: compassService.currentLatitude,
                            longitude: compassService.currentLongitude,
                            locationName: compassService.hasGpsFix ? loc.tr("q_live_gps") : "\(location.cityName) / \(location.districtName)",
                            colors: colors,
                            onRefreshLocation: {
                                compassService.refreshLocation()
                            }
                        )
                    case 3:
                        AudioSettingsScreen(colors: colors)
                    case 4:
                        SettingsScreen(
                            themeManager: themeManager,
                            countries: countries,
                            cities: cities,
                            districts: districts,
                            onLocationSaved: { newLoc in
                                self.location = newLoc
                                self.loadData(forceRefresh: true)
                            }
                        )
                    default:
                        EmptyView()
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .padding(.bottom, 64)

                CustomTabBar(
                    selectedTab: $selectedTab,
                    surfaceColor: colors.surface,
                    primaryColor: colors.primary,
                    textColor: colors.text,
                    borderColor: colors.cardBorder
                )
            }
            .background(colors.background.ignoresSafeArea())
            .onReceive(timer) { _ in
                let now = Date()
                self.currentTimeStr = TimeUtil.getCurrentTimeString(date: now)
                self.activePrayerInfo = TimeUtil.calculateActivePrayer(prayerTimes: prayerTimes, date: now)

                // Hourly automatic weather sync when enabled
                if isWeatherAutoSyncEnabled && now.timeIntervalSince(lastAutoWeatherSync) >= 3600 {
                    self.lastAutoWeatherSync = now
                    self.refreshWeatherOnly()
                }

                // Handle midnight date rollover
                let today = TimeUtil.getTodayString(date: now)
                if today != currentDayString {
                    self.currentDayString = today
                    let cached = LocalStorageService.shared.loadPrayerTimes(districtId: location.districtId)
                    if let todayCached = cached.first(where: { $0.date == today }) {
                        self.prayerTimes = todayCached
                        self.activePrayerInfo = TimeUtil.calculateActivePrayer(prayerTimes: todayCached, date: now)
                    }
                    // Refresh 6-day notification queue on new day
                    NotificationService.shared.schedulePrayerNotifications(
                        timesList: cached,
                        locationText: "\(location.cityName) / \(location.districtName)"
                    )
                    if let cachedWeather = LocalStorageService.shared.loadWeather(districtId: location.districtId)?.resolvedForDate(today) {
                        self.weatherData = cachedWeather
                    }
                    if self.weatherData.remainingDaysCount(from: today) <= 4 {
                        self.refreshWeatherOnly()
                    }
                }
            }
            .onAppear {
                NotificationService.shared.requestAuthorization()
                compassService.currentLatitude = location.latitude
                compassService.currentLongitude = location.longitude
                loadData()
            }
            .onChange(of: scenePhase) { newPhase in
                if newPhase != .active {
                    audioPlayer.stopPreviewIfNeeded()
                }
            }
            .onChange(of: selectedTab) { newTab in
                if newTab == 2 {
                    compassService.currentLatitude = location.latitude
                    compassService.currentLongitude = location.longitude
                    compassService.start()
                } else {
                    compassService.stop()
                }
                if newTab == 4 && countries.isEmpty {
                    loadLocationListsIfNeeded()
                }
            }
        }
    }

    private func loadLocationListsIfNeeded() {
        let locSnapshot = location
        Task {
            let fetchedCountries = await DiyanetApiService.shared.getCountries()
            let fetchedCities = await DiyanetApiService.shared.getCities(countryId: locSnapshot.countryId)
            let fetchedDistricts = await DiyanetApiService.shared.getDistricts(
                countryId: locSnapshot.countryId,
                cityId: locSnapshot.cityId,
                cityName: locSnapshot.cityName
            )
            await MainActor.run {
                self.countries = fetchedCountries
                self.cities = fetchedCities
                self.districts = fetchedDistricts
            }
        }
    }

    private func loadData(forceRefresh: Bool = false) {
        let locSnapshot = location
        let today = TimeUtil.getTodayString()
        compassService.currentLatitude = locSnapshot.latitude
        compassService.currentLongitude = locSnapshot.longitude

        Task.detached(priority: .userInitiated) {
            let cached = LocalStorageService.shared.loadPrayerTimes(districtId: locSnapshot.districtId)
            let todayCached = cached.first(where: { $0.date == today })
            let remainingDays = cached.filter { $0.date >= today }.count
            let cachedWeatherRaw = LocalStorageService.shared.loadWeather(districtId: locSnapshot.districtId)
            let cachedWeather = cachedWeatherRaw?.resolvedForDate(today)

            if let todayCached {
                LocalStorageService.shared.cacheTodayPrayerTimes(districtId: locSnapshot.districtId, times: todayCached)
                await MainActor.run {
                    self.prayerTimes = todayCached
                    self.activePrayerInfo = TimeUtil.calculateActivePrayer(prayerTimes: todayCached)
                }
            }
            if let cachedWeather {
                await MainActor.run {
                    self.weatherData = cachedWeather
                }
            }

            let needsPrayerFetch = forceRefresh || todayCached == nil || remainingDays <= 5
            let needsWeatherFetch = forceRefresh || cachedWeatherRaw == nil || cachedWeatherRaw?.fetchedDate != today

            async let prayerRefresh: [PrayerTimes]? = {
                guard needsPrayerFetch else { return nil }
                let times = await DiyanetApiService.shared.fetchMonthlyPrayerTimes(districtId: locSnapshot.districtId)
                if !times.isEmpty {
                    LocalStorageService.shared.savePrayerTimes(districtId: locSnapshot.districtId, times: times)
                }
                return times
            }()

            async let weatherRefresh: Void = {
                guard needsWeatherFetch else { return }
                let (lat, lon) = await WeatherApiService.shared.resolveCoordinates(
                    country: locSnapshot.countryName,
                    city: locSnapshot.cityName,
                    district: locSnapshot.districtName
                )
                if locSnapshot.latitude != lat || locSnapshot.longitude != lon {
                    await MainActor.run {
                        var updated = self.location
                        updated.latitude = lat
                        updated.longitude = lon
                        self.location = updated
                        LocalStorageService.shared.saveLocation(updated)
                        self.compassService.currentLatitude = lat
                        self.compassService.currentLongitude = lon
                    }
                }
                if let weather = await WeatherApiService.shared.fetchWeather(latitude: lat, longitude: lon) {
                    LocalStorageService.shared.saveWeather(districtId: locSnapshot.districtId, weather: weather)
                    let displayWeather = weather.resolvedForDate(today) ?? weather
                    await MainActor.run {
                        self.weatherData = displayWeather
                    }
                }
            }()

            let fetchedTimes = await prayerRefresh
            let activeTimesList = (fetchedTimes?.isEmpty == false)
                ? LocalStorageService.shared.loadPrayerTimes(districtId: locSnapshot.districtId)
                : cached
            if let todayTime = activeTimesList.first(where: { $0.date == today }) {
                LocalStorageService.shared.cacheTodayPrayerTimes(districtId: locSnapshot.districtId, times: todayTime)
                await MainActor.run {
                    self.prayerTimes = todayTime
                    self.activePrayerInfo = TimeUtil.calculateActivePrayer(prayerTimes: todayTime)
                }
            }
            if !activeTimesList.isEmpty {
                NotificationService.shared.schedulePrayerNotifications(
                    timesList: activeTimesList,
                    locationText: "\(locSnapshot.cityName) / \(locSnapshot.districtName)"
                )
            }

            _ = await weatherRefresh
        }
    }

    private func refreshWeatherOnly() {
        guard !isWeatherRefreshing else { return }
        isWeatherRefreshing = true
        let locationSnapshot = location
        let today = TimeUtil.getTodayString()
        Task {
            let (lat, lon) = await WeatherApiService.shared.resolveCoordinates(
                country: locationSnapshot.countryName,
                city: locationSnapshot.cityName,
                district: locationSnapshot.districtName
            )
            if let weather = await WeatherApiService.shared.fetchWeather(latitude: lat, longitude: lon) {
                LocalStorageService.shared.saveWeather(districtId: locationSnapshot.districtId, weather: weather)
                let displayWeather = weather.resolvedForDate(today) ?? weather
                await MainActor.run {
                    self.weatherData = displayWeather
                }
            }
            await MainActor.run {
                self.isWeatherRefreshing = false
            }
        }
    }
}

