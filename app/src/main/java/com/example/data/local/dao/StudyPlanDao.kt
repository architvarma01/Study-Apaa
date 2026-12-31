package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.StudyPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyPlanDao {
    @Query("SELECT * FROM study_plans ORDER BY isCompleted ASC, CASE WHEN targetDate = '' THEN '9999-12-31' ELSE targetDate END ASC, createdAtMillis DESC")
    fun observeAll(): Flow<List<StudyPlanEntity>>

    @Query("SELECT * FROM study_plans ORDER BY id ASC")
    suspend fun getAllOnce(): List<StudyPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(plan: StudyPlanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(plans: List<StudyPlanEntity>)

    @Update
    suspend fun update(plan: StudyPlanEntity)

    @Query("UPDATE study_plans SET isCompleted = :completed, completedAtMillis = :completedAt WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean, completedAt: Long?)

    @Query("DELETE FROM study_plans WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM study_plans")
    suspend fun deleteAll()
}
