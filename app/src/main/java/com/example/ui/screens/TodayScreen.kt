package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.ui.components.DailyReviewSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IsoDatePickerDialog
import com.example.ui.components.LogSessionSheet
import com.example.ui.components.ObsidianCard
import com.example.ui.components.OfflineStatusPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubjectDot
import com.example.ui.components.SubjectEditorSheet
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.NumericDisplayStyle
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderStrong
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

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showDatePicker by remember { mutableStateOf(false) }
    var showLogSessionSheet by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<StudySessionEntity?>(null) }
    var showReviewSheet by remember { mutableStateOf(false) }
    var showSubjectEditor by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var showArchivedSubjects by remember { mutableStateOf(false) }

    LaunchedEffect(state.message, state.error) {
        val msg = state.message ?: state.error
        if (msg != null) {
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
                border = BorderStroke(1.dp, ObsidianBorder),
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

        // Hero focus card with subtle emerald radial atmospheric glow
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = ObsidianSurfaceElevated,
                border = BorderStroke(1.dp, ObsidianBorderStrong),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        EmeraldPrimary.copy(alpha = 0.14f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width * 0.85f, size.height * 0.1f),
                                    radius = size.width * 0.7f,
                                ),
                                radius = size.width * 0.7f,
                                center = Offset(size.width * 0.85f, size.height * 0.1f),
                            )
                        }
                        .padding(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column {
                            Text(
                                text = if (state.isToday) "LOGGED TODAY" else "LOGGED ON ${state.selectedDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = DateUtils.formatDuration(state.dayTotalMinutes),
                                style = NumericDisplayStyle,
                                color = TextPrimary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${state.daySessions.size} session${if (state.daySessions.size == 1) "" else "s"} logged",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }

                        if (state.streakDays > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = EmeraldContainer,
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalFireDepartment,
                                        contentDescription = "Study streak",
                                        tint = EmeraldBright,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "${state.streakDays}d",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldBright,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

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
                                if (state.dayReview != null) EmeraldPrimary.copy(alpha = 0.5f) else ObsidianBorderStrong,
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

        // Daily Review summary if present
        if (state.dayReview != null) {
            val review = state.dayReview!!
            item {
                ObsidianCard(
                    borderColor = EmeraldPrimary.copy(alpha = 0.3f),
                    modifier = Modifier.clickable { showReviewSheet = true },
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ObsidianSurfaceVariant,
                            ) {
                                Text(
                                    text = "MOOD ${review.mood}/5",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            if (review.blockerTag != "None") {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = StatusWarning.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = review.blockerTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusWarning,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (review.keyWin.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = review.keyWin,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary,
                        )
                    }
                    if (review.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = review.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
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
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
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

        // Due Today / Overdue Plans preview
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
                    borderColor = if (isOverdue) StatusWarning.copy(alpha = 0.35f) else ObsidianBorder,
                    modifier = Modifier.clickable { viewModel.togglePlanCompleted(plan.id, true) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = if (plan.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = "Mark complete",
                            tint = if (plan.isCompleted) EmeraldBright else TextSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = plan.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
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
            }
            if (showArchivedSubjects) {
                items(state.archivedSubjects, key = { "archived_${it.id}" }) { subject ->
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

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showDatePicker) {
        IsoDatePickerDialog(
            initialIsoDate = state.selectedDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = { viewModel.selectDate(it) },
        )
    }

    if (showLogSessionSheet) {
        val availableSubjects = if (editingSession != null) {
            state.allSubjects
        } else {
            state.activeSubjects
        }
        LogSessionSheet(
            subjects = availableSubjects,
            initialDate = state.selectedDate,
            existing = editingSession,
            onDismiss = {
                showLogSessionSheet = false
                editingSession = null
            },
            onSave = { id, subjectId, date, duration, topic, notes ->
                viewModel.saveSession(id, subjectId, date, duration, topic, notes) {
                    showLogSessionSheet = false
                    editingSession = null
                }
            },
            onDelete = { session ->
                viewModel.deleteSession(session.id)
                showLogSessionSheet = false
                editingSession = null
            },
        )
    }

    if (showReviewSheet) {
        DailyReviewSheet(
            reviewDate = state.selectedDate,
            existing = state.dayReview,
            onDismiss = { showReviewSheet = false },
            onSave = { mood, keyWin, blockerTag, notes ->
                viewModel.saveDailyReview(state.selectedDate, mood, keyWin, blockerTag, notes) {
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
                progress = { progress.progressFraction },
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
