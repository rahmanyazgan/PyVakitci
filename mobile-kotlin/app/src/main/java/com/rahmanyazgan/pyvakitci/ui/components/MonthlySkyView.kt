package com.rahmanyazgan.pyvakitci.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahmanyazgan.pyvakitci.ui.theme.AppColors
import com.rahmanyazgan.pyvakitci.util.L10n

private data class SkyButtonPalette(
    val glass: Color,
    val glassBorder: Color,
    val accent: Color
)

private fun skyButtonPaletteFor(themeKey: String): SkyButtonPalette = when (themeKey.lowercase()) {
    "zumrut" -> SkyButtonPalette(Color(6, 30, 22), Color(52, 211, 153, 75), Color(52, 211, 153))
    "kehribar" -> SkyButtonPalette(Color(30, 20, 14), Color(251, 191, 36, 70), Color(245, 158, 11))
    "koyu" -> SkyButtonPalette(Color(22, 22, 28), Color(148, 163, 184, 65), Color(96, 165, 250))
    "gece_mavisi" -> SkyButtonPalette(Color(15, 23, 42), Color(56, 189, 248, 70), Color(56, 189, 248))
    else -> SkyButtonPalette(Color(15, 23, 42), Color(255, 255, 255, 60), Color(251, 191, 36))
}

@Composable
fun SkyMonthlyButton(
    colors: AppColors,
    uiScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = skyButtonPaletteFor(colors.themeKey)
    val pillShape = RoundedCornerShape(50)

    Row(
        modifier = modifier
            .clip(pillShape)
            .background(pal.glass.copy(alpha = 0.65f))
            .border(1.dp, pal.glassBorder, pillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(pal.accent.copy(alpha = 0.28f))
            )
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(pal.accent)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = L10n.t("monthly_times"),
            fontSize = (12f * uiScale).sp,
            fontWeight = FontWeight.SemiBold,
            color = pal.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
