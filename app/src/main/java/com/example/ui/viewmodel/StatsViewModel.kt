package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.ReviewLogEntity
import com.example.data.model.ReviewRating
import com.example.data.repository.FlashcardRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class RatingBreakdown(
    val againCount: Int = 0,
    val hardCount: Int = 0,
    val goodCount: Int = 0,
    val easyCount: Int = 0
)

data class DailyActivity(
    val dayLabel: String,
    val count: Int,
    val timestamp: Long
)

data class WeeklyMasteryData(
    val dayLabel: String,
    val cardsReviewed: Int,
    val cardsLearned: Int,
    val timestamp: Long
)

data class StatsUiState(
    val totalReviewedAllTime: Int = 0,
    val currentStreakDays: Int = 1,
    val longestStreakDays: Int = 1,
    val cardsMastered: Int = 0,
    val totalCards: Int = 0,
    val accuracyPercentage: Int = 0,
    val ratingBreakdown: RatingBreakdown = RatingBreakdown(),
    val last7DaysActivity: List<DailyActivity> = emptyList(),
    val weeklyMasteryProgress: List<WeeklyMasteryData> = emptyList(),
    val activityHeatmap: List<Boolean> = emptyList() // 35 days (5 weeks x 7 days)
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    val repository = FlashcardRepository(db.deckDao(), db.flashcardDao(), db.reviewLogDao())

    val userDecks = repository.allUserDecks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val statsState: StateFlow<StatsUiState> = repository.getAllReviewLogs()
        .map { logs ->
            calculateStats(logs)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatsUiState())

    private fun calculateStats(logs: List<ReviewLogEntity>): StatsUiState {
        val totalReviews = logs.size

        var again = 0
        var hard = 0
        var good = 0
        var easy = 0

        logs.forEach { log ->
            when (log.rating) {
                ReviewRating.AGAIN -> again++
                ReviewRating.HARD -> hard++
                ReviewRating.GOOD -> good++
                ReviewRating.EASY -> easy++
            }
        }

        val accuracy = if (totalReviews > 0) {
            (((good + easy).toDouble() / totalReviews.toDouble()) * 100).toInt()
        } else {
            0
        }

        // Calculate 7 days activity & weekly mastery (cards reviewed vs cards learned)
        val cal = Calendar.getInstance()
        val daysList = mutableListOf<DailyActivity>()
        val masteryList = mutableListOf<WeeklyMasteryData>()
        val dayLabels = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

        for (i in 6 downTo 0) {
            val date = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -i) }
            val dayStart = date.apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }.timeInMillis
            val dayEnd = dayStart + TimeUnit.DAYS.toMillis(1)

            val dayLogs = logs.filter { it.reviewedAt in dayStart until dayEnd }
            val count = dayLogs.size
            val learnedCount = dayLogs.count { it.rating == ReviewRating.GOOD || it.rating == ReviewRating.EASY }

            val label = dayLabels[date.get(Calendar.DAY_OF_WEEK) - 1]
            daysList.add(DailyActivity(label, count, dayStart))
            masteryList.add(WeeklyMasteryData(label, count, learnedCount, dayStart))
        }

        // Calculate 35 days heatmap grid
        val heatmap = mutableListOf<Boolean>()
        for (i in 34 downTo 0) {
            val date = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -i) }
            val dayStart = date.apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }.timeInMillis
            val dayEnd = dayStart + TimeUnit.DAYS.toMillis(1)
            val hasActivity = logs.any { it.reviewedAt in dayStart until dayEnd }
            heatmap.add(hasActivity)
        }

        val streak = calculateCurrentStreak(logs)

        return StatsUiState(
            totalReviewedAllTime = totalReviews,
            currentStreakDays = streak.coerceAtLeast(1),
            longestStreakDays = streak.coerceAtLeast(1),
            accuracyPercentage = accuracy,
            ratingBreakdown = RatingBreakdown(again, hard, good, easy),
            last7DaysActivity = daysList,
            weeklyMasteryProgress = masteryList,
            activityHeatmap = heatmap
        )
    }

    private fun calculateCurrentStreak(logs: List<ReviewLogEntity>): Int {
        if (logs.isEmpty()) return 1
        var streak = 0
        var checkCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }

        while (true) {
            val dayStart = checkCal.timeInMillis
            val dayEnd = dayStart + TimeUnit.DAYS.toMillis(1)
            val activityOnDay = logs.any { it.reviewedAt in dayStart until dayEnd }

            if (activityOnDay) {
                streak++
                checkCal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                if (streak == 0) {
                    // Check yesterday
                    checkCal.add(Calendar.DAY_OF_YEAR, -1)
                    val yestStart = checkCal.timeInMillis
                    val yestEnd = yestStart + TimeUnit.DAYS.toMillis(1)
                    val activityYest = logs.any { it.reviewedAt in yestStart until yestEnd }
                    if (activityYest) {
                        streak++
                        checkCal.add(Calendar.DAY_OF_YEAR, -1)
                    } else break
                } else break
            }
        }
        return streak.coerceAtLeast(1)
    }
}
