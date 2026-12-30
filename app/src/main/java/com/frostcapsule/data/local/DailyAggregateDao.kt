package com.frostcapsule.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.frostcapsule.data.model.DailyAggregateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyAggregateDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(aggregate: DailyAggregateEntity)

    @Query(
        """
        INSERT OR REPLACE INTO daily_aggregates (dayKey, totalListenedMs, totalPlays, phoneMs, kdeConnectMs, updatedAtEpochMs)
        SELECT
            :dayKey,
            COALESCE(SUM(listenedMs), 0),
            COALESCE(SUM(CASE WHEN countedAsPlay = 1 THEN 1 ELSE 0 END), 0),
            COALESCE(SUM(CASE WHEN sourceType = 'PHONE' THEN listenedMs ELSE 0 END), 0),
            COALESCE(SUM(CASE WHEN sourceType = 'KDE_CONNECT' THEN listenedMs ELSE 0 END), 0),
            :updatedAtEpochMs
        FROM listening_sessions
        WHERE dayKey = :dayKey
        GROUP BY dayKey
        HAVING COUNT(*) > 0
        """
    )
    suspend fun upsertFromSessionsForDay(dayKey: String, updatedAtEpochMs: Long)

    @Query("DELETE FROM daily_aggregates WHERE dayKey = :dayKey AND NOT EXISTS (SELECT 1 FROM listening_sessions WHERE dayKey = :dayKey)")
    suspend fun deleteIfEmptyForDay(dayKey: String)

    @Transaction
    suspend fun recomputeForDay(dayKey: String, updatedAtEpochMs: Long) {
        upsertFromSessionsForDay(dayKey, updatedAtEpochMs)
        deleteIfEmptyForDay(dayKey)
    }

    @Query("SELECT * FROM daily_aggregates ORDER BY dayKey DESC")
    fun observeAll(): Flow<List<DailyAggregateEntity>>

    @Query("DELETE FROM daily_aggregates")
    suspend fun deleteAll()
}
