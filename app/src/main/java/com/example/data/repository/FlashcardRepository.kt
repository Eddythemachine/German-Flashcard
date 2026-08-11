package com.example.data.repository

import com.example.data.dao.DeckCardStats
import com.example.data.dao.DeckDao
import com.example.data.dao.FlashcardDao
import com.example.data.dao.ReviewLogDao
import com.example.data.model.CardStatus
import com.example.data.model.DeckEntity
import com.example.data.model.FlashcardEntity
import com.example.data.model.ReviewLogEntity
import com.example.data.model.ReviewRating
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

class FlashcardRepository(
    private val deckDao: DeckDao,
    private val flashcardDao: FlashcardDao,
    private val reviewLogDao: ReviewLogDao
) {
    val allUserDecks: Flow<List<DeckEntity>> = deckDao.getAllUserDecks()

    val favoriteCards: Flow<List<FlashcardEntity>> = flashcardDao.getFavoriteCards()
    val bookmarkedCards: Flow<List<FlashcardEntity>> = flashcardDao.getBookmarkedCards()
    val rememberCards: Flow<List<FlashcardEntity>> = flashcardDao.getRememberCards()
    val recallDailyCards: Flow<List<FlashcardEntity>> = flashcardDao.getRecallDailyCards()
    val completedCards: Flow<List<FlashcardEntity>> = flashcardDao.getAllCompletedCards()

    val totalCardCount: Flow<Int> = flashcardDao.getTotalCardCount()
    val masteredCardCount: Flow<Int> = flashcardDao.getMasteredCardCount()
    val totalReviewCount: Flow<Int> = reviewLogDao.getTotalReviewCount()
    val weakCards: Flow<List<FlashcardEntity>> = flashcardDao.getWeakCards()

    fun getStatsForDeck(deckId: Long): Flow<DeckCardStats> = flashcardDao.getStatsForDeck(deckId)
    fun getCardsForDeck(deckId: Long): Flow<List<FlashcardEntity>> = flashcardDao.getCardsForDeck(deckId)
    fun getCompletedCardsForDeck(deckId: Long): Flow<List<FlashcardEntity>> = flashcardDao.getCompletedCardsForDeck(deckId)
    fun searchCards(query: String): Flow<List<FlashcardEntity>> = flashcardDao.searchCards(query)

    suspend fun getCardsForDeckOnce(deckId: Long): List<FlashcardEntity> = flashcardDao.getCardsForDeckOnce(deckId)
    suspend fun getAllCardsOnce(): List<FlashcardEntity> = flashcardDao.getAllCardsOnce()
    suspend fun getSeenOrLearnedCardsOnce(): List<FlashcardEntity> {
        val seen = flashcardDao.getSeenOrLearnedCardsOnce()
        return if (seen.size >= 10) seen else flashcardDao.getAllCardsOnce()
    }
    suspend fun setRecallDaily(cardId: Long, isRecallDaily: Boolean) = flashcardDao.updateRecallDaily(cardId, isRecallDaily)
    suspend fun getWeakCardsOnce(): List<FlashcardEntity> = flashcardDao.getWeakCardsOnce()
    suspend fun clearMasteredWeakCards() = flashcardDao.clearMasteredWeakCards()

    fun getDueCardsAllDecks(): Flow<List<FlashcardEntity>> =
        flashcardDao.getDueCardsAllDecks(System.currentTimeMillis())

    fun getDueCardsForDeck(deckId: Long): Flow<List<FlashcardEntity>> =
        flashcardDao.getDueCardsForDeck(deckId, System.currentTimeMillis())

    suspend fun createDeck(name: String, folderName: String? = null): Long {
        val trimmedFolder = folderName?.trim()?.ifEmpty { null }
        return deckDao.insertDeck(DeckEntity(name = name.trim(), folderName = trimmedFolder))
    }

    suspend fun setDeckFolder(deckId: Long, folderName: String?) {
        val trimmedFolder = folderName?.trim()?.ifEmpty { null }
        deckDao.setDeckFolder(deckId, trimmedFolder)
    }

    suspend fun setDecksFolder(deckIds: List<Long>, folderName: String?) {
        if (deckIds.isEmpty()) return
        val trimmedFolder = folderName?.trim()?.ifEmpty { null }
        deckDao.setDecksFolder(deckIds, trimmedFolder)
    }

    suspend fun savePracticeIndex(deckId: Long, index: Int) {
        if (deckId <= 0) return
        deckDao.updatePracticeIndex(deckId, index, System.currentTimeMillis())
    }

    suspend fun saveListenIndex(deckId: Long, index: Int) {
        if (deckId <= 0) return
        deckDao.updateListenIndex(deckId, index, System.currentTimeMillis())
    }

    suspend fun markDeckOpened(deckId: Long) {
        if (deckId <= 0) return
        deckDao.updateLastOpened(deckId, System.currentTimeMillis())
    }

    suspend fun renameFolder(oldFolderName: String, newFolderName: String) {
        val trimmedNew = newFolderName.trim()
        if (trimmedNew.isNotEmpty() && oldFolderName.isNotBlank()) {
            deckDao.renameFolder(oldFolderName.trim(), trimmedNew)
        }
    }

    suspend fun deleteFolder(folderName: String) {
        deckDao.removeFolder(folderName.trim())
    }

    suspend fun renameDeck(deckId: Long, newName: String) {
        val deck = deckDao.getDeckById(deckId) ?: return
        deckDao.updateDeck(deck.copy(name = newName.trim()))
    }

    suspend fun deleteDeck(deckId: Long) {
        flashcardDao.deleteCardsForDeck(deckId)
        deckDao.deleteDeckById(deckId)
    }

    suspend fun addCard(
        deckId: Long,
        germanQuestion: String,
        englishQuestion: String,
        germanAnswer: String,
        englishAnswer: String
    ): Long {
        val card = FlashcardEntity(
            deckId = deckId,
            germanQuestion = germanQuestion.trim(),
            englishQuestion = englishQuestion.trim(),
            germanAnswer = germanAnswer.trim(),
            englishAnswer = englishAnswer.trim()
        )
        return flashcardDao.insertCard(card)
    }

    suspend fun insertCards(cards: List<FlashcardEntity>): List<Long> {
        return flashcardDao.insertCards(cards)
    }

    suspend fun toggleFavorite(cardId: Long) {
        val card = flashcardDao.getCardById(cardId) ?: return
        flashcardDao.updateCard(card.copy(isFavorite = !card.isFavorite))
    }

    suspend fun toggleBookmark(cardId: Long) {
        val card = flashcardDao.getCardById(cardId) ?: return
        flashcardDao.updateCard(card.copy(isBookmarked = !card.isBookmarked))
    }

    suspend fun toggleRemember(cardId: Long) {
        val card = flashcardDao.getCardById(cardId) ?: return
        flashcardDao.updateCard(card.copy(isRemember = !card.isRemember))
    }

    suspend fun toggleRecallDaily(cardId: Long) {
        val card = flashcardDao.getCardById(cardId) ?: return
        flashcardDao.updateCard(card.copy(isRecallDaily = !card.isRecallDaily))
    }

    suspend fun updateCard(card: FlashcardEntity) {
        flashcardDao.updateCard(card)
    }

    suspend fun deleteCard(cardId: Long) {
        flashcardDao.deleteCardById(cardId)
    }

    suspend fun deleteCards(cardIds: List<Long>) {
        if (cardIds.isNotEmpty()) {
            flashcardDao.deleteCardsByIds(cardIds)
        }
    }

    /**
     * Anki Spaced Repetition (SM-2) review logic
     */
    suspend fun processCardReview(cardId: Long, rating: ReviewRating, durationMs: Long = 0L) {
        val card = flashcardDao.getCardById(cardId) ?: return
        val now = System.currentTimeMillis()

        val sm2Result = com.example.utils.SM2Engine.calculate(
            rating = rating,
            currentEaseFactor = card.easeFactor,
            currentIntervalDays = card.intervalDays,
            currentRepetitions = card.repetitions,
            now = now
        )

        val newFailCount = if (sm2Result.isFailed) card.failCount + 1 else card.failCount
        val completedAt = if (sm2Result.status == CardStatus.LEARNED && card.completedAt == null) now else card.completedAt

        val updatedCard = card.copy(
            reviewCount = card.reviewCount + 1,
            easeFactor = sm2Result.easeFactor,
            intervalDays = sm2Result.intervalDays,
            repetitions = sm2Result.repetitions,
            status = sm2Result.status,
            nextReviewTime = sm2Result.nextReviewTime,
            lastReviewedTime = now,
            completedAt = completedAt,
            failCount = newFailCount
        )

        flashcardDao.updateCard(updatedCard)
        deckDao.updateLastPracticed(card.deckId, now)

        // Log the review
        reviewLogDao.insertLog(
            ReviewLogEntity(
                cardId = card.id,
                deckId = card.deckId,
                rating = rating,
                reviewedAt = now,
                durationMs = durationMs
            )
        )
    }

    fun getAllReviewLogs(): Flow<List<ReviewLogEntity>> = reviewLogDao.getAllLogs()

    suspend fun renameChapter(deckId: Long, chapterIndex: Int, newName: String) {
        flashcardDao.updateChapterName(deckId, chapterIndex, newName.trim())
    }

    suspend fun moveCardToChapter(cardId: Long, targetChapterIndex: Int, targetChapterName: String? = null) {
        flashcardDao.updateCardChapter(cardId, targetChapterIndex, targetChapterName?.trim())
    }

    suspend fun deleteChapter(deckId: Long, chapterIndex: Int) {
        flashcardDao.deleteChapterCards(deckId, chapterIndex)
    }

    suspend fun saveReorganizedCards(cards: List<FlashcardEntity>) {
        cards.forEach { card ->
            flashcardDao.updateCard(card)
        }
    }

    suspend fun rechunkAllDecks(cardsPerChapter: Int) {
        val decks = deckDao.getAllUserDecksOnce()
        decks.forEach { deck ->
            val cards = flashcardDao.getCardsForDeckOnce(deck.id)
            cards.forEachIndexed { i, card ->
                val newChapterIndex = i / cardsPerChapter
                val newSortOrder = i % cardsPerChapter
                val updated = card.copy(
                    chapterIndex = newChapterIndex,
                    chapterName = null,
                    sortOrder = newSortOrder
                )
                flashcardDao.updateCard(updated)
            }
        }
    }

    suspend fun clearAllData() {
        reviewLogDao.deleteAllLogs()
        flashcardDao.deleteAllCards()
        deckDao.deleteAllDecks()
    }
}
