package com.rahmanyazgan.pyvakitci.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Divider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahmanyazgan.pyvakitci.data.model.ActivePrayerInfo
import com.rahmanyazgan.pyvakitci.data.model.PrayerKind
import com.rahmanyazgan.pyvakitci.data.model.PrayerTimes
import com.rahmanyazgan.pyvakitci.data.model.SelectedLocation
import com.rahmanyazgan.pyvakitci.ui.components.ClassicMonthlyButton
import com.rahmanyazgan.pyvakitci.ui.components.ClockMonthlyButton
import com.rahmanyazgan.pyvakitci.ui.components.ModernMonthlyButton
import com.rahmanyazgan.pyvakitci.ui.components.ModernMonthlyDialog
import com.rahmanyazgan.pyvakitci.ui.components.PrayerClockDial
import com.rahmanyazgan.pyvakitci.ui.components.PrayerGrid
import com.rahmanyazgan.pyvakitci.ui.components.SkyMonthlyButton
import com.rahmanyazgan.pyvakitci.ui.components.isMatchingPrayer
import com.rahmanyazgan.pyvakitci.ui.theme.AppColors
import com.rahmanyazgan.pyvakitci.util.Calverter
import com.rahmanyazgan.pyvakitci.util.L10n
import com.rahmanyazgan.pyvakitci.util.TimeUtil

private data class SkyPalette(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val glass: Color,
    val outerBorder: Color,
    val glassBorder: Color,
    val heroBorder: Color,
    val cardBorder: Color,
    val accent: Color
)

private fun skyPaletteFor(themeKey: String): SkyPalette = when (themeKey.lowercase()) {
    "zumrut" -> SkyPalette(
        bgTop = Color(5, 20, 15),
        bgMid = Color(9, 48, 36),
        bgBottom = Color(14, 70, 52),
        glass = Color(6, 30, 22),
        outerBorder = Color(28, 92, 70),
        glassBorder = Color(52, 211, 153, 75),
        heroBorder = Color(52, 211, 153, 100),
        cardBorder = Color(52, 211, 153, 55),
        accent = Color(52, 211, 153)
    )
    "kehribar" -> SkyPalette(
        bgTop = Color(18, 13, 10),
        bgMid = Color(44, 28, 18),
        bgBottom = Color(64, 38, 20),
        glass = Color(30, 20, 14),
        outerBorder = Color(120, 53, 15),
        glassBorder = Color(251, 191, 36, 70),
        heroBorder = Color(251, 191, 36, 95),
        cardBorder = Color(251, 191, 36, 50),
        accent = Color(245, 158, 11)
    )
    "koyu" -> SkyPalette(
        bgTop = Color(15, 15, 20),
        bgMid = Color(26, 27, 36),
        bgBottom = Color(38, 40, 50),
        glass = Color(22, 22, 28),
        outerBorder = Color(56, 56, 68),
        glassBorder = Color(148, 163, 184, 65),
        heroBorder = Color(148, 163, 184, 90),
        cardBorder = Color(148, 163, 184, 48),
        accent = Color(96, 165, 250)
    )
    "gece_mavisi" -> SkyPalette(
        bgTop = Color(11, 15, 25),
        bgMid = Color(23, 37, 84),
        bgBottom = Color(30, 27, 75),
        glass = Color(15, 23, 42),
        outerBorder = Color(30, 58, 138),
        glassBorder = Color(56, 189, 248, 70),
        heroBorder = Color(56, 189, 248, 95),
        cardBorder = Color(56, 189, 248, 50),
        accent = Color(56, 189, 248)
    )
    else -> SkyPalette(
        bgTop = Color(11, 15, 25),
        bgMid = Color(23, 37, 84),
        bgBottom = Color(30, 27, 75),
        glass = Color(15, 23, 42),
        outerBorder = Color(255, 255, 255, 30),
        glassBorder = Color(255, 255, 255, 60),
        heroBorder = Color(255, 255, 255, 80),
        cardBorder = Color(255, 255, 255, 45),
        accent = Color(251, 191, 36)
    )
}

@Composable
fun HomeScreen(
    prayerTimes: PrayerTimes,
    activeInfo: ActivePrayerInfo,
    location: SelectedLocation,
    currentTimeStr: String,
    interfaceMode: String,
    colors: AppColors,
    modifier: Modifier = Modifier,
    monthlyPrayerTimes: List<PrayerTimes> = emptyList()
) {
    val scrollState = rememberScrollState()
    var showMonthlyDialog by remember { mutableStateOf(false) }
    val displayDate = TimeUtil.getDisplayDate()
    val resolvedPrayerTimes = if (prayerTimes.hijriDate.isBlank()) {
        prayerTimes.copy(hijriDate = Calverter.getHijriDate(prayerTimes.date))
    } else {
        prayerTimes
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val contentHeight = maxOf(maxHeight, 560.dp)
        val uiScale = minOf(maxWidth.value / 340f, maxHeight.value / 560f).coerceIn(1.0f, 1.65f)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(contentHeight)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val contentModifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                when (interfaceMode.lowercase()) {
                    "gokyuzu" -> SkyGlassView(
                        prayerTimes = resolvedPrayerTimes,
                        activeInfo = activeInfo,
                        location = location,
                        displayDate = displayDate,
                        currentTimeStr = currentTimeStr,
                        colors = colors,
                        uiScale = uiScale,
                        onShowMonthly = { showMonthlyDialog = true },
                        modifier = contentModifier
                    )
                    "kartlar", "modern" -> ModernCardsView(
                        prayerTimes = resolvedPrayerTimes,
                        activeInfo = activeInfo,
                        location = location,
                        displayDate = displayDate,
                        currentTimeStr = currentTimeStr,
                        colors = colors,
                        uiScale = uiScale,
                        onShowMonthly = { showMonthlyDialog = true },
                        modifier = contentModifier
                    )
                    "klasik" -> ClassicView(
                        prayerTimes = resolvedPrayerTimes,
                        activeInfo = activeInfo,
                        location = location,
                        displayDate = displayDate,
                        currentTimeStr = currentTimeStr,
                        colors = colors,
                        uiScale = uiScale,
                        onShowMonthly = { showMonthlyDialog = true },
                        modifier = contentModifier
                    )
                    else -> PrayerClockView(
                        prayerTimes = resolvedPrayerTimes,
                        activeInfo = activeInfo,
                        location = location,
                        displayDate = displayDate,
                        currentTimeStr = currentTimeStr,
                        colors = colors,
                        uiScale = uiScale,
                        onShowMonthly = { showMonthlyDialog = true },
                        modifier = contentModifier
                    )
                }
            }
        }
    }

    if (showMonthlyDialog) {
        ModernMonthlyDialog(
            monthlyTimes = monthlyPrayerTimes,
            todayDate = resolvedPrayerTimes.date,
            location = location,
            colors = colors,
            onDismiss = { showMonthlyDialog = false }
        )
    }
}

private fun formatLocationTop(location: SelectedLocation): String =
    if (location.cityName.isNotBlank() && !location.cityName.equals(location.districtName, ignoreCase = true)) {
        "${location.countryName} • ${location.cityName}"
    } else {
        location.countryName
    }

@Composable
private fun DesktopHeader(
    location: SelectedLocation,
    displayDate: String,
    hijriDate: String,
    currentTimeStr: String,
    colors: AppColors,
    uiScale: Float = 1f,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatLocationTop(location),
                fontSize = (12.5f * uiScale).sp,
                fontWeight = FontWeight.Bold,
                color = colors.subtleText,
                maxLines = 1
            )
            Text(
                text = location.districtName,
                fontSize = (23f * uiScale).sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.text,
                maxLines = 1
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = displayDate,
                fontSize = (12.5f * uiScale).sp,
                color = colors.subtleText,
                maxLines = 1
            )
            Text(
                text = hijriDate,
                fontSize = (12.5f * uiScale).sp,
                color = colors.subtleText,
                maxLines = 1
            )
            Text(
                text = currentTimeStr,
                fontSize = (14.5f * uiScale).sp,
                fontWeight = FontWeight.Bold,
                color = colors.text,
                maxLines = 1
            )
        }
    }
}

// 1. Prayer Clock mode ("saat")
@Composable
private fun PrayerClockView(
    prayerTimes: PrayerTimes,
    activeInfo: ActivePrayerInfo,
    location: SelectedLocation,
    displayDate: String,
    currentTimeStr: String,
    colors: AppColors,
    uiScale: Float,
    onShowMonthly: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DesktopHeader(
                location = location,
                displayDate = displayDate,
                hijriDate = prayerTimes.hijriDate,
                currentTimeStr = currentTimeStr,
                colors = colors,
                uiScale = uiScale
            )
            Spacer(modifier = Modifier.height(8.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.55f),
                contentAlignment = Alignment.Center
            ) {
                val dialSize = minOf(maxWidth, maxHeight).coerceAtLeast(200.dp)
                PrayerClockDial(
                    prayerTimes = prayerTimes,
                    activeInfo = activeInfo,
                    currentTimeStr = currentTimeStr,
                    colors = colors,
                    modifier = Modifier.size(dialSize)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            PrayerGrid(
                times = prayerTimes.toList(),
                activePrayer = activeInfo.currentPrayer,
                colors = colors,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.70f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            ClockMonthlyButton(
                colors = colors,
                uiScale = uiScale,
                onClick = onShowMonthly,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// 2. Sky Glass Cards mode ("gokyuzu")
@Composable
private fun SkyGlassView(
    prayerTimes: PrayerTimes,
    activeInfo: ActivePrayerInfo,
    location: SelectedLocation,
    displayDate: String,
    currentTimeStr: String,
    colors: AppColors,
    uiScale: Float,
    onShowMonthly: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = skyPaletteFor(colors.themeKey)
    val isNight = activeInfo.currentPrayer in listOf(PrayerKind.YATSI, PrayerKind.IMSAK, PrayerKind.AKSAM)
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(pal.bgTop, pal.bgMid, pal.bgBottom)))
            .border(1.2.dp, pal.outerBorder, shape)
    ) {
        // Stars + Crescent Moon (night) or Sun Halo (day)
        Canvas(modifier = Modifier.matchParentSize()) {
            if (isNight) {
                val stars = listOf(
                    0.12f to 0.08f, 0.28f to 0.05f, 0.45f to 0.11f, 0.63f to 0.06f,
                    0.76f to 0.14f, 0.18f to 0.19f, 0.37f to 0.22f, 0.56f to 0.18f,
                    0.88f to 0.25f, 0.08f to 0.30f, 0.69f to 0.31f, 0.92f to 0.09f
                )
                for ((idx, pos) in stars.withIndex()) {
                    val r = if (idx % 3 == 0) 2.2.dp.toPx() else 1.4.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = if (idx % 2 == 0) 0.75f else 0.45f),
                        radius = r,
                        center = Offset(size.width * pos.first, size.height * pos.second)
                    )
                }
                val mx = size.width - 36.dp.toPx()
                val my = 38.dp.toPx()
                val moon = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(mx - 15.dp.toPx(), my - 15.dp.toPx(), mx + 15.dp.toPx(), my + 15.dp.toPx()))
                }
                val cut = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(mx - 21.dp.toPx(), my - 19.dp.toPx(), mx + 7.dp.toPx(), my + 9.dp.toPx()))
                }
                val crescent = Path().apply { op(moon, cut, PathOperation.Difference) }
                drawPath(crescent, color = Color(0xF0FEF08A))
            } else {
                val sx = size.width - 36.dp.toPx()
                val sy = 38.dp.toPx()
                drawCircle(color = Color(0x32FEF08A), radius = 26.dp.toPx(), center = Offset(sx, sy))
                drawCircle(color = Color(0xDCFDE047), radius = 14.dp.toPx(), center = Offset(sx, sy))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top location glass capsule
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = pal.glass.copy(alpha = 0.58f),
                border = BorderStroke(1.dp, pal.glassBorder),
                modifier = Modifier.fillMaxWidth(0.76f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = formatLocationTop(location),
                        fontSize = (12.5f * uiScale).sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE2E8F0),
                        maxLines = 1
                    )
                    Text(
                        text = location.districtName,
                        fontSize = (22f * uiScale).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            // Center hero glass card (Live clock + Countdown + Dates)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = pal.glass.copy(alpha = 0.70f),
                border = BorderStroke(1.2.dp, pal.heroBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentTimeStr,
                            fontSize = (34f * uiScale).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = activeInfo.nextPrayer.getRemainingSuffix(),
                                fontSize = (14f * uiScale).sp,
                                color = Color(0xFFCBD5E1)
                            )
                            Text(
                                text = activeInfo.remainingFormatted,
                                fontSize = (30f * uiScale).sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "$displayDate  •  ${prayerTimes.hijriDate}",
                        fontSize = (13.5f * uiScale).sp,
                        color = Color(0xB4E2E8F0),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Bottom 2x3 glass prayer cards
            val times = prayerTimes.toList()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.45f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(times.take(3), times.drop(3)).forEach { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (name, time) ->
                            val isActive = isMatchingPrayer(name, activeInfo.currentPrayer)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pal.glass.copy(alpha = if (isActive) 0.88f else 0.58f),
                                border = BorderStroke(
                                    width = if (isActive) 2.dp else 1.dp,
                                    color = if (isActive) pal.accent else pal.cardBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = L10n.prayerName(name),
                                        fontSize = (15.5f * uiScale).sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isActive) pal.accent else Color(0xFFCBD5E1),
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = time,
                                        fontSize = (23f * uiScale).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
            SkyMonthlyButton(
                colors = colors,
                uiScale = uiScale,
                onClick = onShowMonthly,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// 3. Modern Cards mode ("kartlar")
@Composable
private fun ModernCardsView(
    prayerTimes: PrayerTimes,
    activeInfo: ActivePrayerInfo,
    location: SelectedLocation,
    displayDate: String,
    currentTimeStr: String,
    colors: AppColors,
    uiScale: Float,
    onShowMonthly: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            DesktopHeader(
                location = location,
                displayDate = displayDate,
                hijriDate = prayerTimes.hijriDate,
                currentTimeStr = currentTimeStr,
                colors = colors,
                uiScale = uiScale,
                modifier = Modifier.padding(14.dp)
            )
        }

        // Countdown hero card
        val heroShape = RoundedCornerShape(12.dp)
        val heroBrush = if (!colors.isDark) {
            Brush.linearGradient(listOf(Color(0xFFEFF6FF), Color(0xFFE0F2FE)))
        } else {
            Brush.linearGradient(listOf(colors.activeCardBg, colors.surface))
        }
        val heroBorder = if (!colors.isDark) Color(0xFFBAE6FD) else colors.activeCardBorder

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(heroShape)
                .background(heroBrush)
                .border(1.dp, heroBorder, heroShape)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = L10n.f("h_time_of", activeInfo.currentPrayer.uppercaseTitle),
                    fontSize = (15.5f * uiScale).sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = activeInfo.nextPrayer.getRemainingSuffix(),
                    fontSize = (13.5f * uiScale).sp,
                    color = colors.subtleText
                )
            }
            Text(
                text = activeInfo.remainingFormatted,
                fontSize = (30f * uiScale).sp,
                fontWeight = FontWeight.Bold,
                color = colors.countdownColor
            )
        }

        // Prayer time row cards
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            prayerTimes.toList().forEach { (name, time) ->
                val isActive = isMatchingPrayer(name, activeInfo.currentPrayer)
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (isActive) colors.activeCardBg else colors.surface,
                    border = BorderStroke(
                        width = if (isActive) 1.6.dp else 1.dp,
                        color = if (isActive) colors.activeCardBorder else colors.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = L10n.prayerName(name),
                                fontSize = (18.5f * uiScale).sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) colors.activeCardBorder else colors.text
                            )
                            if (isActive) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = colors.activeCardBorder
                                ) {
                                    Text(
                                        text = "●",
                                        fontSize = (9f * uiScale).sp,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = time,
                            fontSize = (22f * uiScale).sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) colors.activeTimeColor else colors.text
                        )
                    }
                }
            }
        }
        ModernMonthlyButton(
            colors = colors,
            uiScale = uiScale,
            onClick = onShowMonthly,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// 4. Classic mode ("klasik")
@Composable
private fun ClassicView(
    prayerTimes: PrayerTimes,
    activeInfo: ActivePrayerInfo,
    location: SelectedLocation,
    displayDate: String,
    currentTimeStr: String,
    colors: AppColors,
    uiScale: Float,
    onShowMonthly: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header card
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            DesktopHeader(
                location = location,
                displayDate = displayDate,
                hijriDate = prayerTimes.hijriDate,
                currentTimeStr = currentTimeStr,
                colors = colors,
                uiScale = uiScale,
                modifier = Modifier.padding(14.dp)
            )
        }

        // Next-prayer countdown banner
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.activeCardBg,
            border = BorderStroke(1.dp, colors.activeCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = L10n.f("h_time_of", activeInfo.currentPrayer.uppercaseTitle),
                        fontSize = (15.5f * uiScale).sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                    Text(
                        text = activeInfo.nextPrayer.getRemainingSuffix(),
                        fontSize = (13f * uiScale).sp,
                        color = colors.subtleText
                    )
                }
                Text(
                    text = activeInfo.remainingFormatted,
                    fontSize = (28f * uiScale).sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.countdownColor
                )
            }
        }

        // Classic table filling remaining height
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val times = prayerTimes.toList()
            Column(modifier = Modifier.fillMaxSize()) {
                times.forEachIndexed { index, (name, time) ->
                    val isActive = isMatchingPrayer(name, activeInfo.currentPrayer)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(if (isActive) colors.activeCardBg else Color.Transparent)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = L10n.prayerName(name),
                            fontSize = (18.5f * uiScale).sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (isActive) colors.activeCardBorder else colors.text
                        )
                        Text(
                            text = time,
                            fontSize = (22f * uiScale).sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) colors.activeTimeColor else colors.text
                        )
                    }
                    if (index < times.lastIndex) {
                        Divider(thickness = 1.dp, color = colors.cardBorder)
                    }
                }
            }
        }
        ClassicMonthlyButton(
            colors = colors,
            uiScale = uiScale,
            onClick = onShowMonthly,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
