package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.DeckEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DeckDao {
    @Query("SELECT * FROM decks WHERE isSystemDeck = 0 ORDER BY createdAt DESC")
    fun getAllUserDecks(): Flow<List<DeckEntity>>

    @Query("SELECT * FROM decks WHERE isSystemDeck = 0 ORDER BY createdAt DESC")
    suspend fun getAllUserDecksOnce(): List<DeckEntity>

    @Query("SELECT * FROM decks WHERE id = :deckId LIMIT 1")
    suspend fun getDeckById(deckId: Long): DeckEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeck(deck: DeckEntity): Long

    @Update
    suspend fun updateDeck(deck: DeckEntity)

    @Query("DELETE FROM decks WHERE id = :deckId")
    suspend fun deleteDeckById(deckId: Long)

    @Query("UPDATE decks SET lastPracticedAt = :timestamp WHERE id = :deckId")
    suspend fun updateLastPracticed(deckId: Long, timestamp: Long)

    @Query("UPDATE decks SET folderName = :folderName WHERE id = :deckId")
    suspend fun setDeckFolder(deckId: Long, folderName: String?)

    @Query("UPDATE decks SET folderName = :folderName WHERE id IN (:deckIds)")
    suspend fun setDecksFolder(deckIds: List<Long>, folderName: String?)

    @Query("UPDATE decks SET lastPracticeIndex = :index, lastOpenedAt = :timestamp WHERE id = :deckId")
    suspend fun updatePracticeIndex(deckId: Long, index: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE decks SET lastListenIndex = :index, lastOpenedAt = :timestamp WHERE id = :deckId")
    suspend fun updateListenIndex(deckId: Long, index: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE decks SET lastOpenedAt = :timestamp WHERE id = :deckId")
    suspend fun updateLastOpened(deckId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE decks SET folderName = :newFolderName WHERE folderName = :oldFolderName")
    suspend fun renameFolder(oldFolderName: String, newFolderName: String)

    @Query("UPDATE decks SET folderName = NULL WHERE folderName = :folderName")
    suspend fun removeFolder(folderName: String)

    @Query("DELETE FROM decks")
    suspend fun deleteAllDecks()
}
