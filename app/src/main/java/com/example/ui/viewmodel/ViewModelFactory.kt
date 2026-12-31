package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.backup.BackupManager
import com.example.data.local.SettingsStore
import com.example.data.repository.StudyRepository

class StudyLogViewModelFactory(
    private val repository: StudyRepository,
    private val backupManager: BackupManager,
    private val settingsStore: SettingsStore,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(TodayViewModel::class.java) -> TodayViewModel(repository, settingsStore) as T
            modelClass.isAssignableFrom(PlansViewModel::class.java) -> PlansViewModel(repository) as T
            modelClass.isAssignableFrom(HistoryViewModel::class.java) -> HistoryViewModel(repository, settingsStore) as T
            modelClass.isAssignableFrom(BackupViewModel::class.java) -> BackupViewModel(repository, backupManager, settingsStore) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
