package com.rahmanyazgan.pyvakitci.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahmanyazgan.pyvakitci.data.model.ActivePrayerInfo
import com.rahmanyazgan.pyvakitci.data.model.PrayerKind
import com.rahmanyazgan.pyvakitci.data.model.PrayerTimes
import com.rahmanyazgan.pyvakitci.ui.theme.AppColors
import com.rahmanyazgan.pyvakitci.ui.theme.ArcAsr
import com.rahmanyazgan.pyvakitci.ui.theme.ArcDhuhr
import com.rahmanyazgan.pyvakitci.ui.theme.ArcFajr
import com.rahmanyazgan.pyvakitci.ui.theme.ArcIsha
import com.rahmanyazgan.pyvakitci.ui.theme.ArcMaghrib
import com.rahmanyazgan.pyvakitci.ui.theme.ArcSunrise
import com.rahmanyazgan.pyvakitci.ui.theme.NeedleRed
import com.rahmanyazgan.pyvakitci.util.TimeUtil
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

private data class DialSlice(
    val kind: PrayerKind,
    val startMin: Int,
    val endMin: Int,
    val arcColor: Color,
    val pinColor: Color
)

@Composable
fun PrayerClockDial(
    prayerTimes: PrayerTimes,
    activeInfo: ActivePrayerInfo,
    currentTimeStr: String,
    colors: AppColors,
    modifier: Modifier = Modifier.size(276.dp)
) {
    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val dialScale = (minOf(maxWidth.value, maxHeight.value) / 276f).coerceIn(0.85f, 1.85f)
        val hourLabelStyle = TextStyle(
            fontSize = (13f * dialScale).sp,
            fontWeight = FontWeight.Bold,
            color = colors.subtleText
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val ringRadius = (size.minDimension / 2f) - (30f * dialScale).dp.toPx()
            val baseStroke = (17f * dialScale).dp.toPx()
            val activeStroke = (19.5f * dialScale).dp.toPx()

            fun minToAngle(mins: Float): Float = (mins / 1440f) * 360f - 90f

            val imsakMin = TimeUtil.timeToMinutes(prayerTimes.imsak)
            val gunesMin = TimeUtil.timeToMinutes(prayerTimes.gunes)
            val ogleMin = TimeUtil.timeToMinutes(prayerTimes.ogle)
            val ikindiMin = TimeUtil.timeToMinutes(prayerTimes.ikindi)
            val aksamMin = TimeUtil.timeToMinutes(prayerTimes.aksam)
            val yatsiMin = TimeUtil.timeToMinutes(prayerTimes.yatsi)

            val slices = listOf(
                DialSlice(PrayerKind.IMSAK, imsakMin, gunesMin, ArcFajr, Color(0xFFEA580C)),
                DialSlice(PrayerKind.GUNES, gunesMin, ogleMin, ArcSunrise, ArcSunrise),
                DialSlice(PrayerKind.OGLE, ogleMin, ikindiMin, ArcDhuhr, ArcDhuhr),
                DialSlice(PrayerKind.IKINDI, ikindiMin, aksamMin, ArcAsr, ArcFajr),
                DialSlice(PrayerKind.AKSAM, aksamMin, yatsiMin, ArcMaghrib, ArcMaghrib),
                DialSlice(PrayerKind.YATSI, yatsiMin, imsakMin + 1440, ArcIsha, ArcIsha)
            )

            // 1. Base ring track
            val trackColor = if (!colors.isDark) Color(0xFFE2E8F0) else Color(0xA027272A)
            drawCircle(
                color = trackColor,
                radius = ringRadius,
                center = center,
                style = Stroke(width = baseStroke)
            )

            // 2. Colored prayer arcs (soft pastel when inactive, vivid when active)
            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
            val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
            val inactiveAlpha = if (!colors.isDark) 0.43f else 0.51f

            for (slice in slices) {
                var spanMin = slice.endMin - slice.startMin
                if (spanMin < 0) spanMin += 1440
                val isActive = slice.kind == activeInfo.currentPrayer
                drawArc(
                    color = slice.arcColor.copy(alpha = if (isActive) 0.92f else inactiveAlpha),
                    startAngle = minToAngle(slice.startMin.toFloat()),
                    sweepAngle = (spanMin / 1440f) * 360f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = if (isActive) activeStroke else baseStroke, cap = StrokeCap.Butt)
                )
            }

            // 3. Outer 24, 06, 12, 18 hour labels
            val labelR = ringRadius + (baseStroke / 2f) + (14f * dialScale).dp.toPx()
            val hourMarkers = listOf(0 to "24", 6 to "06", 12 to "12", 18 to "18")
            for ((hour, label) in hourMarkers) {
                val rad = Math.toRadians(minToAngle(hour * 60f).toDouble())
                val lx = center.x + labelR * cos(rad).toFloat()
                val ly = center.y + labelR * sin(rad).toFloat()
                val layout = textMeasurer.measure(label, style = hourLabelStyle)
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(lx - layout.size.width / 2f, ly - layout.size.height / 2f)
                )
            }

            // 4. Prayer boundary pins
            for (slice in slices) {
                val rad = Math.toRadians(minToAngle(slice.startMin.toFloat()).toDouble())
                val px = center.x + ringRadius * cos(rad).toFloat()
                val py = center.y + ringRadius * sin(rad).toFloat()
                val isActive = slice.kind == activeInfo.currentPrayer
                val dotR = (if (isActive) 5.5f else 4f) * dialScale.dp.toPx()
                val pinCenter = Offset(px, py)
                drawCircle(
                    color = if (isActive) Color.White else slice.pinColor,
                    radius = dotR,
                    center = pinCenter
                )
                drawCircle(
                    color = Color.White,
                    radius = dotR,
                    center = pinCenter,
                    style = Stroke(width = (1.5f * dialScale).dp.toPx())
                )
            }

            // 5. Live red time needle (drawn before center HUD so it emerges from behind)
            val nowMinutes = parseMinutesWithSeconds(currentTimeStr)
            val nowRad = Math.toRadians(minToAngle(nowMinutes).toDouble())
            val tipR = ringRadius + (baseStroke / 2f) + (3f * dialScale).dp.toPx()
            val tipOffset = Offset(
                center.x + tipR * cos(nowRad).toFloat(),
                center.y + tipR * sin(nowRad).toFloat()
            )
            drawLine(
                color = NeedleRed,
                start = center,
                end = tipOffset,
                strokeWidth = (2.6f * dialScale).dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = NeedleRed, radius = (4.8f * dialScale).dp.toPx(), center = tipOffset)
            drawCircle(
                color = Color.White,
                radius = (4.8f * dialScale).dp.toPx(),
                center = tipOffset,
                style = Stroke(width = (1.8f * dialScale).dp.toPx())
            )

            // 6. Center HUD glass circle matching desktop
            val centerR = ringRadius * 0.63f
            val hudColors = if (!colors.isDark) {
                listOf(Color(0xFFF0F9FF), Color(0xFFE0F2FE))
            } else {
                listOf(Color(0xFA1E293B), Color(0xFF0F172A))
            }
            val hudBorder = if (!colors.isDark) Color(0xFFBAE6FD) else Color(0xB4475569)

            drawCircle(
                brush = Brush.radialGradient(colors = hudColors, center = center, radius = centerR),
                radius = centerR,
                center = center
            )
            drawCircle(
                color = hudBorder,
                radius = centerR,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Center next-prayer label & bold orange countdown scaled to inner HUD circle
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = (46f * dialScale).dp)
        ) {
            Text(
                text = activeInfo.nextPrayer.getRemainingSuffix(),
                fontSize = (13.5f * dialScale).sp,
                fontWeight = FontWeight.Medium,
                color = colors.subtleText,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = activeInfo.remainingFormatted,
                fontSize = (28f * dialScale).sp,
                fontWeight = FontWeight.Bold,
                color = colors.countdownColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

private fun parseMinutesWithSeconds(timeStr: String): Float {
    val parts = timeStr.trim().split(":")
    if (parts.size >= 2) {
        val h = parts[0].toIntOrNull()
        val m = parts[1].toIntOrNull()
        val s = parts.getOrNull(2)?.toIntOrNull() ?: 0
        if (h != null && m != null) {
            return h * 60f + m + s / 60f
        }
    }
    val cal = Calendar.getInstance()
    return cal.get(Calendar.HOUR_OF_DAY) * 60f +
        cal.get(Calendar.MINUTE) +
        cal.get(Calendar.SECOND) / 60f
}
