package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SystemDeckType {
    FAVORITES,
    BOOKMARKS,
    REMEMBER,
    RECALL_DAILY
}

@Entity(tableName = "decks")
data class DeckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isSystemDeck: Boolean = false,
    val systemDeckType: SystemDeckType? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastPracticedAt: Long? = null,
    val lastOpenedAt: Long = System.currentTimeMillis(),
    val lastPracticeIndex: Int = 0,
    val lastListenIndex: Int = 0,
    val folderName: String? = null
)
