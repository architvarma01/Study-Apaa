package com.example.data.backup

import com.example.data.local.entity.DailyReviewEntity
import com.example.data.local.entity.StudyPlanEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity

enum class RestoreMode {
    REPLACE_ALL,
    MERGE,
}

data class BackupPayload(
    val formatVersion: Int,
    val databaseVersion: Int,
    val exportedAtMillis: Long,
    val appVersionName: String,
    val subjects: List<SubjectEntity>,
    val plans: List<StudyPlanEntity>,
    val sessions: List<StudySessionEntity>,
    val reviews: List<DailyReviewEntity>,
    val dailyGoalMinutes: Int? = null,
    val examName: String? = null,
    val examDateIso: String? = null,
    val customMistakeChips: List<String>? = null,
    val customFixChips: List<String>? = null,
) {
    val totalRecords: Int
        get() = subjects.size + plans.size + sessions.size + reviews.size
}

data class BackupPreview(
    val fileName: String,
    val isZip: Boolean,
    val payload: BackupPayload,
)

data class BackupStats(
    val subjectCount: Int,
    val planCount: Int,
    val sessionCount: Int,
    val reviewCount: Int,
    val totalMinutes: Int,
    val lastBackupMillis: Long,
    val lastBackupFormat: String,
)
