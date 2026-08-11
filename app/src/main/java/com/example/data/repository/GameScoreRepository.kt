package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.GameScoreRecord
import com.example.data.model.GameType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class GameScoreRepository(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences("game_scores_prefs", Context.MODE_PRIVATE)

    private val auth: FirebaseAuth? get() = FirebaseConfig.auth
    private val firestore: FirebaseFirestore? get() = FirebaseConfig.db

    private val _scores = MutableStateFlow<Map<String, GameScoreRecord>>(emptyMap())
    val scores: StateFlow<Map<String, GameScoreRecord>> = _scores.asStateFlow()

    init {
        loadLocalScores()
        scope.launch {
            syncScoresFromFirestore()
        }
    }

    private fun loadLocalScores() {
        val map = mutableMapOf<String, GameScoreRecord>()
        GameType.entries.forEach { gameType ->
            val id = gameType.id
            val highScore = prefs.getInt("${id}_high_score", 0)
            val lastScore = prefs.getInt("${id}_last_score", 0)
            val gamesPlayed = prefs.getInt("${id}_games_played", 0)
            val bestStreak = prefs.getInt("${id}_best_streak", 0)
            val bestAccuracy = prefs.getInt("${id}_best_accuracy", 0)
            val dateOfHighScore = prefs.getLong("${id}_date_high_score", System.currentTimeMillis())

            val historyString = prefs.getString("${id}_score_history", "") ?: ""
            val historyList = if (historyString.isNotBlank()) {
                historyString.split(",").mapNotNull { it.toIntOrNull() }
            } else emptyList()

            map[id] = GameScoreRecord(
                gameId = id,
                highScore = highScore,
                lastScore = lastScore,
                gamesPlayed = gamesPlayed,
                bestStreak = bestStreak,
                bestAccuracyPct = bestAccuracy,
                scoreHistory = historyList,
                dateOfHighScore = dateOfHighScore
            )
        }
        _scores.value = map
    }

    suspend fun saveGameScore(
        gameType: GameType,
        score: Int,
        accuracyPct: Int = 0,
        streak: Int = 0
    ): GameScoreRecord = withContext(Dispatchers.IO) {
        val id = gameType.id
        val current = _scores.value[id] ?: GameScoreRecord(gameId = id)

        val newHighScore = maxOf(current.highScore, score)
        val newBestStreak = maxOf(current.bestStreak, streak)
        val newBestAccuracy = maxOf(current.bestAccuracyPct, accuracyPct)
        val newGamesPlayed = current.gamesPlayed + 1
        val dateOfHighScore = if (score >= current.highScore) System.currentTimeMillis() else current.dateOfHighScore

        // Keep last 5 scores
        val newHistory = (current.scoreHistory + score).takeLast(5)

        val updatedRecord = GameScoreRecord(
            gameId = id,
            highScore = newHighScore,
            lastScore = score,
            gamesPlayed = newGamesPlayed,
            bestStreak = newBestStreak,
            bestAccuracyPct = newBestAccuracy,
            scoreHistory = newHistory,
            dateOfHighScore = dateOfHighScore,
            updatedAt = System.currentTimeMillis()
        )

        // Save local
        prefs.edit()
            .putInt("${id}_high_score", newHighScore)
            .putInt("${id}_last_score", score)
            .putInt("${id}_games_played", newGamesPlayed)
            .putInt("${id}_best_streak", newBestStreak)
            .putInt("${id}_best_accuracy", newBestAccuracy)
            .putLong("${id}_date_high_score", dateOfHighScore)
            .putString("${id}_score_history", newHistory.joinToString(","))
            .apply()

        val updatedMap = _scores.value.toMutableMap()
        updatedMap[id] = updatedRecord
        _scores.value = updatedMap

        // Sync to Firestore asynchronously
        scope.launch {
            pushScoreToFirestore(updatedRecord)
        }

        updatedRecord
    }

    private suspend fun pushScoreToFirestore(record: GameScoreRecord) = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext
        val uid = auth?.currentUser?.uid ?: return@withContext

        try {
            val scoreData = hashMapOf(
                "gameId" to record.gameId,
                "highScore" to record.highScore,
                "lastScore" to record.lastScore,
                "gamesPlayed" to record.gamesPlayed,
                "bestStreak" to record.bestStreak,
                "bestAccuracyPct" to record.bestAccuracyPct,
                "scoreHistory" to record.scoreHistory,
                "dateOfHighScore" to record.dateOfHighScore,
                "updatedAt" to record.updatedAt
            )

            db.collection("users").document(uid)
                .collection("gameScores").document(record.gameId)
                .set(scoreData, SetOptions.merge())
                .await()
        } catch (e: Exception) {
            Log.e("GameScoreRepository", "Error pushing game score to Firestore", e)
        }
    }

    suspend fun syncScoresFromFirestore() = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext
        val uid = auth?.currentUser?.uid ?: return@withContext

        try {
            val snapshot = db.collection("users").document(uid)
                .collection("gameScores")
                .get()
                .await()

            if (!snapshot.isEmpty) {
                val map = _scores.value.toMutableMap()
                for (doc in snapshot.documents) {
                    val gameId = doc.getString("gameId") ?: doc.id
                    val highScore = doc.getLong("highScore")?.toInt() ?: 0
                    val lastScore = doc.getLong("lastScore")?.toInt() ?: 0
                    val gamesPlayed = doc.getLong("gamesPlayed")?.toInt() ?: 0
                    val bestStreak = doc.getLong("bestStreak")?.toInt() ?: 0
                    val bestAccuracy = doc.getLong("bestAccuracyPct")?.toInt() ?: 0
                    val dateOfHighScore = doc.getLong("dateOfHighScore") ?: System.currentTimeMillis()
                    val historyList = (doc.get("scoreHistory") as? List<*>)?.mapNotNull { (it as? Long)?.toInt() } ?: emptyList()

                    val cloudRecord = GameScoreRecord(
                        gameId = gameId,
                        highScore = highScore,
                        lastScore = lastScore,
                        gamesPlayed = gamesPlayed,
                        bestStreak = bestStreak,
                        bestAccuracyPct = bestAccuracy,
                        scoreHistory = historyList,
                        dateOfHighScore = dateOfHighScore
                    )

                    val localRecord = map[gameId]
                    if (localRecord == null || cloudRecord.highScore > localRecord.highScore) {
                        map[gameId] = cloudRecord
                        prefs.edit()
                            .putInt("${gameId}_high_score", cloudRecord.highScore)
                            .putInt("${gameId}_last_score", cloudRecord.lastScore)
                            .putInt("${gameId}_games_played", cloudRecord.gamesPlayed)
                            .putInt("${gameId}_best_streak", cloudRecord.bestStreak)
                            .putInt("${gameId}_best_accuracy", cloudRecord.bestAccuracyPct)
                            .putLong("${gameId}_date_high_score", cloudRecord.dateOfHighScore)
                            .putString("${gameId}_score_history", cloudRecord.scoreHistory.joinToString(","))
                            .apply()
                    }
                }
                _scores.value = map
            }
        } catch (e: Exception) {
            Log.e("GameScoreRepository", "Error syncing game scores from Firestore", e)
        }
    }
}
