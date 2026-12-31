package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.DailyReviewEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.repository.StudyRepository
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistoryTab(val label: String) {
    SESSIONS("Sessions"),
    REVIEWS("Reviews"),
}

data class HistoryUiState(
    val activeTab: HistoryTab = HistoryTab.SESSIONS,
    val searchQuery: String = "",
    val selectedYear: String? = null, // null = All years
    val selectedMonth: String? = null, // "01".."12" or null = All months
    val selectedSubjectId: Long? = null,
    val availableYears: List<String> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val filteredSessions: List<StudySessionEntity> = emptyList(),
    val filteredReviews: List<DailyReviewEntity> = emptyList(),
    val totalFilteredMinutes: Int = 0,
    val totalActiveDays: Int = 0,
    val averageMood: Float? = null,
    val message: String? = null,
)

class HistoryViewModel(private val repository: StudyRepository) : ViewModel() {

    private val _tab = MutableStateFlow(HistoryTab.SESSIONS)
    private val _query = MutableStateFlow("")
    private val _year = MutableStateFlow<String?>(null)
    private val _month = MutableStateFlow<String?>(null)
    private val _subjectId = MutableStateFlow<Long?>(null)
    private val _message = MutableStateFlow<String?>(null)

    private val filters = combine(_tab, _query, _year, _month, _subjectId) { tab, q, y, m, s ->
        FilterParams(tab, q, y, m, s)
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.allSubjects,
        repository.allSessions,
        repository.allReviews,
        filters,
        _message,
    ) { subjects, sessions, reviews, f, message ->
        val subjectMap = subjects.associateBy { it.id }
        val years = buildSet {
            add(DateUtils.currentYear())
            sessions.forEach { add(DateUtils.yearOf(it.sessionDate)) }
            reviews.forEach { add(DateUtils.yearOf(it.reviewDate)) }
        }.sortedDescending()

        val q = f.query.trim().lowercase()

        val filteredSessions = sessions.filter { s ->
            val yearOk = f.year == null || DateUtils.yearOf(s.sessionDate) == f.year
            val monthOk = f.month == null || DateUtils.monthOf(s.sessionDate) == f.month
            val subjectOk = f.subjectId == null || s.subjectId == f.subjectId
            val subjectName = subjectMap[s.subjectId]?.name?.lowercase().orEmpty()
            val queryOk = q.isEmpty() ||
                s.topic.lowercase().contains(q) ||
                s.notes.lowercase().contains(q) ||
                subjectName.contains(q) ||
                s.sessionDate.contains(q)
            yearOk && monthOk && subjectOk && queryOk
        }

        val filteredReviews = reviews.filter { r ->
            val yearOk = f.year == null || DateUtils.yearOf(r.reviewDate) == f.year
            val monthOk = f.month == null || DateUtils.monthOf(r.reviewDate) == f.month
            val queryOk = q.isEmpty() ||
                r.keyWin.lowercase().contains(q) ||
                r.blockerTag.lowercase().contains(q) ||
                r.notes.lowercase().contains(q) ||
                r.reviewDate.contains(q)
            yearOk && monthOk && queryOk
        }

        HistoryUiState(
            activeTab = f.tab,
            searchQuery = f.query,
            selectedYear = f.year,
            selectedMonth = f.month,
            selectedSubjectId = f.subjectId,
            availableYears = years,
            subjects = subjects,
            filteredSessions = filteredSessions,
            filteredReviews = filteredReviews,
            totalFilteredMinutes = filteredSessions.sumOf { it.durationMinutes },
            totalActiveDays = filteredSessions.map { it.sessionDate }.distinct().size,
            averageMood = if (filteredReviews.isEmpty()) null else filteredReviews.map { it.mood }.average().toFloat(),
            message = message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    fun selectTab(tab: HistoryTab) {
        _tab.value = tab
    }

    fun updateSearch(query: String) {
        _query.value = query
    }

    fun selectYear(year: String?) {
        _year.value = year
    }

    fun selectMonth(month: String?) {
        _month.value = month
    }

    fun selectSubject(subjectId: Long?) {
        _subjectId.value = subjectId
    }

    fun clearFilters() {
        _query.value = ""
        _year.value = null
        _month.value = null
        _subjectId.value = null
    }

    fun clearMessage() {
        _message.value = null
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            repository.deleteSession(id)
            _message.value = "Session deleted from archive."
        }
    }

    fun deleteReview(isoDate: String) {
        viewModelScope.launch {
            repository.deleteDailyReview(isoDate)
            _message.value = "Review deleted."
        }
    }

    fun updateSession(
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
                    _message.value = "Session updated."
                    onSuccess()
                }
        }
    }

    fun saveReview(
        reviewDate: String,
        mood: Int,
        keyWin: String,
        blockerTag: String,
        notes: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.saveDailyReview(reviewDate, mood, keyWin, blockerTag, notes)
            _message.value = "Review updated."
            onSuccess()
        }
    }

    private data class FilterParams(
        val tab: HistoryTab,
        val query: String,
        val year: String?,
        val month: String?,
        val subjectId: Long?,
    )
}
