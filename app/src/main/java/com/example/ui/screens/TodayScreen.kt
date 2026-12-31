package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.ui.components.DailyGoalSheet
import com.example.ui.components.DailyReviewSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExamCountdownBanner
import com.example.ui.components.ExamMilestoneSheet
import com.example.ui.components.FollowStatusBadge
import com.example.ui.components.IsoDatePickerDialog
import com.example.ui.components.LogSessionSheet
import com.example.ui.components.MoodEmojiBadge
import com.example.ui.components.ObsidianCard
import com.example.ui.components.OfflineStatusPill
import com.example.ui.components.QuickLogStrip
import com.example.ui.components.ReviewMistakeFixRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudyGoalRing
import com.example.ui.components.SubjectDot
import com.example.ui.components.SubjectEditorSheet
import com.example.ui.components.WeeklyActivityStrip
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.NumericDisplayStyle
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderBottomSheen
import com.example.ui.theme.ObsidianBorderTopSheen
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.SubjectProgress
import com.example.ui.viewmodel.TodayViewModel
import com.example.util.DateUtils
import com.example.util.ReviewCodec

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    var showDatePicker by remember { mutableStateOf(false) }
    var showGoalSheet by remember { mutableStateOf(false) }
    var showExamSheet by remember { mutableStateOf(false) }
    var showLogSessionSheet by remember { mutableStateOf(false) }
    var prevGoalReached by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<StudySessionEntity?>(null) }
    var prefillSubjectId by remember { mutableStateOf<Long?>(null) }
    var prefillTopic by remember { mutableStateOf<String?>(null) }
    var showReviewSheet by remember { mutableStateOf(false) }
    var showSubjectEditor by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var showArchivedSubjects by remember { mutableStateOf(false) }

    val isGoalReachedNow = state.dayTotalMinutes >= state.dailyGoalMinutes && state.dailyGoalMinutes > 0
    LaunchedEffect(isGoalReachedNow) {
        if (isGoalReachedNow && !prevGoalReached && state.daySessions.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        prevGoalReached = isGoalReachedNow
    }

    LaunchedEffect(state.undoEvent?.id) {
        val undo = state.undoEvent ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = undo.message,
            actionLabel = "UNDO",
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) {
            undo.onUndo()
        }
        viewModel.clearFeedback()
    }

    LaunchedEffect(state.message, state.error) {
        val msg = state.message ?: state.error
        if (msg != null && state.undoEvent == null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val subjectMap = remember(state.allSubjects) { state.allSubjects.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("today_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header + offline badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "StudyLog",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = if (state.isToday) "Daily ledger & archive" else "Viewing past log",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                    )
                }
                OfflineStatusPill()
            }
        }

        // Date switcher bar
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ObsidianSurface,
                border = BorderStroke(
                    1.dp,
                    Brush.verticalGradient(listOf(ObsidianBorderTopSheen, ObsidianBorderBottomSheen)),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = { viewModel.shiftDate(-1) },
                        modifier = Modifier.testTag("prev_day_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Previous day",
                            tint = TextSecondary,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { showDatePicker = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("date_picker_trigger"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = EmeraldBright,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (state.isToday) {
                                "Today · ${DateUtils.formatDisplayShort(state.selectedDate)}"
                            } else {
                                DateUtils.formatDisplayFull(state.selectedDate)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    IconButton(
                        onClick = { viewModel.shiftDate(1) },
                        modifier = Modifier.testTag("next_day_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Next day",
                            tint = TextSecondary,
                        )
                    }
                }
            }
        }

        // Exam Countdown & Auto Daily Pace banner
        item {
            ExamCountdownBanner(
                countdown = state.examCountdown,
                onClick = { showExamSheet = true },
            )
        }

        // Upgraded Hero Card: Goal Ring + Animated Time + Streaks + 7-Day Activity Strip
        item {
            val remainingMinutes = (state.dailyGoalMinutes - state.dayTotalMinutes).coerceAtLeast(0)
            val goalReached = state.dayTotalMinutes >= state.dailyGoalMinutes && state.dailyGoalMinutes > 0
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = ObsidianSurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            if (goalReached) EmeraldPrimary.copy(alpha = 0.55f) else ObsidianBorderTopSheen,
                            ObsidianBorderBottomSheen,
                        ),
                    ),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        EmeraldPrimary.copy(alpha = if (goalReached) 0.2f else 0.12f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width * 0.85f, size.height * 0.18f),
                                    radius = size.width * 0.72f,
                                ),
                                radius = size.width * 0.72f,
                                center = Offset(size.width * 0.85f, size.height * 0.18f),
                            )
                        }
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.isToday) "LOGGED TODAY" else "LOGGED ON ${state.selectedDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            AnimatedContent(
                                targetState = DateUtils.formatDuration(state.dayTotalMinutes),
                                transitionSpec = {
                                    (fadeIn() + slideInVertically { it / 3 }) togetherWith
                                        (fadeOut() + slideOutVertically { -it / 3 })
                                },
                                label = "today_total_anim",
                            ) { formatted ->
                                Text(
                                    text = formatted,
                                    style = NumericDisplayStyle,
                                    color = TextPrimary,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (goalReached) {
                                    "Goal reached · ${state.daySessions.size} session${if (state.daySessions.size == 1) "" else "s"}"
                                } else {
                                    "${DateUtils.formatDuration(remainingMinutes)} left · tap ring to edit"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (goalReached) EmeraldBright else TextSecondary,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = EmeraldContainer,
                                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocalFireDepartment,
                                            contentDescription = "Current streak",
                                            tint = EmeraldBright,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = "${state.streakDays}d streak",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldBright,
                                        )
                                    }
                                }
                                if (state.longestStreakDays > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = ObsidianSurfaceVariant,
                                        border = BorderStroke(1.dp, ObsidianBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.EmojiEvents,
                                                contentDescription = "Best streak",
                                                tint = StatusWarning,
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Text(
                                                text = "Best ${state.longestStreakDays}d",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        StudyGoalRing(
                            loggedMinutes = state.dayTotalMinutes,
                            goalMinutes = state.dailyGoalMinutes,
                            onClick = { showGoalSheet = true },
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.65f))
                    Spacer(modifier = Modifier.height(10.dp))

                    WeeklyActivityStrip(
                        days = state.weeklyStrip,
                        selectedIsoDate = state.selectedDate,
                        goalMinutes = state.dailyGoalMinutes,
                        onSelectDate = { viewModel.selectDate(it) },
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                if (state.activeSubjects.isEmpty()) {
                                    editingSubject = null
                                    showSubjectEditor = true
                                } else {
                                    editingSession = null
                                    prefillSubjectId = null
                                    prefillTopic = null
                                    showLogSessionSheet = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = OnEmerald,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp)
                                .testTag("log_session_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Log Session",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }

                        OutlinedButton(
                            onClick = { showReviewSheet = true },
                            border = BorderStroke(
                                1.dp,
                                if (state.dayReview != null) EmeraldPrimary.copy(alpha = 0.5f) else ObsidianBorderTopSheen,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("daily_review_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                tint = if (state.dayReview != null) EmeraldBright else TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.dayReview != null) "Edit Review" else "Review",
                                color = if (state.dayReview != null) EmeraldBright else TextPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                    }

                    if (!state.isToday) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = { viewModel.jumpToToday() },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Text("Jump back to Today", color = EmeraldBright)
                        }
                    }
                }
            }
        }

        // 1-Tap Quick Log & Repeat Last Topic Strip
        if (state.quickLogPresets.isNotEmpty()) {
            item {
                QuickLogStrip(
                    presets = state.quickLogPresets,
                    onQuickLog = { preset ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.quickLogPreset(preset)
                    },
                )
            }
        }

        // Daily Review summary OR Yesterday's Fix reminder nudge
        if (state.dayReview != null) {
            val review = state.dayReview!!
            item {
                val parsed = remember(review) { ReviewCodec.parse(review) }
                ObsidianCard(
                    borderColor = EmeraldPrimary.copy(alpha = 0.3f),
                    modifier = Modifier
                        .clickable { showReviewSheet = true }
                        .animateContentSize()
                        .testTag("today_review_summary_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "DAILY REVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldBright,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            parsed.followStatus?.let { status ->
                                FollowStatusBadge(status = status)
                            }
                            MoodEmojiBadge(mood = review.mood)
                        }
                    }
                    if (parsed.mistake != "None" || parsed.fix.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ReviewMistakeFixRow(
                            mistake = parsed.mistake,
                            fix = parsed.fix,
                        )
                    }
                    if (parsed.wins.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            parsed.wins.forEach { win ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ObsidianSurfaceVariant,
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                ) {
                                    Text(
                                        text = win,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (parsed.note.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = parsed.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        } else if (!state.previousReviewFix.isNullOrBlank()) {
            val prevFix = state.previousReviewFix!!
            item {
                ObsidianCard(
                    borderColor = ObsidianBorderTopSheen,
                    modifier = Modifier
                        .clickable { showReviewSheet = true }
                        .testTag("yesterday_fix_reminder_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text = "TODAY'S FOCUS FROM YESTERDAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldBright,
                                )
                                Text(
                                    text = prevFix,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            text = "Check in",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldBright,
                        )
                    }
                }
            }
        }

        // Day Sessions section
        item {
            SectionHeader(
                title = "Sessions",
                subtitle = if (state.daySessions.isEmpty()) "Manual logs appear here" else "${state.daySessions.size} entries",
            )
        }

        if (state.daySessions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = "No sessions logged",
                    description = "Record completed study blocks manually with subject, duration, topic, and brief notes.",
                )
            }
        } else {
            items(state.daySessions, key = { "session_${it.id}" }) { session ->
                val subject = subjectMap[session.subjectId]
                ObsidianCard(
                    modifier = Modifier
                        .clickable {
                            editingSession = session
                            prefillSubjectId = null
                            prefillTopic = null
                            showLogSessionSheet = true
                        }
                        .testTag("session_card_${session.id}"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SubjectDot(colorHex = subject?.colorHex ?: 0xFF22C55EL, sizeDp = 9)
                                Text(
                                    text = subject?.name ?: "Unknown",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = session.topic,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            if (session.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = session.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldContainer,
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.28f)),
                        ) {
                            Text(
                                text = DateUtils.formatDuration(session.durationMinutes),
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldBright,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        // Due Today / Overdue Plans preview with quick-log sync button
        if (state.dueTodayPlans.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = "Due Topics",
                    subtitle = "${state.dueTodayPlans.size} pending from your study plan",
                )
            }
            items(state.dueTodayPlans.take(4), key = { "due_${it.id}" }) { plan ->
                val subject = subjectMap[plan.subjectId]
                val isOverdue = plan.targetDate.isNotEmpty() && plan.targetDate < DateUtils.todayIso()
                ObsidianCard(
                    borderColor = if (isOverdue) StatusWarning.copy(alpha = 0.35f) else null,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.togglePlanCompleted(plan, true)
                            },
                            modifier = Modifier.testTag("due_complete_${plan.id}"),
                        ) {
                            Icon(
                                imageVector = if (plan.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = "Mark complete",
                                tint = if (plan.isCompleted) EmeraldBright else TextSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = plan.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SubjectDot(colorHex = subject?.colorHex ?: 0xFF22C55EL, sizeDp = 7)
                                Text(
                                    text = "${subject?.name ?: ""} · ${if (isOverdue) "Overdue ${DateUtils.formatDisplayShort(plan.targetDate)}" else "Today"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOverdue) StatusWarning else TextSecondary,
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                editingSession = null
                                prefillSubjectId = plan.subjectId
                                prefillTopic = plan.title
                                showLogSessionSheet = true
                            },
                            modifier = Modifier.testTag("due_quick_log_${plan.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PostAdd,
                                contentDescription = "Log session for this topic",
                                tint = EmeraldBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // Subjects Manager Section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(
                title = "Subjects",
                subtitle = "${state.activeSubjects.size} active",
                trailing = {
                    TextButton(
                        onClick = {
                            editingSubject = null
                            showSubjectEditor = true
                        },
                        modifier = Modifier.testTag("add_subject_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = EmeraldBright,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", color = EmeraldBright)
                    }
                },
            )
        }

        if (state.subjectProgress.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Book,
                    title = "No active subjects yet",
                    description = "Add your subjects to track target hours, plans, and long-term study sessions.",
                    action = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { viewModel.seedStarterSubjects() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = OnEmerald,
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("seed_subjects_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Physics, Chemistry, Maths & Hindi")
                            }
                            TextButton(
                                onClick = {
                                    editingSubject = null
                                    showSubjectEditor = true
                                },
                            ) {
                                Text("Or create custom subject", color = TextSecondary)
                            }
                        }
                    },
                )
            }
        } else {
            items(state.subjectProgress, key = { "subject_${it.subject.id}" }) { progress ->
                SubjectProgressCard(
                    progress = progress,
                    onClick = {
                        editingSubject = progress.subject
                        showSubjectEditor = true
                    },
                )
            }
        }

        // Archived Subjects collapsible toggle
        if (state.archivedSubjects.isNotEmpty()) {
            item {
                Column(modifier = Modifier.animateContentSize()) {
                    TextButton(
                        onClick = { showArchivedSubjects = !showArchivedSubjects },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Archive,
                            contentDescription = null,
                            tint = TextTertiary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showArchivedSubjects) {
                                "Hide Archived (${state.archivedSubjects.size})"
                            } else {
                                "Show Archived (${state.archivedSubjects.size})"
                            },
                            color = TextTertiary,
                        )
                    }
                    if (showArchivedSubjects) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.archivedSubjects.forEach { subject ->
                                ObsidianCard(borderColor = ObsidianBorder.copy(alpha = 0.6f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            SubjectDot(colorHex = subject.colorHex)
                                            Text(
                                                text = subject.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextSecondary,
                                            )
                                        }
                                        TextButton(onClick = { viewModel.setSubjectArchived(subject.id, false) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Unarchive,
                                                contentDescription = "Restore subject",
                                                tint = EmeraldBright,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Restore", color = EmeraldBright)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showDatePicker) {
        IsoDatePickerDialog(
            initialIsoDate = state.selectedDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = { viewModel.selectDate(it) },
        )
    }

    if (showGoalSheet) {
        DailyGoalSheet(
            currentMinutes = state.dailyGoalMinutes,
            onDismiss = { showGoalSheet = false },
            onSave = { mins ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.setDailyGoalMinutes(mins)
                showGoalSheet = false
            },
        )
    }

    if (showExamSheet) {
        ExamMilestoneSheet(
            currentName = state.examCountdown.examName,
            currentDateIso = state.examCountdown.examDateIso,
            remainingTargetMinutes = state.examCountdown.remainingTargetMinutes,
            onDismiss = { showExamSheet = false },
            onSave = { name, dateIso ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.setExamMilestone(name, dateIso)
                showExamSheet = false
            },
            onClear = {
                viewModel.clearExamMilestone()
                showExamSheet = false
            },
        )
    }

    if (showLogSessionSheet) {
        val availableSubjects = if (editingSession != null) state.allSubjects else state.activeSubjects
        LogSessionSheet(
            subjects = availableSubjects,
            initialDate = state.selectedDate,
            existing = editingSession,
            prefillSubjectId = prefillSubjectId,
            prefillTopic = prefillTopic,
            onDismiss = {
                showLogSessionSheet = false
                editingSession = null
                prefillSubjectId = null
                prefillTopic = null
            },
            onSave = { id, subjectId, date, duration, topic, notes ->
                viewModel.saveSession(id, subjectId, date, duration, topic, notes) {
                    showLogSessionSheet = false
                    editingSession = null
                    prefillSubjectId = null
                    prefillTopic = null
                }
            },
            onDelete = { session ->
                viewModel.deleteSession(session)
                showLogSessionSheet = false
                editingSession = null
            },
        )
    }

    if (showReviewSheet) {
        DailyReviewSheet(
            reviewDate = state.selectedDate,
            existing = state.dayReview,
            previousFix = state.previousReviewFix,
            customMistakeChips = state.customMistakeChips,
            customFixChips = state.customFixChips,
            onAddCustomMistake = { viewModel.addCustomMistakeChip(it) },
            onRemoveCustomMistake = { viewModel.removeCustomMistakeChip(it) },
            onAddCustomFix = { viewModel.addCustomFixChip(it) },
            onRemoveCustomFix = { viewModel.removeCustomFixChip(it) },
            onDismiss = { showReviewSheet = false },
            onSave = { mood, keyWin, blockerTag, notes ->
                viewModel.saveDailyReview(state.selectedDate, mood, keyWin, blockerTag, notes) {
                    showReviewSheet = false
                }
            },
            onDelete = state.dayReview?.let { rev ->
                {
                    viewModel.deleteDailyReview(rev)
                    showReviewSheet = false
                }
            },
        )
    }

    if (showSubjectEditor) {
        SubjectEditorSheet(
            existing = editingSubject,
            onDismiss = {
                showSubjectEditor = false
                editingSubject = null
            },
            onSave = { id, name, colorHex, targetHours ->
                viewModel.saveSubject(id, name, colorHex, targetHours) {
                    showSubjectEditor = false
                    editingSubject = null
                }
            },
            onToggleArchive = { subject ->
                viewModel.setSubjectArchived(subject.id, !subject.isArchived)
                showSubjectEditor = false
                editingSubject = null
            },
            onDeleteIfEmpty = { subject ->
                viewModel.deleteSubjectIfEmpty(subject.id)
                showSubjectEditor = false
                editingSubject = null
            },
        )
    }
}

@Composable
private fun SubjectProgressCard(
    progress: SubjectProgress,
    onClick: () -> Unit,
) {
    val accentColor = Color(progress.subject.colorHex)
    val animatedProgress by animateFloatAsState(
        targetValue = progress.progressFraction,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "subject_progress_${progress.subject.id}",
    )

    ObsidianCard(
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("subject_card_${progress.subject.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                SubjectDot(colorHex = progress.subject.colorHex, sizeDp = 11)
                Column {
                    Text(
                        text = progress.subject.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${progress.sessionCount} session${if (progress.sessionCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                    )
                }
            }
            Text(
                text = "${DateUtils.formatHoursDecimal(progress.loggedMinutes)} / ${progress.subject.targetHours}h",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(ObsidianSurfaceVariant),
        ) {
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = accentColor,
                trackColor = Color.Transparent,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
            )
        }
    }
}
