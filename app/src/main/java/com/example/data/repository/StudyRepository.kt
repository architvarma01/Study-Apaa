package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.backup.BackupPayload
import com.example.data.backup.RestoreMode
import com.example.data.local.StudyDatabase
import com.example.data.local.dao.SubjectMinutesSummary
import com.example.data.local.entity.DailyReviewEntity
import com.example.data.local.entity.StudyPlanEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import kotlinx.coroutines.flow.Flow

class StudyRepository(private val database: StudyDatabase) {

    private val subjectDao = database.subjectDao()
    private val planDao = database.studyPlanDao()
    private val sessionDao = database.studySessionDao()
    private val reviewDao = database.dailyReviewDao()

    val allSubjects: Flow<List<SubjectEntity>> = subjectDao.observeAll()
    val activeSubjects: Flow<List<SubjectEntity>> = subjectDao.observeActive()
    val allPlans: Flow<List<StudyPlanEntity>> = planDao.observeAll()
    val allSessions: Flow<List<StudySessionEntity>> = sessionDao.observeAll()
    val allReviews: Flow<List<DailyReviewEntity>> = reviewDao.observeAll()
    val totalMinutesBySubject: Flow<List<SubjectMinutesSummary>> =
        sessionDao.observeTotalMinutesBySubject()

    fun observeSessionsForDate(isoDate: String): Flow<List<StudySessionEntity>> =
        sessionDao.observeByDate(isoDate)

    fun observeReviewForDate(isoDate: String): Flow<DailyReviewEntity?> =
        reviewDao.observeByDate(isoDate)

    suspend fun saveSubject(
        id: Long = 0L,
        name: String,
        colorHex: Long,
        targetHours: Int,
    ): Result<Long> = runCatching {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Subject name cannot be empty." }
        val existingByName = subjectDao.getByName(cleanName)
        if (existingByName != null && existingByName.id != id) {
            error("A subject named '$cleanName' already exists.")
        }
        val now = System.currentTimeMillis()
        if (id == 0L) {
            subjectDao.insert(
                SubjectEntity(
                    name = cleanName,
                    colorHex = colorHex,
                    targetHours = targetHours.coerceIn(0, 10_000),
                    isArchived = false,
                    createdAtMillis = now,
                    updatedAtMillis = now,
                ),
            )
        } else {
            val current = subjectDao.getById(id) ?: error("Subject not found.")
            subjectDao.update(
                current.copy(
                    name = cleanName,
                    colorHex = colorHex,
                    targetHours = targetHours.coerceIn(0, 10_000),
                    updatedAtMillis = now,
                ),
            )
            id
        }
    }

    suspend fun seedStarterSubjects() {
        val starters = listOf(
            Triple("Physics", 0xFF38BDF8L, 120),
            Triple("Chemistry", 0xFF22C55EL, 120),
            Triple("Maths", 0xFFA78BFAL, 150),
            Triple("Hindi", 0xFFFBBF24L, 60),
        )
        database.withTransaction {
            val now = System.currentTimeMillis()
            starters.forEach { (name, color, target) ->
                if (subjectDao.getByName(name) == null) {
                    subjectDao.insert(
                        SubjectEntity(
                            name = name,
                            colorHex = color,
                            targetHours = target,
                            createdAtMillis = now,
                            updatedAtMillis = now,
                        ),
                    )
                }
            }
        }
    }

    suspend fun setSubjectArchived(id: Long, archived: Boolean) {
        subjectDao.setArchived(id, archived, System.currentTimeMillis())
    }

    suspend fun countSessionsForSubject(subjectId: Long): Int =
        sessionDao.countBySubject(subjectId)

    suspend fun deleteSubjectIfEmpty(id: Long): Result<Unit> = runCatching {
        val sessionCount = sessionDao.countBySubject(id)
        if (sessionCount > 0) {
            error("This subject has $sessionCount logged session(s). Archive it instead to protect your history.")
        }
        subjectDao.deleteById(id)
    }

    suspend fun savePlan(
        id: Long = 0L,
        subjectId: Long,
        title: String,
        targetDate: String,
        notes: String,
        isCompleted: Boolean = false,
        completedAtMillis: Long? = null,
    ): Result<Unit> = runCatching {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Topic title cannot be empty." }
        if (id == 0L) {
            planDao.insert(
                StudyPlanEntity(
                    subjectId = subjectId,
                    title = cleanTitle,
                    targetDate = targetDate.trim(),
                    isCompleted = isCompleted,
                    completedAtMillis = completedAtMillis,
                    notes = notes.trim(),
                ),
            )
        } else {
            planDao.update(
                StudyPlanEntity(
                    id = id,
                    subjectId = subjectId,
                    title = cleanTitle,
                    targetDate = targetDate.trim(),
                    isCompleted = isCompleted,
                    completedAtMillis = completedAtMillis,
                    notes = notes.trim(),
                ),
            )
        }
    }

    suspend fun togglePlanCompleted(id: Long, completed: Boolean) {
        val stamp = if (completed) System.currentTimeMillis() else null
        planDao.setCompleted(id, completed, stamp)
    }

    suspend fun deletePlan(id: Long) {
        planDao.deleteById(id)
    }

    suspend fun restorePlan(plan: StudyPlanEntity) {
        planDao.insert(plan)
    }

    suspend fun saveSession(
        id: Long = 0L,
        subjectId: Long,
        sessionDate: String,
        durationMinutes: Int,
        topic: String,
        notes: String,
    ): Result<Unit> = runCatching {
        require(durationMinutes in 1..1440) { "Duration must be between 1 and 1440 minutes." }
        require(topic.trim().isNotEmpty()) { "Please enter what topic you studied." }
        if (id == 0L) {
            sessionDao.insert(
                StudySessionEntity(
                    subjectId = subjectId,
                    sessionDate = sessionDate,
                    durationMinutes = durationMinutes,
                    topic = topic.trim(),
                    notes = notes.trim(),
                ),
            )
        } else {
            sessionDao.update(
                StudySessionEntity(
                    id = id,
                    subjectId = subjectId,
                    sessionDate = sessionDate,
                    durationMinutes = durationMinutes,
                    topic = topic.trim(),
                    notes = notes.trim(),
                ),
            )
        }
    }

    suspend fun deleteSession(id: Long) {
        sessionDao.deleteById(id)
    }

    suspend fun restoreSession(session: StudySessionEntity) {
        sessionDao.insert(session)
    }

    suspend fun insertQuickSession(
        subjectId: Long,
        sessionDate: String,
        durationMinutes: Int,
        topic: String,
        notes: String = "",
    ): StudySessionEntity {
        val entity = StudySessionEntity(
            subjectId = subjectId,
            sessionDate = sessionDate,
            durationMinutes = durationMinutes.coerceIn(1, 1440),
            topic = topic.trim(),
            notes = notes.trim(),
        )
        val generatedId = sessionDao.insert(entity)
        return entity.copy(id = generatedId)
    }

    suspend fun saveDailyReview(
        reviewDate: String,
        mood: Int,
        keyWin: String,
        blockerTag: String,
        notes: String,
    ) {
        reviewDao.upsert(
            DailyReviewEntity(
                reviewDate = reviewDate,
                mood = mood.coerceIn(1, 5),
                keyWin = keyWin.trim(),
                blockerTag = blockerTag.trim().ifEmpty { "None" },
                notes = notes.trim(),
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteDailyReview(reviewDate: String) {
        reviewDao.deleteByDate(reviewDate)
    }

    suspend fun restoreDailyReview(review: DailyReviewEntity) {
        reviewDao.upsert(review)
    }

    suspend fun getSnapshotForBackup(): QuadrupleSnapshot = database.withTransaction {
        QuadrupleSnapshot(
            subjects = subjectDao.getAllOnce(),
            plans = planDao.getAllOnce(),
            sessions = sessionDao.getAllOnce(),
            reviews = reviewDao.getAllOnce(),
        )
    }

    suspend fun restoreFromBackup(payload: BackupPayload, mode: RestoreMode) {
        database.withTransaction {
            when (mode) {
                RestoreMode.REPLACE_ALL -> {
                    // Delete child tables first to honor FK RESTRICT constraints.
                    sessionDao.deleteAll()
                    planDao.deleteAll()
                    reviewDao.deleteAll()
                    subjectDao.deleteAll()

                    subjectDao.insertAll(payload.subjects)
                    planDao.insertAll(payload.plans)
                    sessionDao.insertAll(payload.sessions)
                    reviewDao.insertAll(payload.reviews)
                }

                RestoreMode.MERGE -> {
                    val subjectIdMap = mutableMapOf<Long, Long>()
                    payload.subjects.forEach { incoming ->
                        val existing = subjectDao.getByName(incoming.name)
                        if (existing != null) {
                            subjectIdMap[incoming.id] = existing.id
                        } else {
                            val newId = subjectDao.insert(incoming.copy(id = 0L))
                            subjectIdMap[incoming.id] = newId
                        }
                    }

                    val existingPlans = planDao.getAllOnce()
                        .map { "${it.subjectId}|${it.title.lowercase()}|${it.targetDate}" }
                        .toMutableSet()
                    payload.plans.forEach { incoming ->
                        val mappedSubjectId = subjectIdMap[incoming.subjectId] ?: return@forEach
                        val key = "$mappedSubjectId|${incoming.title.lowercase()}|${incoming.targetDate}"
                        if (key !in existingPlans) {
                            planDao.insert(incoming.copy(id = 0L, subjectId = mappedSubjectId))
                            existingPlans.add(key)
                        }
                    }

                    val existingSessions = sessionDao.getAllOnce()
                        .map { "${it.subjectId}|${it.sessionDate}|${it.durationMinutes}|${it.topic.lowercase()}|${it.createdAtMillis}" }
                        .toMutableSet()
                    payload.sessions.forEach { incoming ->
                        val mappedSubjectId = subjectIdMap[incoming.subjectId] ?: return@forEach
                        val key = "$mappedSubjectId|${incoming.sessionDate}|${incoming.durationMinutes}|${incoming.topic.lowercase()}|${incoming.createdAtMillis}"
                        if (key !in existingSessions) {
                            sessionDao.insert(incoming.copy(id = 0L, subjectId = mappedSubjectId))
                            existingSessions.add(key)
                        }
                    }

                    payload.reviews.forEach { incoming ->
                        reviewDao.upsert(incoming)
                    }
                }
            }
        }
    }
}

data class QuadrupleSnapshot(
    val subjects: List<SubjectEntity>,
    val plans: List<StudyPlanEntity>,
    val sessions: List<StudySessionEntity>,
    val reviews: List<DailyReviewEntity>,
)
