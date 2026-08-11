package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.ReviewRating
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class UserStats(
    val totalXp: Int = 0,
    val cefrLevel: CefrLevel = CefrLevel.A1,
    val cardsReviewed: Int = 0,
    val sessionsCompleted: Int = 0,
    val streakDays: Int = 1,
    val lastUpdated: Long = System.currentTimeMillis()
)

class UserStatsRepository(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences("user_stats_prefs", Context.MODE_PRIVATE)

    private val auth: FirebaseAuth? get() = FirebaseConfig.auth
    private val firestore: FirebaseFirestore? get() = FirebaseConfig.db

    private val _userStats = MutableStateFlow(
        UserStats(
            totalXp = prefs.getInt("total_xp", 0),
            cefrLevel = CefrLevel.fromXp(prefs.getInt("total_xp", 0)),
            cardsReviewed = prefs.getInt("cards_reviewed", 0),
            sessionsCompleted = prefs.getInt("sessions_completed", 0),
            streakDays = prefs.getInt("streak_days", 1)
        )
    )
    val userStats: StateFlow<UserStats> = _userStats.asStateFlow()

    private val _totalXp = MutableStateFlow(prefs.getInt("total_xp", 0))
    val totalXp: StateFlow<Int> = _totalXp.asStateFlow()

    private val _levelUpEvent = MutableSharedFlow<CefrLevel>(extraBufferCapacity = 1)
    val levelUpEvent: SharedFlow<CefrLevel> = _levelUpEvent.asSharedFlow()

    init {
        scope.launch {
            fetchStatsFromFirestore()
        }
    }

    /**
     * Award XP based on flashcard performance rating
     */
    fun awardFlashcardXp(rating: ReviewRating): Int {
        val xpGain = when (rating) {
            ReviewRating.EASY -> 10
            ReviewRating.GOOD -> 8
            ReviewRating.HARD -> 5
            ReviewRating.AGAIN -> 2
        }
        addXp(xpGain, cardIncrement = 1)
        return xpGain
    }

    /**
     * Award bonus XP based on session completion
     */
    fun awardSessionCompletionXp(
        cardsReviewed: Int,
        correctCount: Int,
        timeSpentMs: Long = 0L
    ): Int {
        val baseSessionBonus = 25
        val accuracyRatio = if (cardsReviewed > 0) correctCount.toFloat() / cardsReviewed else 1.0f
        val accuracyBonus = if (accuracyRatio >= 0.8f) 25 else 10
        val cardsBonus = cardsReviewed * 2
        val totalSessionXp = baseSessionBonus + accuracyBonus + cardsBonus

        addXp(totalSessionXp, sessionIncrement = 1)
        return totalSessionXp
    }

    /**
     * Add XP to total, calculate CEFR level changes, save locally and sync to Firestore
     */
    fun addXp(amount: Int, cardIncrement: Int = 0, sessionIncrement: Int = 0): Int {
        if (amount <= 0 && cardIncrement == 0 && sessionIncrement == 0) return _totalXp.value

        val currentStats = _userStats.value
        val oldXp = currentStats.totalXp
        val oldLevel = CefrLevel.fromXp(oldXp)

        val newXp = (oldXp + maxOf(0, amount))
        val newCardsReviewed = currentStats.cardsReviewed + cardIncrement
        val newSessionsCompleted = currentStats.sessionsCompleted + sessionIncrement
        val newLevel = CefrLevel.fromXp(newXp)

        prefs.edit()
            .putInt("total_xp", newXp)
            .putInt("cards_reviewed", newCardsReviewed)
            .putInt("sessions_completed", newSessionsCompleted)
            .apply()

        val updatedStats = currentStats.copy(
            totalXp = newXp,
            cefrLevel = newLevel,
            cardsReviewed = newCardsReviewed,
            sessionsCompleted = newSessionsCompleted,
            lastUpdated = System.currentTimeMillis()
        )

        _totalXp.value = newXp
        _userStats.value = updatedStats

        if (newLevel.ordinal > oldLevel.ordinal) {
            _levelUpEvent.tryEmit(newLevel)
        }

        scope.launch {
            syncStatsToFirestore(updatedStats)
        }

        return newXp
    }

    /**
     * Push user statistics and CEFR level to Firestore
     */
    suspend fun syncStatsToFirestore(stats: UserStats = _userStats.value): Boolean = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext false
        val uid = auth?.currentUser?.uid ?: return@withContext false

        try {
            val statsData = hashMapOf(
                "totalXp" to stats.totalXp,
                "cefrLevel" to stats.cefrLevel.code,
                "cefrLabel" to stats.cefrLevel.label,
                "cardsReviewed" to stats.cardsReviewed,
                "sessionsCompleted" to stats.sessionsCompleted,
                "streakDays" to stats.streakDays,
                "updatedAt" to System.currentTimeMillis()
            )

            db.collection("users").document(uid)
                .set(statsData, SetOptions.merge())
                .await()

            db.collection("users").document(uid)
                .collection("stats").document("userStats")
                .set(statsData, SetOptions.merge())
                .await()

            Log.d("UserStatsRepository", "Firestore XP & CEFR updated for $uid: totalXp=${stats.totalXp}, cefr=${stats.cefrLevel.code}")
            true
        } catch (e: Exception) {
            Log.e("UserStatsRepository", "Failed to sync stats to Firestore", e)
            false
        }
    }

    /**
     * Fetch user statistics from Firestore and update local state
     */
    suspend fun fetchStatsFromFirestore(): Boolean = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext false
        val uid = auth?.currentUser?.uid ?: return@withContext false

        try {
            val snapshot = db.collection("users").document(uid).get().await()
            if (snapshot.exists()) {
                val remoteXp = snapshot.getLong("totalXp")?.toInt() ?: 0
                val remoteCards = snapshot.getLong("cardsReviewed")?.toInt() ?: 0
                val remoteSessions = snapshot.getLong("sessionsCompleted")?.toInt() ?: 0

                val currentXp = _userStats.value.totalXp
                val maxXp = maxOf(remoteXp, currentXp)
                val newLevel = CefrLevel.fromXp(maxXp)

                val updatedCards = maxOf(remoteCards, _userStats.value.cardsReviewed)
                val updatedSessions = maxOf(remoteSessions, _userStats.value.sessionsCompleted)

                prefs.edit()
                    .putInt("total_xp", maxXp)
                    .putInt("cards_reviewed", updatedCards)
                    .putInt("sessions_completed", updatedSessions)
                    .apply()

                val updatedStats = _userStats.value.copy(
                    totalXp = maxXp,
                    cefrLevel = newLevel,
                    cardsReviewed = updatedCards,
                    sessionsCompleted = updatedSessions
                )
                _totalXp.value = maxXp
                _userStats.value = updatedStats
                true
            } else {
                syncStatsToFirestore()
                true
            }
        } catch (e: Exception) {
            Log.e("UserStatsRepository", "Failed to fetch stats from Firestore", e)
            false
        }
    }
}
