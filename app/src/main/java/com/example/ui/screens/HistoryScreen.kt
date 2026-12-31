package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.DailyReviewEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.ui.components.DailyReviewSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LogSessionSheet
import com.example.ui.components.ObsidianCard
import com.example.ui.components.StatBadge
import com.example.ui.components.SubjectDot
import com.example.ui.components.obsidianTextFieldColors
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.HistoryTab
import com.example.ui.viewmodel.HistoryViewModel
import com.example.util.DateUtils
import java.util.Locale

private val MONTH_NUMBERS = (1..12).map { String.format(Locale.US, "%02d", it) }

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editingSession by remember { mutableStateOf<StudySessionEntity?>(null) }
    var editingReview by remember { mutableStateOf<DailyReviewEntity?>(null) }

    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val subjectMap = remember(state.subjects) { state.subjects.associateBy { it.id } }
    val hasActiveFilters = state.searchQuery.isNotBlank() ||
        state.selectedYear != null ||
        state.selectedMonth != null ||
        state.selectedSubjectId != null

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
                        text = "Search & filter long-term history",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                    )
                }
                if (hasActiveFilters) {
                    TextButton(onClick = { viewModel.clearFilters() }) {
                        Text("Reset", color = EmeraldBright)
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
                            "Search wins, blockers, dates..."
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
                        value = state.averageMood?.let { String.format(Locale.US, "%.1f/5", it) } ?: "—",
                        accent = EmeraldBright,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Archive list content
        if (state.activeTab == HistoryTab.SESSIONS) {
            if (state.filteredSessions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = "No matching sessions",
                        description = if (hasActiveFilters) {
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
                    ObsidianCard(
                        modifier = Modifier.clickable { editingReview = review },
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
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = EmeraldContainer,
                                ) {
                                    Text(
                                        text = "MOOD ${review.mood}/5",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldBright,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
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
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                        if (review.keyWin.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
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
                viewModel.deleteSession(it.id)
                editingSession = null
            },
        )
    }

    editingReview?.let { review ->
        DailyReviewSheet(
            reviewDate = review.reviewDate,
            existing = review,
            onDismiss = { editingReview = null },
            onSave = { mood, keyWin, blockerTag, notes ->
                viewModel.saveReview(review.reviewDate, mood, keyWin, blockerTag, notes) {
                    editingReview = null
                }
            },
            onDelete = {
                viewModel.deleteReview(review.reviewDate)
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
