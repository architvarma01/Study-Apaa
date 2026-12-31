package com.example.data.local

import androidx.room.migration.Migration

/**
 * Explicit Room Migration Registry.
 *
 * StudyLog NEVER uses fallbackToDestructiveMigration(), protecting 1–1.5+ years of archive data.
 * Whenever StudyDatabase.DB_VERSION is incremented:
 *  1. Add a tested Migration(from, to) object below.
 *  2. Register it in [ALL_MIGRATIONS].
 *  3. Keep the exported JSON schema under app/schemas/ committed in git.
 *
 * Example template for future v1 -> v2 schema evolution:
 * ```kotlin
 * val MIGRATION_1_2 = object : Migration(1, 2) {
 *     override fun migrate(db: SupportSQLiteDatabase) {
 *         db.execSQL("ALTER TABLE study_sessions ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
 *     }
 * }
 * ```
 */
object DatabaseMigrations {
    val ALL_MIGRATIONS: Array<Migration> = emptyArray()
}
