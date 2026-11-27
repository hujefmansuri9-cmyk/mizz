package com.grayscroll.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.grayscroll.app.data.local.DailyTotalRow
import com.grayscroll.app.ui.theme.AmberWarn
import com.grayscroll.app.ui.theme.BorderSubtle
import com.grayscroll.app.ui.theme.IndigoAccent
import com.grayscroll.app.ui.theme.RoseAlert
import com.grayscroll.app.ui.theme.TextPrimary
import com.grayscroll.app.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ReelProgressRing(
    totalToday: Int,
    limit: Int,
    grayscaleActive: Boolean,
    modifier: Modifier = Modifier
) {
    val rawRatio = (totalToday.toFloat() / limit.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = rawRatio * 360f,
        animationSpec = tween(durationMillis = 600),
        label = "ring_sweep"
    )

    val ringColor = when {
        grayscaleActive -> Color(0xFF9CA3AF)
        rawRatio >= 1f -> RoseAlert
        rawRatio >= 0.8f -> AmberWarn
        else -> IndigoAccent
    }

    Box(
        modifier = modifier.size(168.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(168.dp)) {
            val strokeWidth = 16.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)

            drawArc(
                color = BorderSubtle,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = totalToday.toString(),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "of $limit reels",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun WeeklyBarChart(
    weeklyTotals: List<DailyTotalRow>,
    dailyLimit: Int,
    modifier: Modifier = Modifier
) {
    val maxVal = maxOf(
        dailyLimit,
        weeklyTotals.maxOfOrNull { it.totalCount } ?: 10,
        10
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(top = 8.dp)
        ) {
            val chartHeight = size.height
            val barSlotWidth = size.width / weeklyTotals.size.coerceAtLeast(1)
            val barWidth = (barSlotWidth * 0.46f).coerceAtMost(28.dp.toPx())

            // Limit reference dashed line
            val limitY = chartHeight - (dailyLimit.toFloat() / maxVal) * chartHeight
            drawLine(
                color = AmberWarn.copy(alpha = 0.65f),
                start = Offset(0f, limitY),
                end = Offset(size.width, limitY),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            weeklyTotals.forEachIndexed { idx, row ->
                val ratio = (row.totalCount.toFloat() / maxVal).coerceIn(0f, 1f)
                val barHeight = (ratio * chartHeight).coerceAtLeast(4.dp.toPx())
                val left = idx * barSlotWidth + (barSlotWidth - barWidth) / 2f
                val top = chartHeight - barHeight

                val barColor = when {
                    row.totalCount >= dailyLimit -> RoseAlert
                    row.totalCount >= (dailyLimit * 0.8f) -> AmberWarn
                    else -> IndigoAccent
                }

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            weeklyTotals.forEach { row ->
                val dayLabel = runCatching {
                    LocalDate.parse(row.date).dayOfWeek
                        .getDisplayName(TextStyle.SHORT, Locale.getDefault())
                        .take(3)
                }.getOrDefault(row.date.takeLast(2))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = row.totalCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
