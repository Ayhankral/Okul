package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.InfoAzure
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import java.util.Locale

data class ChartBarDatum(
    val label: String,
    val value: Double,
    val maxValue: Double = 100.0,
)

@Composable
fun AverageGaugeRing(
    average: Double,
    label: String = "Ortalama",
    size: Dp = 96.dp,
    ringColor: Color = SkyPrimary,
    trackColor: Color = Color.White.copy(alpha = 0.2f),
    valueColor: Color = Color.White,
) {
    val fraction by animateFloatAsState(
        targetValue = (average / 100.0).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "avg_ring"
    )

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val stroke = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format(Locale.US, "%.1f", average),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = valueColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = valueColor.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
fun BarMetricChart(
    data: List<ChartBarDatum>,
    modifier: Modifier = Modifier,
    barColor: Color = SkyPrimary,
) {
    if (data.isEmpty()) return
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .padding(horizontal = 4.dp)
        ) {
            val steps = 4
            for (i in 0..steps) {
                val y = size.height * i / steps
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val count = data.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.56f).coerceAtMost(38.dp.toPx())

            data.forEachIndexed { idx, item ->
                val ratio = (item.value / item.maxValue).toFloat().coerceIn(0f, 1f)
                val barHeight = (size.height - 8.dp.toPx()) * ratio
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                val y = size.height - barHeight
                drawRoundRect(
                    color = if (item.value >= 85) SuccessEmerald else if (item.value >= 70) barColor else WarningAmber,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight.coerceAtLeast(4.dp.toPx())),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            data.forEach { item ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = item.value.toInt().toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.label.take(8),
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun AttendanceDonutChart(
    excused: Double,
    unexcused: Double,
    late: Int,
    modifier: Modifier = Modifier,
) {
    val total = (excused + unexcused + late).coerceAtLeast(0.01)
    val excSweep = (excused / total * 360.0).toFloat()
    val unexcSweep = (unexcused / total * 360.0).toFloat()
    val lateSweep = (late / total * 360.0).toFloat()

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(modifier = Modifier.size(116.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Butt)
                if (excused + unexcused + late <= 0.0) {
                    drawArc(
                        color = SuccessEmerald.copy(alpha = 0.25f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                } else {
                    var start = -90f
                    if (excSweep > 0f) {
                        drawArc(WarningAmber, start, excSweep, false, style = stroke)
                        start += excSweep
                    }
                    if (unexcSweep > 0f) {
                        drawArc(ErrorCrimson, start, unexcSweep, false, style = stroke)
                        start += unexcSweep
                    }
                    if (lateSweep > 0f) {
                        drawArc(InfoAzure, start, lateSweep, false, style = stroke)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format(Locale.US, "%.1f", excused + unexcused),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Gün",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            LegendDotRow(WarningAmber, "Özürlü", String.format(Locale.US, "%.1f gün", excused))
            LegendDotRow(ErrorCrimson, "Özürsüz", String.format(Locale.US, "%.1f gün", unexcused))
            LegendDotRow(InfoAzure, "Geç Kalma", "$late kez")
        }
    }
}

@Composable
private fun LegendDotRow(color: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(modifier = Modifier.size(10.dp), shape = CircleShape, color = color) {}
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
