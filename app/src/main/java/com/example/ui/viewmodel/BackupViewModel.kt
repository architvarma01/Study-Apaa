package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPreview
import com.example.data.backup.BackupStats
import com.example.data.backup.RestoreMode
import com.example.data.local.SettingsStore
import com.example.data.repository.StudyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BackupUiState(
    val stats: BackupStats = BackupStats(0, 0, 0, 0, 0, 0L, ""),
    val isWorking: Boolean = false,
    val pendingRestore: BackupPreview? = null,
    val message: String? = null,
    val error: String? = null,
)

class BackupViewModel(
    private val repository: StudyRepository,
    private val backupManager: BackupManager,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val _isWorking = MutableStateFlow(false)
    private val _pendingRestore = MutableStateFlow<BackupPreview?>(null)
    private val _feedback = MutableStateFlow<Pair<String?, String?>>(null to null)
    private val _lastBackupTick = MutableStateFlow(0)

    val uiState: StateFlow<BackupUiState> = combine(
        combine(
            repository.allSubjects,
            repository.allPlans,
            repository.allSessions,
            repository.allReviews,
        ) { subjects, plans, sessions, reviews ->
            QuadCounts(subjects.size, plans.size, sessions.size, reviews.size, sessions.sumOf { it.durationMinutes })
        },
        _isWorking,
        _pendingRestore,
        _feedback,
        _lastBackupTick,
    ) { counts, isWorking, pending, feedback, _ ->
        BackupUiState(
            stats = BackupStats(
                subjectCount = counts.subjects,
                planCount = counts.plans,
                sessionCount = counts.sessions,
                reviewCount = counts.reviews,
                totalMinutes = counts.totalMinutes,
                lastBackupMillis = backupManager.getLastBackupMillis(),
                lastBackupFormat = backupManager.getLastBackupFormat(),
            ),
            isWorking = isWorking,
            pendingRestore = pending,
            message = feedback.first,
            error = feedback.second,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BackupUiState(),
    )

    fun suggestedFileName(asZip: Boolean): String = backupManager.suggestedFileName(asZip)

    fun exportToUri(uri: Uri, asZip: Boolean) {
        viewModelScope.launch {
            _isWorking.value = true
            _feedback.value = null to null
            runCatching {
                val snap = repository.getSnapshotForBackup()
                val payload = backupManager.buildPayload(
                    subjects = snap.subjects,
                    plans = snap.plans,
                    sessions = snap.sessions,
                    reviews = snap.reviews,
                    dailyGoalMinutes = settingsStore.dailyGoalMinutes.value,
                    examName = settingsStore.examName.value.takeIf { it.isNotBlank() },
                    examDateIso = settingsStore.examDateIso.value.takeIf { it.isNotBlank() },
                    customMistakeChips = settingsStore.customMistakeChips.value.takeIf { it.isNotEmpty() },
                    customFixChips = settingsStore.customFixChips.value.takeIf { it.isNotEmpty() },
                )
                backupManager.exportToUri(uri, payload, asZip).getOrThrow()
                payload.totalRecords
            }.onSuccess { count ->
                _lastBackupTick.value++
                val label = if (asZip) "ZIP archive" else "JSON file"
                _feedback.value = "Exported $count record(s) to $label." to null
            }.onFailure { e ->
                _feedback.value = null to (e.message ?: "Export failed.")
            }
            _isWorking.value = false
        }
    }

    fun inspectBackupUri(uri: Uri) {
        viewModelScope.launch {
            _isWorking.value = true
            _feedback.value = null to null
            backupManager.readAndValidateUri(uri)
                .onSuccess { preview ->
                    _pendingRestore.value = preview
                }
                .onFailure { e ->
                    _feedback.value = null to (e.message ?: "Could not read backup file.")
                }
            _isWorking.value = false
        }
    }

    fun dismissPendingRestore() {
        _pendingRestore.value = null
    }

    fun confirmRestore(mode: RestoreMode) {
        val preview = _pendingRestore.value ?: return
        viewModelScope.launch {
            _isWorking.value = true
            _pendingRestore.value = null
            runCatching {
                repository.restoreFromBackup(preview.payload, mode)
                preview.payload.dailyGoalMinutes?.let { settingsStore.setDailyGoalMinutes(it) }
                if (!preview.payload.examName.isNullOrBlank() && !preview.payload.examDateIso.isNullOrBlank()) {
                    settingsStore.setExamMilestone(preview.payload.examName, preview.payload.examDateIso)
                }
                if (preview.payload.customMistakeChips != null || preview.payload.customFixChips != null) {
                    settingsStore.replaceCustomChips(
                        mistakes = preview.payload.customMistakeChips,
                        fixes = preview.payload.customFixChips,
                    )
                }
            }.onSuccess {
                val action = if (mode == RestoreMode.REPLACE_ALL) "Restored" else "Merged"
                _feedback.value = "$action ${preview.payload.totalRecords} record(s) successfully." to null
            }.onFailure { e ->
                _feedback.value = null to (e.message ?: "Restore failed. Existing data is untouched.")
            }
            _isWorking.value = false
        }
    }

    fun clearFeedback() {
        _feedback.value = null to null
    }

    private data class QuadCounts(
        val subjects: Int,
        val plans: Int,
        val sessions: Int,
        val reviews: Int,
        val totalMinutes: Int,
    )
}
