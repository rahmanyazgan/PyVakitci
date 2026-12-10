package com.rahmanyazgan.pyvakitci.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.rahmanyazgan.pyvakitci.R
import com.rahmanyazgan.pyvakitci.ui.theme.AppColors
import com.rahmanyazgan.pyvakitci.util.L10n

private data class NavTabItem(
    val index: Int,
    val title: String
)

@Composable
fun BottomNavBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    colors: AppColors
) {
    val items = listOf(
        NavTabItem(0, L10n.t("nav_vakit")),
        NavTabItem(1, L10n.t("nav_hava")),
        NavTabItem(2, L10n.t("nav_kible")),
        NavTabItem(3, L10n.t("nav_sesler")),
        NavTabItem(4, L10n.t("nav_ayarlar"))
    )

    val barBg = if (!colors.isDark) Color(0xFFE5E7EB) else colors.background
    val selectedBg = if (!colors.isDark) Color.White else colors.activeCardBg
    val borderColor = colors.cardBorder

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
            .navigationBarsPadding()
            .height(56.dp)
    ) {
        items.forEachIndexed { idx, item ->
            val isSelected = selectedTab == item.index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (isSelected) selectedBg else Color.Transparent)
                    .semantics {
                        contentDescription = item.title
                        selected = isSelected
                    }
                    .clickable(role = Role.Tab) { onTabSelected(item.index) },
                contentAlignment = Alignment.Center
            ) {
                // Top accent bar on active tab (matches desktop QTabBar::tab:selected), hairline on inactive
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(if (isSelected) 3.dp else 1.dp)
                        .background(if (isSelected) colors.primary else borderColor)
                )

                // Subtle vertical tab separator
                if (idx < items.lastIndex) {
                    val adjacentSelected = isSelected || selectedTab == idx + 1
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(borderColor.copy(alpha = if (adjacentSelected) 0.9f else 0.45f))
                    )
                }

                val iconModifier = Modifier
                    .size(38.dp)
                    .alpha(if (isSelected) 1f else 0.72f)

                when (item.index) {
                    0 -> Image(
                        painter = painterResource(R.drawable.ic_tab_vakit),
                        contentDescription = null,
                        modifier = iconModifier
                    )
                    1 -> WeatherTabIcon(modifier = iconModifier)
                    2 -> QiblaTabIcon(modifier = iconModifier)
                    3 -> Image(
                        painter = painterResource(R.drawable.ic_tab_sesler),
                        contentDescription = null,
                        modifier = iconModifier
                    )
                    else -> Image(
                        painter = painterResource(R.drawable.ic_tab_ayarlar),
                        contentDescription = null,
                        modifier = iconModifier
                    )
                }
            }
        }
    }
}

/** Sky-blue rounded square with yellow sun and white cloud matching desktop _create_weather_tab_icon(). */
@Composable
private fun WeatherTabIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 64f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))),
            topLeft = Offset(4f * u, 4f * u),
            size = Size(56f * u, 56f * u),
            cornerRadius = CornerRadius(14f * u, 14f * u)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFEAB308)),
                center = Offset(24f * u, 24f * u),
                radius = 14f * u
            ),
            radius = 11f * u,
            center = Offset(24f * u, 24f * u)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(16f * u, 31f * u),
            size = Size(34f * u, 15f * u),
            cornerRadius = CornerRadius(7.5f * u, 7.5f * u)
        )
        drawCircle(color = Color.White, radius = 9f * u, center = Offset(26f * u, 29f * u))
        drawCircle(color = Color.White, radius = 10f * u, center = Offset(37f * u, 27f * u))
    }
}

/** Warm orange rounded square with crisp white compass dial and needle matching desktop icon family. */
@Composable
private fun QiblaTabIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 64f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFB923C), Color(0xFFEA580C))),
            topLeft = Offset(4f * u, 4f * u),
            size = Size(56f * u, 56f * u),
            cornerRadius = CornerRadius(14f * u, 14f * u)
        )
        val c = Offset(32f * u, 32f * u)
        drawCircle(
            color = Color.White,
            radius = 17.5f * u,
            center = c,
            style = Stroke(width = 3f * u)
        )
        val northNeedle = Path().apply {
            moveTo(42.5f * u, 21.5f * u)
            lineTo(35.5f * u, 35.5f * u)
            lineTo(28.5f * u, 28.5f * u)
            close()
        }
        val southNeedle = Path().apply {
            moveTo(21.5f * u, 42.5f * u)
            lineTo(35.5f * u, 35.5f * u)
            lineTo(28.5f * u, 28.5f * u)
            close()
        }
        drawPath(northNeedle, color = Color(0xFFFEF08A))
        drawPath(southNeedle, color = Color.White)
        drawCircle(color = Color(0xFFEA580C), radius = 2.4f * u, center = c)
    }
}
