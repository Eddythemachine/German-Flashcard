package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ReviewRating {
    AGAIN,
    HARD,
    GOOD,
    EASY
}

@Entity(tableName = "review_logs")
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: Long,
    val deckId: Long,
    val rating: ReviewRating,
    val reviewedAt: Long = System.currentTimeMillis(),
    val durationMs: Long = 0L
)
