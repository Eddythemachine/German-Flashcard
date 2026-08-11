package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class CardStatus {
    UNTOUCHED,
    IN_PROGRESS,
    LEARNED
}

@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["deckId"])]
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val germanQuestion: String,
    val englishQuestion: String,
    val germanAnswer: String,
    val englishAnswer: String,
    val isFavorite: Boolean = false,
    val isBookmarked: Boolean = false,
    val isRemember: Boolean = false,
    val isRecallDaily: Boolean = false,
    val status: CardStatus = CardStatus.UNTOUCHED,
    val reviewCount: Int = 0,
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val nextReviewTime: Long = System.currentTimeMillis(),
    val lastReviewedTime: Long? = null,
    val completedAt: Long? = null,
    val chapterIndex: Int = 0,
    val chapterName: String? = null,
    val sortOrder: Int = 0,
    val repetitions: Int = 0,
    val failCount: Int = 0
)
