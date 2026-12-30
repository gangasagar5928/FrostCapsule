package com.frostcapsule.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.frostcapsule.data.model.CapsuleSummaryProjection
import com.frostcapsule.data.model.HourlyHistogramProjection
import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceBreakdownProjection
import com.frostcapsule.data.model.TopArtistProjection
import com.frostcapsule.data.model.TopSongProjection
import kotlinx.coroutines.flow.Flow

@Dao
interface ListeningSessionDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: ListeningSessionEntity): Long

    @Query("SELECT * FROM listening_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ListeningSessionEntity?

    @Query(
        """
        SELECT
            COALESCE(SUM(listenedMs), 0) AS totalListenedMs,
            COALESCE(SUM(CASE WHEN countedAsPlay = 1 THEN 1 ELSE 0 END), 0) AS totalPlays,
            COUNT(DISTINCT CASE WHEN normalizedTitle != '' THEN normalizedTitle || '::' || normalizedArtist ELSE NULL END) AS uniqueTracks,
            COUNT(DISTINCT CASE WHEN normalizedArtist != '' THEN normalizedArtist ELSE NULL END) AS uniqueArtists
        FROM listening_sessions
        WHERE startedAtEpochMs >= :sinceEpochMs
        """
    )
    fun observeSummary(sinceEpochMs: Long): Flow<CapsuleSummaryProjection>

    @Query(
        """
        SELECT
            MIN(trackTitle) AS trackTitle,
            MIN(artistName) AS artistName,
            normalizedTitle,
            normalizedArtist,
            COALESCE(SUM(CASE WHEN countedAsPlay = 1 THEN 1 ELSE 0 END), 0) AS playCount,
            COALESCE(SUM(listenedMs), 0) AS totalListenedMs,
            CASE
                WHEN SUM(CASE WHEN sourceType = 'KDE_CONNECT' THEN 1 ELSE 0 END) > 0 THEN 'KDE_CONNECT'
                ELSE 'PHONE'
            END AS primarySource
        FROM listening_sessions
        WHERE startedAtEpochMs >= :sinceEpochMs
          AND (:sourceFilter IS NULL OR sourceType = :sourceFilter)
        GROUP BY normalizedTitle, normalizedArtist
        HAVING playCount > 0 OR totalListenedMs > 0
        ORDER BY totalListenedMs DESC, playCount DESC
        LIMIT :limit
        """
    )
    fun observeTopSongs(sinceEpochMs: Long, sourceFilter: String?, limit: Int): Flow<List<TopSongProjection>>

    @Query(
        """
        SELECT
            MIN(artistName) AS artistName,
            normalizedArtist,
            COALESCE(SUM(CASE WHEN countedAsPlay = 1 THEN 1 ELSE 0 END), 0) AS playCount,
            COALESCE(SUM(listenedMs), 0) AS totalListenedMs,
            MIN(trackTitle) AS sampleTrack
        FROM listening_sessions
        WHERE startedAtEpochMs >= :sinceEpochMs
          AND normalizedArtist != ''
          AND (:sourceFilter IS NULL OR sourceType = :sourceFilter)
        GROUP BY normalizedArtist
        ORDER BY totalListenedMs DESC, playCount DESC
        LIMIT :limit
        """
    )
    fun observeTopArtists(sinceEpochMs: Long, sourceFilter: String?, limit: Int): Flow<List<TopArtistProjection>>

    @Query(
        """
        SELECT
            sourceType,
            COALESCE(SUM(listenedMs), 0) AS totalListenedMs,
            COALESCE(SUM(CASE WHEN countedAsPlay = 1 THEN 1 ELSE 0 END), 0) AS playCount
        FROM listening_sessions
        WHERE startedAtEpochMs >= :sinceEpochMs
        GROUP BY sourceType
        """
    )
    fun observeSourceBreakdown(sinceEpochMs: Long): Flow<List<SourceBreakdownProjection>>

    @Query(
        """
        SELECT
            hourOfDay,
            COALESCE(SUM(listenedMs), 0) AS totalListenedMs,
            COALESCE(SUM(CASE WHEN countedAsPlay = 1 THEN 1 ELSE 0 END), 0) AS playCount
        FROM listening_sessions
        WHERE startedAtEpochMs >= :sinceEpochMs
        GROUP BY hourOfDay
        ORDER BY hourOfDay ASC
        """
    )
    fun observeHourlyHistogram(sinceEpochMs: Long): Flow<List<HourlyHistogramProjection>>

    @Query(
        """
        SELECT DISTINCT dayKey
        FROM listening_sessions
        WHERE countedAsPlay = 1 OR listenedMs >= 30000
        ORDER BY dayKey DESC
        """
    )
    fun observeActiveDayKeys(): Flow<List<String>>

    @Query(
        """
        SELECT * FROM listening_sessions
        WHERE startedAtEpochMs >= :sinceEpochMs
          AND (:sourceFilter IS NULL OR sourceType = :sourceFilter)
          AND (:query = '' OR trackTitle LIKE '%' || :query || '%' OR artistName LIKE '%' || :query || '%')
        ORDER BY startedAtEpochMs DESC
        LIMIT 500
        """
    )
    fun observeRecentSessions(
        sinceEpochMs: Long,
        sourceFilter: String?,
        query: String
    ): Flow<List<ListeningSessionEntity>>

    @Query("SELECT * FROM listening_sessions ORDER BY startedAtEpochMs DESC")
    suspend fun getAllOnce(): List<ListeningSessionEntity>

    @Query("DELETE FROM listening_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM listening_sessions")
    suspend fun deleteAll()
}
