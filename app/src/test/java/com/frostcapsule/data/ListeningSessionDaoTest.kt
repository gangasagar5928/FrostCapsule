package com.frostcapsule.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.frostcapsule.data.local.FrostDatabase
import com.frostcapsule.data.model.AllowedAppEntity
import com.frostcapsule.data.model.DailyAggregateEntity
import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.data.model.SyncState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ListeningSessionDaoTest {

    private lateinit var db: FrostDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, FrostDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun summaryTopSongsArtistsAndSourceSplit_aggregateAccurately() = runBlocking {
        val dao = db.listeningSessionDao()
        dao.insert(
            ListeningSessionEntity(
                clientSessionUuid = "uuid-1",
                trackTitle = "Nightcall",
                normalizedTitle = "nightcall",
                artistName = "Kavinsky",
                normalizedArtist = "kavinsky",
                albumName = "OutRun",
                packageName = "org.kde.kdeconnect_tp",
                sourceType = SourceType.KDE_CONNECT,
                startedAtEpochMs = 1_000L,
                endedAtEpochMs = 181_000L,
                listenedMs = 180_000L,
                trackDurationMs = 258_000L,
                countedAsPlay = true,
                dayKey = "2026-12-30",
                hourOfDay = 21,
                syncState = SyncState.LOCAL_ONLY
            )
        )
        dao.insert(
            ListeningSessionEntity(
                clientSessionUuid = "uuid-2",
                trackTitle = "Nightcall",
                normalizedTitle = "nightcall",
                artistName = "Kavinsky",
                normalizedArtist = "kavinsky",
                albumName = "OutRun",
                packageName = "com.spotify.music",
                sourceType = SourceType.PHONE,
                startedAtEpochMs = 200_000L,
                endedAtEpochMs = 320_000L,
                listenedMs = 120_000L,
                trackDurationMs = 258_000L,
                countedAsPlay = true,
                dayKey = "2026-12-30",
                hourOfDay = 21,
                syncState = SyncState.LOCAL_ONLY
            )
        )
        dao.insert(
            ListeningSessionEntity(
                clientSessionUuid = "uuid-3",
                trackTitle = "Quick Skip",
                normalizedTitle = "quick skip",
                artistName = "Kavinsky",
                normalizedArtist = "kavinsky",
                albumName = "OutRun",
                packageName = "com.spotify.music",
                sourceType = SourceType.PHONE,
                startedAtEpochMs = 400_000L,
                endedAtEpochMs = 412_000L,
                listenedMs = 12_000L,
                trackDurationMs = 200_000L,
                countedAsPlay = false,
                dayKey = "2026-12-30",
                hourOfDay = 22,
                syncState = SyncState.LOCAL_ONLY
            )
        )

        val summary = dao.observeSummary(sinceEpochMs = 0L).first()
        assertEquals(312_000L, summary.totalListenedMs)
        assertEquals(2, summary.totalPlays)
        assertEquals(2, summary.uniqueTracks)
        assertEquals(1, summary.uniqueArtists)

        val topSongs = dao.observeTopSongs(sinceEpochMs = 0L, sourceFilter = null, limit = 10).first()
        assertEquals(2, topSongs.size)
        assertEquals("Nightcall", topSongs[0].trackTitle)
        assertEquals(2, topSongs[0].playCount)
        assertEquals(300_000L, topSongs[0].totalListenedMs)
        assertEquals(SourceType.KDE_CONNECT, topSongs[0].primarySource)

        val phoneOnlySongs = dao.observeTopSongs(sinceEpochMs = 0L, sourceFilter = "PHONE", limit = 10).first()
        assertEquals(2, phoneOnlySongs.size)
        assertEquals(120_000L, phoneOnlySongs[0].totalListenedMs)

        val topArtists = dao.observeTopArtists(sinceEpochMs = 0L, sourceFilter = null, limit = 10).first()
        assertEquals(1, topArtists.size)
        assertEquals("Kavinsky", topArtists[0].artistName)
        assertEquals(2, topArtists[0].playCount)
        assertEquals(312_000L, topArtists[0].totalListenedMs)

        val sources = dao.observeSourceBreakdown(sinceEpochMs = 0L).first()
        val kde = sources.first { it.sourceType == SourceType.KDE_CONNECT }
        val phone = sources.first { it.sourceType == SourceType.PHONE }
        assertEquals(180_000L, kde.totalListenedMs)
        assertEquals(132_000L, phone.totalListenedMs)

        val histogram = dao.observeHourlyHistogram(sinceEpochMs = 0L).first()
        assertEquals(300_000L, histogram.first { it.hourOfDay == 21 }.totalListenedMs)
        assertEquals(12_000L, histogram.first { it.hourOfDay == 22 }.totalListenedMs)
    }

    @Test
    fun deleteAllSessions_preservesAllowedAppsAndSupportsDailyAggregates() = runBlocking {
        val appDao = db.allowedAppDao()
        val sessionDao = db.listeningSessionDao()
        val aggDao = db.dailyAggregateDao()

        appDao.upsert(AllowedAppEntity("org.kde.kdeconnect_tp", "KDE Connect", 100L))
        sessionDao.insert(
            ListeningSessionEntity(
                clientSessionUuid = "uuid-4",
                trackTitle = "Test",
                normalizedTitle = "test",
                artistName = "Artist",
                normalizedArtist = "artist",
                albumName = "",
                packageName = "org.kde.kdeconnect_tp",
                sourceType = SourceType.KDE_CONNECT,
                startedAtEpochMs = 10L,
                endedAtEpochMs = 60_010L,
                listenedMs = 60_000L,
                trackDurationMs = 180_000L,
                countedAsPlay = true,
                dayKey = "2026-12-30",
                hourOfDay = 14,
                syncState = SyncState.LOCAL_ONLY
            )
        )
        aggDao.upsert(
            DailyAggregateEntity(
                dayKey = "2026-12-30",
                totalListenedMs = 60_000L,
                totalPlays = 1,
                phoneMs = 0L,
                kdeConnectMs = 60_000L,
                updatedAtEpochMs = 60_010L
            )
        )

        sessionDao.deleteAll()
        assertEquals(0, sessionDao.getAllOnce().size)
        assertEquals(listOf("org.kde.kdeconnect_tp"), appDao.getAllPackages())
        assertEquals(60_000L, aggDao.observeAll().first().first().kdeConnectMs)
    }
}
