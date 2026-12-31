package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.DailyReviewEntity
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderTopSheen
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.DateUtils
import com.example.util.FollowStatus
import com.example.util.ReviewCodec

private const val MAX_CUSTOM_CHIP_LENGTH = 28

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyReviewSheet(
    reviewDate: String,
    existing: DailyReviewEntity?,
    previousFix: String? = null,
    customMistakeChips: List<String> = emptyList(),
    customFixChips: List<String> = emptyList(),
    onAddCustomMistake: (String) -> Unit = {},
    onRemoveCustomMistake: (String) -> Unit = {},
    onAddCustomFix: (String) -> Unit = {},
    onRemoveCustomFix: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (mood: Int, keyWin: String, blockerTag: String, notes: String) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    val parsed = remember(existing) { existing?.let { ReviewCodec.parse(it) } }

    var mood by remember(existing) { mutableIntStateOf(existing?.mood ?: 4) }
    var followStatus by remember(existing) { mutableStateOf(parsed?.followStatus) }
    var selectedWins by remember(existing) {
        mutableStateOf(parsed?.wins?.toSet().orEmpty())
    }
    var selectedMistake by remember(existing) {
        mutableStateOf(parsed?.mistake?.ifBlank { "None" } ?: "None")
    }
    var selectedFix by remember(existing) {
        mutableStateOf(parsed?.fix.orEmpty())
    }
    var isFixAutoSuggested by remember(existing) { mutableStateOf(false) }
    var noteText by remember(existing) { mutableStateOf(parsed?.note.orEmpty()) }
    var noteExpanded by remember(existing) { mutableStateOf(!parsed?.note.isNullOrBlank()) }

    var manageMistakes by remember { mutableStateOf(false) }
    var manageFixes by remember { mutableStateOf(false) }
    var addDialogMode by remember { mutableStateOf<AddChipMode?>(null) }

    val allWinChips = remember(selectedWins) {
        (ReviewCodec.QUICK_WIN_CHIPS + selectedWins).distinct()
    }
    val allMistakeChips = remember(customMistakeChips, selectedMistake) {
        buildList {
            addAll(ReviewCodec.DEFAULT_MISTAKE_CHIPS)
            addAll(customMistakeChips)
            if (selectedMistake.isNotBlank() && none { it.equals(selectedMistake, ignoreCase = true) }) {
                add(selectedMistake)
            }
        }.distinctBy { it.lowercase() }
    }
    val allFixChips = remember(customFixChips, selectedFix) {
        buildList {
            addAll(ReviewCodec.DEFAULT_FIX_CHIPS)
            addAll(customFixChips)
            if (selectedFix.isNotBlank() && none { it.equals(selectedFix, ignoreCase = true) }) {
                add(selectedFix)
            }
        }.distinctBy { it.lowercase() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Sheet Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quick Daily Review",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${DateUtils.formatDisplayFull(reviewDate)} · tap chips, save in 10s",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            // 1. Yesterday's Fix Accountability Check-in
            if (!previousFix.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorderTopSheen),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "YESTERDAY'S FIX",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBright,
                            )
                        }
                        Text(
                            text = previousFix,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FollowStatus.entries.forEach { status ->
                                val selected = followStatus == status
                                val (activeBg, activeBorder, activeText) = followStatusColors(status)
                                val bg by animateColorAsState(
                                    targetValue = if (selected) activeBg else ObsidianSurfaceVariant,
                                    animationSpec = tween(160),
                                    label = "follow_bg_${status.code}",
                                )
                                val border by animateColorAsState(
                                    targetValue = if (selected) activeBorder else ObsidianBorder,
                                    animationSpec = tween(160),
                                    label = "follow_border_${status.code}",
                                )
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        followStatus = if (selected) null else status
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    color = bg,
                                    border = BorderStroke(1.dp, border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("follow_toggle_${status.code.lowercase()}"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = activeText,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = status.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) activeText else TextSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Expressive Emoji Mood Scale 1-5
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val activeMood = ReviewCodec.moodFor(mood)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "How did today feel?",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                    )
                    Text(
                        text = "${activeMood.emoji} ${activeMood.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldBright,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ReviewCodec.MOOD_OPTIONS.forEach { option ->
                        val selected = option.value == mood
                        val bg by animateColorAsState(
                            targetValue = if (selected) EmeraldContainer else ObsidianSurfaceVariant,
                            animationSpec = tween(160),
                            label = "mood_bg_${option.value}",
                        )
                        val border by animateColorAsState(
                            targetValue = if (selected) EmeraldPrimary else ObsidianBorder,
                            animationSpec = tween(160),
                            label = "mood_border_${option.value}",
                        )
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                mood = option.value
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = bg,
                            border = BorderStroke(1.dp, border),
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp)
                                .testTag("mood_button_${option.value}"),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 2.dp),
                            ) {
                                Text(
                                    text = option.emoji,
                                    fontSize = 20.sp,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) EmeraldBright else TextTertiary,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // 3. Quick Win Multi-Select Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick wins (pick any)",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    allWinChips.forEach { win ->
                        val selected = selectedWins.any { it.equals(win, ignoreCase = true) }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedWins = if (selected) {
                                    selectedWins.filterNot { it.equals(win, ignoreCase = true) }.toSet()
                                } else {
                                    selectedWins + win
                                }
                            },
                            label = { Text(win, maxLines = 1) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ObsidianSurfaceVariant,
                                labelColor = TextSecondary,
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldBright,
                                selectedLeadingIconColor = EmeraldBright,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ObsidianBorder,
                                selectedBorderColor = EmeraldPrimary,
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
            }

            // 4. Mistake Chips (auto-suggests paired Fix on 1 tap!)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Main mistake",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (customMistakeChips.isNotEmpty()) {
                            TextButton(
                                onClick = { manageMistakes = !manageMistakes },
                                modifier = Modifier.testTag("manage_mistakes_button"),
                            ) {
                                Text(
                                    text = if (manageMistakes) "Done" else "Edit",
                                    color = if (manageMistakes) EmeraldBright else TextSecondary,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                        TextButton(
                            onClick = { addDialogMode = AddChipMode.MISTAKE },
                            modifier = Modifier.testTag("add_custom_mistake_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Add custom mistake chip",
                                tint = EmeraldBright,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Add",
                                color = EmeraldBright,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    allMistakeChips.forEach { mistake ->
                        val isCustom = customMistakeChips.any { it.equals(mistake, ignoreCase = true) }
                        val selected = selectedMistake.equals(mistake, ignoreCase = true)
                        val isNone = mistake.equals("None", ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (manageMistakes && isCustom) {
                                    onRemoveCustomMistake(mistake)
                                    if (selected) selectedMistake = "None"
                                } else {
                                    selectedMistake = mistake
                                    val suggested = ReviewCodec.suggestedFixFor(mistake)
                                    if (!suggested.isNullOrBlank()) {
                                        selectedFix = suggested
                                        isFixAutoSuggested = true
                                    }
                                }
                            },
                            label = {
                                Text(
                                    text = if (isNone) "No Mistake" else mistake,
                                    maxLines = 1,
                                )
                            },
                            trailingIcon = if (manageMistakes && isCustom) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove $mistake",
                                        tint = StatusError,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ObsidianSurfaceVariant,
                                labelColor = TextSecondary,
                                selectedContainerColor = if (isNone) EmeraldContainer else StatusWarningContainer,
                                selectedLabelColor = if (isNone) EmeraldBright else StatusWarning,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ObsidianBorder,
                                selectedBorderColor = if (isNone) EmeraldPrimary else StatusWarning,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mistake_chip_${mistake.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"),
                        )
                    }
                }
            }

            // 5. Tomorrow's Fix Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Tomorrow's fix",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                        )
                        AnimatedVisibility(visible = isFixAutoSuggested && selectedFix.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = EmeraldContainer,
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = EmeraldBright,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = "Suggested",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldBright,
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (customFixChips.isNotEmpty()) {
                            TextButton(
                                onClick = { manageFixes = !manageFixes },
                                modifier = Modifier.testTag("manage_fixes_button"),
                            ) {
                                Text(
                                    text = if (manageFixes) "Done" else "Edit",
                                    color = if (manageFixes) EmeraldBright else TextSecondary,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                        TextButton(
                            onClick = { addDialogMode = AddChipMode.FIX },
                            modifier = Modifier.testTag("add_custom_fix_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Add custom fix chip",
                                tint = EmeraldBright,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Add",
                                color = EmeraldBright,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    allFixChips.forEach { fix ->
                        val isCustom = customFixChips.any { it.equals(fix, ignoreCase = true) }
                        val selected = selectedFix.equals(fix, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (manageFixes && isCustom) {
                                    onRemoveCustomFix(fix)
                                    if (selected) selectedFix = ""
                                } else {
                                    selectedFix = if (selected) "" else fix
                                    isFixAutoSuggested = false
                                }
                            },
                            label = { Text(fix, maxLines = 1) },
                            trailingIcon = if (manageFixes && isCustom) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove $fix",
                                        tint = StatusError,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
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
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("fix_chip_${fix.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"),
                        )
                    }
                }
            }

            // Compact live Mistake -> Fix preview strip
            if (selectedMistake != "None" || selectedFix.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ReviewMistakeFixRow(
                        mistake = selectedMistake,
                        fix = selectedFix,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            // 6. Optional expandable 1-line note
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!noteExpanded) {
                    Surface(
                        onClick = { noteExpanded = true },
                        shape = MaterialTheme.shapes.medium,
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("expand_review_note_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Add 1-line note (optional)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = noteExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Short note (optional)") },
                        placeholder = { Text("Any quick context for future you...") },
                        minLines = 1,
                        maxLines = 3,
                        colors = obsidianTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_notes_input"),
                    )
                }
            }

            // Save button
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val encodedWins = ReviewCodec.encodeWins(selectedWins.toList())
                    val encodedNotes = ReviewCodec.encodeNotes(
                        fix = selectedFix,
                        followStatus = followStatus,
                        note = noteText,
                    )
                    onSave(mood, encodedWins, selectedMistake, encodedNotes)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = OnEmerald,
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_review_button"),
            ) {
                Text("Save Review", style = MaterialTheme.typography.labelLarge)
            }

            if (existing != null && onDelete != null) {
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.4f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_review_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = StatusError,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Review", color = StatusError)
                }
            }
        }
    }

    addDialogMode?.let { mode ->
        AddCustomChipDialog(
            title = if (mode == AddChipMode.MISTAKE) "New Mistake Chip" else "New Fix Chip",
            placeholder = if (mode == AddChipMode.MISTAKE) "e.g. Multitasking" else "e.g. Close all extra tabs",
            onDismiss = { addDialogMode = null },
            onAdd = { value ->
                if (mode == AddChipMode.MISTAKE) {
                    onAddCustomMistake(value)
                    selectedMistake = value
                } else {
                    onAddCustomFix(value)
                    selectedFix = value
                    isFixAutoSuggested = false
                }
                addDialogMode = null
            },
        )
    }
}

private enum class AddChipMode { MISTAKE, FIX }

@Composable
private fun AddCustomChipDialog(
    title: String,
    placeholder: String,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val clean = input.trim()
    val valid = clean.isNotEmpty() && clean.length <= MAX_CUSTOM_CHIP_LENGTH

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { if (it.length <= MAX_CUSTOM_CHIP_LENGTH) input = it },
                label = { Text("Short label") },
                placeholder = { Text(placeholder) },
                singleLine = true,
                supportingText = { Text("${input.length}/$MAX_CUSTOM_CHIP_LENGTH", color = TextTertiary) },
                colors = obsidianTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_chip_input"),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (valid) onAdd(clean) },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = OnEmerald,
                ),
                modifier = Modifier.testTag("custom_chip_confirm"),
            ) {
                Text("Add")
            }
        },
    )
}

@Composable
fun ReviewMistakeFixRow(
    mistake: String,
    fix: String,
    modifier: Modifier = Modifier,
) {
    val hasMistake = mistake.isNotBlank() && !mistake.equals("None", ignoreCase = true)
    val hasFix = fix.isNotBlank()
    if (!hasMistake && !hasFix) return

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (hasMistake) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = StatusWarningContainer,
                border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = "Mistake",
                        tint = StatusWarning,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = ReviewCodec.displayMistakeLabel(mistake),
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusWarning,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (hasMistake && hasFix) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = "leads to fix",
                tint = TextTertiary,
                modifier = Modifier.size(14.dp),
            )
        }
        if (hasFix) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = EmeraldContainer,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Text(
                    text = fix,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
fun FollowStatusBadge(
    status: FollowStatus,
    modifier: Modifier = Modifier,
) {
    val (bg, border, text) = followStatusColors(status)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
        border = BorderStroke(1.dp, border.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun MoodEmojiBadge(
    mood: Int,
    modifier: Modifier = Modifier,
) {
    val option = ReviewCodec.moodFor(mood)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = modifier,
    ) {
        Text(
            text = "${option.emoji} ${option.value}/5",
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

private fun followStatusColors(status: FollowStatus): Triple<Color, Color, Color> = when (status) {
    FollowStatus.FOLLOWED -> Triple(EmeraldContainer, EmeraldPrimary, EmeraldBright)
    FollowStatus.PARTIAL -> Triple(StatusWarningContainer, StatusWarning, StatusWarning)
    FollowStatus.MISSED -> Triple(StatusErrorContainer, StatusError, StatusError)
}
