package com.rahmanyazgan.pyvakitci.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rahmanyazgan.pyvakitci.data.model.PrayerTimes
import com.rahmanyazgan.pyvakitci.data.model.SelectedLocation
import com.rahmanyazgan.pyvakitci.ui.theme.AppColors
import com.rahmanyazgan.pyvakitci.util.Calverter
import com.rahmanyazgan.pyvakitci.util.L10n
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ModernMonthlyButton(
    colors: AppColors,
    uiScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        shape = shape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size((16f * uiScale).dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = L10n.t("monthly_times"),
                fontSize = (13.5f * uiScale).sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ModernMonthlyDialog(
    monthlyTimes: List<PrayerTimes>,
    todayDate: String,
    location: SelectedLocation,
    colors: AppColors,
    onDismiss: () -> Unit
) {
    val availableMonths = remember(monthlyTimes) {
        monthlyTimes
            .mapNotNull { item ->
                val key = item.date.trim().take(7)
                if (key.length == 7 && key[4] == '-') key else null
            }
            .distinct()
            .sorted()
    }

    val currentYearMonth = remember(todayDate) {
        val trimmed = todayDate.trim()
        if (trimmed.length >= 7 && trimmed[4] == '-') trimmed.take(7)
        else SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    }

    val defaultMonthKey = remember(availableMonths, currentYearMonth) {
        when {
            availableMonths.contains(currentYearMonth) -> currentYearMonth
            else -> {
                val monthSuffix = currentYearMonth.takeLast(3) // "-MM"
                availableMonths.firstOrNull { it.endsWith(monthSuffix) } ?: availableMonths.firstOrNull().orEmpty()
            }
        }
    }

    var selectedMonthKey by remember(defaultMonthKey) { mutableStateOf(defaultMonthKey) }

    val filteredTimes = remember(monthlyTimes, selectedMonthKey) {
        if (selectedMonthKey.isEmpty()) monthlyTimes
        else monthlyTimes.filter { it.date.startsWith(selectedMonthKey) }
    }

    val todayIndex = remember(filteredTimes, todayDate) {
        filteredTimes.indexOfFirst { it.date == todayDate }
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = if (todayIndex > 0) todayIndex else 0
    )
    val monthRowState = rememberLazyListState()

    LaunchedEffect(availableMonths, selectedMonthKey) {
        val selIdx = availableMonths.indexOf(selectedMonthKey)
        if (selIdx >= 0) {
            monthRowState.scrollToItem(selIdx)
        }
    }

    LaunchedEffect(selectedMonthKey, todayIndex) {
        listState.scrollToItem(if (todayIndex >= 0) todayIndex else 0)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.background,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L10n.t("monthly_times_title"),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = location.districtName,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = colors.subtleText
                        )
                    }
                }
                Divider(thickness = 1.dp, color = colors.cardBorder)

                if (availableMonths.isNotEmpty()) {
                    LazyRow(
                        state = monthRowState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items = availableMonths, key = { it }) { ymKey ->
                            val isSelected = ymKey == selectedMonthKey
                            val label = remember(ymKey, L10n.lang) { formatMonthChipLabel(ymKey) }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) colors.primary else colors.background,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) colors.primary else colors.cardBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { selectedMonthKey = ymKey }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else colors.text,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Divider(thickness = 1.dp, color = colors.cardBorder)
                }

                if (filteredTimes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = L10n.t("monthly_empty"),
                            fontSize = 14.sp,
                            color = colors.subtleText,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items = filteredTimes, key = { it.date }) { item ->
                            ModernMonthlyDayCard(
                                item = item,
                                isToday = item.date == todayDate,
                                colors = colors
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernMonthlyDayCard(
    item: PrayerTimes,
    isToday: Boolean,
    colors: AppColors
) {
    val hijri = remember(item.date, item.hijriDate) {
        item.hijriDate.ifBlank { Calverter.getHijriDate(item.date) }
    }
    val formattedDate = remember(item.date, L10n.lang) {
        formatModernDate(item.date)
    }
    val times = remember(item) { item.toList() }

    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (isToday) colors.activeCardBg else colors.surface,
        border = BorderStroke(
            width = if (isToday) 1.6.dp else 1.dp,
            color = if (isToday) colors.activeCardBorder else colors.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Date + Hijri header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formattedDate,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isToday) colors.primary else colors.text,
                        maxLines = 1
                    )
                    if (isToday) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = colors.primary
                        ) {
                            Text(
                                text = L10n.t("w_today"),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = hijri,
                    fontSize = 11.5.sp,
                    color = colors.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(7.dp))
            Divider(
                thickness = 0.75.dp,
                color = if (isToday) colors.activeCardBorder.copy(alpha = 0.25f) else colors.cardBorder.copy(alpha = 0.65f)
            )
            Spacer(modifier = Modifier.height(7.dp))

            // 2x3 compact prayer times grid
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(times.take(3), times.drop(3)).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEach { (name, time) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        if (isToday) colors.surface.copy(alpha = 0.55f)
                                        else colors.background.copy(alpha = 0.7f)
                                    )
                                    .padding(vertical = 5.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = L10n.prayerName(name),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = time,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isToday) colors.primary else colors.text,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMonthChipLabel(ymKey: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(ymKey) ?: return ymKey
        val loc = L10n.locale()
        val raw = SimpleDateFormat("LLLL yyyy", loc).format(parsed)
        raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(loc) else it.toString() }
    } catch (_: Exception) {
        ymKey
    }
}

private fun formatModernDate(dateStr: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr.trim()) ?: return dateStr
        SimpleDateFormat("dd MMM EEE", L10n.locale()).format(parsed)
    } catch (_: Exception) {
        dateStr
    }
}
