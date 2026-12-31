package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.DailyReviewEntity
import com.example.data.local.entity.StudyPlanEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.repository.StudyRepository
import com.example.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    val activeSubjects: List<SubjectEntity> = emptyList(),
    val allSubjects: List<SubjectEntity> = emptyList(),
    val subjectProgress: List<SubjectProgress> = emptyList(),
    val archivedSubjects: List<SubjectEntity> = emptyList(),
    val daySessions: List<StudySessionEntity> = emptyList(),
    val dayTotalMinutes: Int = 0,
    val dayReview: DailyReviewEntity? = null,
    val dueTodayPlans: List<StudyPlanEntity> = emptyList(),
    val streakDays: Int = 0,
    val message: String? = null,
    val error: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(private val repository: StudyRepository) : ViewModel() {

    private val _selectedDate = MutableStateFlow(DateUtils.todayIso())
    private val _feedback = MutableStateFlow<Pair<String?, String?>>(null to null)

    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    val uiState: StateFlow<TodayUiState> = combine(
        _selectedDate,
        _selectedDate.flatMapLatest { repository.observeSessionsForDate(it) },
        _selectedDate.flatMapLatest { repository.observeReviewForDate(it) },
        combine(
            repository.allSubjects,
            repository.allSessions,
            repository.allPlans,
            _feedback,
        ) { subjects, sessions, plans, feedback ->
            Tuple4(subjects, sessions, plans, feedback)
        },
    ) { date, daySessions, dayReview, meta ->
        val (subjects, allSessions, plans, feedback) = meta
        val minutesBySubject = mutableMapOf<Long, Int>()
        val countsBySubject = mutableMapOf<Long, Int>()
        val activeDates = mutableSetOf<String>()
        allSessions.forEach { s ->
            minutesBySubject[s.subjectId] = (minutesBySubject[s.subjectId] ?: 0) + s.durationMinutes
            countsBySubject[s.subjectId] = (countsBySubject[s.subjectId] ?: 0) + 1
            activeDates.add(s.sessionDate)
        }

        val active = subjects.filter { !it.isArchived }
        val archived = subjects.filter { it.isArchived }
        val progressList = active.map { subject ->
            SubjectProgress(
                subject = subject,
                loggedMinutes = minutesBySubject[subject.id] ?: 0,
                sessionCount = countsBySubject[subject.id] ?: 0,
            )
        }
        val duePlans = plans.filter { !it.isCompleted && (it.targetDate == date || (date == DateUtils.todayIso() && it.targetDate.isNotEmpty() && it.targetDate < date)) }

        TodayUiState(
            selectedDate = date,
            isToday = date == DateUtils.todayIso(),
            activeSubjects = active,
            allSubjects = subjects,
            subjectProgress = progressList,
            archivedSubjects = archived,
            daySessions = daySessions,
            dayTotalMinutes = daySessions.sumOf { it.durationMinutes },
            dayReview = dayReview,
            dueTodayPlans = duePlans,
            streakDays = computeStreak(activeDates),
            message = feedback.first,
            error = feedback.second,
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

    fun clearFeedback() {
        _feedback.value = null to null
    }

    fun seedStarterSubjects() {
        viewModelScope.launch {
            repository.seedStarterSubjects()
            _feedback.value = "Added Physics, Chemistry, Maths, and Hindi." to null
        }
    }

    fun saveSubject(id: Long, name: String, colorHex: Long, targetHours: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.saveSubject(id, name, colorHex, targetHours)
                .onSuccess {
                    _feedback.value = (if (id == 0L) "Subject added." else "Subject updated.") to null
                    onSuccess()
                }
                .onFailure { _feedback.value = null to (it.message ?: "Failed to save subject.") }
        }
    }

    fun setSubjectArchived(id: Long, archived: Boolean) {
        viewModelScope.launch {
            repository.setSubjectArchived(id, archived)
            _feedback.value = (if (archived) "Subject archived." else "Subject restored.") to null
        }
    }

    fun deleteSubjectIfEmpty(id: Long) {
        viewModelScope.launch {
            repository.deleteSubjectIfEmpty(id)
                .onSuccess { _feedback.value = "Subject deleted." to null }
                .onFailure { _feedback.value = null to it.message }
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
                    _feedback.value = (if (id == 0L) "Session logged." else "Session updated.") to null
                    onSuccess()
                }
                .onFailure { _feedback.value = null to (it.message ?: "Failed to save session.") }
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            repository.deleteSession(id)
            _feedback.value = "Session deleted." to null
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
            _feedback.value = "Daily review saved." to null
            onSuccess()
        }
    }

    fun togglePlanCompleted(id: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.togglePlanCompleted(id, completed)
        }
    }

    private fun computeStreak(activeDates: Set<String>): Int {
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

    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
