package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Context.streakDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_study_streak")

data class StreakInfo(
    val currentStreak: Int,
    val bestStreak: Int,
    val lastStudyDate: String?, // "yyyy-MM-dd"
    val isStudiedToday: Boolean
)

class StreakDataStoreManager(private val context: Context) {

    companion object {
        private val KEY_CURRENT_STREAK = intPreferencesKey("current_streak")
        private val KEY_BEST_STREAK = intPreferencesKey("best_streak")
        private val KEY_LAST_STUDY_DATE = stringPreferencesKey("last_study_date")

        private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        fun getTodayString(): String {
            return dateFormat.format(Date())
        }

        fun getYesterdayString(): String {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -1)
            return dateFormat.format(calendar.time)
        }
    }

    val streakInfoFlow: Flow<StreakInfo> = context.streakDataStore.data.map { prefs ->
        val currentStreak = prefs[KEY_CURRENT_STREAK] ?: 0
        val bestStreak = prefs[KEY_BEST_STREAK] ?: 0
        val lastStudyDate = prefs[KEY_LAST_STUDY_DATE]

        val today = getTodayString()
        val yesterday = getYesterdayString()

        val isToday = (lastStudyDate == today)
        val isYesterday = (lastStudyDate == yesterday)

        // Evaluate actual streak based on missed days
        val activeStreak = when {
            isToday -> currentStreak
            isYesterday -> currentStreak
            else -> 0 // Missed more than 1 day
        }

        StreakInfo(
            currentStreak = activeStreak,
            bestStreak = maxOf(bestStreak, activeStreak),
            lastStudyDate = lastStudyDate,
            isStudiedToday = isToday
        )
    }

    suspend fun recordStudyActivity(): StreakInfo {
        var updatedInfo = StreakInfo(1, 1, getTodayString(), true)

        context.streakDataStore.edit { prefs ->
            val storedStreak = prefs[KEY_CURRENT_STREAK] ?: 0
            val storedBest = prefs[KEY_BEST_STREAK] ?: 0
            val lastDate = prefs[KEY_LAST_STUDY_DATE]

            val today = getTodayString()
            val yesterday = getYesterdayString()

            val newStreak: Int
            if (lastDate == today) {
                // Already studied today
                newStreak = if (storedStreak == 0) 1 else storedStreak
            } else if (lastDate == yesterday) {
                // Studied yesterday, consecutive day!
                newStreak = storedStreak + 1
            } else {
                // Missed a day or first time
                newStreak = 1
            }

            val newBest = maxOf(storedBest, newStreak)

            prefs[KEY_CURRENT_STREAK] = newStreak
            prefs[KEY_BEST_STREAK] = newBest
            prefs[KEY_LAST_STUDY_DATE] = today

            updatedInfo = StreakInfo(
                currentStreak = newStreak,
                bestStreak = newBest,
                lastStudyDate = today,
                isStudiedToday = true
            )
        }

        return updatedInfo
    }
}
