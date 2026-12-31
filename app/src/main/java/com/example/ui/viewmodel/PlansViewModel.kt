package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.StudyPlanEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.repository.StudyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PlanFilter(val label: String) {
    OPEN("Open"),
    COMPLETED("Done"),
    ALL("All"),
}

data class PlansUiState(
    val subjects: List<SubjectEntity> = emptyList(),
    val activeSubjects: List<SubjectEntity> = emptyList(),
    val selectedSubjectId: Long? = null,
    val selectedFilter: PlanFilter = PlanFilter.OPEN,
    val plans: List<StudyPlanEntity> = emptyList(),
    val totalCount: Int = 0,
    val completedCount: Int = 0,
    val message: String? = null,
    val error: String? = null,
    val undoEvent: UndoEvent? = null,
) {
    val completionFraction: Float
        get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
}

class PlansViewModel(private val repository: StudyRepository) : ViewModel() {

    private val _selectedSubjectId = MutableStateFlow<Long?>(null)
    private val _selectedFilter = MutableStateFlow(PlanFilter.OPEN)
    private val _feedback = MutableStateFlow<PlansFeedback>(PlansFeedback())

    val uiState: StateFlow<PlansUiState> = combine(
        repository.allSubjects,
        repository.allPlans,
        _selectedSubjectId,
        _selectedFilter,
        _feedback,
    ) { subjects, allPlans, subjectFilter, statusFilter, feedback ->
        val scopedBySubject = if (subjectFilter == null) {
            allPlans
        } else {
            allPlans.filter { it.subjectId == subjectFilter }
        }
        val filtered = when (statusFilter) {
            PlanFilter.OPEN -> scopedBySubject.filter { !it.isCompleted }
            PlanFilter.COMPLETED -> scopedBySubject.filter { it.isCompleted }
            PlanFilter.ALL -> scopedBySubject
        }
        PlansUiState(
            subjects = subjects,
            activeSubjects = subjects.filter { !it.isArchived },
            selectedSubjectId = subjectFilter,
            selectedFilter = statusFilter,
            plans = filtered,
            totalCount = scopedBySubject.size,
            completedCount = scopedBySubject.count { it.isCompleted },
            message = feedback.message,
            error = feedback.error,
            undoEvent = feedback.undoEvent,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlansUiState(),
    )

    fun selectSubject(subjectId: Long?) {
        _selectedSubjectId.value = subjectId
    }

    fun selectFilter(filter: PlanFilter) {
        _selectedFilter.value = filter
    }

    fun clearFeedback() {
        _feedback.value = PlansFeedback()
    }

    fun savePlan(
        id: Long,
        subjectId: Long,
        title: String,
        targetDate: String,
        notes: String,
        isCompleted: Boolean = false,
        completedAtMillis: Long? = null,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.savePlan(
                id = id,
                subjectId = subjectId,
                title = title,
                targetDate = targetDate,
                notes = notes,
                isCompleted = isCompleted,
                completedAtMillis = completedAtMillis,
            )
                .onSuccess {
                    _feedback.value = PlansFeedback(
                        message = if (id == 0L) "Topic added to plan." else "Topic updated.",
                    )
                    onSuccess()
                }
                .onFailure {
                    _feedback.value = PlansFeedback(error = it.message ?: "Failed to save topic.")
                }
        }
    }

    fun toggleCompleted(plan: StudyPlanEntity) {
        val next = !plan.isCompleted
        viewModelScope.launch {
            repository.togglePlanCompleted(plan.id, next)
            _feedback.value = PlansFeedback(
                undoEvent = UndoEvent(
                    message = if (next) "Topic completed" else "Topic reopened",
                    onUndo = {
                        viewModelScope.launch {
                            repository.togglePlanCompleted(plan.id, !next)
                        }
                    },
                ),
            )
        }
    }

    fun deletePlan(plan: StudyPlanEntity) {
        viewModelScope.launch {
            repository.deletePlan(plan.id)
            _feedback.value = PlansFeedback(
                undoEvent = UndoEvent(
                    message = "Topic deleted",
                    onUndo = {
                        viewModelScope.launch { repository.restorePlan(plan) }
                    },
                ),
            )
        }
    }

    private data class PlansFeedback(
        val message: String? = null,
        val error: String? = null,
        val undoEvent: UndoEvent? = null,
    )
}
