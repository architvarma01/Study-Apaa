package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SettingsStore
import com.example.data.local.entity.DailyReviewEntity
import com.example.data.local.entity.StudyPlanEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.repository.StudyRepository
import com.example.ui.components.DayIntensity
import com.example.util.DateUtils
import com.example.util.ReviewCodec
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UndoEvent(
    val id: Long = System.nanoTime(),
    val message: String,
    val onUndo: () -> Unit,
)

data class SubjectProgress(
    val subject: SubjectEntity,
    val loggedMinutes: Int,
    val sessionCount: Int,
) {
    val targetMinutes: Int get() = subject.targetHours * 60
    val progressFraction: Float
        get() = if (targetMinutes <= 0) 0f else (loggedMinutes.toFloat() / targetMinutes.toFloat()).coerceIn(0f, 1f)
}

data class TodayUiState(
    val selectedDate: String = DateUtils.todayIso(),
    val isToday: Boolean = true,
    val dailyGoalMinutes: Int = SettingsStore.DEFAULT_DAILY_GOAL_MINUTES,
    val examCountdown: ExamCountdownState = ExamCountdownState(),
    val quickLogPresets: List<QuickLogPreset> = emptyList(),
    val unlockedBadgeCount: Int = 0,
    val activeSubjects: List<SubjectEntity> = emptyList(),
    val allSubjects: List<SubjectEntity> = emptyList(),
    val subjectProgress: List<SubjectProgress> = emptyList(),
    val archivedSubjects: List<SubjectEntity> = emptyList(),
    val daySessions: List<StudySessionEntity> = emptyList(),
    val dayTotalMinutes: Int = 0,
    val dayReview: DailyReviewEntity? = null,
    val previousReviewFix: String? = null,
    val customMistakeChips: List<String> = emptyList(),
    val customFixChips: List<String> = emptyList(),
    val dueTodayPlans: List<StudyPlanEntity> = emptyList(),
    val streakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val weeklyStrip: List<DayIntensity> = emptyList(),
    val message: String? = null,
    val error: String? = null,
    val undoEvent: UndoEvent? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val repository: StudyRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(DateUtils.todayIso())
    private val _feedback = MutableStateFlow(FeedbackState())

    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val settingsFlow = combine(
        settingsStore.dailyGoalMinutes,
        settingsStore.examName,
        settingsStore.examDateIso,
        settingsStore.customMistakeChips,
        settingsStore.customFixChips,
    ) { goal, examName, examDate, mistakeChips, fixChips ->
        SettingsTuple(goal, examName, examDate, mistakeChips, fixChips)
    }

    private val dataFlow = combine(
        repository.allSubjects,
        repository.allSessions,
        repository.allPlans,
        repository.allReviews,
        _feedback,
    ) { subjects, sessions, plans, reviews, feedback ->
        Tuple5(subjects, sessions, plans, reviews, feedback)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        _selectedDate,
        _selectedDate.flatMapLatest { repository.observeSessionsForDate(it) },
        _selectedDate.flatMapLatest { repository.observeReviewForDate(it) },
        settingsFlow,
        dataFlow,
    ) { date, daySessions, dayReview, settings, data ->
        val (goalMinutes, examName, examDateIso, customMistakeChips, customFixChips) = settings
        val (subjects, allSessions, plans, allReviews, feedback) = data
        val subjectMap = subjects.associateBy { it.id }

        val minutesBySubject = mutableMapOf<Long, Int>()
        val countsBySubject = mutableMapOf<Long, Int>()
        val minutesByDate = mutableMapOf<String, Int>()
        val countsByDate = mutableMapOf<String, Int>()

        allSessions.forEach { s ->
            minutesBySubject[s.subjectId] = (minutesBySubject[s.subjectId] ?: 0) + s.durationMinutes
            countsBySubject[s.subjectId] = (countsBySubject[s.subjectId] ?: 0) + 1
            minutesByDate[s.sessionDate] = (minutesByDate[s.sessionDate] ?: 0) + s.durationMinutes
            countsByDate[s.sessionDate] = (countsByDate[s.sessionDate] ?: 0) + 1
        }

        val activeDates = minutesByDate.keys
        val active = subjects.filter { !it.isArchived }
        val archived = subjects.filter { it.isArchived }
        val progressList = active.map { subject ->
            SubjectProgress(
                subject = subject,
                loggedMinutes = minutesBySubject[subject.id] ?: 0,
                sessionCount = countsBySubject[subject.id] ?: 0,
            )
        }

        val totalRemainingMinutes = progressList.sumOf { p ->
            (p.targetMinutes - p.loggedMinutes).coerceAtLeast(0)
        }

        val today = DateUtils.todayIso()
        val examCountdown = buildExamCountdown(
            examName = examName,
            examDateIso = examDateIso,
            todayIso = today,
            remainingTargetMinutes = totalRemainingMinutes,
        )

        val quickLogPresets = buildQuickLogPresets(allSessions, subjectMap)
        val unlockedCount = MilestoneCalculator.computeBadges(allSessions, plans, allReviews).count { it.unlocked }

        val duePlans = plans.filter {
            !it.isCompleted && (it.targetDate == date || (date == today && it.targetDate.isNotEmpty() && it.targetDate < date))
        }

        val endIso = if (date >= DateUtils.addDays(today, -6) && date <= today) today else date
        val weekDates = DateUtils.lastNDatesEnding(endIso, 7)
        val weeklyStrip = weekDates.map { iso ->
            DayIntensity(
                isoDate = iso,
                minutes = minutesByDate[iso] ?: 0,
                sessionCount = countsByDate[iso] ?: 0,
            )
        }

        val previousReviewFix = allReviews
            .asSequence()
            .filter { it.reviewDate < date }
            .sortedByDescending { it.reviewDate }
            .map { ReviewCodec.parse(it).fix }
            .firstOrNull { it.isNotBlank() }

        TodayUiState(
            selectedDate = date,
            isToday = date == today,
            dailyGoalMinutes = goalMinutes,
            examCountdown = examCountdown,
            quickLogPresets = quickLogPresets,
            unlockedBadgeCount = unlockedCount,
            activeSubjects = active,
            allSubjects = subjects,
            subjectProgress = progressList,
            archivedSubjects = archived,
            daySessions = daySessions,
            dayTotalMinutes = daySessions.sumOf { it.durationMinutes },
            dayReview = dayReview,
            previousReviewFix = previousReviewFix,
            customMistakeChips = customMistakeChips,
            customFixChips = customFixChips,
            dueTodayPlans = duePlans,
            streakDays = computeCurrentStreak(activeDates),
            longestStreakDays = DateUtils.computeLongestStreak(activeDates),
            weeklyStrip = weeklyStrip,
            message = feedback.message,
            error = feedback.error,
            undoEvent = feedback.undoEvent,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    fun selectDate(isoDate: String) {
        if (DateUtils.isValidIso(isoDate)) {
            _selectedDate.value = isoDate
        }
    }

    fun shiftDate(deltaDays: Int) {
        _selectedDate.value = DateUtils.addDays(_selectedDate.value, deltaDays)
    }

    fun jumpToToday() {
        _selectedDate.value = DateUtils.todayIso()
    }

    fun setDailyGoalMinutes(minutes: Int) {
        settingsStore.setDailyGoalMinutes(minutes)
        _feedback.value = FeedbackState(message = "Daily goal set to ${DateUtils.formatDuration(minutes)}.")
    }

    fun setExamMilestone(name: String, dateIso: String) {
        settingsStore.setExamMilestone(name, dateIso)
        _feedback.value = FeedbackState(message = "Countdown set for $name.")
    }

    fun clearExamMilestone() {
        settingsStore.clearExamMilestone()
        _feedback.value = FeedbackState(message = "Countdown cleared.")
    }

    fun addCustomMistakeChip(chip: String) {
        settingsStore.addCustomMistakeChip(chip)
    }

    fun removeCustomMistakeChip(chip: String) {
        settingsStore.removeCustomMistakeChip(chip)
    }

    fun addCustomFixChip(chip: String) {
        settingsStore.addCustomFixChip(chip)
    }

    fun removeCustomFixChip(chip: String) {
        settingsStore.removeCustomFixChip(chip)
    }

    fun clearFeedback() {
        _feedback.value = FeedbackState()
    }

    fun seedStarterSubjects() {
        viewModelScope.launch {
            repository.seedStarterSubjects()
            _feedback.value = FeedbackState(message = "Added Physics, Chemistry, Maths, and Hindi.")
        }
    }

    fun saveSubject(id: Long, name: String, colorHex: Long, targetHours: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.saveSubject(id, name, colorHex, targetHours)
                .onSuccess {
                    _feedback.value = FeedbackState(
                        message = if (id == 0L) "Subject added." else "Subject updated.",
                    )
                    onSuccess()
                }
                .onFailure {
                    _feedback.value = FeedbackState(error = it.message ?: "Failed to save subject.")
                }
        }
    }

    fun setSubjectArchived(id: Long, archived: Boolean) {
        viewModelScope.launch {
            repository.setSubjectArchived(id, archived)
            val label = if (archived) "Subject archived." else "Subject restored."
            _feedback.value = FeedbackState(
                undoEvent = UndoEvent(
                    message = label,
                    onUndo = {
                        viewModelScope.launch { repository.setSubjectArchived(id, !archived) }
                    },
                ),
            )
        }
    }

    fun deleteSubjectIfEmpty(id: Long) {
        viewModelScope.launch {
            repository.deleteSubjectIfEmpty(id)
                .onSuccess { _feedback.value = FeedbackState(message = "Subject deleted.") }
                .onFailure { _feedback.value = FeedbackState(error = it.message) }
        }
    }

    fun saveSession(
        id: Long,
        subjectId: Long,
        sessionDate: String,
        durationMinutes: Int,
        topic: String,
        notes: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.saveSession(id, subjectId, sessionDate, durationMinutes, topic, notes)
                .onSuccess {
                    _feedback.value = FeedbackState(
                        message = if (id == 0L) "Session logged." else "Session updated.",
                    )
                    onSuccess()
                }
                .onFailure {
                    _feedback.value = FeedbackState(error = it.message ?: "Failed to save session.")
                }
        }
    }

    fun quickLogPreset(preset: QuickLogPreset) {
        val date = _selectedDate.value
        viewModelScope.launch {
            val inserted = repository.insertQuickSession(
                subjectId = preset.subjectId,
                sessionDate = date,
                durationMinutes = preset.durationMinutes,
                topic = preset.topic,
            )
            _feedback.value = FeedbackState(
                undoEvent = UndoEvent(
                    message = "Logged ${preset.subjectName} · ${DateUtils.formatDuration(preset.durationMinutes)}",
                    onUndo = {
                        viewModelScope.launch { repository.deleteSession(inserted.id) }
                    },
                ),
            )
        }
    }

    fun deleteSession(session: StudySessionEntity) {
        viewModelScope.launch {
            repository.deleteSession(session.id)
            _feedback.value = FeedbackState(
                undoEvent = UndoEvent(
                    message = "Session deleted",
                    onUndo = {
                        viewModelScope.launch { repository.restoreSession(session) }
                    },
                ),
            )
        }
    }

    fun saveDailyReview(
        reviewDate: String,
        mood: Int,
        keyWin: String,
        blockerTag: String,
        notes: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.saveDailyReview(reviewDate, mood, keyWin, blockerTag, notes)
            _feedback.value = FeedbackState(message = "Daily review saved.")
            onSuccess()
        }
    }

    fun deleteDailyReview(review: DailyReviewEntity) {
        viewModelScope.launch {
            repository.deleteDailyReview(review.reviewDate)
            _feedback.value = FeedbackState(
                undoEvent = UndoEvent(
                    message = "Daily review deleted",
                    onUndo = {
                        viewModelScope.launch { repository.restoreDailyReview(review) }
                    },
                ),
            )
        }
    }

    fun togglePlanCompleted(plan: StudyPlanEntity, completed: Boolean) {
        viewModelScope.launch {
            repository.togglePlanCompleted(plan.id, completed)
            _feedback.value = FeedbackState(
                undoEvent = UndoEvent(
                    message = if (completed) "Topic marked done" else "Topic reopened",
                    onUndo = {
                        viewModelScope.launch { repository.togglePlanCompleted(plan.id, !completed) }
                    },
                ),
            )
        }
    }

    private fun buildExamCountdown(
        examName: String,
        examDateIso: String,
        todayIso: String,
        remainingTargetMinutes: Int,
    ): ExamCountdownState {
        if (examName.isBlank() || examDateIso.isBlank() || !DateUtils.isValidIso(examDateIso)) {
            return ExamCountdownState(
                remainingTargetMinutes = remainingTargetMinutes,
                status = ExamStatus.UNSET,
            )
        }
        val daysLeft = DateUtils.daysBetween(todayIso, examDateIso)
        return when {
            daysLeft > 0 -> ExamCountdownState(
                examName = examName,
                examDateIso = examDateIso,
                daysRemaining = daysLeft,
                remainingTargetMinutes = remainingTargetMinutes,
                autoDailyPaceMinutes = if (remainingTargetMinutes > 0) {
                    (remainingTargetMinutes + daysLeft - 1) / daysLeft
                } else {
                    0
                },
                status = ExamStatus.UPCOMING,
            )
            daysLeft == 0 -> ExamCountdownState(
                examName = examName,
                examDateIso = examDateIso,
                daysRemaining = 0,
                remainingTargetMinutes = remainingTargetMinutes,
                status = ExamStatus.EXAM_DAY,
            )
            else -> ExamCountdownState(
                examName = examName,
                examDateIso = examDateIso,
                daysRemaining = 0,
                remainingTargetMinutes = remainingTargetMinutes,
                status = ExamStatus.PASSED,
            )
        }
    }

    private fun buildQuickLogPresets(
        allSessions: List<StudySessionEntity>,
        subjectMap: Map<Long, SubjectEntity>,
    ): List<QuickLogPreset> {
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<QuickLogPreset>()
        for (s in allSessions) {
            val subject = subjectMap[s.subjectId] ?: continue
            if (subject.isArchived) continue
            val key = "${s.subjectId}|${s.durationMinutes}|${s.topic.lowercase()}"
            if (seenKeys.add(key)) {
                result.add(
                    QuickLogPreset(
                        subjectId = s.subjectId,
                        subjectName = subject.name,
                        colorHex = subject.colorHex,
                        durationMinutes = s.durationMinutes,
                        topic = s.topic,
                        isLastSession = result.isEmpty(),
                    ),
                )
            }
            if (result.size >= 4) break
        }
        return result
    }

    private fun computeCurrentStreak(activeDates: Set<String>): Int {
        if (activeDates.isEmpty()) return 0
        val today = DateUtils.todayIso()
        var cursor = if (today in activeDates) today else DateUtils.addDays(today, -1)
        var streak = 0
        while (cursor in activeDates) {
            streak++
            cursor = DateUtils.addDays(cursor, -1)
        }
        return streak
    }

    private data class FeedbackState(
        val message: String? = null,
        val error: String? = null,
        val undoEvent: UndoEvent? = null,
    )

    private data class SettingsTuple(
        val goalMinutes: Int,
        val examName: String,
        val examDateIso: String,
        val customMistakeChips: List<String>,
        val customFixChips: List<String>,
    )

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
