package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.RestorePage
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.backup.RestoreMode
import com.example.data.local.StudyDatabase
import com.example.ui.components.ObsidianCard
import com.example.ui.components.StatBadge
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderStrong
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.BackupViewModel
import com.example.util.DateUtils

@Composable
fun BackupScreen(
    viewModel: BackupViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportToUri(uri, asZip = true)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportToUri(uri, asZip = false)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackupUri(uri)
        }
    }

    LaunchedEffect(state.message, state.error) {
        val msg = state.message ?: state.error
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("backup_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Backup & Archive",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "Manual local export via Storage Access Framework",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                )
            }
        }

        // Current database snapshot stats
        item {
            ObsidianCard(borderColor = ObsidianBorderStrong) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "LOCAL DATABASE",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldBright,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatBadge(
                        label = "SUBJECTS",
                        value = state.stats.subjectCount.toString(),
                        accent = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    StatBadge(
                        label = "PLANS",
                        value = state.stats.planCount.toString(),
                        accent = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatBadge(
                        label = "SESSIONS",
                        value = state.stats.sessionCount.toString(),
                        accent = EmeraldBright,
                        modifier = Modifier.weight(1f),
                    )
                    StatBadge(
                        label = "REVIEWS",
                        value = state.stats.reviewCount.toString(),
                        accent = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Total Logged: ${DateUtils.formatDuration(state.stats.totalMinutes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                    Text(
                        text = if (state.stats.lastBackupMillis > 0L) {
                            "Last: ${state.stats.lastBackupFormat} · ${DateUtils.formatRelativeDateTime(state.stats.lastBackupMillis)}"
                        } else {
                            "No export yet"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.stats.lastBackupMillis > 0L) EmeraldBright else TextTertiary,
                    )
                }
            }
        }

        // Export actions
        item {
            ObsidianCard {
                Text(
                    text = "Export Archive",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Save a complete snapshot anywhere on your device, SD card, or USB drive. ZIP includes a SHA-256 manifest.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { exportZipLauncher.launch(viewModel.suggestedFileName(asZip = true)) },
                    enabled = !state.isWorking,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = OnEmerald,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("export_zip_button"),
                ) {
                    if (state.isWorking) {
                        CircularProgressIndicator(
                            color = OnEmerald,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.FolderZip,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export ZIP Archive", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { exportJsonLauncher.launch(viewModel.suggestedFileName(asZip = false)) },
                    enabled = !state.isWorking,
                    border = BorderStroke(1.dp, ObsidianBorderStrong),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("export_json_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Plain JSON", color = TextPrimary)
                }
            }
        }

        // Restore action
        item {
            ObsidianCard {
                Text(
                    text = "Restore Archive",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Select a previously exported .zip or .json file. You can inspect its contents before merging or replacing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = {
                        importBackupLauncher.launch(
                            arrayOf("application/zip", "application/json", "application/octet-stream", "*/*"),
                        )
                    },
                    enabled = !state.isWorking,
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("import_backup_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestorePage,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Restore From File", color = EmeraldBright)
                }
            }
        }

        // Durability / Offline Guarantees
        item {
            ObsidianCard(borderColor = ObsidianBorder) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Long-Term Durability",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• Room SQLite v${StudyDatabase.DB_VERSION} with exportSchema = true.\n" +
                        "• Explicit migration registry — zero destructive resets.\n" +
                        "• Zero internet, cloud, ad, or broad storage permissions.\n" +
                        "• Plain ISO-8601 dates for multi-year archive portability.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    // Preview & Restore Mode confirmation dialog
    state.pendingRestore?.let { preview ->
        val p = preview.payload
        AlertDialog(
            onDismissRequest = { viewModel.dismissPendingRestore() },
            containerColor = ObsidianSurface,
            title = {
                Text(
                    text = "Backup Verified",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${preview.fileName} (${if (preview.isZip) "ZIP" else "JSON"})",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldBright,
                    )
                    Text(
                        text = "Exported: ${DateUtils.formatRelativeDateTime(p.exportedAtMillis)}\n" +
                            "Schema: v${p.databaseVersion} · Format: v${p.formatVersion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = "• ${p.subjects.size} subjects\n" +
                            "• ${p.plans.size} study plan topics\n" +
                            "• ${p.sessions.size} study sessions\n" +
                            "• ${p.reviews.size} daily reviews",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Choose Merge to keep current data and add missing entries, or Replace All to overwrite the local archive atomically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                    )
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { viewModel.dismissPendingRestore() }) {
                        Text("Cancel", color = TextSecondary)
                    }
                    TextButton(
                        onClick = { viewModel.confirmRestore(RestoreMode.REPLACE_ALL) },
                        modifier = Modifier.testTag("restore_replace_button"),
                    ) {
                        Text("Replace All", color = StatusError)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmRestore(RestoreMode.MERGE) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = OnEmerald,
                    ),
                    modifier = Modifier.testTag("restore_merge_button"),
                ) {
                    Text("Merge")
                }
            },
        )
    }
}
