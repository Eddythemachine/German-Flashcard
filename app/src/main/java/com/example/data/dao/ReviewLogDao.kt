package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.ReviewLogEntity
import kotlinx.coroutines.flow.Flow

data class DailyReviewCount(
    val dayTimestamp: Long,
    val count: Int
)

data class RatingDistribution(
    val rating: String,
    val count: Int
)

@Dao
interface ReviewLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ReviewLogEntity): Long

    @Query("SELECT COUNT(*) FROM review_logs")
    fun getTotalReviewCount(): Flow<Int>

    @Query("SELECT * FROM review_logs ORDER BY reviewedAt DESC")
    fun getAllLogs(): Flow<List<ReviewLogEntity>>

    @Query("SELECT * FROM review_logs WHERE deckId = :deckId ORDER BY reviewedAt DESC")
    fun getLogsForDeck(deckId: Long): Flow<List<ReviewLogEntity>>

    @Query("SELECT COUNT(*) FROM review_logs WHERE reviewedAt >= :sinceTimestamp")
    fun getReviewCountSince(sinceTimestamp: Long): Flow<Int>

    @Query("DELETE FROM review_logs")
    suspend fun deleteAllLogs()
}
