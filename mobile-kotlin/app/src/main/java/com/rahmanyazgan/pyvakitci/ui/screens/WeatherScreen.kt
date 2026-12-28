package com.rahmanyazgan.pyvakitci.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltipBox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahmanyazgan.pyvakitci.data.model.SelectedLocation
import com.rahmanyazgan.pyvakitci.data.model.WeatherData
import com.rahmanyazgan.pyvakitci.ui.theme.AppColors
import com.rahmanyazgan.pyvakitci.util.L10n
import com.rahmanyazgan.pyvakitci.util.TimeUtil
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class WeatherIconType {
    SUNNY, PARTLY_CLOUDY, CLOUDY, RAINY, SNOWY, STORM
}

private fun wmoIconType(code: Int): WeatherIconType = when (code) {
    0 -> WeatherIconType.SUNNY
    1, 2 -> WeatherIconType.PARTLY_CLOUDY
    3, 45, 48 -> WeatherIconType.CLOUDY
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherIconType.RAINY
    71, 73, 75, 77, 85, 86 -> WeatherIconType.SNOWY
    95, 96, 99 -> WeatherIconType.STORM
    else -> WeatherIconType.SUNNY
}

private fun localizedDayName(date: String, fallback: String, todayIso: String, index: Int): String {
    if (date == todayIso || (date.isEmpty() && index == 0)) {
        return L10n.t("w_today")
    }
    return try {
        val parseFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = parseFmt.parse(date) ?: return fallback
        val todayParsed = parseFmt.parse(todayIso)
        val loc = L10n.locale()
        val fullName = SimpleDateFormat("EEEE", loc).format(parsed).replaceFirstChar { it.uppercase(loc) }
        if (todayParsed != null) {
            val diffDays = ((parsed.time - todayParsed.time) / 86_400_000L).toInt()
            if (diffDays < 0 || diffDays >= 7) {
                val shortDate = SimpleDateFormat("dd.MM", Locale.US).format(parsed)
                return "$shortDate ${fullName.take(3)}"
            }
        }
        fullName
    } catch (_: Exception) {
        fallback
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    location: SelectedLocation,
    weatherData: WeatherData?,
    colors: AppColors,
    isAutoSyncEnabled: Boolean = false,
    isRefreshing: Boolean = false,
    onToggleAutoSync: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val todayIso = TimeUtil.getTodayString()
    val isLight = colors.background.luminance() > 0.5f
    val dailyList = weatherData?.daily ?: emptyList()
    val todayIndex = dailyList.indexOfFirst { it.date >= todayIso }.coerceAtLeast(0)
    val listState = rememberLazyListState()

    LaunchedEffect(todayIndex, dailyList.size) {
        if (dailyList.isNotEmpty()) {
            listState.scrollToItem(todayIndex)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "weatherAnim")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "weatherPhase"
    )

    val subtleText = if (isLight) Color(0xFF64748B) else Color(0xFF94A3B8)
    val strongText = colors.text
    val cardBorder = if (isLight) Color(0xFFE2E8F0) else Color(0xFF334155).copy(alpha = 0.55f)
    val cardBg = if (isLight) Color(0xFFF8FAFC) else colors.surface
    val todayRowBg = if (isLight) Color(0xFFEFF6FF) else Color(0xFF1E3A8A).copy(alpha = 0.55f)

    val topLocationText = if (location.cityName.isNotBlank() &&
        !location.cityName.equals(location.districtName, ignoreCase = true)
    ) {
        "${location.countryName} • ${location.cityName}"
    } else {
        location.countryName
    }
    val districtTitle = location.districtName.ifBlank { location.cityName }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // 1. Location header and refresh button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = topLocationText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = districtTitle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = strongText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            val activeGreen = Color(0xFF10B981)
            val syncTooltip = L10n.t(if (isAutoSyncEnabled) "w_auto_sync_on_tip" else "w_auto_sync_off_tip")
            PlainTooltipBox(
                tooltip = { Text(syncTooltip) }
            ) {
                OutlinedButton(
                    onClick = {
                        val nextState = !isAutoSyncEnabled
                        onToggleAutoSync(nextState)
                        val tip = L10n.t(if (nextState) "w_auto_sync_on_tip" else "w_auto_sync_off_tip")
                        Toast.makeText(context, tip, Toast.LENGTH_SHORT).show()
                    },
                    enabled = !isRefreshing || isAutoSyncEnabled,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isAutoSyncEnabled) activeGreen else cardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isAutoSyncEnabled) activeGreen else cardBg,
                        contentColor = if (isAutoSyncEnabled) Color.White else strongText
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.tooltipAnchor()
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = syncTooltip,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = L10n.t("w_auto_sync"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Current weather hero card
        val heroColors = if (isLight) {
            listOf(Color(0xFF0284C7), Color(0xFF2563EB))
        } else {
            listOf(Color(0xFF0F172A), Color(0xFF1E3A8A))
        }
        val heroBorderColor = if (isLight) Color(0xFF93C5FD) else Color(0xFF38BDF8).copy(alpha = 0.45f)

        Card(
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, heroBorderColor),
            elevation = CardDefaults.cardElevation(3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(colors = heroColors))
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (weatherData != null) "${weatherData.current.temperature.roundToInt()}°C" else "--°C",
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (weatherData != null) L10n.weather(weatherData.current.weatherCode) else "--",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE0F2FE)
                    )
                    val todayForecast = dailyList.firstOrNull { it.date >= todayIso } ?: dailyList.firstOrNull()
                    if (todayForecast != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${L10n.t("w_high")}: ${todayForecast.maxTemp.roundToInt()}°   •   ${L10n.t("w_low")}: ${todayForecast.minTemp.roundToInt()}°",
                            fontSize = 12.sp,
                            color = Color(0xFFBAE6FD)
                        )
                    }
                }

                if (weatherData != null) {
                    WeatherIconCanvas(
                        type = wmoIconType(weatherData.current.weatherCode),
                        isDay = weatherData.current.isDay,
                        phase = animPhase,
                        size = 76.dp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3. Weather metrics row (Feels like, Humidity, Wind)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WeatherDetailBox(
                label = L10n.t("w_feels"),
                value = if (weatherData != null) "${weatherData.current.apparentTemperature.roundToInt()}°C" else "--",
                labelColor = subtleText,
                valueColor = strongText,
                bgColor = cardBg,
                borderColor = cardBorder,
                modifier = Modifier.weight(1f)
            )
            WeatherDetailBox(
                label = L10n.t("w_humidity"),
                value = if (weatherData != null) "%${weatherData.current.humidity}" else "--",
                labelColor = subtleText,
                valueColor = strongText,
                bgColor = cardBg,
                borderColor = cardBorder,
                modifier = Modifier.weight(1f)
            )
            WeatherDetailBox(
                label = L10n.t("w_wind"),
                value = if (weatherData != null) "${weatherData.current.windSpeed.roundToInt()} ${L10n.t("w_wind_unit")}" else "--",
                labelColor = subtleText,
                valueColor = strongText,
                bgColor = cardBg,
                borderColor = cardBorder,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4. Daily forecast list (auto-scrolls to today, expands rows to fill height)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val spacing = 6.dp
            val visibleCount = dailyList.size.coerceIn(1, 7)
            val targetRowHeight = ((maxHeight - spacing * (visibleCount - 1)) / visibleCount)
                .coerceIn(54.dp, 88.dp)

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                itemsIndexed(dailyList, key = { idx, item -> item.date.ifEmpty { idx.toString() } }) { idx, forecast ->
                    val isTodayRow = (forecast.date == todayIso) || (forecast.date.isEmpty() && idx == 0)
                    val descBase = L10n.weather(forecast.weatherCode)
                    val descText = if (forecast.precipitationProbability >= 20) {
                        "$descBase (%${forecast.precipitationProbability})"
                    } else {
                        descBase
                    }

                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isTodayRow) todayRowBg else cardBg),
                        border = BorderStroke(1.dp, cardBorder),
                        elevation = CardDefaults.cardElevation(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(targetRowHeight)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = localizedDayName(forecast.date, forecast.dayName, todayIso, idx),
                                fontSize = 13.sp,
                                fontWeight = if (isTodayRow) FontWeight.Bold else FontWeight.Medium,
                                color = strongText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(86.dp)
                            )

                            WeatherIconCanvas(
                                type = wmoIconType(forecast.weatherCode),
                                isDay = true,
                                phase = animPhase,
                                size = 28.dp
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = descText,
                                fontSize = 12.sp,
                                color = subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = "${forecast.maxTemp.roundToInt()}° / ${forecast.minTemp.roundToInt()}°",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = strongText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherDetailBox(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

/** Animated vector weather icon matching the desktop widget. */
@Composable
private fun WeatherIconCanvas(
    type: WeatherIconType,
    isDay: Boolean,
    phase: Float,
    size: Dp
) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = this.size.minDimension / 44f
            val pulse = ((sin(phase.toDouble()) + 1.0) * 0.5).toFloat()
            val drift = (sin(phase.toDouble()) * 2.5).toFloat()

            withTransform({
                translate(left = this@Canvas.size.width / 2f, top = this@Canvas.size.height / 2f)
                scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            }) {
                when (type) {
                    WeatherIconType.SUNNY -> {
                        if (isDay) {
                            for (i in 0 until 8) {
                                val ang = phase * 0.5 + i * (PI / 4.0)
                                val r1 = 14f
                                val r2 = 19f + pulse * 1.5f
                                drawLine(
                                    color = Color(0xC8FBBF24),
                                    start = Offset((r1 * cos(ang)).toFloat(), (r1 * sin(ang)).toFloat()),
                                    end = Offset((r2 * cos(ang)).toFloat(), (r2 * sin(ang)).toFloat()),
                                    strokeWidth = 2.2f,
                                    cap = StrokeCap.Round
                                )
                            }
                            drawCircle(color = Color(0x3CFBBF24), radius = 15f + pulse * 2f, center = Offset.Zero)
                            drawCircle(color = Color(0xFFFACC15), radius = 11f, center = Offset.Zero)
                        } else {
                            drawCircle(color = Color(0xFFFEF08A), radius = 11.5f, center = Offset.Zero)
                            drawCircle(color = Color(0xFF1E3A8A), radius = 9.5f, center = Offset(-4.5f, -2.5f))
                        }
                    }
                    WeatherIconType.PARTLY_CLOUDY -> {
                        drawCircle(color = Color(0xFFFACC15), radius = 9.5f, center = Offset(-6f, -6f))
                        drawCloud(drift * 0.6f, 4f, Color(0xFFF1F5F9))
                    }
                    WeatherIconType.CLOUDY -> {
                        drawCloud(-3f, -2f, Color(0xC894A3B8))
                        drawCloud(drift * 0.6f, 4f, Color(0xFFE2E8F0))
                    }
                    WeatherIconType.RAINY -> {
                        drawCloud(drift * 0.5f, -2f, Color(0xFF94A3B8))
                        val xs = floatArrayOf(-8f, 0f, 8f)
                        for (i in xs.indices) {
                            val yOff = ((phase * 6f + i * 3f) % 10f)
                            drawLine(
                                color = Color(0xFF38BDF8),
                                start = Offset(xs[i], 8f + yOff),
                                end = Offset(xs[i] - 2f, 13f + yOff),
                                strokeWidth = 2f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    WeatherIconType.SNOWY -> {
                        drawCloud(drift * 0.5f, -2f, Color(0xFFCBD5E1))
                        val xs = floatArrayOf(-8f, 0f, 8f)
                        for (i in xs.indices) {
                            val yOff = ((phase * 4f + i * 3f) % 10f)
                            drawCircle(
                                color = Color.White,
                                radius = 2f,
                                center = Offset(xs[i], 9f + yOff)
                            )
                        }
                    }
                    WeatherIconType.STORM -> {
                        drawCloud(drift * 0.5f, -3f, Color(0xFF64748B))
                        val bolt = Path().apply {
                            moveTo(1f, 4f)
                            lineTo(-4f, 12f)
                            lineTo(0f, 12f)
                            lineTo(-2f, 19f)
                            lineTo(5f, 10f)
                            lineTo(1f, 10f)
                            close()
                        }
                        drawPath(bolt, color = Color(0xFFFACC15))
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawCloud(x: Float, y: Float, color: Color) {
    drawRoundRect(
        color = color,
        topLeft = Offset(x - 13f, y - 2f),
        size = Size(26f, 11f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    drawCircle(color = color, radius = 7f, center = Offset(x - 5f, y - 4f))
    drawCircle(color = color, radius = 8f, center = Offset(x + 3f, y - 6f))
}
