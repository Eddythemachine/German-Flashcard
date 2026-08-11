package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.CardStatus
import com.example.data.model.FlashcardEntity
import kotlinx.coroutines.flow.Flow

data class DeckCardStats(
    val total: Int,
    val learned: Int,
    val untouched: Int,
    val inProgress: Int
)

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY chapterIndex ASC, sortOrder ASC, id ASC")
    fun getCardsForDeck(deckId: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY chapterIndex ASC, sortOrder ASC, id ASC")
    suspend fun getCardsForDeckOnce(deckId: Long): List<FlashcardEntity>

    @Query("SELECT * FROM flashcards")
    suspend fun getAllCardsOnce(): List<FlashcardEntity>

    @Query("SELECT * FROM flashcards WHERE status != 'UNTOUCHED' OR reviewCount > 0 OR lastReviewedTime IS NOT NULL ORDER BY lastReviewedTime DESC, id DESC")
    suspend fun getSeenOrLearnedCardsOnce(): List<FlashcardEntity>

    @Query("UPDATE flashcards SET isRecallDaily = :isRecallDaily WHERE id = :cardId")
    suspend fun updateRecallDaily(cardId: Long, isRecallDaily: Boolean)

    @Query("UPDATE flashcards SET chapterName = :newName WHERE deckId = :deckId AND chapterIndex = :chapterIndex")
    suspend fun updateChapterName(deckId: Long, chapterIndex: Int, newName: String)

    @Query("UPDATE flashcards SET chapterIndex = :newChapterIndex, chapterName = :newChapterName WHERE id = :cardId")
    suspend fun updateCardChapter(cardId: Long, newChapterIndex: Int, newChapterName: String?)

    @Query("DELETE FROM flashcards WHERE deckId = :deckId AND chapterIndex = :chapterIndex")
    suspend fun deleteChapterCards(deckId: Long, chapterIndex: Int)

    @Query("SELECT * FROM flashcards WHERE isFavorite = 1 ORDER BY id DESC")
    fun getFavoriteCards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE isBookmarked = 1 ORDER BY id DESC")
    fun getBookmarkedCards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE isRemember = 1 ORDER BY id DESC")
    fun getRememberCards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE isRecallDaily = 1 ORDER BY id DESC")
    fun getRecallDailyCards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE status = 'LEARNED' ORDER BY completedAt DESC")
    fun getAllCompletedCards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId AND status = 'LEARNED' ORDER BY completedAt DESC")
    fun getCompletedCardsForDeck(deckId: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE nextReviewTime <= :nowTime OR status = 'UNTOUCHED' ORDER BY nextReviewTime ASC")
    fun getDueCardsAllDecks(nowTime: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE nextReviewTime <= :nowTime ORDER BY nextReviewTime ASC")
    fun getStrictDueCardsOnly(nowTime: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId AND (nextReviewTime <= :nowTime OR status = 'UNTOUCHED') ORDER BY nextReviewTime ASC")
    fun getDueCardsForDeck(deckId: Long, nowTime: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE failCount > 0 ORDER BY failCount DESC")
    fun getWeakCards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE failCount > 0 ORDER BY failCount DESC")
    suspend fun getWeakCardsOnce(): List<FlashcardEntity>

    @Query("UPDATE flashcards SET failCount = 0 WHERE (repetitions >= 3 OR status = 'LEARNED') AND failCount > 0")
    suspend fun clearMasteredWeakCards()

    @Query("SELECT COUNT(*) FROM flashcards")
    fun getTotalCardCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM flashcards WHERE status = 'LEARNED'")
    fun getMasteredCardCount(): Flow<Int>

    @Query("""
        SELECT 
            COUNT(*) as total,
            COALESCE(SUM(CASE WHEN status = 'LEARNED' THEN 1 ELSE 0 END), 0) as learned,
            COALESCE(SUM(CASE WHEN status = 'UNTOUCHED' THEN 1 ELSE 0 END), 0) as untouched,
            COALESCE(SUM(CASE WHEN status = 'IN_PROGRESS' THEN 1 ELSE 0 END), 0) as inProgress
        FROM flashcards 
        WHERE deckId = :deckId
    """)
    fun getStatsForDeck(deckId: Long): Flow<DeckCardStats>

    @Query("SELECT * FROM flashcards WHERE id = :cardId LIMIT 1")
    suspend fun getCardById(cardId: Long): FlashcardEntity?

    @Query("""
        SELECT * FROM flashcards 
        WHERE germanQuestion LIKE '%' || :query || '%' 
           OR englishQuestion LIKE '%' || :query || '%' 
           OR germanAnswer LIKE '%' || :query || '%' 
           OR englishAnswer LIKE '%' || :query || '%' 
        ORDER BY id DESC
    """)
    fun searchCards(query: String): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: FlashcardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<FlashcardEntity>): List<Long>

    @Update
    suspend fun updateCard(card: FlashcardEntity)

    @Query("DELETE FROM flashcards WHERE id = :cardId")
    suspend fun deleteCardById(cardId: Long)

    @Query("DELETE FROM flashcards WHERE id IN (:cardIds)")
    suspend fun deleteCardsByIds(cardIds: List<Long>)

    @Query("DELETE FROM flashcards WHERE deckId = :deckId")
    suspend fun deleteCardsForDeck(deckId: Long)

    @Query("DELETE FROM flashcards")
    suspend fun deleteAllCards()
}
