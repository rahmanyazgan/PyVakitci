package com.rahmanyazgan.pyvakitci.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahmanyazgan.pyvakitci.data.local.PreferencesManager
import com.rahmanyazgan.pyvakitci.data.remote.DiyanetApiService
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.rahmanyazgan.pyvakitci.data.model.City
import com.rahmanyazgan.pyvakitci.data.model.Country
import com.rahmanyazgan.pyvakitci.data.model.District
import com.rahmanyazgan.pyvakitci.data.model.SelectedLocation
import com.rahmanyazgan.pyvakitci.ui.theme.AppColors
import com.rahmanyazgan.pyvakitci.ui.theme.getAppColors
import androidx.compose.ui.draw.clip
import com.rahmanyazgan.pyvakitci.util.L10n
import com.rahmanyazgan.pyvakitci.service.PrayerNotificationHelper
import com.rahmanyazgan.pyvakitci.widget.PrayerWidgetProvider
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.fillMaxHeight

@Composable
fun SettingsScreen(
    prefs: PreferencesManager,
    countries: List<Country>,
    cities: List<City>,
    districts: List<District>,
    colors: AppColors,
    diyanetApi: DiyanetApiService? = null,
    onSaveLocation: (SelectedLocation) -> Unit,
    onThemeChanged: (String) -> Unit,
    onInterfaceModeChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    var currentCities by remember(cities) { mutableStateOf(cities) }
    var currentDistricts by remember(districts) { mutableStateOf(districts) }
    var isLoadingLocation by remember { mutableStateOf(false) }

    var selectedCountry by remember(countries) {
        mutableStateOf(countries.find { it.id == prefs.location.countryId } ?: Country(prefs.location.countryId, prefs.location.countryName))
    }
    var selectedCity by remember(currentCities) {
        mutableStateOf(currentCities.find { it.id == prefs.location.cityId } ?: City(prefs.location.cityId, prefs.location.cityName))
    }
    var selectedDistrict by remember(currentDistricts) {
        mutableStateOf(currentDistricts.find { it.id == prefs.location.districtId } ?: District(prefs.location.districtId, prefs.location.districtName))
    }

    var countryExpanded by remember { mutableStateOf(false) }
    var cityExpanded by remember { mutableStateOf(false) }
    var districtExpanded by remember { mutableStateOf(false) }

    var currentTheme by remember { mutableStateOf(prefs.theme) }
    var currentMode by remember { mutableStateOf(prefs.interfaceMode) }

    var savedMessage by remember { mutableStateOf(false) }
    var languageExpanded by remember { mutableStateOf(false) }
    var showLicense by remember { mutableStateOf(false) }
    val context = LocalContext.current

    if (showLicense) {
        LicenseDialog(colors = colors, onDismiss = { showLicense = false })
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(16.dp)
            .verticalScroll(scrollState)
    ) {
        Text(
            text = L10n.t("s_title"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.text
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Location settings card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.cardBorder),
            elevation = CardDefaults.cardElevation(0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.t("s_location"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                    if (isLoadingLocation) {
                        Text(
                            text = L10n.t("s_loading"),
                            fontSize = 12.sp,
                            color = colors.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Country selector
                Text(text = L10n.t("s_country"), fontSize = 12.sp, color = colors.subtleText)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { countryExpanded = true }
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = selectedCountry.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = colors.text)
                    }
                    DropdownMenu(
                        expanded = countryExpanded,
                        onDismissRequest = { countryExpanded = false }
                    ) {
                        countries.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.name) },
                                onClick = {
                                    selectedCountry = c
                                    countryExpanded = false
                                    if (diyanetApi != null) {
                                        isLoadingLocation = true
                                        scope.launch {
                                            val fetchedCities = diyanetApi.getCities(c.id)
                                            currentCities = fetchedCities
                                            val firstCity = fetchedCities.firstOrNull() ?: City("1", "MERKEZ")
                                            selectedCity = firstCity

                                            val fetchedDistricts = diyanetApi.getDistricts(c.id, firstCity.id, firstCity.name)
                                            currentDistricts = fetchedDistricts
                                            selectedDistrict = fetchedDistricts.firstOrNull() ?: District(firstCity.id, firstCity.name)
                                            isLoadingLocation = false
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // City selector
                Text(text = L10n.t("s_city"), fontSize = 12.sp, color = colors.subtleText)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { cityExpanded = true }
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = selectedCity.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = colors.text)
                    }
                    DropdownMenu(
                        expanded = cityExpanded,
                        onDismissRequest = { cityExpanded = false }
                    ) {
                        currentCities.forEach { ci ->
                            DropdownMenuItem(
                                text = { Text(ci.name) },
                                onClick = {
                                    selectedCity = ci
                                    cityExpanded = false
                                    if (diyanetApi != null) {
                                        isLoadingLocation = true
                                        scope.launch {
                                            val fetchedDistricts = diyanetApi.getDistricts(selectedCountry.id, ci.id, ci.name)
                                            currentDistricts = fetchedDistricts
                                            selectedDistrict = fetchedDistricts.firstOrNull() ?: District(ci.id, ci.name)
                                            isLoadingLocation = false
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // District selector
                Text(text = L10n.t("s_district"), fontSize = 12.sp, color = colors.subtleText)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { districtExpanded = true }
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = selectedDistrict.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = colors.text)
                    }
                    DropdownMenu(
                        expanded = districtExpanded,
                        onDismissRequest = { districtExpanded = false }
                    ) {
                        currentDistricts.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(d.name) },
                                onClick = {
                                    selectedDistrict = d
                                    districtExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        val newLoc = SelectedLocation(
                            countryId = selectedCountry.id,
                            countryName = selectedCountry.name,
                            cityId = selectedCity.id,
                            cityName = selectedCity.name,
                            districtId = selectedDistrict.id,
                            districtName = selectedDistrict.name
                        )
                        onSaveLocation(newLoc)
                        savedMessage = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = L10n.t("s_save_loc"))
                }

                if (savedMessage) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = L10n.t("s_saved"),
                        color = colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Interface mode selector (4 modes)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.cardBorder),
            elevation = CardDefaults.cardElevation(0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = L10n.t("s_ui_mode"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                val modes = listOf(
                    "saat" to L10n.t("mode_saat"),
                    "gokyuzu" to L10n.t("mode_gokyuzu"),
                    "kartlar" to L10n.t("mode_kartlar"),
                    "klasik" to L10n.t("mode_klasik")
                )

                modes.forEach { (modeKey, label) ->
                    val isSelected = currentMode == modeKey
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) colors.activeCardBg else colors.surface)
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) colors.activeCardBorder else colors.surface,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                currentMode = modeKey
                                prefs.interfaceMode = modeKey
                                onInterfaceModeChanged(modeKey)
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                currentMode = modeKey
                                prefs.interfaceMode = modeKey
                                onInterfaceModeChanged(modeKey)
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = colors.primary,
                                unselectedColor = colors.subtleText
                            )
                        )
                        Text(
                            text = label,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.primary else colors.text
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Color theme selector (5 themes)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.cardBorder),
            elevation = CardDefaults.cardElevation(0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = L10n.t("s_theme"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                val themes = listOf(
                    "varsayilan" to L10n.t("th_varsayilan"),
                    "koyu" to L10n.t("th_koyu"),
                    "gece_mavisi" to L10n.t("th_gece_mavisi"),
                    "zumrut" to L10n.t("th_zumrut"),
                    "kehribar" to L10n.t("th_kehribar")
                )

                themes.forEach { (themeKey, label) ->
                    val isSelected = currentTheme == themeKey
                    val preview = getAppColors(themeKey)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) colors.activeCardBg else colors.surface)
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) colors.activeCardBorder else colors.surface,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                currentTheme = themeKey
                                prefs.theme = themeKey
                                onThemeChanged(themeKey)
                            }
                            .padding(start = 4.dp, end = 12.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                currentTheme = themeKey
                                prefs.theme = themeKey
                                onThemeChanged(themeKey)
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = colors.primary,
                                unselectedColor = colors.subtleText
                            )
                        )
                        Text(
                            text = label,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.primary else colors.text,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(preview.background)
                                    .border(1.dp, preview.cardBorder, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(preview.primary)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Language selector (18 languages)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.cardBorder),
            elevation = CardDefaults.cardElevation(0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = L10n.t("s_language"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { languageExpanded = true }
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Language, contentDescription = null, tint = colors.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = L10n.SUPPORTED[L10n.lang] ?: L10n.lang,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.text
                            )
                        }
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = colors.text)
                    }
                    DropdownMenu(
                        expanded = languageExpanded,
                        onDismissRequest = { languageExpanded = false }
                    ) {
                        L10n.SUPPORTED.forEach { (code, nativeName) ->
                            DropdownMenuItem(
                                text = { Text(nativeName) },
                                onClick = {
                                    languageExpanded = false
                                    prefs.setLanguage(code)
                                    L10n.setLanguage(context, code)
                                    // Refresh notification channel name and widgets for the new language
                                    PrayerNotificationHelper(context)
                                    PrayerWidgetProvider.updateAllWidgets(context)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // License: Turkish -> GPLv3_TR.html, all other languages -> GPLv3_EN.html
                Button(
                    onClick = { showLicense = true },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Default.Description, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = L10n.t("s_license"))
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Footer / About
        Text(
            text = L10n.t("s_footer"),
            fontSize = 11.sp,
            color = colors.subtleText,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

/**
 * In-app license viewer.
 * Loads assets/GPLv3_TR.html for Turkish and assets/GPLv3_EN.html for all other languages.
 */
@Composable
private fun LicenseDialog(colors: AppColors, onDismiss: () -> Unit) {
    val licenseFile = L10n.licenseAssetFile()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.t("s_license"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                    TextButton(onClick = onDismiss) {
                        Text(text = L10n.t("s_close"), color = colors.primary)
                    }
                }
                AndroidView(
                    factory = { ctx ->
                        android.webkit.WebView(ctx).apply {
                            settings.javaScriptEnabled = false
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            loadUrl("file:///android_asset/$licenseFile")
                        }
                    },
                    update = { web ->
                        val target = "file:///android_asset/$licenseFile"
                        if (web.url != target) web.loadUrl(target)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}
