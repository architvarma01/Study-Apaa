package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_reviews")
data class DailyReviewEntity(
    @PrimaryKey
    val reviewDate: String,
    val mood: Int,
    val keyWin: String,
    val blockerTag: String = "None",
    val notes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)
