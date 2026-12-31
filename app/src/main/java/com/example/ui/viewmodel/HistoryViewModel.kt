package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SettingsStore
import com.example.data.local.entity.DailyReviewEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.repository.StudyRepository
import com.example.ui.components.DayIntensity
import com.example.ui.components.SubjectDistributionItem
import com.example.util.DateUtils
import com.example.util.FollowStatus
import com.example.util.ReviewCodec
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

enum class SmartFilter(val label: String, val forSessions: Boolean, val forReviews: Boolean) {
    LAST_7_DAYS("Last 7d", true, true),
    THIS_MONTH("This Month", true, true),
    DEEP_WORK("60m+ Deep", true, false),
    WITH_NOTES("With Notes", true, true),
    LOW_MOOD("Mood ≤ 2", false, true),
    HIGH_MOOD("Mood ≥ 4", false, true),
    HAS_BLOCKER("Has Blocker", false, true),
}

data class HistoryUiState(
    val activeTab: HistoryTab = HistoryTab.SESSIONS,
    val searchQuery: String = "",
    val selectedYear: String? = null,
    val selectedMonth: String? = null,
    val selectedSubjectId: Long? = null,
    val selectedHeatmapDate: String? = null,
    val heatmapYearMonth: String = DateUtils.currentYearMonth(),
    val activeSmartFilters: Set<SmartFilter> = emptySet(),
    val dailyGoalMinutes: Int = SettingsStore.DEFAULT_DAILY_GOAL_MINUTES,
    val dayStatsMap: Map<String, DayIntensity> = emptyMap(),
    val weeklyInsight: WeeklyInsightState = WeeklyInsightState(),
    val milestoneBadges: List<MilestoneBadge> = emptyList(),
    val subjectDistribution: List<SubjectDistributionItem> = emptyList(),
    val availableYears: List<String> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val filteredSessions: List<StudySessionEntity> = emptyList(),
    val filteredReviews: List<DailyReviewEntity> = emptyList(),
    val totalFilteredMinutes: Int = 0,
    val totalActiveDays: Int = 0,
    val averageMood: Float? = null,
    val followRatePercent: Int? = null,
    val followSampleCount: Int = 0,
    val topRepeatMistake: String? = null,
    val topRepeatMistakeCount: Int = 0,
    val customMistakeChips: List<String> = emptyList(),
    val customFixChips: List<String> = emptyList(),
    val allReviews: List<DailyReviewEntity> = emptyList(),
    val activeFilterCount: Int = 0,
    val message: String? = null,
    val undoEvent: UndoEvent? = null,
)

class HistoryViewModel(
    private val repository: StudyRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val _tab = MutableStateFlow(HistoryTab.SESSIONS)
    private val _query = MutableStateFlow("")
    private val _year = MutableStateFlow<String?>(null)
    private val _month = MutableStateFlow<String?>(null)
    private val _subjectId = MutableStateFlow<Long?>(null)
    private val _heatmapDate = MutableStateFlow<String?>(null)
    private val _heatmapYearMonth = MutableStateFlow(DateUtils.currentYearMonth())
    private val _smartFilters = MutableStateFlow<Set<SmartFilter>>(emptySet())
    private val _feedback = MutableStateFlow(HistoryFeedback())

    private val coreFilters = combine(_tab, _query, _year, _month, _subjectId) { tab, q, y, m, s ->
        CoreFilterParams(tab, q, y, m, s)
    }

    private val chipSettingsFlow = combine(
        settingsStore.customMistakeChips,
        settingsStore.customFixChips,
    ) { mistakes, fixes ->
        mistakes to fixes
    }

    private val extraFilters = combine(
        _heatmapDate,
        _heatmapYearMonth,
        _smartFilters,
        settingsStore.dailyGoalMinutes,
        chipSettingsFlow,
        _feedback,
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val hd = args[0] as String?
        val hym = args[1] as String
        @Suppress("UNCHECKED_CAST")
        val sf = args[2] as Set<SmartFilter>
        val goal = args[3] as Int
        @Suppress("UNCHECKED_CAST")
        val chips = args[4] as Pair<List<String>, List<String>>
        val fb = args[5] as HistoryFeedback
        ExtraFilterParams(hd, hym, sf, goal, chips.first, chips.second, fb)
    }

    private val archiveData = combine(
        repository.allSubjects,
        repository.allSessions,
        repository.allReviews,
        repository.allPlans,
    ) { subjects, sessions, reviews, plans ->
        ArchiveTuple(subjects, sessions, reviews, plans)
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        archiveData,
        coreFilters,
        extraFilters,
    ) { archive, f, e ->
        val (subjects, sessions, reviews, plans) = archive
        val subjectMap = subjects.associateBy { it.id }
        val today = DateUtils.todayIso()
        val sevenDaysAgo = DateUtils.addDays(today, -6)
        val prevSevenStart = DateUtils.addDays(today, -13)
        val prevSevenEnd = DateUtils.addDays(today, -7)
        val thirtyDaysAgo = DateUtils.addDays(today, -29)
        val currentMonth = DateUtils.currentYearMonth()

        val dayMinutes = mutableMapOf<String, Int>()
        val dayCount = mutableMapOf<String, Int>()
        sessions.forEach { s ->
            dayMinutes[s.sessionDate] = (dayMinutes[s.sessionDate] ?: 0) + s.durationMinutes
            dayCount[s.sessionDate] = (dayCount[s.sessionDate] ?: 0) + 1
        }
        val reviewByDate = reviews.associateBy { it.reviewDate }
        val allDates = dayMinutes.keys + reviewByDate.keys
        val dayStatsMap = allDates.associateWith { iso ->
            DayIntensity(
                isoDate = iso,
                minutes = dayMinutes[iso] ?: 0,
                sessionCount = dayCount[iso] ?: 0,
                mood = reviewByDate[iso]?.mood,
            )
        }

        // Weekly Insights & 30d Blocker Trends
        val last7Sessions = sessions.filter { it.sessionDate in sevenDaysAgo..today }
        val prev7Sessions = sessions.filter { it.sessionDate in prevSevenStart..prevSevenEnd }
        val last7Minutes = last7Sessions.sumOf { it.durationMinutes }
        val prev7Minutes = prev7Sessions.sumOf { it.durationMinutes }
        val deltaPercent = if (prev7Minutes > 0) {
            (((last7Minutes - prev7Minutes).toFloat() / prev7Minutes.toFloat()) * 100f).toInt()
        } else {
            null
        }
        val strongestEntry = last7Sessions
            .groupBy { it.sessionDate }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
            .maxByOrNull { it.value }
        val topSubjectEntry = last7Sessions
            .groupBy { it.subjectId }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
            .maxByOrNull { it.value }
        val last7Reviews = reviews.filter { it.reviewDate in sevenDaysAgo..today }
        val recentBlockers = reviews
            .filter { it.reviewDate in thirtyDaysAgo..today && it.blockerTag.isNotBlank() && !it.blockerTag.equals("None", ignoreCase = true) }
            .groupingBy { it.blockerTag }
            .eachCount()
        val maxBlockerCount = recentBlockers.values.maxOrNull() ?: 1
        val blockerTrends = recentBlockers
            .entries
            .sortedByDescending { it.value }
            .map { (tag, count) ->
                BlockerCount(
                    tag = tag,
                    count = count,
                    fraction = count.toFloat() / maxBlockerCount.toFloat(),
                )
            }
        val topSubject = topSubjectEntry?.let { subjectMap[it.key] }
        val weeklyInsight = WeeklyInsightState(
            last7Minutes = last7Minutes,
            prev7Minutes = prev7Minutes,
            deltaPercent = deltaPercent,
            strongestDayLabel = strongestEntry?.let { DateUtils.weekdayShortName(it.key) } ?: "—",
            strongestDayMinutes = strongestEntry?.value ?: 0,
            topSubjectName = topSubject?.name ?: "—",
            topSubjectColorHex = topSubject?.colorHex ?: 0xFF22C55EL,
            topSubjectMinutes = topSubjectEntry?.value ?: 0,
            avgMood = if (last7Reviews.isEmpty()) null else last7Reviews.map { it.mood }.average().toFloat(),
            blockerTrends = blockerTrends,
        )

        val milestoneBadges = MilestoneCalculator.computeBadges(sessions, plans, reviews)

        val years = buildSet {
            add(DateUtils.currentYear())
            sessions.forEach { add(DateUtils.yearOf(it.sessionDate)) }
            reviews.forEach { add(DateUtils.yearOf(it.reviewDate)) }
        }.sortedDescending()

        val q = f.query.trim().lowercase()
        val sf = e.smartFilters

        val filteredSessions = sessions.filter { s ->
            val yearOk = f.year == null || DateUtils.yearOf(s.sessionDate) == f.year
            val monthOk = f.month == null || DateUtils.monthOf(s.sessionDate) == f.month
            val subjectOk = f.subjectId == null || s.subjectId == f.subjectId
            val dayOk = e.heatmapDate == null || s.sessionDate == e.heatmapDate
            val subjectName = subjectMap[s.subjectId]?.name?.lowercase().orEmpty()
            val queryOk = q.isEmpty() ||
                s.topic.lowercase().contains(q) ||
                s.notes.lowercase().contains(q) ||
                subjectName.contains(q) ||
                s.sessionDate.contains(q)
            val last7Ok = SmartFilter.LAST_7_DAYS !in sf || (s.sessionDate >= sevenDaysAgo && s.sessionDate <= today)
            val thisMonthOk = SmartFilter.THIS_MONTH !in sf || DateUtils.yearMonthOf(s.sessionDate) == currentMonth
            val deepOk = SmartFilter.DEEP_WORK !in sf || s.durationMinutes >= 60
            val notesOk = SmartFilter.WITH_NOTES !in sf || s.notes.isNotBlank()
            yearOk && monthOk && subjectOk && dayOk && queryOk && last7Ok && thisMonthOk && deepOk && notesOk
        }

        val filteredReviews = reviews.filter { r ->
            val yearOk = f.year == null || DateUtils.yearOf(r.reviewDate) == f.year
            val monthOk = f.month == null || DateUtils.monthOf(r.reviewDate) == f.month
            val dayOk = e.heatmapDate == null || r.reviewDate == e.heatmapDate
            val parsed = ReviewCodec.parse(r)
            val queryOk = q.isEmpty() ||
                r.keyWin.lowercase().contains(q) ||
                parsed.mistake.lowercase().contains(q) ||
                parsed.fix.lowercase().contains(q) ||
                parsed.note.lowercase().contains(q) ||
                parsed.followStatus?.label?.lowercase()?.contains(q) == true ||
                r.reviewDate.contains(q)
            val last7Ok = SmartFilter.LAST_7_DAYS !in sf || (r.reviewDate >= sevenDaysAgo && r.reviewDate <= today)
            val thisMonthOk = SmartFilter.THIS_MONTH !in sf || DateUtils.yearMonthOf(r.reviewDate) == currentMonth
            val notesOk = SmartFilter.WITH_NOTES !in sf || parsed.note.isNotBlank() || parsed.fix.isNotBlank()
            val lowMoodOk = SmartFilter.LOW_MOOD !in sf || r.mood <= 2
            val highMoodOk = SmartFilter.HIGH_MOOD !in sf || r.mood >= 4
            val blockerOk = SmartFilter.HAS_BLOCKER !in sf || (parsed.mistake.isNotBlank() && !parsed.mistake.equals("None", ignoreCase = true))
            yearOk && monthOk && dayOk && queryOk && last7Ok && thisMonthOk && notesOk && lowMoodOk && highMoodOk && blockerOk
        }

        val parsedFilteredReviews = filteredReviews.map { ReviewCodec.parse(it) }
        val followStatuses = parsedFilteredReviews.mapNotNull { it.followStatus }
        val followRatePercent = if (followStatuses.isEmpty()) {
            null
        } else {
            val followed = followStatuses.count { it == FollowStatus.FOLLOWED }
            ((followed.toFloat() / followStatuses.size.toFloat()) * 100f).toInt()
        }
        val topMistakeEntry = parsedFilteredReviews
            .map { it.mistake.trim() }
            .filter { it.isNotEmpty() && !it.equals("None", ignoreCase = true) }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }

        val totalMins = filteredSessions.sumOf { it.durationMinutes }
        val distribution = if (totalMins <= 0) {
            emptyList()
        } else {
            filteredSessions
                .groupBy { it.subjectId }
                .map { (subjectId, list) ->
                    val subj = subjectMap[subjectId]
                    val mins = list.sumOf { it.durationMinutes }
                    SubjectDistributionItem(
                        subjectId = subjectId,
                        name = subj?.name ?: "Unknown",
                        colorHex = subj?.colorHex ?: 0xFF22C55EL,
                        minutes = mins,
                        fraction = mins.toFloat() / totalMins.toFloat(),
                    )
                }
                .sortedByDescending { it.minutes }
        }

        val activeCount = listOfNotNull(
            f.year,
            f.month,
            f.subjectId,
            e.heatmapDate,
        ).size + (if (f.query.isNotBlank()) 1 else 0) + sf.size

        HistoryUiState(
            activeTab = f.tab,
            searchQuery = f.query,
            selectedYear = f.year,
            selectedMonth = f.month,
            selectedSubjectId = f.subjectId,
            selectedHeatmapDate = e.heatmapDate,
            heatmapYearMonth = e.heatmapYearMonth,
            activeSmartFilters = sf,
            dailyGoalMinutes = e.dailyGoalMinutes,
            dayStatsMap = dayStatsMap,
            weeklyInsight = weeklyInsight,
            milestoneBadges = milestoneBadges,
            subjectDistribution = distribution,
            availableYears = years,
            subjects = subjects,
            filteredSessions = filteredSessions,
            filteredReviews = filteredReviews,
            totalFilteredMinutes = totalMins,
            totalActiveDays = filteredSessions.map { it.sessionDate }.distinct().size,
            averageMood = if (filteredReviews.isEmpty()) null else filteredReviews.map { it.mood }.average().toFloat(),
            followRatePercent = followRatePercent,
            followSampleCount = followStatuses.size,
            topRepeatMistake = topMistakeEntry?.key,
            topRepeatMistakeCount = topMistakeEntry?.value ?: 0,
            customMistakeChips = e.customMistakeChips,
            customFixChips = e.customFixChips,
            allReviews = reviews,
            activeFilterCount = activeCount,
            message = e.feedback.message,
            undoEvent = e.feedback.undoEvent,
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

    fun shiftHeatmapMonth(delta: Int) {
        _heatmapYearMonth.value = DateUtils.shiftYearMonth(_heatmapYearMonth.value, delta)
    }

    fun toggleHeatmapDate(isoDate: String) {
        _heatmapDate.value = if (_heatmapDate.value == isoDate) null else isoDate
    }

    fun clearHeatmapDate() {
        _heatmapDate.value = null
    }

    fun toggleSmartFilter(filter: SmartFilter) {
        val current = _smartFilters.value
        val next = current.toMutableSet()
        if (filter in next) {
            next.remove(filter)
        } else {
            when (filter) {
                SmartFilter.LAST_7_DAYS -> next.remove(SmartFilter.THIS_MONTH)
                SmartFilter.THIS_MONTH -> next.remove(SmartFilter.LAST_7_DAYS)
                SmartFilter.LOW_MOOD -> next.remove(SmartFilter.HIGH_MOOD)
                SmartFilter.HIGH_MOOD -> next.remove(SmartFilter.LOW_MOOD)
                else -> Unit
            }
            next.add(filter)
        }
        _smartFilters.value = next
    }

    fun clearFilters() {
        _query.value = ""
        _year.value = null
        _month.value = null
        _subjectId.value = null
        _heatmapDate.value = null
        _smartFilters.value = emptySet()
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

    fun previousFixBefore(reviewDate: String, allReviews: List<DailyReviewEntity>): String? =
        allReviews
            .asSequence()
            .filter { it.reviewDate < reviewDate }
            .sortedByDescending { it.reviewDate }
            .map { ReviewCodec.parse(it).fix }
            .firstOrNull { it.isNotBlank() }

    fun clearFeedback() {
        _feedback.value = HistoryFeedback()
    }

    fun deleteSession(session: StudySessionEntity) {
        viewModelScope.launch {
            repository.deleteSession(session.id)
            _feedback.value = HistoryFeedback(
                undoEvent = UndoEvent(
                    message = "Session deleted from archive",
                    onUndo = {
                        viewModelScope.launch { repository.restoreSession(session) }
                    },
                ),
            )
        }
    }

    fun deleteReview(review: DailyReviewEntity) {
        viewModelScope.launch {
            repository.deleteDailyReview(review.reviewDate)
            _feedback.value = HistoryFeedback(
                undoEvent = UndoEvent(
                    message = "Review deleted",
                    onUndo = {
                        viewModelScope.launch { repository.restoreDailyReview(review) }
                    },
                ),
            )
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
                    _feedback.value = HistoryFeedback(message = "Session updated.")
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
            _feedback.value = HistoryFeedback(message = "Review updated.")
            onSuccess()
        }
    }

    private data class ArchiveTuple(
        val subjects: List<SubjectEntity>,
        val sessions: List<StudySessionEntity>,
        val reviews: List<DailyReviewEntity>,
        val plans: List<com.example.data.local.entity.StudyPlanEntity>,
    )

    private data class CoreFilterParams(
        val tab: HistoryTab,
        val query: String,
        val year: String?,
        val month: String?,
        val subjectId: Long?,
    )

    private data class ExtraFilterParams(
        val heatmapDate: String?,
        val heatmapYearMonth: String,
        val smartFilters: Set<SmartFilter>,
        val dailyGoalMinutes: Int,
        val customMistakeChips: List<String>,
        val customFixChips: List<String>,
        val feedback: HistoryFeedback,
    )

    private data class HistoryFeedback(
        val message: String? = null,
        val undoEvent: UndoEvent? = null,
    )
}
