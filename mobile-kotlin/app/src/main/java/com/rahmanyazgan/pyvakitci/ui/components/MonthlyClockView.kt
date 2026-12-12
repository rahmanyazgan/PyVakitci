package com.rahmanyazgan.pyvakitci.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahmanyazgan.pyvakitci.ui.theme.AppColors
import com.rahmanyazgan.pyvakitci.util.L10n

@Composable
fun ClockMonthlyButton(
    colors: AppColors,
    uiScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(50)
    val pillBg = if (!colors.isDark) Color(0xFFF8FAFC) else colors.surface

    Surface(
        shape = pillShape,
        color = pillBg,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = modifier
            .clip(pillShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = (12f * uiScale).dp,
                vertical = (6f * uiScale).dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size((14.5f * uiScale).dp)
            )
            Spacer(modifier = Modifier.width((6f * uiScale).dp))
            Text(
                text = L10n.t("monthly_times"),
                fontSize = (12.5f * uiScale).sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
                maxLines = 1
            )
        }
    }
}
