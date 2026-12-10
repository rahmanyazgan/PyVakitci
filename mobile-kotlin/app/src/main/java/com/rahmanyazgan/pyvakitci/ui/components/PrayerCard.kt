package com.rahmanyazgan.pyvakitci.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahmanyazgan.pyvakitci.data.model.PrayerKind
import com.rahmanyazgan.pyvakitci.ui.theme.AppColors
import com.rahmanyazgan.pyvakitci.util.L10n

internal fun isMatchingPrayer(cardName: String, prayer: PrayerKind): Boolean {
    if (cardName.equals(prayer.title, ignoreCase = true)) return true
    if (cardName.equals("İmsak", ignoreCase = true) && prayer == PrayerKind.IMSAK) return true
    if (cardName.equals("Sabah", ignoreCase = true) && prayer == PrayerKind.IMSAK) return true
    return false
}

@Composable
fun PrayerGrid(
    times: List<Pair<String, String>>,
    activePrayer: PrayerKind,
    colors: AppColors,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: Fajr, Sunrise, Dhuhr
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            times.take(3).forEach { (name, time) ->
                PrayerCard(
                    title = name,
                    time = time,
                    isActive = isMatchingPrayer(name, activePrayer),
                    colors = colors,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
        // Row 2: Asr, Maghrib, Isha
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            times.drop(3).forEach { (name, time) ->
                PrayerCard(
                    title = name,
                    time = time,
                    isActive = isMatchingPrayer(name, activePrayer),
                    colors = colors,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
fun PrayerCard(
    title: String,
    time: String,
    isActive: Boolean,
    colors: AppColors,
    modifier: Modifier = Modifier
) {
    val cardBg = when {
        isActive -> colors.activeCardBg
        !colors.isDark -> Color(0xFFF8FAFC)
        else -> colors.surface
    }
    val borderStroke = BorderStroke(
        width = if (isActive) 1.8.dp else 1.dp,
        color = if (isActive) colors.activeCardBorder else colors.cardBorder
    )

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = cardBg,
        border = borderStroke,
        modifier = modifier
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val cardScale = minOf(maxWidth.value / 100f, maxHeight.value / 62f).coerceIn(0.95f, 1.85f)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = (11f * cardScale).dp, vertical = (9f * cardScale).dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = L10n.prayerName(title),
                    fontSize = (14.5f * cardScale).sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = if (isActive) colors.activeCardBorder else colors.subtleText,
                    maxLines = 1
                )
                Text(
                    text = time,
                    fontSize = (21f * cardScale).sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) colors.activeTimeColor else colors.text,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
