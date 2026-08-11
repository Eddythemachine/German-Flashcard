package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.dao.DeckCardStats
import com.example.data.database.AppDatabase
import com.example.data.model.DeckEntity
import com.example.data.model.FlashcardEntity
import com.example.data.repository.FirebaseAuthManager
import com.example.data.repository.FlashcardRepository
import com.example.data.repository.FirestoreSyncManager
import com.example.data.repository.StreakDataStoreManager
import com.example.data.repository.StreakInfo
import com.example.data.repository.XpAndCefrManager
import com.example.data.repository.AchievementManager
import com.example.utils.CsvParser
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

import java.util.concurrent.ConcurrentHashMap

class DeckViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    val repository = FlashcardRepository(db.deckDao(), db.flashcardDao(), db.reviewLogDao())
    val authManager = FirebaseAuthManager(application)
    val syncManager = FirestoreSyncManager(application, db.deckDao(), db.flashcardDao(), authManager)
    val streakManager = StreakDataStoreManager(application)
    val xpManager = XpAndCefrManager(application)
    val achievementManager = AchievementManager(application)

    val streakInfo: StateFlow<StreakInfo> = streakManager.streakInfoFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            StreakInfo(currentStreak = 0, bestStreak = 0, lastStudyDate = null, isStudiedToday = false)
        )

    val dueCards: StateFlow<List<FlashcardEntity>> = repository.getDueCardsAllDecks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weakCards: StateFlow<List<FlashcardEntity>> = repository.weakCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalXp: StateFlow<Int> = xpManager.totalXp

    fun recordStudyActivity() {
        viewModelScope.launch {
            streakManager.recordStudyActivity()
        }
    }

    init {
        viewModelScope.launch {
            authManager.ensureAuthenticated()
            syncManager.syncCloudToLocal()
        }
    }

    fun syncToCloud() {
        viewModelScope.launch {
            syncManager.syncLocalToCloud()
        }
    }

    private val deckStatsCache = ConcurrentHashMap<Long, StateFlow<DeckCardStats>>()

    val userDecks: StateFlow<List<DeckEntity>> = repository.allUserDecks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteCards: StateFlow<List<FlashcardEntity>> = repository.favoriteCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarkedCards: StateFlow<List<FlashcardEntity>> = repository.bookmarkedCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rememberCards: StateFlow<List<FlashcardEntity>> = repository.rememberCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recallDailyCards: StateFlow<List<FlashcardEntity>> = repository.recallDailyCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedCards: StateFlow<List<FlashcardEntity>> = repository.completedCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalCards: StateFlow<Int> = repository.totalCardCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val masteredCards: StateFlow<Int> = repository.masteredCardCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun getDeckStats(deckId: Long): StateFlow<DeckCardStats> {
        return deckStatsCache.getOrPut(deckId) {
            repository.getStatsForDeck(deckId)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = DeckCardStats(total = 0, learned = 0, untouched = 0, inProgress = 0)
                )
        }
    }

    fun getCardsForDeck(deckId: Long): StateFlow<List<FlashcardEntity>> {
        return repository.getCardsForDeck(deckId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    fun getCompletedCardsForDeck(deckId: Long): StateFlow<List<FlashcardEntity>> {
        return repository.getCompletedCardsForDeck(deckId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    fun searchCards(query: String): kotlinx.coroutines.flow.Flow<List<FlashcardEntity>> {
        return repository.searchCards(query)
    }

    fun createDeck(name: String, folderName: String? = null, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.createDeck(name, folderName)
            onCreated(id)
        }
    }

    fun setDeckFolder(deckId: Long, folderName: String?) {
        viewModelScope.launch {
            repository.setDeckFolder(deckId, folderName)
        }
    }

    fun setDecksFolder(deckIds: List<Long>, folderName: String?) {
        viewModelScope.launch {
            repository.setDecksFolder(deckIds, folderName)
        }
    }

    fun markDeckOpened(deckId: Long) {
        viewModelScope.launch {
            repository.markDeckOpened(deckId)
        }
    }

    fun renameFolder(oldFolderName: String, newFolderName: String) {
        viewModelScope.launch {
            repository.renameFolder(oldFolderName, newFolderName)
        }
    }

    fun deleteFolder(folderName: String) {
        viewModelScope.launch {
            repository.deleteFolder(folderName)
        }
    }

    fun renameDeck(deckId: Long, newName: String) {
        viewModelScope.launch {
            repository.renameDeck(deckId, newName)
        }
    }

    fun deleteDeck(deckId: Long) {
        viewModelScope.launch {
            repository.deleteDeck(deckId)
        }
    }

    fun renameChapter(deckId: Long, chapterIndex: Int, newName: String) {
        viewModelScope.launch {
            repository.renameChapter(deckId, chapterIndex, newName)
        }
    }

    fun moveCardToChapter(cardId: Long, targetChapterIndex: Int, targetChapterName: String? = null) {
        viewModelScope.launch {
            repository.moveCardToChapter(cardId, targetChapterIndex, targetChapterName)
        }
    }

    fun deleteChapter(deckId: Long, chapterIndex: Int) {
        viewModelScope.launch {
            repository.deleteChapter(deckId, chapterIndex)
        }
    }

    fun saveReorganizedCards(cards: List<FlashcardEntity>) {
        viewModelScope.launch {
            repository.saveReorganizedCards(cards)
        }
    }

    fun updateCard(card: FlashcardEntity) {
        viewModelScope.launch {
            repository.updateCard(card)
        }
    }

    fun deleteCards(cardIds: List<Long>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCards(cardIds)
            onComplete()
        }
    }

    fun addManualCard(
        deckId: Long,
        germanQuestion: String,
        englishQuestion: String,
        germanAnswer: String,
        englishAnswer: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addCard(
                deckId = deckId,
                germanQuestion = germanQuestion,
                englishQuestion = englishQuestion,
                germanAnswer = germanAnswer,
                englishAnswer = englishAnswer
            )
            onSuccess()
        }
    }

    private fun getFileName(context: Context, uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val index = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (index != -1) {
                        result = it.getString(index)
                    }
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        return result ?: "Imported Deck"
    }

    fun importMultipleCsvs(
        uris: List<Uri>,
        targetDeckId: Long? = null,
        onSuccess: (totalCards: Int, totalFiles: Int) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                val context = getApplication<Application>().applicationContext
                var totalCardsInserted = 0
                var successfulFiles = 0

                for (uri in uris) {
                    val inputStream = context.contentResolver.openInputStream(uri) ?: continue
                    val fileName = getFileName(context, uri)
                    val deckName = fileName.substringBeforeLast(".").ifEmpty { "Imported Deck" }

                    val finalDeckId = targetDeckId ?: repository.createDeck(deckName)
                    val cards = CsvParser.parseCsv(inputStream, finalDeckId)
                    if (cards.isNotEmpty()) {
                        repository.insertCards(cards)
                        totalCardsInserted += cards.size
                        successfulFiles++
                    } else if (targetDeckId == null) {
                        repository.deleteDeck(finalDeckId)
                    }
                }

                if (successfulFiles > 0) {
                    onSuccess(totalCardsInserted, successfulFiles)
                } else {
                    onError("No valid cards found in the selected file(s).")
                }
            }.onFailure { ex ->
                onError(ex.message ?: "Failed to import CSV files.")
            }
        }
    }

    fun importCsv(
        uri: Uri,
        fileName: String,
        targetDeckId: Long? = null,
        onSuccess: (Int) -> Unit,
        onError: (String) -> Unit
    ) {
        importMultipleCsvs(
            uris = listOf(uri),
            targetDeckId = targetDeckId,
            onSuccess = { totalCards, _ -> onSuccess(totalCards) },
            onError = onError
        )
    }

    fun importCsvText(
        rawText: String,
        targetDeckId: Long? = null,
        newDeckName: String = "Imported Deck",
        onSuccess: (Int) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                if (rawText.isBlank()) {
                    onError("CSV text cannot be empty.")
                    return@launch
                }

                val finalDeckId = targetDeckId ?: repository.createDeck(
                    newDeckName.ifEmpty { "Imported Deck" }
                )

                val cards = CsvParser.parseCsvText(rawText, finalDeckId)
                if (cards.isNotEmpty()) {
                    repository.insertCards(cards)
                    onSuccess(cards.size)
                } else {
                    if (targetDeckId == null) {
                        repository.deleteDeck(finalDeckId)
                    }
                    onError("No valid cards could be parsed from the text.")
                }
            }.onFailure { ex ->
                onError(ex.message ?: "Failed to parse CSV text.")
            }
        }
    }

    fun importCsvWithChapterOptions(
        uri: Uri,
        deckName: String,
        cardsPerChapter: Int = 20,
        customChapterNames: Map<Int, String> = emptyMap(),
        onSuccess: (Long, Int) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                val context = getApplication<Application>().applicationContext
                val inputStream = context.contentResolver.openInputStream(uri)
                if (inputStream == null) {
                    onError("Could not open file.")
                    return@launch
                }
                val finalDeckId = repository.createDeck(deckName.ifBlank { "Imported Deck" })
                val cards = CsvParser.parseCsv(
                    inputStream = inputStream,
                    deckId = finalDeckId,
                    cardsPerChapter = cardsPerChapter,
                    customChapterNames = customChapterNames
                )
                if (cards.isNotEmpty()) {
                    repository.insertCards(cards)
                    onSuccess(finalDeckId, cards.size)
                } else {
                    repository.deleteDeck(finalDeckId)
                    onError("No valid cards found in the CSV.")
                }
            }.onFailure { ex ->
                onError(ex.message ?: "Failed to import CSV.")
            }
        }
    }

    fun exportDeckCsv(deckId: Long, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val cards = repository.getCardsForDeckOnce(deckId)
            val csvText = CsvParser.exportToCsv(cards)
            onResult(csvText)
        }
    }

    suspend fun autoGenerateChaptersIfNeeded(deckId: Long, cardsPerChapter: Int = 20): Boolean {
        val cards = repository.getCardsForDeckOnce(deckId)
        if (cards.isEmpty()) return false

        // Check if chapters already exist
        val chapterIndices = cards.map { it.chapterIndex }.toSet()
        val hasMultipleChapters = chapterIndices.size > 1
        val hasCustomChapterNames = cards.any { !it.chapterName.isNullOrBlank() }

        if (hasMultipleChapters || hasCustomChapterNames) {
            return false
        }

        // Generate chapters by slicing cards array into chunks of size cardsPerChapter
        val safeChunkSize = if (cardsPerChapter <= 0) 20 else cardsPerChapter
        val updatedCards = cards.mapIndexed { index, card ->
            val cIdx = index / safeChunkSize
            val cName = "Chapter ${cIdx + 1}"
            card.copy(
                chapterIndex = cIdx,
                chapterName = cName,
                sortOrder = index % safeChunkSize
            )
        }

        repository.saveReorganizedCards(updatedCards)

        // Write to Firestore immediately if online/authenticated
        try {
            val db = com.example.data.repository.FirebaseConfig.db
            val user = authManager.ensureAuthenticated()
            if (db != null && user != null) {
                val uid = user.uid
                val deckRef = db.collection("users").document(uid)
                    .collection("decks").document(deckId.toString())

                deckRef.set(
                    mapOf("hasChapters" to true, "updatedAt" to System.currentTimeMillis()),
                    com.google.firebase.firestore.SetOptions.merge()
                ).await()

                for (card in updatedCards) {
                    deckRef.collection("cards").document(card.id.toString())
                        .set(
                            mapOf(
                                "chapterIndex" to card.chapterIndex,
                                "chapterName" to (card.chapterName ?: ""),
                                "sortOrder" to card.sortOrder,
                                "updatedAt" to System.currentTimeMillis()
                            ),
                            com.google.firebase.firestore.SetOptions.merge()
                        )
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("DeckViewModel", "Firestore auto-chapter save error: ${e.message}")
        }

        return true
    }
}
