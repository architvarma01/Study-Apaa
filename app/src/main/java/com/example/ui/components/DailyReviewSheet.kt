package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.DailyReviewEntity
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils

private val BLOCKER_TAGS = listOf("None", "Distraction", "Fatigue", "Hard Topic", "Schedule", "Low Focus")
private val MOOD_LABELS = mapOf(
    1 to "Drained",
    2 to "Rough",
    3 to "Okay",
    4 to "Solid",
    5 to "Locked In",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyReviewSheet(
    reviewDate: String,
    existing: DailyReviewEntity?,
    onDismiss: () -> Unit,
    onSave: (mood: Int, keyWin: String, blockerTag: String, notes: String) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mood by remember(existing) { mutableIntStateOf(existing?.mood ?: 4) }
    var keyWin by remember(existing) { mutableStateOf(existing?.keyWin.orEmpty()) }
    var blockerTag by remember(existing) { mutableStateOf(existing?.blockerTag?.ifEmpty { "None" } ?: "None") }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(
                    text = "Daily Review",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
                Text(
                    text = DateUtils.formatDisplayFull(reviewDate),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Mood & Energy",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                    )
                    Text(
                        text = "${mood}/5 · ${MOOD_LABELS[mood].orEmpty()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldBright,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    (1..5).forEach { value ->
                        val selected = value == mood
                        Surface(
                            onClick = { mood = value },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) EmeraldContainer else ObsidianSurfaceVariant,
                            border = BorderStroke(1.dp, if (selected) EmeraldPrimary else ObsidianBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mood_button_$value"),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = value.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) EmeraldBright else TextSecondary,
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = keyWin,
                onValueChange = { keyWin = it },
                label = { Text("Key Win") },
                placeholder = { Text("What clicked or got finished today?") },
                minLines = 2,
                maxLines = 3,
                colors = obsidianTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("review_win_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Main Blocker",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BLOCKER_TAGS.forEach { tag ->
                        val selected = blockerTag == tag
                        FilterChip(
                            selected = selected,
                            onClick = { blockerTag = tag },
                            label = { Text(tag) },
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

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Tomorrow's Note (optional)") },
                placeholder = { Text("One adjustment for tomorrow...") },
                minLines = 2,
                maxLines = 3,
                colors = obsidianTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("review_notes_input"),
            )

            Button(
                onClick = { onSave(mood, keyWin.trim(), blockerTag, notes.trim()) },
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
}
