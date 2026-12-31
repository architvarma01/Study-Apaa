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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.SettingsStore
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

private val GOAL_PRESETS = listOf(120, 180, 240, 360, 480)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyGoalSheet(
    currentMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var minutesText by remember(currentMinutes) { mutableStateOf(currentMinutes.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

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
                    text = "Daily Study Goal",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "Powers your Today ring and heatmap intensity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GOAL_PRESETS.forEach { preset ->
                    val selected = minutesText.toIntOrNull() == preset
                    FilterChip(
                        selected = selected,
                        onClick = {
                            minutesText = preset.toString()
                            error = null
                        },
                        label = { Text(DateUtils.formatDuration(preset)) },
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
                        modifier = Modifier.testTag("goal_preset_$preset"),
                    )
                }
            }

            OutlinedTextField(
                value = minutesText,
                onValueChange = { input ->
                    if (input.all { it.isDigit() } && input.length <= 3) {
                        minutesText = input
                        error = null
                    }
                },
                label = { Text("Target (minutes per day)") },
                supportingText = {
                    val mins = minutesText.toIntOrNull()
                    if (mins != null && mins in SettingsStore.MIN_DAILY_GOAL_MINUTES..SettingsStore.MAX_DAILY_GOAL_MINUTES) {
                        Text(
                            text = "Equals ${DateUtils.formatDuration(mins)} daily",
                            color = EmeraldBright,
                        )
                    } else {
                        Text(
                            text = "Choose between ${SettingsStore.MIN_DAILY_GOAL_MINUTES} and ${SettingsStore.MAX_DAILY_GOAL_MINUTES} minutes",
                            color = TextSecondary,
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = obsidianTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_goal_input"),
            )

            if (error != null) {
                Text(
                    text = error!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusError,
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = {
                    val mins = minutesText.toIntOrNull() ?: 0
                    if (mins !in SettingsStore.MIN_DAILY_GOAL_MINUTES..SettingsStore.MAX_DAILY_GOAL_MINUTES) {
                        error = "Enter between ${SettingsStore.MIN_DAILY_GOAL_MINUTES} and ${SettingsStore.MAX_DAILY_GOAL_MINUTES} minutes."
                        return@Button
                    }
                    onSave(mins)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = OnEmerald,
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_daily_goal_button"),
            ) {
                Text("Save Daily Goal", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
