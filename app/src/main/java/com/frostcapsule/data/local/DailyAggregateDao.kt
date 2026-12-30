package com.frostcapsule.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.frostcapsule.data.model.DailyAggregateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyAggregateDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(aggregate: DailyAggregateEntity)

    @Query(
        """
        INSERT INTO daily_aggregates (dayKey, totalListenedMs, totalPlays, phoneMs, kdeConnectMs, updatedAtEpochMs)
        VALUES (:dayKey, :addedMs, :addedPlays, :addedPhoneMs, :addedKdeMs, :updatedAtEpochMs)
        ON CONFLICT(dayKey) DO UPDATE SET
            totalListenedMs = totalListenedMs + :addedMs,
            totalPlays = totalPlays + :addedPlays,
            phoneMs = phoneMs + :addedPhoneMs,
            kdeConnectMs = kdeConnectMs + :addedKdeMs,
            updatedAtEpochMs = :updatedAtEpochMs
        """
    )
    suspend fun incrementForDay(
        dayKey: String,
        addedMs: Long,
        addedPlays: Int,
        addedPhoneMs: Long,
        addedKdeMs: Long,
        updatedAtEpochMs: Long
    )

    @Query("SELECT * FROM daily_aggregates ORDER BY dayKey DESC")
    fun observeAll(): Flow<List<DailyAggregateEntity>>

    @Query("DELETE FROM daily_aggregates")
    suspend fun deleteAll()
}
