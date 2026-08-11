package com.example.data.repository

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CefrLevel(
    val code: String,
    val label: String,
    val color: Color,
    val minXp: Int,
    val maxXp: Int
) {
    A1("A1", "A1 Beginner", Color(0xFF9CA3AF), 0, 499),
    A2("A2", "A2 Elementary", Color(0xFF10B981), 500, 1499),
    B1("B1", "B1 Intermediate", Color(0xFF14B8A6), 1500, 3499),
    B2("B2", "B2 Upper Intermediate", Color(0xFF3B82F6), 3500, 6999),
    C1("C1", "C1 Advanced", Color(0xFFA855F7), 7000, 12999),
    C2("C2", "C2 Mastery", Color(0xFFF59E0B), 13000, Int.MAX_VALUE);

    companion object {
        fun fromXp(xp: Int): CefrLevel {
            return entries.lastOrNull { xp >= it.minXp } ?: A1
        }
    }
}

class XpAndCefrManager(context: Context) {
    val repository = UserStatsRepository(context)

    val totalXp: StateFlow<Int> = repository.totalXp
    val levelUpEvent: SharedFlow<CefrLevel> = repository.levelUpEvent
    val userStats: StateFlow<UserStats> = repository.userStats

    fun addXp(amount: Int): Int {
        return repository.addXp(amount)
    }

    fun awardFlashcardXp(rating: com.example.data.model.ReviewRating): Int {
        return repository.awardFlashcardXp(rating)
    }

    fun awardSessionCompletionXp(cardsReviewed: Int, correctCount: Int, timeSpentMs: Long = 0L): Int {
        return repository.awardSessionCompletionXp(cardsReviewed, correctCount, timeSpentMs)
    }

    fun getLevel(): CefrLevel = CefrLevel.fromXp(totalXp.value)

    fun getNextLevelXpProgress(): Pair<Int, Int> {
        val currentLevel = getLevel()
        val xp = totalXp.value
        if (currentLevel == CefrLevel.C2) {
            return Pair(xp, xp)
        }
        val currentLevelBase = currentLevel.minXp
        val nextLevelThreshold = currentLevel.maxXp + 1
        val xpInCurrentLevel = xp - currentLevelBase
        val xpNeededForCurrentLevel = nextLevelThreshold - currentLevelBase
        return Pair(xpInCurrentLevel, xpNeededForCurrentLevel)
    }
}
