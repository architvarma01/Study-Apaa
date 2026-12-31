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
import androidx.compose.material.icons.outlined.CalendarToday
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.StudyPlanEntity
import com.example.data.local.entity.SubjectEntity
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanEditorSheet(
    subjects: List<SubjectEntity>,
    existing: StudyPlanEntity?,
    defaultSubjectId: Long? = null,
    onDismiss: () -> Unit,
    onSave: (id: Long, subjectId: Long, title: String, targetDate: String, notes: String) -> Unit,
    onDelete: ((StudyPlanEntity) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSubjectId by remember(existing, subjects, defaultSubjectId) {
        mutableLongStateOf(
            existing?.subjectId ?: defaultSubjectId ?: subjects.firstOrNull()?.id ?: 0L,
        )
    }
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var targetDate by remember(existing) { mutableStateOf(existing?.targetDate.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (existing == null) "Add Syllabus Topic" else "Edit Topic",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Subject",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    subjects.forEach { subject ->
                        val selected = subject.id == selectedSubjectId
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedSubjectId = subject.id
                                validationError = null
                            },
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

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text("Topic / Chapter") },
                placeholder = { Text("e.g., Rotational Motion Ch. 7") },
                singleLine = true,
                colors = obsidianTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_title_input"),
            )

            OutlinedButton(
                onClick = { showDatePicker = true },
                border = BorderStroke(1.dp, ObsidianBorder),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("plan_date_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = EmeraldBright,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (targetDate.isEmpty()) "Set Target Date (optional)" else "Target: ${DateUtils.formatDisplayFull(targetDate)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes / Subtopics (optional)") },
                placeholder = { Text("PYQs, exercise numbers, revision goal...") },
                minLines = 2,
                maxLines = 4,
                colors = obsidianTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_notes_input"),
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusError,
                )
            }

            Button(
                onClick = {
                    when {
                        selectedSubjectId == 0L -> validationError = "Create a subject first."
                        title.trim().isEmpty() -> validationError = "Enter a topic or chapter name."
                        else -> onSave(existing?.id ?: 0L, selectedSubjectId, title.trim(), targetDate, notes.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = OnEmerald,
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_plan_button"),
            ) {
                Text(
                    text = if (existing == null) "Add Topic" else "Save Changes",
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            if (existing != null && onDelete != null) {
                OutlinedButton(
                    onClick = { onDelete(existing) },
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.4f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_plan_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = StatusError,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Topic", color = StatusError)
                }
            }
        }
    }

    if (showDatePicker) {
        IsoDatePickerDialog(
            initialIsoDate = targetDate,
            allowClear = targetDate.isNotEmpty(),
            onClear = { targetDate = "" },
            onDismiss = { showDatePicker = false },
            onDateSelected = { targetDate = it },
        )
    }
}
