package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HeatmapLevel0
import com.example.ui.theme.HeatmapLevel1
import com.example.ui.theme.HeatmapLevel2
import com.example.ui.theme.HeatmapLevel3
import com.example.ui.theme.HeatmapLevel4
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderStrong
import com.example.ui.theme.ObsidianSurfaceHighest
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.DateUtils

data class DayIntensity(
    val isoDate: String,
    val minutes: Int,
    val sessionCount: Int = 0,
    val mood: Int? = null,
)

data class SubjectDistributionItem(
    val subjectId: Long,
    val name: String,
    val colorHex: Long,
    val minutes: Int,
    val fraction: Float,
)

private val WEEKDAY_HEADERS = listOf("M", "T", "W", "T", "F", "S", "S")

fun heatmapColorForMinutes(minutes: Int, goalMinutes: Int = 240): Color {
    if (minutes <= 0) return HeatmapLevel0
    val safeGoal = goalMinutes.coerceAtLeast(60)
    val ratio = minutes.toFloat() / safeGoal.toFloat()
    return when {
        ratio < 0.25f -> HeatmapLevel1
        ratio < 0.55f -> HeatmapLevel2
        ratio < 0.95f -> HeatmapLevel3
        else -> HeatmapLevel4
    }
}

/**
 * Animated circular daily goal progress ring built on native Compose Canvas.
 */
@Composable
fun StudyGoalRing(
    loggedMinutes: Int,
    goalMinutes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    strokeWidth: Dp = 9.dp,
) {
    val rawFraction = if (goalMinutes <= 0) 0f else (loggedMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessLow,
        ),
        label = "goal_ring_sweep",
    )
    val percent = if (goalMinutes <= 0) 0 else ((loggedMinutes.toFloat() / goalMinutes.toFloat()) * 100f).toInt().coerceAtMost(999)
    val goalReached = loggedMinutes >= goalMinutes && goalMinutes > 0
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "goal_halo")
    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.34f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = 2400,
                easing = androidx.compose.animation.core.FastOutSlowInEasing,
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "goal_halo_alpha",
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("daily_goal_ring"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 2f
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Subtle base track
            drawArc(
                color = ObsidianSurfaceHighest,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            if (animatedFraction > 0.005f) {
                // Calm breathing emerald halo once daily goal is reached
                if (goalReached) {
                    drawArc(
                        color = EmeraldBright.copy(alpha = haloAlpha),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedFraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx + 9f, cap = StrokeCap.Round),
                    )
                }
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to EmeraldPrimary,
                        0.5f to EmeraldBright,
                        1f to EmeraldPrimary,
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.titleLarge,
                color = if (goalReached) EmeraldBright else TextPrimary,
            )
            Text(
                text = "of ${DateUtils.formatHoursDecimal(goalMinutes)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
        }
    }
}

/**
 * Interactive 7-day rolling activity strip for the Today Hero card.
 */
@Composable
fun WeeklyActivityStrip(
    days: List<DayIntensity>,
    selectedIsoDate: String,
    goalMinutes: Int,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxMinutes = maxOf(goalMinutes, days.maxOfOrNull { it.minutes } ?: goalMinutes).coerceAtLeast(60)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        days.forEach { day ->
            val selected = day.isoDate == selectedIsoDate
            val fillTarget = (day.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
            val animatedFill by animateFloatAsState(
                targetValue = fillTarget,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                label = "week_bar_${day.isoDate}",
            )
            val barColor by animateColorAsState(
                targetValue = if (day.minutes <= 0) ObsidianSurfaceHighest else heatmapColorForMinutes(day.minutes, goalMinutes),
                label = "week_color_${day.isoDate}",
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) ObsidianSurfaceVariant else Color.Transparent)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) EmeraldPrimary.copy(alpha = 0.5f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable { onSelectDate(day.isoDate) }
                    .padding(vertical = 8.dp, horizontal = 4.dp)
                    .testTag("week_strip_day_${day.isoDate}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(HeatmapLevel0),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    if (animatedFill > 0.02f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(animatedFill.coerceAtLeast(0.14f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(barColor),
                        )
                    }
                }
                Text(
                    text = DateUtils.weekdayLetter(day.isoDate),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) EmeraldBright else TextTertiary,
                )
            }
        }
    }
}

/**
 * Monthly Calendar Contribution Heatmap built natively with Compose layouts.
 */
@Composable
fun MonthlyHeatmapCard(
    yearMonth: String,
    dayStatsMap: Map<String, DayIntensity>,
    goalMinutes: Int,
    selectedIsoDate: String?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val daysCount = DateUtils.daysInMonth(yearMonth)
    val startOffset = DateUtils.firstWeekdayOffsetMonday(yearMonth)
    val totalCells = startOffset + daysCount
    val rows = (totalCells + 6) / 7
    val today = DateUtils.todayIso()
    val monthTotalMinutes = (1..daysCount).sumOf { d ->
        dayStatsMap[DateUtils.isoForMonthDay(yearMonth, d)]?.minutes ?: 0
    }
    val monthActiveDays = (1..daysCount).count { d ->
        (dayStatsMap[DateUtils.isoForMonthDay(yearMonth, d)]?.minutes ?: 0) > 0
    }

    ObsidianCard(
        modifier = modifier,
        borderColor = ObsidianBorderStrong,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = DateUtils.formatMonthYear(yearMonth),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "${DateUtils.formatDuration(monthTotalMinutes)} · $monthActiveDays active day${if (monthActiveDays == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldBright,
                )
            }
            Row {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier.testTag("heatmap_prev_month"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = TextSecondary,
                    )
                }
                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.testTag("heatmap_next_month"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = TextSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            WEEKDAY_HEADERS.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - startOffset + 1
                        if (dayNum in 1..daysCount) {
                            val iso = DateUtils.isoForMonthDay(yearMonth, dayNum)
                            val stat = dayStatsMap[iso]
                            val minutes = stat?.minutes ?: 0
                            val cellColor = heatmapColorForMinutes(minutes, goalMinutes)
                            val isSelected = iso == selectedIsoDate
                            val isToday = iso == today
                            val brightText = cellColor == HeatmapLevel4 || cellColor == HeatmapLevel3

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cellColor)
                                    .border(
                                        width = if (isSelected) 1.5.dp else if (isToday) 1.dp else 0.dp,
                                        color = when {
                                            isSelected -> TextPrimary
                                            isToday -> EmeraldBright.copy(alpha = 0.7f)
                                            else -> Color.Transparent
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .clickable { onSelectDay(iso) }
                                    .testTag("heatmap_day_$iso"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (brightText) Color(0xFF04140A) else if (minutes > 0) TextPrimary else TextTertiary,
                                )
                            }
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Compact legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Less",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
            Spacer(modifier = Modifier.width(6.dp))
            listOf(HeatmapLevel0, HeatmapLevel1, HeatmapLevel2, HeatmapLevel3, HeatmapLevel4).forEach { color ->
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color),
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "More",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
        }
    }
}

/**
 * Stacked horizontal subject share bar with compact legend pills.
 */
@Composable
fun SubjectDistributionBar(
    items: List<SubjectDistributionItem>,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    ObsidianCard(modifier = modifier) {
        Text(
            text = "SUBJECT DISTRIBUTION",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(ObsidianSurfaceVariant),
        ) {
            items.forEach { item ->
                val weight = item.fraction.coerceAtLeast(0.02f)
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .fillMaxHeight()
                        .background(Color(item.colorHex)),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { item ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianSurfaceVariant,
                            border = BorderStroke(1.dp, ObsidianBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    SubjectDot(colorHex = item.colorHex, sizeDp = 8)
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "${(item.fraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
