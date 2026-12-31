package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.StudyPlanEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ObsidianCard
import com.example.ui.components.PlanEditorSheet
import com.example.ui.components.SubjectDot
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.PlanFilter
import com.example.ui.viewmodel.PlansViewModel
import com.example.util.DateUtils

@Composable
fun PlansScreen(
    viewModel: PlansViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var showEditor by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<StudyPlanEntity?>(null) }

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

    val subjectMap = remember(state.subjects) { state.subjects.associateBy { it.id } }
    val animatedCompletion by animateFloatAsState(
        targetValue = state.completionFraction,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "plans_completion_bar",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("plans_screen_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "Study Plans",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Syllabus & topic checklist linked to subjects",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                    )
                }
            }

            // Progress summary card with spring progress bar
            item {
                ObsidianCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "SYLLABUS PROGRESS",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            AnimatedContent(
                                targetState = "${state.completedCount} / ${state.totalCount} topics",
                                transitionSpec = {
                                    (fadeIn() + slideInVertically { it / 4 }) togetherWith
                                        (fadeOut() + slideOutVertically { -it / 4 })
                                },
                                label = "plans_count_anim",
                            ) { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                )
                            }
                        }
                        Text(
                            text = "${(animatedCompletion * 100).toInt()}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = EmeraldBright,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(ObsidianSurfaceVariant),
                    ) {
                        LinearProgressIndicator(
                            progress = { animatedCompletion },
                            color = EmeraldPrimary,
                            trackColor = Color.Transparent,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp),
                        )
                    }
                }
            }

            // Status segmented row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlanFilter.entries.forEach { filter ->
                        val selected = state.selectedFilter == filter
                        Surface(
                            onClick = { viewModel.selectFilter(filter) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) EmeraldContainer else ObsidianSurface,
                            border = BorderStroke(1.dp, if (selected) EmeraldPrimary else ObsidianBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("plan_filter_${filter.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) EmeraldBright else TextSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // Subject filter chips
            if (state.subjects.isNotEmpty()) {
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
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ObsidianSurfaceVariant,
                                labelColor = TextSecondary,
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldBright,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = state.selectedSubjectId == null,
                                borderColor = ObsidianBorder,
                                selectedBorderColor = EmeraldPrimary,
                            ),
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
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ObsidianSurfaceVariant,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = EmeraldBright,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = ObsidianBorder,
                                    selectedBorderColor = EmeraldPrimary,
                                ),
                            )
                        }
                    }
                }
            }

            if (state.plans.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.PlaylistAddCheck,
                        title = when {
                            state.activeSubjects.isEmpty() -> "Create a subject first"
                            state.selectedFilter == PlanFilter.COMPLETED -> "No completed topics yet"
                            else -> "Checklist is empty"
                        },
                        description = when {
                            state.activeSubjects.isEmpty() -> "Add subjects on the Today tab to link syllabus chapters and target dates."
                            else -> "Tap the + button to add syllabus chapters and keep target dates in view."
                        },
                    )
                }
            } else {
                val today = DateUtils.todayIso()
                items(state.plans, key = { it.id }) { plan ->
                    val subject = subjectMap[plan.subjectId]
                    val isOverdue = !plan.isCompleted && plan.targetDate.isNotEmpty() && plan.targetDate < today
                    ObsidianCard(
                        borderColor = if (isOverdue) StatusWarning.copy(alpha = 0.35f) else null,
                        modifier = Modifier
                            .clickable {
                                editingPlan = plan
                                showEditor = true
                            }
                            .testTag("plan_card_${plan.id}"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleCompleted(plan)
                                },
                                modifier = Modifier.testTag("plan_toggle_${plan.id}"),
                            ) {
                                Icon(
                                    imageVector = if (plan.isCompleted) {
                                        Icons.Outlined.CheckCircle
                                    } else {
                                        Icons.Outlined.RadioButtonUnchecked
                                    },
                                    contentDescription = if (plan.isCompleted) "Mark incomplete" else "Mark complete",
                                    tint = if (plan.isCompleted) EmeraldBright else TextSecondary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = plan.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (plan.isCompleted) TextTertiary else TextPrimary,
                                    textDecoration = if (plan.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        SubjectDot(colorHex = subject?.colorHex ?: 0xFF22C55EL, sizeDp = 7)
                                        Text(
                                            text = subject?.name ?: "Unknown",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                    if (plan.targetDate.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isOverdue) StatusWarning.copy(alpha = 0.14f) else ObsidianSurfaceVariant,
                                        ) {
                                            Text(
                                                text = if (isOverdue) {
                                                    "Overdue · ${DateUtils.formatDisplayShort(plan.targetDate)}"
                                                } else {
                                                    DateUtils.formatDisplayShort(plan.targetDate)
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isOverdue) StatusWarning else TextSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                if (plan.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = plan.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextTertiary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.activeSubjects.isNotEmpty()) {
            FloatingActionButton(
                onClick = {
                    editingPlan = null
                    showEditor = true
                },
                containerColor = EmeraldPrimary,
                contentColor = OnEmerald,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("add_plan_fab"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add syllabus topic",
                )
            }
        }
    }

    if (showEditor) {
        val availableSubjects = if (editingPlan != null) state.subjects else state.activeSubjects
        PlanEditorSheet(
            subjects = availableSubjects,
            existing = editingPlan,
            defaultSubjectId = state.selectedSubjectId,
            onDismiss = {
                showEditor = false
                editingPlan = null
            },
            onSave = { id, subjectId, title, targetDate, notes ->
                viewModel.savePlan(
                    id = id,
                    subjectId = subjectId,
                    title = title,
                    targetDate = targetDate,
                    notes = notes,
                    isCompleted = editingPlan?.isCompleted ?: false,
                    completedAtMillis = editingPlan?.completedAtMillis,
                ) {
                    showEditor = false
                    editingPlan = null
                }
            },
            onDelete = { plan ->
                viewModel.deletePlan(plan)
                showEditor = false
                editingPlan = null
            },
        )
    }
}
