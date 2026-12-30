package com.frostcapsule.ui

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.frostcapsule.data.local.FrostDatabase
import com.frostcapsule.data.local.UserPreferencesRepository
import com.frostcapsule.data.model.BackdropTheme
import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.data.model.SyncState
import com.frostcapsule.data.model.TimeframeFilter
import com.frostcapsule.tracking.ActiveTrackSnapshot
import com.frostcapsule.tracking.InstalledAppInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FrostCapsuleViewModelTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var db: FrostDatabase
    private lateinit var prefsScope: CoroutineScope
    private lateinit var prefs: UserPreferencesRepository
    private lateinit var activeTrackFlow: MutableStateFlow<ActiveTrackSnapshot?>
    private val mainDispatcher = UnconfinedTestDispatcher()
    private val nowEpochMs = Instant.parse("2026-12-30T14:00:00Z").toEpochMilli()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, FrostDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = prefsScope,
            produceFile = { tempFolder.newFile("vm_prefs_${System.nanoTime()}.preferences_pb") }
        )
        prefs = UserPreferencesRepository(context, dataStore)
        activeTrackFlow = MutableStateFlow(null)
    }

    @After
    fun tearDown() {
        prefsScope.cancel()
        db.close()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): FrostCapsuleViewModel = FrostCapsuleViewModel(
        sessionDao = db.listeningSessionDao(),
        dailyAggregateDao = db.dailyAggregateDao(),
        allowedAppDao = db.allowedAppDao(),
        preferencesRepository = prefs,
        activeTrackFlow = activeTrackFlow,
        installedAppsLoader = {
            listOf(
                InstalledAppInfo("org.kde.kdeconnect_tp", "KDE Connect", true, true, null),
                InstalledAppInfo("com.spotify.music", "Spotify", true, false, null)
            )
        },
        nowEpochMsProvider = { nowEpochMs },
        todayProvider = { LocalDate.of(2026, 12, 30) },
        zoneId = ZoneOffset.UTC
    )

    @Test
    fun emptyDatabase_emitsZeroedCapsuleUiStateWithoutNan() = runBlocking {
        val vm = createViewModel()
        val state = vm.capsuleState.first { it.hourlyMinutes.size == 24 }
        assertEquals(0L, state.totalMinutes)
        assertEquals(0, state.totalPlays)
        assertEquals(0, state.currentStreakDays)
        assertEquals(0f, state.phoneSharePercent, 0.001f)
        assertEquals(0f, state.kdeSharePercent, 0.001f)
        assertTrue(state.topSongs.isEmpty())
        assertTrue(state.topArtists.isEmpty())
    }

    @Test
    fun timeframeSwitch_filtersTodayVsAllTime() = runBlocking {
        val dao = db.listeningSessionDao()
        // Today session (2 min)
        dao.insert(
            ListeningSessionEntity(
                clientSessionUuid = "t1",
                trackTitle = "Today Song",
                normalizedTitle = "today song",
                artistName = "Artist A",
                normalizedArtist = "artist a",
                albumName = "",
                packageName = "com.spotify.music",
                sourceType = SourceType.PHONE,
                startedAtEpochMs = nowEpochMs - 120_000L,
                endedAtEpochMs = nowEpochMs,
                listenedMs = 120_000L,
                trackDurationMs = 180_000L,
                countedAsPlay = true,
                dayKey = "2026-12-30",
                hourOfDay = 13,
                syncState = SyncState.LOCAL_ONLY
            )
        )
        // 10 days ago session (3 min)
        val oldEpoch = nowEpochMs - 10L * 86_400_000L
        dao.insert(
            ListeningSessionEntity(
                clientSessionUuid = "t2",
                trackTitle = "Old Song",
                normalizedTitle = "old song",
                artistName = "Artist B",
                normalizedArtist = "artist b",
                albumName = "",
                packageName = "org.kde.kdeconnect_tp",
                sourceType = SourceType.KDE_CONNECT,
                startedAtEpochMs = oldEpoch,
                endedAtEpochMs = oldEpoch + 180_000L,
                listenedMs = 180_000L,
                trackDurationMs = 180_000L,
                countedAsPlay = true,
                dayKey = "2026-12-20",
                hourOfDay = 13,
                syncState = SyncState.LOCAL_ONLY
            )
        )

        val vm = createViewModel()
        vm.setTimeframe(TimeframeFilter.TODAY)
        val todayState = vm.capsuleState.first { it.timeframe == TimeframeFilter.TODAY && it.totalPlays == 1 }
        assertEquals(2L, todayState.totalMinutes)

        vm.setTimeframe(TimeframeFilter.ALL_TIME)
        val allState = vm.capsuleState.first { it.timeframe == TimeframeFilter.ALL_TIME && it.totalPlays == 2 }
        assertEquals(5L, allState.totalMinutes)
        assertEquals(60f, allState.kdeSharePercent, 0.1f)
    }

    @Test
    fun toggleAllowedAppAndWipeAllData_preservesAllowlistAndTheme() = runBlocking {
        val vm = createViewModel()
        vm.toggleAllowedApp("org.kde.kdeconnect_tp", "KDE Connect", enabled = true)
        withTimeout(3_000L) { vm.allowedApps.first { it.any { a -> a.packageName == "org.kde.kdeconnect_tp" } } }
        vm.setBackdropTheme(BackdropTheme.SAPPHIRE_DEEP)
        db.listeningSessionDao().insert(
            ListeningSessionEntity(
                clientSessionUuid = "w1",
                trackTitle = "Track",
                normalizedTitle = "track",
                artistName = "Artist",
                normalizedArtist = "artist",
                albumName = "",
                packageName = "org.kde.kdeconnect_tp",
                sourceType = SourceType.KDE_CONNECT,
                startedAtEpochMs = nowEpochMs - 60_000L,
                endedAtEpochMs = nowEpochMs,
                listenedMs = 60_000L,
                trackDurationMs = 120_000L,
                countedAsPlay = true,
                dayKey = "2026-12-30",
                hourOfDay = 13,
                syncState = SyncState.LOCAL_ONLY
            )
        )

        vm.wipeAllData()
        val afterWipe = withTimeout(3_000L) { vm.capsuleState.first { it.totalPlays == 0 } }
        assertEquals(0L, afterWipe.totalMinutes)
        assertEquals(listOf("org.kde.kdeconnect_tp"), db.allowedAppDao().getAllPackages())
        assertEquals(BackdropTheme.SAPPHIRE_DEEP, prefs.preferences.first().backdropTheme)

        vm.toggleAllowedApp("org.kde.kdeconnect_tp", "KDE Connect", enabled = false)
        withTimeout(3_000L) { vm.allowedApps.first { it.none { a -> a.packageName == "org.kde.kdeconnect_tp" } } }
        assertFalse("org.kde.kdeconnect_tp" in db.allowedAppDao().getAllPackages())
    }

    @Test
    fun historyQueryWithSpaces_preservesRawQueryAndFiltersSongsBySource() = runBlocking {
        db.listeningSessionDao().insert(
            ListeningSessionEntity(
                clientSessionUuid = "h1",
                trackTitle = "Daft Punk Mix",
                normalizedTitle = "daft punk mix",
                artistName = "Daft Punk",
                normalizedArtist = "daft punk",
                albumName = "",
                packageName = "com.spotify.music",
                sourceType = SourceType.PHONE,
                startedAtEpochMs = nowEpochMs - 60_000L,
                endedAtEpochMs = nowEpochMs,
                listenedMs = 60_000L,
                trackDurationMs = 120_000L,
                countedAsPlay = true,
                dayKey = "2026-12-30",
                hourOfDay = 13,
                syncState = SyncState.LOCAL_ONLY
            )
        )
        db.listeningSessionDao().insert(
            ListeningSessionEntity(
                clientSessionUuid = "h2",
                trackTitle = "Daft Punk Laptop",
                normalizedTitle = "daft punk laptop",
                artistName = "Daft Punk",
                normalizedArtist = "daft punk",
                albumName = "",
                packageName = "org.kde.kdeconnect_tp",
                sourceType = SourceType.KDE_CONNECT,
                startedAtEpochMs = nowEpochMs - 120_000L,
                endedAtEpochMs = nowEpochMs - 60_000L,
                listenedMs = 60_000L,
                trackDurationMs = 120_000L,
                countedAsPlay = true,
                dayKey = "2026-12-30",
                hourOfDay = 13,
                syncState = SyncState.LOCAL_ONLY
            )
        )

        val vm = createViewModel()
        vm.setTimeframe(TimeframeFilter.ALL_TIME)
        vm.setHistoryQuery("Daft ")
        vm.setHistorySourceFilter(SourceType.KDE_CONNECT)

        val state = withTimeout(3_000L) {
            vm.historyState.first { it.sessions.isNotEmpty() }
        }
        assertEquals("Daft ", state.query)
        assertEquals(1, state.allSongs.size)
        assertEquals("Daft Punk Laptop", state.allSongs.first().trackTitle)
        assertEquals(1, state.allArtists.size)
    }
}
