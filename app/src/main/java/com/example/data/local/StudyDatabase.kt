package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.DailyReviewDao
import com.example.data.local.dao.StudyPlanDao
import com.example.data.local.dao.StudySessionDao
import com.example.data.local.dao.SubjectDao
import com.example.data.local.entity.DailyReviewEntity
import com.example.data.local.entity.StudyPlanEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity

@Database(
    entities = [
        SubjectEntity::class,
        StudyPlanEntity::class,
        StudySessionEntity::class,
        DailyReviewEntity::class,
    ],
    version = StudyDatabase.DB_VERSION,
    exportSchema = true,
)
abstract class StudyDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun studyPlanDao(): StudyPlanDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun dailyReviewDao(): DailyReviewDao

    companion object {
        const val DB_NAME = "studylog_archive.db"
        const val DB_VERSION = 1

        @Volatile
        private var instance: StudyDatabase? = null

        fun getInstance(context: Context): StudyDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(context: Context): StudyDatabase {
            return Room.databaseBuilder(
                context,
                StudyDatabase::class.java,
                DB_NAME,
            )
                // Explicit migrations only — NEVER fallbackToDestructiveMigration().
                .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
                .build()
        }
    }
}
