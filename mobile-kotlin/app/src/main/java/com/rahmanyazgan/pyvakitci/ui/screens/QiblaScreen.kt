package com.rahmanyazgan.pyvakitci.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahmanyazgan.pyvakitci.ui.theme.AppColors
import com.rahmanyazgan.pyvakitci.util.L10n
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun QiblaScreen(
    azimuth: Float,
    qiblaAngle: Float,
    isAligned: Boolean,
    hasGps: Boolean,
    latitude: Double,
    longitude: Double,
    locationName: String,
    colors: AppColors,
    onRefreshLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedQiblaAngle by animateFloatAsState(
        targetValue = qiblaAngle,
        animationSpec = tween(durationMillis = 150),
        label = "qiblaAngle"
    )

    val animatedAzimuth by animateFloatAsState(
        targetValue = azimuth,
        animationSpec = tween(durationMillis = 150),
        label = "azimuth"
    )

    val alignedGreen = Color(0xFF2E7D32)
    val cardBgColor by animateColorAsState(
        targetValue = if (isAligned) Color(0xFFE8F5E9) else colors.surface,
        label = "cardBgColor"
    )

    val textMeasurer = rememberTextMeasurer()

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
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(contentHeight)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Location Info Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    elevation = CardDefaults.cardElevation(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding((14f * uiScale).dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = L10n.t("q_title"),
                                    fontSize = (20f * uiScale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.text
                                )
                                Text(
                                    text = locationName,
                                    fontSize = (15f * uiScale).sp,
                                    color = colors.text.copy(alpha = 0.65f)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (hasGps) Icons.Default.GpsFixed else Icons.Default.MyLocation,
                                    contentDescription = null,
                                    tint = if (hasGps) alignedGreen else colors.primary,
                                    modifier = Modifier.size((20f * uiScale).dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (hasGps) L10n.t("q_live_gps") else L10n.t("q_saved_loc"),
                                    fontSize = (13f * uiScale).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasGps) alignedGreen else colors.primary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = L10n.f("q_coord", latitude, longitude),
                            fontSize = (12.5f * uiScale).sp,
                            color = colors.text.copy(alpha = 0.55f)
                        )
                    }
                }

                // Aligned Status Banner
                if (isAligned) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = alignedGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = (9f * uiScale).dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = L10n.t("q_banner"),
                                fontSize = (16f * uiScale).sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Responsive Compass Canvas filling available middle space
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val compassSize = minOf(maxWidth, maxHeight).coerceIn(220.dp, 460.dp)
                    val cs = (compassSize.value / 280f).coerceIn(0.85f, 1.7f)
                    val cardinalStyle = TextStyle(
                        fontSize = (15f * cs).sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.text.copy(alpha = 0.78f)
                    )
                    val northStyle = cardinalStyle.copy(color = Color(0xFFE53935))

                    Box(
                        modifier = Modifier.size(compassSize),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = (size.minDimension / 2f) - (18f * cs).dp.toPx()

                            // Compass Outer Circle
                            drawCircle(
                                color = colors.surface,
                                radius = radius,
                                center = center
                            )
                            drawCircle(
                                color = if (isAligned) alignedGreen else colors.cardBorder,
                                radius = radius,
                                center = center,
                                style = Stroke(width = (if (isAligned) 4f else 2.5f) * cs.dp.toPx())
                            )

                            // Draw Ticks (Compass Rose rotates with device)
                            for (i in 0 until 360 step 30) {
                                val angle = (i - animatedAzimuth - 90f)
                                val rad = Math.toRadians(angle.toDouble())
                                val tickLen = (if (i % 90 == 0) 14f else 8f) * cs.dp.toPx()

                                val startX = center.x + (radius - tickLen) * cos(rad).toFloat()
                                val startY = center.y + (radius - tickLen) * sin(rad).toFloat()
                                val endX = center.x + radius * cos(rad).toFloat()
                                val endY = center.y + radius * sin(rad).toFloat()

                                drawLine(
                                    color = if (i == 0) Color(0xFFE53935) else colors.text.copy(alpha = 0.35f),
                                    start = Offset(startX, startY),
                                    end = Offset(endX, endY),
                                    strokeWidth = (if (i == 0) 3.5f else 1.5f) * cs.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }

                            // Cardinal Letters N / E / S / W
                            val cardinals = listOf(0 to "N", 90 to "E", 180 to "S", 270 to "W")
                            val labelRadius = radius - (28f * cs).dp.toPx()
                            for ((deg, letter) in cardinals) {
                                val rad = Math.toRadians((deg - animatedAzimuth - 90f).toDouble())
                                val lx = center.x + labelRadius * cos(rad).toFloat()
                                val ly = center.y + labelRadius * sin(rad).toFloat()
                                val layout = textMeasurer.measure(
                                    text = letter,
                                    style = if (deg == 0) northStyle else cardinalStyle
                                )
                                drawText(
                                    textLayoutResult = layout,
                                    topLeft = Offset(lx - layout.size.width / 2f, ly - layout.size.height / 2f)
                                )
                            }

                            // Kaaba Direction Needle (Points directly to Kaaba in real world)
                            val qRad = Math.toRadians((animatedQiblaAngle - 90f).toDouble())
                            val needleLen = radius - (42f * cs).dp.toPx()
                            val qEndX = center.x + needleLen * cos(qRad).toFloat()
                            val qEndY = center.y + needleLen * sin(qRad).toFloat()

                            // Needle Line
                            drawLine(
                                color = if (isAligned) alignedGreen else Color(0xFFFFB300),
                                start = center,
                                end = Offset(qEndX, qEndY),
                                strokeWidth = (4.5f * cs).dp.toPx(),
                                cap = StrokeCap.Round
                            )

                            // Kaaba Gold/Green Tip
                            drawCircle(
                                color = if (isAligned) alignedGreen else Color(0xFF2E7D32),
                                radius = (11f * cs).dp.toPx(),
                                center = Offset(qEndX, qEndY)
                            )
                            drawCircle(
                                color = Color(0xFFFFD700),
                                radius = (6f * cs).dp.toPx(),
                                center = Offset(qEndX, qEndY)
                            )

                            // Center Pivot Pin
                            drawCircle(
                                color = if (isAligned) alignedGreen else colors.primary,
                                radius = (7f * cs).dp.toPx(),
                                center = center
                            )
                        }
                    }
                }

                // Angle & Guidance Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgColor),
                    elevation = CardDefaults.cardElevation(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding((14f * uiScale).dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isAligned) L10n.t("q_on_dir") else L10n.f("q_angle", qiblaAngle.toInt()),
                            fontSize = (23f * uiScale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isAligned) alignedGreen else colors.text
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isAligned)
                                L10n.t("q_desc_aligned")
                            else
                                L10n.t("q_desc_turn"),
                            fontSize = (14.5f * uiScale).sp,
                            color = colors.text.copy(alpha = 0.72f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Refresh GPS Location Button
                Button(
                    onClick = onRefreshLocation,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.GpsFixed,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size((20f * uiScale).dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = L10n.t("q_verify_gps"),
                        fontSize = (15.5f * uiScale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        modifier = Modifier.padding(vertical = (3f * uiScale).dp)
                    )
                }
            }
        }
    }
}
