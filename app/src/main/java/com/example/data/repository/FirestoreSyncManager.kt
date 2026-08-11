package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.dao.DeckDao
import com.example.data.dao.FlashcardDao
import com.example.data.model.CardStatus
import com.example.data.model.DeckEntity
import com.example.data.model.FlashcardEntity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed class SyncState {
    object Idle : SyncState()
    object Syncing : SyncState()
    data class Success(val message: String, val timestamp: Long = System.currentTimeMillis()) : SyncState()
    data class Error(val error: String) : SyncState()
}

class FirestoreSyncManager(
    private val context: Context,
    private val deckDao: DeckDao,
    private val flashcardDao: FlashcardDao,
    private val authManager: FirebaseAuthManager
) {
    private val db: FirebaseFirestore? get() = FirebaseConfig.db

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    suspend fun syncLocalToCloud(): Boolean = withContext(Dispatchers.IO) {
        val firestore = db ?: run {
            _syncState.value = SyncState.Error("Cloud Firestore is unavailable")
            return@withContext false
        }
        val user = authManager.ensureAuthenticated() ?: return@withContext false
        val uid = user.uid

        try {
            _syncState.value = SyncState.Syncing

            val decks = deckDao.getAllUserDecksOnce()
            for (deck in decks) {
                val deckData = hashMapOf(
                    "id" to deck.id,
                    "name" to deck.name,
                    "folderName" to (deck.folderName ?: ""),
                    "isSystemDeck" to deck.isSystemDeck,
                    "systemDeckType" to (deck.systemDeckType?.name ?: ""),
                    "createdAt" to deck.createdAt,
                    "lastOpenedAt" to deck.lastOpenedAt,
                    "lastPracticedAt" to (deck.lastPracticedAt ?: 0L),
                    "lastPracticeIndex" to deck.lastPracticeIndex,
                    "lastListenIndex" to deck.lastListenIndex,
                    "updatedAt" to System.currentTimeMillis()
                )

                firestore.collection("users").document(uid)
                    .collection("decks").document(deck.id.toString())
                    .set(deckData, SetOptions.merge())
                    .await()

                val cards = flashcardDao.getCardsForDeckOnce(deck.id)
                val chapters = cards.groupBy { it.chapterIndex }
                for ((chIndex, chCards) in chapters) {
                    val chName = chCards.firstOrNull { !it.chapterName.isNullOrBlank() }?.chapterName ?: "Chapter ${chIndex + 1}"
                    val chData = hashMapOf(
                        "chapterIndex" to chIndex,
                        "name" to chName,
                        "cardCount" to chCards.size,
                        "updatedAt" to System.currentTimeMillis()
                    )
                    firestore.collection("users").document(uid)
                        .collection("decks").document(deck.id.toString())
                        .collection("chapters").document(chIndex.toString())
                        .set(chData, SetOptions.merge())
                        .await()
                }

                for (card in cards) {
                    val cardData = hashMapOf(
                        "id" to card.id,
                        "deckId" to card.deckId,
                        "germanQuestion" to card.germanQuestion,
                        "englishQuestion" to card.englishQuestion,
                        "germanAnswer" to card.germanAnswer,
                        "englishAnswer" to card.englishAnswer,
                        "chapterIndex" to card.chapterIndex,
                        "chapterName" to (card.chapterName ?: ""),
                        "sortOrder" to card.sortOrder,
                        "status" to card.status.name,
                        "easeFactor" to card.easeFactor,
                        "intervalDays" to card.intervalDays,
                        "reviewCount" to card.reviewCount,
                        "nextReviewTime" to card.nextReviewTime,
                        "lastReviewedTime" to card.lastReviewedTime,
                        "completedAt" to (card.completedAt ?: 0L),
                        "isFavorite" to card.isFavorite,
                        "isBookmarked" to card.isBookmarked,
                        "isRemember" to card.isRemember,
                        "isRecallDaily" to card.isRecallDaily,
                        "updatedAt" to System.currentTimeMillis()
                    )

                    firestore.collection("users").document(uid)
                        .collection("decks").document(deck.id.toString())
                        .collection("cards").document(card.id.toString())
                        .set(cardData, SetOptions.merge())
                        .await()
                }
            }

            _syncState.value = SyncState.Success("Synced ${decks.size} decks to cloud")
            true
        } catch (e: Exception) {
            Log.e("FirestoreSyncManager", "Error syncing to cloud", e)
            _syncState.value = SyncState.Error(e.message ?: "Failed to sync to Firestore")
            false
        }
    }

    suspend fun syncCloudToLocal(): Boolean = withContext(Dispatchers.IO) {
        val firestore = db ?: run {
            _syncState.value = SyncState.Error("Cloud Firestore is unavailable")
            return@withContext false
        }
        val user = authManager.ensureAuthenticated() ?: return@withContext false
        val uid = user.uid

        try {
            _syncState.value = SyncState.Syncing

            val decksSnapshot = firestore.collection("users").document(uid)
                .collection("decks")
                .get()
                .await()

            if (decksSnapshot.isEmpty) {
                _syncState.value = SyncState.Success("No cloud decks found")
                return@withContext true
            }

            for (deckDoc in decksSnapshot.documents) {
                val deckId = deckDoc.getLong("id") ?: continue
                val name = deckDoc.getString("name") ?: "Deck"
                val folderName = deckDoc.getString("folderName")?.ifEmpty { null }
                val createdAt = deckDoc.getLong("createdAt") ?: System.currentTimeMillis()
                val lastOpenedAt = deckDoc.getLong("lastOpenedAt") ?: System.currentTimeMillis()
                val lastPracticedAtRaw = deckDoc.getLong("lastPracticedAt")
                val lastPracticedAt = if (lastPracticedAtRaw != null && lastPracticedAtRaw > 0L) lastPracticedAtRaw else null
                val lastPracticeIndex = deckDoc.getLong("lastPracticeIndex")?.toInt() ?: 0
                val lastListenIndex = deckDoc.getLong("lastListenIndex")?.toInt() ?: 0

                val deckEntity = DeckEntity(
                    id = deckId,
                    name = name,
                    folderName = folderName,
                    createdAt = createdAt,
                    lastOpenedAt = lastOpenedAt,
                    lastPracticedAt = lastPracticedAt,
                    lastPracticeIndex = lastPracticeIndex,
                    lastListenIndex = lastListenIndex
                )
                deckDao.insertDeck(deckEntity)

                val cardsSnapshot = firestore.collection("users").document(uid)
                    .collection("decks").document(deckId.toString())
                    .collection("cards")
                    .get()
                    .await()

                val cardEntities = mutableListOf<FlashcardEntity>()
                for (cardDoc in cardsSnapshot.documents) {
                    val cardId = cardDoc.getLong("id") ?: continue
                    val germanQuestion = cardDoc.getString("germanQuestion") ?: ""
                    val englishQuestion = cardDoc.getString("englishQuestion") ?: ""
                    val germanAnswer = cardDoc.getString("germanAnswer") ?: ""
                    val englishAnswer = cardDoc.getString("englishAnswer") ?: ""
                    val chapterIndex = cardDoc.getLong("chapterIndex")?.toInt() ?: 0
                    val chapterName = cardDoc.getString("chapterName")?.ifEmpty { null }
                    val sortOrder = cardDoc.getLong("sortOrder")?.toInt() ?: 0
                    val statusStr = cardDoc.getString("status") ?: CardStatus.UNTOUCHED.name
                    val status = try { CardStatus.valueOf(statusStr) } catch (e: Exception) { CardStatus.UNTOUCHED }
                    val easeFactor = (cardDoc.getDouble("easeFactor") ?: 2.5).toFloat()
                    val intervalDays = cardDoc.getLong("intervalDays")?.toInt() ?: 0
                    val reviewCount = cardDoc.getLong("reviewCount")?.toInt() ?: 0
                    val nextReviewTime = cardDoc.getLong("nextReviewTime") ?: 0L
                    val lastReviewedTime = cardDoc.getLong("lastReviewedTime") ?: 0L
                    val completedAtRaw = cardDoc.getLong("completedAt")
                    val completedAt = if (completedAtRaw != null && completedAtRaw > 0L) completedAtRaw else null
                    val isFavorite = cardDoc.getBoolean("isFavorite") ?: false
                    val isBookmarked = cardDoc.getBoolean("isBookmarked") ?: false
                    val isRemember = cardDoc.getBoolean("isRemember") ?: false
                    val isRecallDaily = cardDoc.getBoolean("isRecallDaily") ?: false

                    cardEntities.add(
                        FlashcardEntity(
                            id = cardId,
                            deckId = deckId,
                            germanQuestion = germanQuestion,
                            englishQuestion = englishQuestion,
                            germanAnswer = germanAnswer,
                            englishAnswer = englishAnswer,
                            chapterIndex = chapterIndex,
                            chapterName = chapterName,
                            sortOrder = sortOrder,
                            status = status,
                            easeFactor = easeFactor,
                            intervalDays = intervalDays,
                            reviewCount = reviewCount,
                            nextReviewTime = nextReviewTime,
                            lastReviewedTime = lastReviewedTime,
                            completedAt = completedAt,
                            isFavorite = isFavorite,
                            isBookmarked = isBookmarked,
                            isRemember = isRemember,
                            isRecallDaily = isRecallDaily
                        )
                    )
                }

                if (cardEntities.isNotEmpty()) {
                    flashcardDao.insertCards(cardEntities)
                }
            }

            _syncState.value = SyncState.Success("Cloud data downloaded successfully")
            true
        } catch (e: Exception) {
            Log.e("FirestoreSyncManager", "Error syncing from cloud", e)
            _syncState.value = SyncState.Error(e.message ?: "Failed to load from Firestore")
            false
        }
    }
}
