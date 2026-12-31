package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.DailyReviewEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.ui.components.DailyReviewSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FollowStatusBadge
import com.example.ui.components.LogSessionSheet
import com.example.ui.components.MilestoneBadgesCard
import com.example.ui.components.MonthlyHeatmapCard
import com.example.ui.components.MoodEmojiBadge
import com.example.ui.components.ObsidianCard
import com.example.ui.components.ReviewMistakeFixRow
import com.example.ui.components.StatBadge
import com.example.ui.components.SubjectDistributionBar
import com.example.ui.components.SubjectDot
import com.example.ui.components.WeeklyInsightCard
import com.example.ui.components.obsidianTextFieldColors
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.HistoryTab
import com.example.ui.viewmodel.HistoryViewModel
import com.example.ui.viewmodel.SmartFilter
import com.example.util.DateUtils
import com.example.util.ReviewCodec
import java.util.Locale

private val MONTH_NUMBERS = (1..12).map { String.format(Locale.US, "%02d", it) }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    snackbarHostState: SnackbarHostState,
    onJumpToDate: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editingSession by remember { mutableStateOf<StudySessionEntity?>(null) }
    var editingReview by remember { mutableStateOf<DailyReviewEntity?>(null) }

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

    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null && state.undoEvent == null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val subjectMap = remember(state.subjects) { state.subjects.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("history_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Archive",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Heatmaps, smart filters & long-term recall",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                    )
                }
                if (state.activeFilterCount > 0) {
                    TextButton(
                        onClick = { viewModel.clearFilters() },
                        modifier = Modifier.testTag("history_reset_filters"),
                    ) {
                        Text("Reset (${state.activeFilterCount})", color = EmeraldBright)
                    }
                }
            }
        }

        // Monthly Contribution Heatmap
        item {
            MonthlyHeatmapCard(
                yearMonth = state.heatmapYearMonth,
                dayStatsMap = state.dayStatsMap,
                goalMinutes = state.dailyGoalMinutes,
                selectedIsoDate = state.selectedHeatmapDate,
                onPreviousMonth = { viewModel.shiftHeatmapMonth(-1) },
                onNextMonth = { viewModel.shiftHeatmapMonth(1) },
                onSelectDay = { viewModel.toggleHeatmapDate(it) },
            )
        }

        // Weekly Insights & 30-day Blocker Trends
        item {
            WeeklyInsightCard(insight = state.weeklyInsight)
        }

        // Quiet Milestone Badges shelf
        item {
            MilestoneBadgesCard(badges = state.milestoneBadges)
        }

        // Animated selected day inspector strip
        item {
            val selectedIso = state.selectedHeatmapDate
            AnimatedVisibility(
                visible = selectedIso != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                if (selectedIso != null) {
                    val stat = state.dayStatsMap[selectedIso]
                    ObsidianCard(borderColor = EmeraldPrimary.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = DateUtils.formatDisplayFull(selectedIso),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                                val summary = buildString {
                                    append(DateUtils.formatDuration(stat?.minutes ?: 0))
                                    append(" · ")
                                    val count = stat?.sessionCount ?: 0
                                    append("$count session${if (count == 1) "" else "s"}")
                                    stat?.mood?.let { append(" · Mood $it/5") }
                                }
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldBright,
                                )
                            }
                            Row {
                                TextButton(onClick = { viewModel.clearHeatmapDate() }) {
                                    Text("Clear", color = TextSecondary)
                                }
                                TextButton(
                                    onClick = { onJumpToDate(selectedIso) },
                                    modifier = Modifier.testTag("heatmap_view_day_button"),
                                ) {
                                    Text("View Day", color = EmeraldBright)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Segmented toggle Sessions / Reviews
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HistoryTab.entries.forEach { tab ->
                    val selected = state.activeTab == tab
                    Surface(
                        onClick = { viewModel.selectTab(tab) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) EmeraldContainer else ObsidianSurface,
                        border = BorderStroke(1.dp, if (selected) EmeraldPrimary else ObsidianBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("history_tab_${tab.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) EmeraldBright else TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.updateSearch(it) },
                placeholder = {
                    Text(
                        if (state.activeTab == HistoryTab.SESSIONS) {
                            "Search topics, notes, subjects..."
                        } else {
                            "Search wins, mistakes, fixes, dates..."
                        },
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search archive",
                        tint = TextSecondary,
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearch("") }) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = "Clear search",
                                tint = TextSecondary,
                            )
                        }
                    }
                },
                singleLine = true,
                colors = obsidianTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input"),
            )
        }

        // Smart Filter Chips row (combinable!)
        item {
            val applicableSmartFilters = SmartFilter.entries.filter {
                if (state.activeTab == HistoryTab.SESSIONS) it.forSessions else it.forReviews
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                applicableSmartFilters.forEach { sf ->
                    val selected = sf in state.activeSmartFilters
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.toggleSmartFilter(sf) },
                        label = { Text(sf.label) },
                        colors = historyChipColors(),
                        border = historyChipBorder(selected),
                        modifier = Modifier.testTag("smart_filter_${sf.name.lowercase()}"),
                    )
                }
            }
        }

        // Year filter row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.selectedYear == null,
                    onClick = { viewModel.selectYear(null) },
                    label = { Text("All Years") },
                    colors = historyChipColors(),
                    border = historyChipBorder(state.selectedYear == null),
                )
                state.availableYears.forEach { year ->
                    val selected = state.selectedYear == year
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectYear(year) },
                        label = { Text(year) },
                        colors = historyChipColors(),
                        border = historyChipBorder(selected),
                    )
                }
            }
        }

        // Month filter row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = state.selectedMonth == null,
                    onClick = { viewModel.selectMonth(null) },
                    label = { Text("All Months") },
                    colors = historyChipColors(),
                    border = historyChipBorder(state.selectedMonth == null),
                )
                MONTH_NUMBERS.forEach { month ->
                    val selected = state.selectedMonth == month
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectMonth(month) },
                        label = { Text(DateUtils.monthShortName(month)) },
                        colors = historyChipColors(),
                        border = historyChipBorder(selected),
                    )
                }
            }
        }

        // Subject filter row (sessions tab only)
        if (state.activeTab == HistoryTab.SESSIONS && state.subjects.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = state.selectedSubjectId == null,
                        onClick = { viewModel.selectSubject(null) },
                        label = { Text("All Subjects") },
                        colors = historyChipColors(),
                        border = historyChipBorder(state.selectedSubjectId == null),
                    )
                    state.subjects.forEach { subject ->
                        val selected = state.selectedSubjectId == subject.id
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectSubject(subject.id) },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    SubjectDot(colorHex = subject.colorHex, sizeDp = 8)
                                    Text(subject.name)
                                }
                            },
                            colors = historyChipColors(),
                            border = historyChipBorder(selected),
                        )
                    }
                }
            }
        }

        // Summary stats row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.activeTab == HistoryTab.SESSIONS) {
                    StatBadge(
                        label = "TOTAL TIME",
                        value = DateUtils.formatDuration(state.totalFilteredMinutes),
                        modifier = Modifier.weight(1f),
                    )
                    StatBadge(
                        label = "SESSIONS",
                        value = state.filteredSessions.size.toString(),
                        accent = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    StatBadge(
                        label = "ACTIVE DAYS",
                        value = state.totalActiveDays.toString(),
                        accent = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    StatBadge(
                        label = "REVIEWS",
                        value = state.filteredReviews.size.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    StatBadge(
                        label = "AVG MOOD",
                        value = state.averageMood?.let {
                            val opt = ReviewCodec.moodFor(kotlin.math.round(it).toInt().coerceIn(1, 5))
                            "${opt.emoji} ${String.format(Locale.US, "%.1f", it)}"
                        } ?: "—",
                        accent = EmeraldBright,
                        modifier = Modifier.weight(1f),
                    )
                    StatBadge(
                        label = "FOLLOW RATE",
                        value = state.followRatePercent?.let { "$it%" } ?: "—",
                        accent = EmeraldBright,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Top Repeat Mistake accountability strip (reviews tab only)
        if (state.activeTab == HistoryTab.REVIEWS && state.topRepeatMistake != null && state.topRepeatMistakeCount > 0) {
            item {
                ObsidianCard(
                    borderColor = StatusWarning.copy(alpha = 0.35f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusWarningContainer,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Flag,
                                    contentDescription = "Top repeat mistake",
                                    tint = StatusWarning,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(16.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "TOP REPEAT MISTAKE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusWarning,
                                )
                                Text(
                                    text = state.topRepeatMistake!!,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = StatusWarningContainer,
                            border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = "${state.topRepeatMistakeCount}× logged",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusWarning,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Subject Time Distribution Bar (sessions tab only)
        if (state.activeTab == HistoryTab.SESSIONS && state.subjectDistribution.isNotEmpty()) {
            item {
                SubjectDistributionBar(items = state.subjectDistribution)
            }
        }

        // Archive list content
        if (state.activeTab == HistoryTab.SESSIONS) {
            if (state.filteredSessions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = "No matching sessions",
                        description = if (state.activeFilterCount > 0) {
                            "Try clearing filters or broadening your search term."
                        } else {
                            "Your complete offline study history will build up here over time."
                        },
                    )
                }
            } else {
                val grouped = state.filteredSessions.groupBy { it.sessionDate.substring(0, 7) }
                grouped.forEach { (yearMonth, sessionsInMonth) ->
                    item(key = "hdr_$yearMonth") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = DateUtils.formatMonthYear(yearMonth),
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldBright,
                            )
                            Text(
                                text = DateUtils.formatDuration(sessionsInMonth.sumOf { it.durationMinutes }),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                    items(sessionsInMonth, key = { "hist_s_${it.id}" }) { session ->
                        val subject = subjectMap[session.subjectId]
                        ObsidianCard(
                            modifier = Modifier.clickable { editingSession = session },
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
                                        SubjectDot(colorHex = subject?.colorHex ?: 0xFF22C55EL, sizeDp = 8)
                                        Text(
                                            text = "${subject?.name ?: "Unknown"} · ${DateUtils.formatDisplayDayMonth(session.sessionDate)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = session.topic,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                    if (session.notes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = session.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextTertiary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = DateUtils.formatDuration(session.durationMinutes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldBright,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (state.filteredReviews.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = "No matching reviews",
                        description = "Quick end-of-day mood, win, and blocker entries appear here.",
                    )
                }
            } else {
                items(state.filteredReviews, key = { "hist_r_${it.reviewDate}" }) { review ->
                    val parsed = remember(review) { ReviewCodec.parse(review) }
                    ObsidianCard(
                        modifier = Modifier
                            .clickable { editingReview = review }
                            .testTag("history_review_card_${review.reviewDate}"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = DateUtils.formatDisplayFull(review.reviewDate),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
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
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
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
                                color = TextTertiary,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    editingSession?.let { session ->
        LogSessionSheet(
            subjects = state.subjects,
            initialDate = session.sessionDate,
            existing = session,
            onDismiss = { editingSession = null },
            onSave = { id, subjectId, date, duration, topic, notes ->
                viewModel.updateSession(id, subjectId, date, duration, topic, notes) {
                    editingSession = null
                }
            },
            onDelete = {
                viewModel.deleteSession(it)
                editingSession = null
            },
        )
    }

    editingReview?.let { review ->
        DailyReviewSheet(
            reviewDate = review.reviewDate,
            existing = review,
            previousFix = viewModel.previousFixBefore(review.reviewDate, state.allReviews),
            customMistakeChips = state.customMistakeChips,
            customFixChips = state.customFixChips,
            onAddCustomMistake = { viewModel.addCustomMistakeChip(it) },
            onRemoveCustomMistake = { viewModel.removeCustomMistakeChip(it) },
            onAddCustomFix = { viewModel.addCustomFixChip(it) },
            onRemoveCustomFix = { viewModel.removeCustomFixChip(it) },
            onDismiss = { editingReview = null },
            onSave = { mood, keyWin, blockerTag, notes ->
                viewModel.saveReview(review.reviewDate, mood, keyWin, blockerTag, notes) {
                    editingReview = null
                }
            },
            onDelete = {
                viewModel.deleteReview(review)
                editingReview = null
            },
        )
    }
}

@Composable
private fun historyChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = ObsidianSurfaceVariant,
    labelColor = TextSecondary,
    selectedContainerColor = EmeraldContainer,
    selectedLabelColor = EmeraldBright,
)

@Composable
private fun historyChipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = ObsidianBorder,
    selectedBorderColor = EmeraldPrimary,
)
