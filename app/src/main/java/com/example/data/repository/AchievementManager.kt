package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.Achievement
import com.example.data.model.AchievementCategory
import com.example.data.model.AchievementRarity
import com.example.data.model.AchievementUserStats
import com.example.data.model.MatrixAchievementGenerator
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AchievementManager private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = appContext.getSharedPreferences("achievements_prefs", Context.MODE_PRIVATE)
    private val xpManager = XpAndCefrManager(appContext)

    private val auth: FirebaseAuth? get() = FirebaseConfig.auth
    private val firestore: FirebaseFirestore? get() = FirebaseConfig.db

    private val _unlockedToastEvent = MutableSharedFlow<Achievement>(extraBufferCapacity = 10)
    val unlockedToastEvent: SharedFlow<Achievement> = _unlockedToastEvent.asSharedFlow()

    private val _unlockedIds = MutableStateFlow<Set<String>>(emptySet())
    val unlockedIds: StateFlow<Set<String>> = _unlockedIds.asStateFlow()

    private val _achievements = MutableStateFlow<List<Achievement>>(emptyList())
    val achievements: StateFlow<List<Achievement>> = _achievements.asStateFlow()

    init {
        loadUnlockedIds()
        refreshAchievements()
        scope.launch {
            fetchAchievementsFromFirestore()
        }
    }

    private fun loadUnlockedIds() {
        val allKeys = prefs.all.keys
        val unlocked = allKeys.filter { it.startsWith("unlocked_") && !it.startsWith("unlocked_date_") }
            .map { it.removePrefix("unlocked_") }
            .filter { prefs.getBoolean("unlocked_$it", false) }
            .toSet()
        _unlockedIds.value = unlocked
    }

    fun getUserStats(): AchievementUserStats {
        val userStats = xpManager.userStats.value
        return AchievementUserStats(
            streakDays = userStats.streakDays,
            totalReviewsCount = userStats.cardsReviewed,
            dailyReviewsCount = prefs.getInt("daily_reviews_count", prefs.getInt("today_reviews_count", 0)),
            learnedCardsCount = prefs.getInt("learned_cards_count", (userStats.cardsReviewed / 2).coerceAtLeast(0)),
            pronunciationCount = prefs.getInt("SPEAK_UP_COUNT", 0),
            dictationCount = prefs.getInt("SHARP_EARS_COUNT", 0),
            typistCount = prefs.getInt("TYPIST_COUNT", 0),
            audioCount = prefs.getInt("AUDIO_COUNT", 0)
        )
    }

    fun getUnlockedDateMap(): Map<String, String> {
        val map = mutableMapOf<String, String>()
        _unlockedIds.value.forEach { id ->
            prefs.getString("unlocked_date_$id", null)?.let { dateStr ->
                map[id] = dateStr
            }
        }
        return map
    }

    /**
     * Re-generates snapshot of currently unlocked / in-progress initial achievements
     */
    fun refreshAchievements() {
        val unlockedSet = _unlockedIds.value
        val dateMap = getUnlockedDateMap()
        val stats = getUserStats()

        // Generate top 200 priority badges for initial fast state flow
        val snapshot = (0 until 200).map { idx ->
            MatrixAchievementGenerator.getAchievementByIndex(idx, unlockedSet, dateMap, stats)
        }
        _achievements.value = snapshot
    }

    /**
     * Lazily evaluates and retrieves achievements for any page/range up to 6,000 items
     */
    fun getAchievementsPage(page: Int, pageSize: Int = 50): List<Achievement> {
        val unlockedSet = _unlockedIds.value
        val dateMap = getUnlockedDateMap()
        val stats = getUserStats()

        val startIdx = (page * pageSize).coerceIn(0, MatrixAchievementGenerator.TOTAL_MATRIX_COUNT - 1)
        val endIdx = ((page + 1) * pageSize).coerceAtMost(MatrixAchievementGenerator.TOTAL_MATRIX_COUNT)

        return (startIdx until endIdx).map { idx ->
            MatrixAchievementGenerator.getAchievementByIndex(idx, unlockedSet, dateMap, stats)
        }
    }

    /**
     * Retrieves all 6,000 matrix achievements in a thread-safe sequence
     */
    fun getAll6000Achievements(): List<Achievement> {
        val unlockedSet = _unlockedIds.value
        val dateMap = getUnlockedDateMap()
        val stats = getUserStats()

        return (0 until MatrixAchievementGenerator.TOTAL_MATRIX_COUNT).map { idx ->
            MatrixAchievementGenerator.getAchievementByIndex(idx, unlockedSet, dateMap, stats)
        }
    }

    fun unlockAchievement(id: String) {
        if (_unlockedIds.value.contains(id)) return

        val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
        prefs.edit()
            .putBoolean("unlocked_$id", true)
            .putString("unlocked_date_$id", dateStr)
            .apply()

        val updatedSet = _unlockedIds.value + id
        _unlockedIds.value = updatedSet

        val stats = getUserStats()
        val dateMap = getUnlockedDateMap()

        // Lookup unlocked achievement definition
        val unlockedAchievement = (0 until MatrixAchievementGenerator.TOTAL_MATRIX_COUNT)
            .asSequence()
            .map { idx -> MatrixAchievementGenerator.getAchievementByIndex(idx, updatedSet, dateMap, stats) }
            .find { it.id == id } ?: Achievement(
                id = id,
                icon = "🏆",
                name = id.replace("_", " "),
                category = AchievementCategory.ALL,
                condition = "Unlocked milestone",
                isUnlocked = true,
                unlockedDate = dateStr
            )

        // Award XP
        if (unlockedAchievement.xpReward > 0) {
            xpManager.addXp(unlockedAchievement.xpReward)
        }

        // Notify UI overlay toast
        _unlockedToastEvent.tryEmit(unlockedAchievement)

        // Refresh flow
        refreshAchievements()

        // Sync to cloud Firestore
        scope.launch {
            syncAchievementToFirestore(unlockedAchievement)
        }
    }

    fun checkTimeBasedAchievements() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (hour in 0..4) {
            unlockAchievement("NIGHT_OWL")
        } else if (hour in 5..6) {
            unlockAchievement("EARLY_BIRD")
        }
    }

    fun checkStreakAchievements(streakDays: Int) {
        if (streakDays >= 7) unlockAchievement("ON_FIRE")
        if (streakDays >= 30) unlockAchievement("DIAMOND_STREAK")

        // Auto-check streak matrix tiers
        for (tier in 1..100) {
            val targetDays = when {
                tier <= 10 -> tier * 2
                tier <= 30 -> 20 + (tier - 10) * 5
                tier <= 70 -> 120 + (tier - 30) * 10
                else -> 520 + (tier - 70) * 15
            }
            if (streakDays >= targetDays) {
                unlockAchievement("STREAK_TIER_$tier")
            } else {
                break
            }
        }
    }

    fun checkCefrAchievements(cefrLevel: CefrLevel) {
        if (cefrLevel.ordinal >= CefrLevel.B1.ordinal) unlockAchievement("GRADUATE")
        if (cefrLevel.ordinal >= CefrLevel.C2.ordinal) unlockAchievement("MEISTER")
    }

    fun checkLearnedCardsAchievement(learnedCount: Int) {
        if (learnedCount >= 500) unlockAchievement("MEMORY_PALACE")

        for (tier in 1..100) {
            val target = tier * 10
            if (learnedCount >= target) {
                unlockAchievement("MASTERY_TIER_$tier")
            } else {
                break
            }
        }
    }

    fun incrementCounter(key: String, target: Int, achievementId: String) {
        val current = prefs.getInt(key, 0) + 1
        prefs.edit().putInt(key, current).apply()
        if (current >= target) {
            unlockAchievement(achievementId)
        }
        refreshAchievements()
    }

    fun getCounter(key: String): Int = prefs.getInt(key, 0)

    private suspend fun syncAchievementToFirestore(achievement: Achievement) = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext
        val uid = auth?.currentUser?.uid ?: return@withContext

        try {
            val data = hashMapOf(
                "id" to achievement.id,
                "name" to achievement.name,
                "icon" to achievement.icon,
                "condition" to achievement.condition,
                "isUnlocked" to achievement.isUnlocked,
                "unlockedDate" to achievement.unlockedDate,
                "unlockedAt" to System.currentTimeMillis()
            )

            db.collection("users").document(uid)
                .collection("achievements").document(achievement.id)
                .set(data, SetOptions.merge())
                .await()

            val unlockedList = _unlockedIds.value.toList()
            db.collection("users").document(uid)
                .set(mapOf("unlockedAchievements" to unlockedList), SetOptions.merge())
                .await()

            Log.d("AchievementManager", "Synced achievement ${achievement.id} to Firestore for user $uid")
        } catch (e: Exception) {
            Log.e("AchievementManager", "Error syncing achievement ${achievement.id} to Firestore", e)
        }
    }

    private suspend fun fetchAchievementsFromFirestore() = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext
        val uid = auth?.currentUser?.uid ?: return@withContext

        try {
            val snapshot = db.collection("users").document(uid)
                .collection("achievements").get().await()

            if (!snapshot.isEmpty) {
                var updatedAny = false
                snapshot.documents.forEach { doc ->
                    val id = doc.getString("id") ?: doc.id
                    val isUnlocked = doc.getBoolean("isUnlocked") ?: false
                    val unlockedDate = doc.getString("unlockedDate") ?: "Unlocked"

                    if (isUnlocked && !prefs.getBoolean("unlocked_$id", false)) {
                        prefs.edit()
                            .putBoolean("unlocked_$id", true)
                            .putString("unlocked_date_$id", unlockedDate)
                            .apply()
                        updatedAny = true
                    }
                }
                if (updatedAny) {
                    loadUnlockedIds()
                    refreshAchievements()
                }
            }
        } catch (e: Exception) {
            Log.e("AchievementManager", "Error fetching achievements from Firestore", e)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AchievementManager? = null

        fun getInstance(context: Context): AchievementManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AchievementManager(context.applicationContext).also { INSTANCE = it }
            }
        }

        operator fun invoke(context: Context): AchievementManager = getInstance(context)
    }
}
