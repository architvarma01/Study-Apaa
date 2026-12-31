package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderStrong
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.ExamCountdownState
import com.example.ui.viewmodel.ExamStatus
import com.example.ui.viewmodel.MilestoneBadge
import com.example.ui.viewmodel.QuickLogPreset
import com.example.ui.viewmodel.WeeklyInsightState
import com.example.util.DateUtils
import java.util.Locale

@Composable
fun ExamCountdownBanner(
    countdown: ExamCountdownState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isUrgent = countdown.status == ExamStatus.UPCOMING && countdown.daysRemaining in 1..14
    val borderColor = when {
        countdown.status == ExamStatus.EXAM_DAY -> EmeraldPrimary.copy(alpha = 0.6f)
        isUrgent -> StatusWarning.copy(alpha = 0.45f)
        else -> null
    }

    ObsidianCard(
        borderColor = borderColor,
        containerColor = ObsidianSurface,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("exam_countdown_banner"),
    ) {
        if (countdown.status == ExamStatus.UNSET) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = "Set Exam Countdown",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Auto-calculates daily pace from subject targets",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary,
                        )
                    }
                }
                Text(
                    text = "Set",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldBright,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = null,
                            tint = if (isUrgent) StatusWarning else EmeraldBright,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = countdown.examName.uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    val subtitle = when (countdown.status) {
                        ExamStatus.EXAM_DAY -> "Exam day — stay calm & trust your prep"
                        ExamStatus.PASSED -> "Past target date · tap to update"
                        ExamStatus.UPCOMING -> when {
                            countdown.remainingTargetMinutes <= 0 -> "Subject targets met!"
                            countdown.autoDailyPaceMinutes > 0 -> "Pace: ~${DateUtils.formatDuration(countdown.autoDailyPaceMinutes)}/day"
                            else -> "On track"
                        }
                        ExamStatus.UNSET -> ""
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (countdown.status == ExamStatus.UPCOMING && countdown.remainingTargetMinutes <= 0) {
                            EmeraldBright
                        } else {
                            TextPrimary
                        },
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isUrgent) StatusWarning.copy(alpha = 0.14f) else EmeraldContainer,
                    border = BorderStroke(
                        1.dp,
                        if (isUrgent) StatusWarning.copy(alpha = 0.4f) else EmeraldPrimary.copy(alpha = 0.3f),
                    ),
                ) {
                    Text(
                        text = when (countdown.status) {
                            ExamStatus.EXAM_DAY -> "TODAY"
                            ExamStatus.PASSED -> "DONE"
                            ExamStatus.UPCOMING -> "${countdown.daysRemaining}d left"
                            ExamStatus.UNSET -> ""
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isUrgent) StatusWarning else EmeraldBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun QuickLogStrip(
    presets: List<QuickLogPreset>,
    onQuickLog: (QuickLogPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (presets.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Bolt,
                contentDescription = null,
                tint = EmeraldBright,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "1-TAP QUICK LOG",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEachIndexed { idx, preset ->
                Surface(
                    onClick = { onQuickLog(preset) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (preset.isLastSession) EmeraldContainer else ObsidianSurfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (preset.isLastSession) EmeraldPrimary.copy(alpha = 0.45f) else ObsidianBorder,
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_log_chip_$idx"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        if (preset.isLastSession) {
                            Icon(
                                imageVector = Icons.Outlined.Replay,
                                contentDescription = "Repeat last session",
                                tint = EmeraldBright,
                                modifier = Modifier.size(14.dp),
                            )
                        } else {
                            SubjectDot(colorHex = preset.colorHex, sizeDp = 8)
                        }
                        Column {
                            Text(
                                text = "${preset.subjectName} · ${DateUtils.formatDuration(preset.durationMinutes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (preset.isLastSession) EmeraldBright else TextPrimary,
                                maxLines = 1,
                            )
                            Text(
                                text = preset.topic,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyInsightCard(
    insight: WeeklyInsightState,
    modifier: Modifier = Modifier,
) {
    ObsidianCard(
        modifier = modifier,
        borderColor = ObsidianBorderStrong,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "WEEKLY INSIGHTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldBright,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${DateUtils.formatDuration(insight.last7Minutes)} last 7 days",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            }
            insight.deltaPercent?.let { delta ->
                val positive = delta >= 0
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (positive) EmeraldContainer else StatusError.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (positive) EmeraldPrimary.copy(alpha = 0.3f) else StatusError.copy(alpha = 0.35f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = if (positive) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown,
                            contentDescription = null,
                            tint = if (positive) EmeraldBright else StatusError,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${if (positive) "+" else ""}$delta%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (positive) EmeraldBright else StatusError,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatBadge(
                label = "PEAK DAY",
                value = if (insight.strongestDayMinutes > 0) insight.strongestDayLabel else "—",
                accent = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            StatBadge(
                label = "TOP SUBJECT",
                value = insight.topSubjectName.take(9),
                accent = Color(insight.topSubjectColorHex),
                modifier = Modifier.weight(1f),
            )
            StatBadge(
                label = "AVG MOOD",
                value = insight.avgMood?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                accent = EmeraldBright,
                modifier = Modifier.weight(1f),
            )
        }

        if (insight.blockerTrends.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "30-DAY BLOCKER TRENDS",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                insight.blockerTrends.take(3).forEach { blocker ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = blocker.tag,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = "${blocker.count}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusWarning,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(ObsidianSurfaceVariant),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(blocker.fraction.coerceIn(0.05f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(StatusWarning.copy(alpha = 0.85f)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MilestoneBadgesCard(
    badges: List<MilestoneBadge>,
    modifier: Modifier = Modifier,
) {
    val unlockedCount = badges.count { it.unlocked }
    ObsidianCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.EmojiEvents,
                    contentDescription = null,
                    tint = EmeraldBright,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "MILESTONES",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldBright,
                )
            }
            Text(
                text = "$unlockedCount / ${badges.size} unlocked",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            badges.forEach { badge ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (badge.unlocked) EmeraldContainer else ObsidianSurfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (badge.unlocked) EmeraldPrimary.copy(alpha = 0.45f) else ObsidianBorder,
                    ),
                    modifier = Modifier.width(114.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (badge.unlocked) Icons.Outlined.EmojiEvents else Icons.Outlined.Lock,
                            contentDescription = if (badge.unlocked) "Unlocked badge" else "Locked badge",
                            tint = if (badge.unlocked) EmeraldBright else TextTertiary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = badge.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (badge.unlocked) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (badge.unlocked) badge.subtitle else "${badge.current}/${badge.target}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (badge.unlocked) EmeraldBright else TextTertiary,
                        )
                        if (!badge.unlocked) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(ObsidianBorder),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(badge.progress.coerceAtLeast(0.03f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(EmeraldPrimary.copy(alpha = 0.65f)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
