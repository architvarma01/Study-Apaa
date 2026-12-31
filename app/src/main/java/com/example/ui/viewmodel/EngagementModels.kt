package com.example.ui.viewmodel

import com.example.data.local.entity.DailyReviewEntity
import com.example.data.local.entity.StudyPlanEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.util.DateUtils

enum class ExamStatus {
    UNSET,
    UPCOMING,
    EXAM_DAY,
    PASSED,
}

data class ExamCountdownState(
    val examName: String = "",
    val examDateIso: String = "",
    val daysRemaining: Int = 0,
    val remainingTargetMinutes: Int = 0,
    val autoDailyPaceMinutes: Int = 0,
    val status: ExamStatus = ExamStatus.UNSET,
)

data class QuickLogPreset(
    val subjectId: Long,
    val subjectName: String,
    val colorHex: Long,
    val durationMinutes: Int,
    val topic: String,
    val isLastSession: Boolean = false,
)

data class BlockerCount(
    val tag: String,
    val count: Int,
    val fraction: Float,
)

data class WeeklyInsightState(
    val last7Minutes: Int = 0,
    val prev7Minutes: Int = 0,
    val deltaPercent: Int? = null,
    val strongestDayLabel: String = "—",
    val strongestDayMinutes: Int = 0,
    val topSubjectName: String = "—",
    val topSubjectColorHex: Long = 0xFF22C55EL,
    val topSubjectMinutes: Int = 0,
    val avgMood: Float? = null,
    val blockerTrends: List<BlockerCount> = emptyList(),
)

data class MilestoneBadge(
    val id: String,
    val title: String,
    val subtitle: String,
    val current: Int,
    val target: Int,
) {
    val unlocked: Boolean get() = current >= target
    val progress: Float get() = if (target <= 0) 0f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}

object MilestoneCalculator {
    fun computeBadges(
        sessions: List<StudySessionEntity>,
        plans: List<StudyPlanEntity>,
        reviews: List<DailyReviewEntity>,
    ): List<MilestoneBadge> {
        val totalSessions = sessions.size
        val totalHours = sessions.sumOf { it.durationMinutes } / 60
        val activeDates = sessions.map { it.sessionDate }.distinct()
        val longestStreak = DateUtils.computeLongestStreak(activeDates)
        val completedPlans = plans.count { it.isCompleted }
        val totalReviews = reviews.size

        return listOf(
            MilestoneBadge("first_log", "First Step", "1 session", totalSessions, 1),
            MilestoneBadge("streak_3", "3-Day Spark", "3d streak", longestStreak, 3),
            MilestoneBadge("streak_7", "7-Day Rhythm", "7d streak", longestStreak, 7),
            MilestoneBadge("hours_10", "10 Hours", "10h logged", totalHours, 10),
            MilestoneBadge("plans_10", "10 Topics", "10 done", completedPlans, 10),
            MilestoneBadge("reviews_7", "Reflector", "7 reviews", totalReviews, 7),
            MilestoneBadge("streak_14", "Fortnight", "14d streak", longestStreak, 14),
            MilestoneBadge("hours_50", "50 Hours", "50h logged", totalHours, 50),
            MilestoneBadge("streak_30", "30-Day Habit", "30d streak", longestStreak, 30),
            MilestoneBadge("hours_100", "Century", "100h logged", totalHours, 100),
        )
    }
}
