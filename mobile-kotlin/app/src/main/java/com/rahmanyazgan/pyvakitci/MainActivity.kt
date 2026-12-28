package com.rahmanyazgan.pyvakitci

import android.Manifest
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.rahmanyazgan.pyvakitci.data.local.AppDatabaseHelper
import com.rahmanyazgan.pyvakitci.data.local.PreferencesManager
import com.rahmanyazgan.pyvakitci.data.model.City
import com.rahmanyazgan.pyvakitci.data.model.Country
import com.rahmanyazgan.pyvakitci.data.model.District
import com.rahmanyazgan.pyvakitci.data.model.PrayerTimes
import com.rahmanyazgan.pyvakitci.data.remote.DiyanetApiService
import com.rahmanyazgan.pyvakitci.data.remote.WeatherApiService
import com.rahmanyazgan.pyvakitci.sensor.QiblaCompassManager
import com.rahmanyazgan.pyvakitci.service.AudioPlayerManager
import com.rahmanyazgan.pyvakitci.service.BootReceiver
import com.rahmanyazgan.pyvakitci.service.EzanPlaybackService
import com.rahmanyazgan.pyvakitci.service.PrayerNotificationHelper
import com.rahmanyazgan.pyvakitci.widget.PrayerWidgetProvider
import com.rahmanyazgan.pyvakitci.ui.components.BottomNavBar
import com.rahmanyazgan.pyvakitci.ui.screens.AudioSettingsScreen
import com.rahmanyazgan.pyvakitci.ui.screens.HomeScreen
import com.rahmanyazgan.pyvakitci.ui.screens.QiblaScreen
import com.rahmanyazgan.pyvakitci.ui.screens.SettingsScreen
import com.rahmanyazgan.pyvakitci.ui.screens.WeatherScreen
import com.rahmanyazgan.pyvakitci.ui.theme.PyVakitciTheme
import com.rahmanyazgan.pyvakitci.ui.theme.getAppColors
import com.rahmanyazgan.pyvakitci.util.TimeUtil
import com.rahmanyazgan.pyvakitci.util.L10n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var prefs: PreferencesManager
    private val dbHelper by lazy { AppDatabaseHelper(this) }
    private val diyanetApi by lazy { DiyanetApiService() }
    private val weatherApi by lazy { WeatherApiService() }
    private val audioPlayer by lazy { AudioPlayerManager(this) }
    private var compassManager: QiblaCompassManager? = null
    private var currentSelectedTab: Int = 0
    private var closeBlockedToast: Toast? = null

    private fun showEzanCloseBlockedToast() {
        closeBlockedToast?.cancel()
        closeBlockedToast = Toast.makeText(
            this,
            L10n.t("ezan_close_blocked"),
            Toast.LENGTH_SHORT
        ).also { it.show() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestedOrientation = if (resources.configuration.smallestScreenWidthDp >= 600) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        L10n.init(this)
        prefs = PreferencesManager(this)

        setContent {
            val isEzanPlaying by AudioPlayerManager.isEzanPlayingFlow.collectAsState()
            BackHandler(enabled = isEzanPlaying) {
                showEzanCloseBlockedToast()
            }

            var selectedTheme by remember { mutableStateOf(prefs.theme) }
            var selectedMode by remember { mutableStateOf(prefs.interfaceMode) }
            var selectedTab by remember { mutableIntStateOf(0) }
            currentSelectedTab = selectedTab

            val appColors = getAppColors(selectedTheme)

            // Current Time & Remaining (instant first frame from SharedPreferences, zero SQLite on UI thread)
            var currentTimeStr by remember { mutableStateOf(TimeUtil.getCurrentTimeString()) }
            var prayerTimes by remember {
                val today = TimeUtil.getTodayString()
                val cached = prefs.getCachedTodayPrayerTimes(prefs.location.districtId, today)
                mutableStateOf(cached ?: PrayerTimes.defaultSample())
            }
            var monthlyPrayerTimes by remember { mutableStateOf<List<PrayerTimes>>(emptyList()) }

            var activePrayerInfo by remember {
                mutableStateOf(TimeUtil.calculateActivePrayer(prayerTimes))
            }

            // Weather state loaded asynchronously off the main thread
            var weatherData by remember { mutableStateOf<com.rahmanyazgan.pyvakitci.data.model.WeatherData?>(null) }
            var isWeatherRefreshing by remember { mutableStateOf(false) }
            var isWeatherAutoSyncEnabled by remember { mutableStateOf(prefs.isWeatherAutoSyncEnabled) }

            // Compass state (active only on the Qibla tab)
            var azimuth by remember { mutableFloatStateOf(0f) }
            var qiblaAngle by remember { mutableFloatStateOf(0f) }
            var isAligned by remember { mutableStateOf(false) }
            var hasGps by remember { mutableStateOf(false) }
            var currentLat by remember { mutableDoubleStateOf(prefs.location.latitude) }
            var currentLon by remember { mutableDoubleStateOf(prefs.location.longitude) }

            // Permissions launcher (Location & Notification)
            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { perms ->
                val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                              perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                if (granted && selectedTab == 2) {
                    compassManager?.requestLocationUpdates()
                }
            }

            LaunchedEffect(Unit) {
                val perms = mutableListOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    perms.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                permissionLauncher.launch(perms.toTypedArray())
            }

            // Location lists
            var countries by remember { mutableStateOf<List<Country>>(emptyList()) }
            var cities by remember { mutableStateOf<List<City>>(emptyList()) }
            var districts by remember { mutableStateOf<List<District>>(emptyList()) }

            val scope = rememberCoroutineScope()

            fun refreshWeather() {
                if (!isWeatherRefreshing) {
                    isWeatherRefreshing = true
                    scope.launch {
                        val loc = prefs.location
                        val (lat, lon) = weatherApi.resolveCoordinates(loc.countryName, loc.cityName, loc.districtName)
                        if (loc.latitude != lat || loc.longitude != lon) {
                            prefs.location = loc.copy(latitude = lat, longitude = lon)
                        }
                        val fresh = weatherApi.fetchWeather(lat, lon)
                        if (fresh != null) {
                            withContext(Dispatchers.IO) { dbHelper.saveWeatherCache(loc.districtId, fresh) }
                            weatherData = fresh
                        }
                        isWeatherRefreshing = false
                    }
                }
            }

            // Hourly automatic weather sync when enabled
            LaunchedEffect(isWeatherAutoSyncEnabled, prefs.location.districtId) {
                while (isWeatherAutoSyncEnabled) {
                    delay(60 * 60 * 1000L)
                    refreshWeather()
                }
            }

            // Minute-level trigger guards to prevent duplicate adhan/warning playback
            var lastTriggeredPrayerMinute by remember { mutableStateOf<String?>(null) }
            var lastTriggeredWarningMinute by remember { mutableStateOf<String?>(null) }

            // 1-second clock tick and prayer/warning trigger loop
            LaunchedEffect(prayerTimes, prefs.isWarningSoundEnabled, prefs.warningMinutes) {
                while (true) {
                    val now = Calendar.getInstance()
                    val today = TimeUtil.getTodayString()
                    if (prayerTimes.date != today) {
                        val (nextDayTimes, nextMonthly) = withContext(Dispatchers.IO) {
                            dbHelper.getPrayerTimesForDate(prefs.location.districtId, today) to
                                dbHelper.getMonthlyPrayerTimes(prefs.location.districtId)
                        }
                        if (nextDayTimes != null) {
                            prayerTimes = nextDayTimes
                            prefs.cacheTodayPrayerTimes(prefs.location.districtId, nextDayTimes)
                        }
                        monthlyPrayerTimes = nextMonthly
                        weatherData = withContext(Dispatchers.IO) {
                            dbHelper.loadWeatherCache(prefs.location.districtId, today)
                        } ?: weatherData
                        val remainingWeatherDays = weatherData?.daily?.count { it.date >= today } ?: 0
                        if (remainingWeatherDays <= 4 && !isWeatherRefreshing) {
                            isWeatherRefreshing = true
                            scope.launch {
                                val loc = prefs.location
                                val (lat, lon) = weatherApi.resolveCoordinates(loc.countryName, loc.cityName, loc.districtName)
                                val fresh = weatherApi.fetchWeather(lat, lon)
                                if (fresh != null) {
                                    withContext(Dispatchers.IO) { dbHelper.saveWeatherCache(loc.districtId, fresh) }
                                    weatherData = fresh
                                }
                                isWeatherRefreshing = false
                            }
                        }
                    }
                    currentTimeStr = TimeUtil.getCurrentTimeString()
                    activePrayerInfo = TimeUtil.calculateActivePrayer(prayerTimes, now)

                    val currentHourMinute = String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
                    val currentMinuteTotal = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

                    val prayers = listOf(
                        "İmsak" to prayerTimes.imsak,
                        "Öğle" to prayerTimes.ogle,
                        "İkindi" to prayerTimes.ikindi,
                        "Akşam" to prayerTimes.aksam,
                        "Yatsı" to prayerTimes.yatsi
                    )

                    // 1) Prayer time entry trigger (once per minute)
                    for ((name, timeStr) in prayers) {
                        if (timeStr == currentHourMinute) {
                            val triggerKey = "${TimeUtil.getTodayString()}_${timeStr}_$name"
                            val prayerKey = prefs.normalizePrayerKey(name)
                            val prayerTag = "ezan_$prayerKey"

                            if (AudioPlayerManager.isAnyAudioPlaying() &&
                                (AudioPlayerManager.currentPlayingTag == prayerTag || AudioPlayerManager.currentPlayingTag == "ezan_duasi")) {
                                lastTriggeredPrayerMinute = triggerKey
                            } else if (lastTriggeredPrayerMinute != triggerKey &&
                                       AudioPlayerManager.lastTriggeredKey != triggerKey &&
                                       !AudioPlayerManager.isScheduledAudioPlaying) {
                                lastTriggeredPrayerMinute = triggerKey
                                AudioPlayerManager.lastTriggeredKey = triggerKey
                                PrayerWidgetProvider.updateAllWidgets(this@MainActivity)
                                if (prefs.isPrayerSoundEnabled(prayerKey)) {
                                    val loc = prefs.location
                                    EzanPlaybackService.startEzan(
                                        this@MainActivity,
                                        name,
                                        timeStr,
                                        "${loc.cityName} / ${loc.districtName}"
                                    )
                                }
                            }
                        }
                    }

                    // 2) Pre-prayer warning trigger (once per minute)
                    if (prefs.isWarningSoundEnabled && prefs.warningMinutes > 0) {
                        for ((name, timeStr) in prayers) {
                            val pMinutes = TimeUtil.timeToMinutes(timeStr)
                            val targetWarnMinute = pMinutes - prefs.warningMinutes
                            if (targetWarnMinute == currentMinuteTotal) {
                                val warnTriggerKey = "${TimeUtil.getTodayString()}_${timeStr}_warn_$name"
                                val warnTag = "uyari_$name"

                                if (AudioPlayerManager.isAnyAudioPlaying() && AudioPlayerManager.currentPlayingTag == warnTag) {
                                    lastTriggeredWarningMinute = warnTriggerKey
                                } else if (lastTriggeredWarningMinute != warnTriggerKey &&
                                           AudioPlayerManager.lastTriggeredKey != warnTriggerKey &&
                                           !AudioPlayerManager.isScheduledAudioPlaying) {
                                    lastTriggeredWarningMinute = warnTriggerKey
                                    AudioPlayerManager.lastTriggeredKey = warnTriggerKey
                                    EzanPlaybackService.startWarning(
                                        this@MainActivity,
                                        name,
                                        prefs.warningMinutes
                                    )
                                }
                            }
                        }
                    }

                    delay(1000)
                }
            }

            // Load cached SQLite data off the main thread, then refresh network data in parallel only when needed
            LaunchedEffect(prefs.location.districtId) {
                val loc = prefs.location
                val today = TimeUtil.getTodayString()

                val (dbToday, remainingDays, cachedWeather, dbMonthly) = withContext(Dispatchers.IO) {
                    PrayerNotificationHelper(this@MainActivity)
                    val t = dbHelper.getPrayerTimesForDate(loc.districtId, today)
                    val rem = dbHelper.getRemainingStoredDaysCount(loc.districtId, today)
                    val w = dbHelper.loadWeatherCache(loc.districtId, today)
                    val m = dbHelper.getMonthlyPrayerTimes(loc.districtId)
                    listOf(t, rem, w, m)
                }

                val loadedToday = dbToday as PrayerTimes?
                val loadedRemaining = remainingDays as Int
                val loadedWeather = cachedWeather as com.rahmanyazgan.pyvakitci.data.model.WeatherData?
                @Suppress("UNCHECKED_CAST")
                monthlyPrayerTimes = dbMonthly as List<PrayerTimes>

                if (loadedToday != null) {
                    prayerTimes = loadedToday
                    activePrayerInfo = TimeUtil.calculateActivePrayer(loadedToday)
                    prefs.cacheTodayPrayerTimes(loc.districtId, loadedToday)
                }
                if (loadedWeather != null) {
                    weatherData = loadedWeather
                }

                val prayerJob = async(Dispatchers.IO) {
                    if (loadedToday == null || loadedRemaining <= 5) {
                        val fetched = diyanetApi.fetchMonthlyTimes(loc.districtId)
                        if (fetched.isNotEmpty()) {
                            dbHelper.savePrayerTimes(loc.districtId, fetched)
                            val refreshedToday = dbHelper.getPrayerTimesForDate(loc.districtId, today)
                            val refreshedMonthly = dbHelper.getMonthlyPrayerTimes(loc.districtId)
                            if (refreshedToday != null) {
                                prefs.cacheTodayPrayerTimes(loc.districtId, refreshedToday)
                            }
                            withContext(Dispatchers.Main) {
                                if (refreshedToday != null) {
                                    prayerTimes = refreshedToday
                                    activePrayerInfo = TimeUtil.calculateActivePrayer(refreshedToday)
                                }
                                monthlyPrayerTimes = refreshedMonthly
                            }
                        }
                    }
                    try {
                        BootReceiver.schedulePrayerAlarms(this@MainActivity)
                        PrayerWidgetProvider.updateAllWidgets(this@MainActivity)
                    } catch (_: Exception) {}
                }

                val weatherJob = async(Dispatchers.IO) {
                    if (loadedWeather == null || loadedWeather.fetchedDate != today) {
                        val (resolvedLat, resolvedLon) = weatherApi.resolveCoordinates(loc.countryName, loc.cityName, loc.districtName)
                        if (loc.latitude != resolvedLat || loc.longitude != resolvedLon) {
                            prefs.location = loc.copy(latitude = resolvedLat, longitude = resolvedLon)
                            withContext(Dispatchers.Main) {
                                currentLat = resolvedLat
                                currentLon = resolvedLon
                            }
                        }
                        val freshWeather = weatherApi.fetchWeather(resolvedLat, resolvedLon)
                        if (freshWeather != null) {
                            dbHelper.saveWeatherCache(loc.districtId, freshWeather)
                            withContext(Dispatchers.Main) {
                                weatherData = freshWeather
                            }
                        }
                    }
                }

                prayerJob.await()
                weatherJob.await()
            }

            // Lazy-load location hierarchy only when the Settings tab is opened
            LaunchedEffect(selectedTab) {
                if (selectedTab == 4 && countries.isEmpty()) {
                    val loc = prefs.location
                    countries = diyanetApi.getCountries()
                    cities = diyanetApi.getCities(loc.countryId)
                    districts = diyanetApi.getDistricts(loc.countryId, loc.cityId, loc.cityName)
                }
            }

            // Run compass and GPS only while the Qibla tab (index 2) is active
            LaunchedEffect(selectedTab, prefs.location) {
                if (selectedTab == 2) {
                    compassManager?.stop()
                    compassManager = QiblaCompassManager(this@MainActivity) { az, qibla, aligned, gps ->
                        azimuth = az
                        qiblaAngle = qibla
                        isAligned = aligned
                        hasGps = gps
                        compassManager?.let {
                            currentLat = it.currentLatitude
                            currentLon = it.currentLongitude
                        }
                    }.apply {
                        currentLatitude = prefs.location.latitude
                        currentLongitude = prefs.location.longitude
                        start()
                    }
                } else {
                    compassManager?.stop()
                    compassManager = null
                }
            }

            PyVakitciTheme(themeKey = selectedTheme) {
                Scaffold(
                    bottomBar = {
                        BottomNavBar(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it },
                            colors = appColors
                        )
                    }
                ) { innerPadding ->
                    when (selectedTab) {
                        0 -> HomeScreen(
                            prayerTimes = prayerTimes,
                            monthlyPrayerTimes = monthlyPrayerTimes,
                            activeInfo = activePrayerInfo,
                            location = prefs.location,
                            currentTimeStr = currentTimeStr,
                            interfaceMode = selectedMode,
                            colors = appColors,
                            modifier = Modifier.padding(innerPadding)
                        )
                        1 -> WeatherScreen(
                            location = prefs.location,
                            weatherData = weatherData,
                            colors = appColors,
                            isAutoSyncEnabled = isWeatherAutoSyncEnabled,
                            isRefreshing = isWeatherRefreshing,
                            onToggleAutoSync = { enabled ->
                                isWeatherAutoSyncEnabled = enabled
                                prefs.isWeatherAutoSyncEnabled = enabled
                                if (enabled) {
                                    refreshWeather()
                                }
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                        2 -> QiblaScreen(
                            azimuth = azimuth,
                            qiblaAngle = qiblaAngle,
                            isAligned = isAligned,
                            hasGps = hasGps,
                            latitude = currentLat,
                            longitude = currentLon,
                            locationName = if (hasGps) L10n.t("q_live_gps_loc") else "${prefs.location.cityName} / ${prefs.location.districtName}",
                            colors = appColors,
                            onRefreshLocation = {
                                compassManager?.requestLocationUpdates()
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                        3 -> AudioSettingsScreen(
                            prefs = prefs,
                            audioPlayer = audioPlayer,
                            colors = appColors,
                            modifier = Modifier.padding(innerPadding)
                        )
                        4 -> SettingsScreen(
                            prefs = prefs,
                            countries = countries,
                            cities = cities,
                            districts = districts,
                            colors = appColors,
                            diyanetApi = diyanetApi,
                            onSaveLocation = { newLoc ->
                                prefs.location = newLoc
                                scope.launch(Dispatchers.IO) {
                                    val fetched = diyanetApi.fetchMonthlyTimes(newLoc.districtId)
                                    if (fetched.isNotEmpty()) {
                                        dbHelper.savePrayerTimes(newLoc.districtId, fetched)
                                    }
                                    val today = TimeUtil.getTodayString()
                                    val todayTimes = dbHelper.getPrayerTimesForDate(newLoc.districtId, today)
                                    val refreshedMonthly = dbHelper.getMonthlyPrayerTimes(newLoc.districtId)
                                    if (todayTimes != null) {
                                        prefs.cacheTodayPrayerTimes(newLoc.districtId, todayTimes)
                                    }
                                    withContext(Dispatchers.Main) {
                                        if (todayTimes != null) {
                                            prayerTimes = todayTimes
                                            activePrayerInfo = TimeUtil.calculateActivePrayer(todayTimes)
                                        }
                                        monthlyPrayerTimes = refreshedMonthly
                                    }
                                    val (lat, lon) = weatherApi.resolveCoordinates(newLoc.countryName, newLoc.cityName, newLoc.districtName)
                                    val resolvedLoc = newLoc.copy(latitude = lat, longitude = lon)
                                    prefs.location = resolvedLoc
                                    val freshWeather = weatherApi.fetchWeather(lat, lon)
                                    val displayWeather = if (freshWeather != null) {
                                        dbHelper.saveWeatherCache(resolvedLoc.districtId, freshWeather)
                                        freshWeather
                                    } else {
                                        dbHelper.loadWeatherCache(resolvedLoc.districtId, today)
                                    }
                                    withContext(Dispatchers.Main) {
                                        currentLat = lat
                                        currentLon = lon
                                        weatherData = displayWeather
                                    }
                                    BootReceiver.schedulePrayerAlarms(this@MainActivity)
                                    PrayerWidgetProvider.updateAllWidgets(this@MainActivity)
                                }
                            },
                            onThemeChanged = { newTheme ->
                                selectedTheme = newTheme
                            },
                            onInterfaceModeChanged = { newMode ->
                                selectedMode = newMode
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (currentSelectedTab == 2) {
            compassManager?.start()
        }
    }

    override fun onPause() {
        super.onPause()
        compassManager?.stop()
        if (AudioPlayerManager.currentPlayingTag?.startsWith("preview_") == true) {
            audioPlayer.stopSound()
        }
    }

    override fun finish() {
        if (AudioPlayerManager.isEzanPlaying) {
            showEzanCloseBlockedToast()
            return
        }
        super.finish()
    }

    override fun finishAndRemoveTask() {
        if (AudioPlayerManager.isEzanPlaying) {
            showEzanCloseBlockedToast()
            return
        }
        super.finishAndRemoveTask()
    }

    override fun onDestroy() {
        super.onDestroy()
        compassManager?.stop()
        if (AudioPlayerManager.currentPlayingTag?.startsWith("preview_") == true) {
            audioPlayer.stopSound()
        }
    }
}
