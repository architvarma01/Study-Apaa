package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.DailyReviewEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyReviewDao {
    @Query("SELECT * FROM daily_reviews ORDER BY reviewDate DESC")
    fun observeAll(): Flow<List<DailyReviewEntity>>

    @Query("SELECT * FROM daily_reviews WHERE reviewDate = :isoDate LIMIT 1")
    fun observeByDate(isoDate: String): Flow<DailyReviewEntity?>

    @Query("SELECT * FROM daily_reviews ORDER BY reviewDate ASC")
    suspend fun getAllOnce(): List<DailyReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(review: DailyReviewEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reviews: List<DailyReviewEntity>)

    @Query("DELETE FROM daily_reviews WHERE reviewDate = :isoDate")
    suspend fun deleteByDate(isoDate: String)

    @Query("DELETE FROM daily_reviews")
    suspend fun deleteAll()
}
