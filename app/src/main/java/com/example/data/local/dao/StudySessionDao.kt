package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.StudySessionEntity
import kotlinx.coroutines.flow.Flow

data class SubjectMinutesSummary(
    val subjectId: Long,
    val totalMinutes: Int,
)

@Dao
interface StudySessionDao {
    @Query("SELECT * FROM study_sessions ORDER BY sessionDate DESC, createdAtMillis DESC")
    fun observeAll(): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE sessionDate = :isoDate ORDER BY createdAtMillis DESC")
    fun observeByDate(isoDate: String): Flow<List<StudySessionEntity>>

    @Query("SELECT subjectId, SUM(durationMinutes) AS totalMinutes FROM study_sessions GROUP BY subjectId")
    fun observeTotalMinutesBySubject(): Flow<List<SubjectMinutesSummary>>

    @Query("SELECT COUNT(*) FROM study_sessions WHERE subjectId = :subjectId")
    suspend fun countBySubject(subjectId: Long): Int

    @Query("SELECT * FROM study_sessions ORDER BY sessionDate ASC, id ASC")
    suspend fun getAllOnce(): List<StudySessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: StudySessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<StudySessionEntity>)

    @Update
    suspend fun update(session: StudySessionEntity)

    @Query("DELETE FROM study_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM study_sessions")
    suspend fun deleteAll()
}
