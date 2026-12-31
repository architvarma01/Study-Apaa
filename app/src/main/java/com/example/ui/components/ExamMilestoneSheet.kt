package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamMilestoneSheet(
    currentName: String,
    currentDateIso: String,
    remainingTargetMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, dateIso: String) -> Unit,
    onClear: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(currentName) { mutableStateOf(currentName) }
    var dateIso by remember(currentDateIso) { mutableStateOf(currentDateIso) }
    var showDatePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val previewDays = if (dateIso.isNotEmpty() && DateUtils.isValidIso(dateIso)) {
        DateUtils.daysBetween(DateUtils.todayIso(), dateIso)
    } else {
        null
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                Text(
                    text = "Exam Countdown",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "Auto-calculates daily pace from remaining subject targets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    error = null
                },
                label = { Text("Exam or Milestone Name") },
                placeholder = { Text("e.g., JEE Mains, Boards, Finals") },
                singleLine = true,
                colors = obsidianTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exam_name_input"),
            )

            OutlinedButton(
                onClick = { showDatePicker = true },
                border = BorderStroke(1.dp, ObsidianBorder),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("exam_date_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = EmeraldBright,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (dateIso.isEmpty()) "Choose Target Date" else DateUtils.formatDisplayFull(dateIso),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                )
            }

            if (previewDays != null && previewDays > 0 && remainingTargetMinutes > 0) {
                val dailyPace = (remainingTargetMinutes + previewDays - 1) / previewDays
                Text(
                    text = "$previewDays days left · ~${DateUtils.formatDuration(dailyPace)}/day to finish ${DateUtils.formatHoursDecimal(remainingTargetMinutes)} remaining",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldBright,
                )
            }

            if (error != null) {
                Text(
                    text = error!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusError,
                )
            }

            Button(
                onClick = {
                    when {
                        name.trim().isEmpty() -> error = "Enter an exam or milestone name."
                        dateIso.isEmpty() || !DateUtils.isValidIso(dateIso) -> error = "Pick a target date."
                        else -> onSave(name.trim(), dateIso)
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
                    .testTag("save_exam_button"),
            ) {
                Text("Save Countdown", style = MaterialTheme.typography.labelLarge)
            }

            if (currentDateIso.isNotEmpty() || currentName.isNotEmpty()) {
                OutlinedButton(
                    onClick = onClear,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("clear_exam_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Clear,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Countdown", color = TextSecondary)
                }
            }
        }
    }

    if (showDatePicker) {
        IsoDatePickerDialog(
            initialIsoDate = dateIso,
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                dateIso = it
                error = null
            },
        )
    }
}
