package com.example

import android.app.Application
import com.example.data.backup.BackupManager
import com.example.data.local.SettingsStore
import com.example.data.local.StudyDatabase
import com.example.data.repository.StudyRepository

class StudyLogApp : Application() {
    val database: StudyDatabase by lazy { StudyDatabase.getInstance(this) }
    val repository: StudyRepository by lazy { StudyRepository(database) }
    val backupManager: BackupManager by lazy { BackupManager(this) }
    val settingsStore: SettingsStore by lazy { SettingsStore(this) }
}
