package com.frostcapsule.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.frostcapsule.data.local.AllowedAppDao
import com.frostcapsule.data.local.DailyAggregateDao
import com.frostcapsule.data.local.FrostDatabase
import com.frostcapsule.data.local.GamificationEngine
import com.frostcapsule.data.local.ListeningJsonExporter
import com.frostcapsule.data.local.ListeningSessionDao
import com.frostcapsule.data.local.StreakCalculator
import com.frostcapsule.data.local.UserPreferencesRepository
import com.frostcapsule.data.model.AllowedAppEntity
import com.frostcapsule.data.model.BackdropTheme
import com.frostcapsule.data.model.GamificationState
import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.data.model.TimeframeFilter
import com.frostcapsule.data.model.TopArtistProjection
import com.frostcapsule.data.model.TopSongProjection
import com.frostcapsule.data.model.UserPreferencesState
import com.frostcapsule.tracking.ActiveTrackSnapshot
import com.frostcapsule.tracking.InstalledAppInfo
import com.frostcapsule.ui.components.CapsuleChartAnalytics
import com.frostcapsule.ui.components.DailyTrendPoint
import com.frostcapsule.ui.components.ListeningMoodSummary
import com.frostcapsule.ui.components.WeekdayMomentumPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class MainTab(val label: String) {
    CAPSULE("Capsule"),
    HISTORY("History"),
    SETTINGS("Settings")
}

enum class HistorySubTab(val label: String) {
    PLAY_LOG("Play Log"),
    ALL_SONGS("All Songs"),
    ALL_ARTISTS("All Artists")
}

data class CapsuleUiState(
    val timeframe: TimeframeFilter = TimeframeFilter.SEVEN_DAYS,
    val totalMinutes: Long = 0L,
    val totalPlays: Int = 0,
    val uniqueTracks: Int = 0,
    val uniqueArtists: Int = 0,
    val currentStreakDays: Int = 0,
    val phoneMinutes: Long = 0L,
    val kdeMinutes: Long = 0L,
    val phoneSharePercent: Float = 0f,
    val kdeSharePercent: Float = 0f,
    val peakHour: Int? = null,
    val hourlyMinutes: List<Long> = List(24) { 0L },
    val dailyTrend14: List<DailyTrendPoint> = emptyList(),
    val weekdayMomentum: List<WeekdayMomentumPoint> = emptyList(),
    val listeningMood: ListeningMoodSummary = ListeningMoodSummary(
        label = "Awaiting First Play",
        detail = "Play a track to reveal your listening signature"
    ),
    val topSongs: List<TopSongProjection> = emptyList(),
    val topArtists: List<TopArtistProjection> = emptyList(),
    val activeTrack: ActiveTrackSnapshot? = null
)

data class HistoryUiState(
    val query: String = "",
    val sourceFilter: SourceType? = null,
    val sessions: List<ListeningSessionEntity> = emptyList(),
    val allSongs: List<TopSongProjection> = emptyList(),
    val allArtists: List<TopArtistProjection> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class FrostCapsuleViewModel(
    private val sessionDao: ListeningSessionDao,
    private val dailyAggregateDao: DailyAggregateDao,
    private val allowedAppDao: AllowedAppDao,
    private val preferencesRepository: UserPreferencesRepository,
    activeTrackFlow: StateFlow<ActiveTrackSnapshot?>,
    private val installedAppsLoader: suspend () -> List<InstalledAppInfo>,
    private val database: FrostDatabase? = null,
    private val nowEpochMsProvider: () -> Long = { System.currentTimeMillis() },
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    private val _timeframe = MutableStateFlow(TimeframeFilter.SEVEN_DAYS)
    private val _historyQuery = MutableStateFlow("")
    private val _historySourceFilter = MutableStateFlow<SourceType?>(null)
    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _isLoadingApps = MutableStateFlow(false)

    val preferences: StateFlow<UserPreferencesState> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UserPreferencesState(localProfileId = "")
        )

    val allowedApps: StateFlow<List<AllowedAppEntity>> = allowedAppDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    val allSessions: StateFlow<List<ListeningSessionEntity>> = sessionDao
        .observeRecentSessions(sinceEpochMs = 0L, sourceFilter = null, query = "")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val gamificationState: StateFlow<GamificationState> = combine(
        allSessions,
        preferences
    ) { sessions, prefs ->
        val evaluated = GamificationEngine.evaluate(
            sessions = sessions,
            existingUnlockedTimestamps = prefs.unlockedBadges,
            today = todayProvider(),
            nowEpochMs = nowEpochMsProvider()
        )
        if (evaluated.newlyUnlockedTimestamps.isNotEmpty()) {
            viewModelScope.launch {
                preferencesRepository.mergeUnlockedBadges(evaluated.newlyUnlockedTimestamps)
            }
        }
        evaluated
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), GamificationState())

    val capsuleState: StateFlow<CapsuleUiState> = _timeframe
        .flatMapLatest { filter ->
            val sinceMs = sinceEpochFor(filter)
            combine(
                sessionDao.observeSummary(sinceMs),
                sessionDao.observeTopSongs(sinceMs, sourceFilter = null, limit = 10),
                sessionDao.observeTopArtists(sinceMs, sourceFilter = null, limit = 10),
                sessionDao.observeSourceBreakdown(sinceMs),
                sessionDao.observeHourlyHistogram(sinceMs),
                sessionDao.observeActiveDayKeys(),
                allSessions,
                activeTrackFlow
            ) { values ->
                val summary = values[0] as com.frostcapsule.data.model.CapsuleSummaryProjection
                @Suppress("UNCHECKED_CAST")
                val topSongs = values[1] as List<TopSongProjection>
                @Suppress("UNCHECKED_CAST")
                val topArtists = values[2] as List<TopArtistProjection>
                @Suppress("UNCHECKED_CAST")
                val sources = values[3] as List<com.frostcapsule.data.model.SourceBreakdownProjection>
                @Suppress("UNCHECKED_CAST")
                val histogram = values[4] as List<com.frostcapsule.data.model.HourlyHistogramProjection>
                @Suppress("UNCHECKED_CAST")
                val dayKeys = values[5] as List<String>
                @Suppress("UNCHECKED_CAST")
                val fullSessions = values[6] as List<ListeningSessionEntity>
                val active = values[7] as ActiveTrackSnapshot?

                val today = todayProvider()
                val trend14 = CapsuleChartAnalytics.buildDailyTrend(fullSessions, days = 14, today = today)
                val scopedSessions = if (sinceMs <= 0L) fullSessions else fullSessions.filter { it.startedAtEpochMs >= sinceMs }
                val weekdays = CapsuleChartAnalytics.buildWeekdayMomentum(scopedSessions)
                val mood = CapsuleChartAnalytics.classifyMood(scopedSessions)

                val phoneMs = sources.firstOrNull { it.sourceType == SourceType.PHONE }?.totalListenedMs ?: 0L
                val kdeMs = sources.firstOrNull { it.sourceType == SourceType.KDE_CONNECT }?.totalListenedMs ?: 0L
                val combinedSourceMs = phoneMs + kdeMs
                val phonePct = if (combinedSourceMs > 0L) (phoneMs * 100f) / combinedSourceMs else 0f
                val kdePct = if (combinedSourceMs > 0L) (kdeMs * 100f) / combinedSourceMs else 0f

                val hourlyBuckets = MutableList(24) { 0L }
                for (entry in histogram) {
                    if (entry.hourOfDay in 0..23) {
                        hourlyBuckets[entry.hourOfDay] = entry.totalListenedMs / 60_000L
                    }
                }
                val peakEntry = histogram.maxByOrNull { it.totalListenedMs }
                val peakHour = if (peakEntry != null && peakEntry.totalListenedMs > 0L) peakEntry.hourOfDay else null

                CapsuleUiState(
                    timeframe = filter,
                    totalMinutes = summary.totalListenedMs / 60_000L,
                    totalPlays = summary.totalPlays,
                    uniqueTracks = summary.uniqueTracks,
                    uniqueArtists = summary.uniqueArtists,
                    currentStreakDays = StreakCalculator.computeCurrentStreak(dayKeys, today),
                    phoneMinutes = phoneMs / 60_000L,
                    kdeMinutes = kdeMs / 60_000L,
                    phoneSharePercent = phonePct,
                    kdeSharePercent = kdePct,
                    peakHour = peakHour,
                    hourlyMinutes = hourlyBuckets,
                    dailyTrend14 = trend14,
                    weekdayMomentum = weekdays,
                    listeningMood = mood,
                    topSongs = topSongs,
                    topArtists = topArtists,
                    activeTrack = active
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CapsuleUiState())

    val historyState: StateFlow<HistoryUiState> = combine(
        _timeframe,
        _historyQuery,
        _historySourceFilter
    ) { tf, rawQuery, source -> Triple(tf, rawQuery, source) }
        .flatMapLatest { (tf, rawQuery, source) ->
            val sinceMs = sinceEpochFor(tf)
            val trimmed = rawQuery.trim()
            val sourceName = source?.name
            combine(
                sessionDao.observeRecentSessions(sinceMs, sourceName, trimmed),
                sessionDao.observeTopSongs(sinceMs, sourceName, 100),
                sessionDao.observeTopArtists(sinceMs, sourceName, 100)
            ) { sessions, songs, artists ->
                val filteredSongs = if (trimmed.isEmpty()) songs else {
                    songs.filter {
                        it.trackTitle.contains(trimmed, ignoreCase = true) ||
                            it.artistName.contains(trimmed, ignoreCase = true)
                    }
                }
                val filteredArtists = if (trimmed.isEmpty()) artists else {
                    artists.filter { it.artistName.contains(trimmed, ignoreCase = true) }
                }
                HistoryUiState(
                    query = rawQuery,
                    sourceFilter = source,
                    sessions = sessions,
                    allSongs = filteredSongs,
                    allArtists = filteredArtists
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), HistoryUiState())

    init {
        refreshInstalledApps()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = runCatching { installedAppsLoader() }.getOrDefault(emptyList())
            _isLoadingApps.value = false
        }
    }

    fun setTimeframe(filter: TimeframeFilter) {
        _timeframe.value = filter
    }

    fun setHistoryQuery(query: String) {
        _historyQuery.value = query
    }

    fun setHistorySourceFilter(source: SourceType?) {
        _historySourceFilter.value = source
    }

    fun toggleAllowedApp(packageName: String, displayLabel: String, enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                allowedAppDao.upsert(
                    AllowedAppEntity(
                        packageName = packageName,
                        displayLabel = displayLabel,
                        addedAtEpochMs = nowEpochMsProvider()
                    )
                )
            } else {
                allowedAppDao.deleteByPackage(packageName)
            }
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            val block: suspend () -> Unit = {
                val target = sessionDao.getById(id)
                if (target != null) {
                    sessionDao.deleteById(id)
                    dailyAggregateDao.recomputeForDay(target.dayKey, nowEpochMsProvider())
                }
            }
            if (database != null) {
                database.withTransaction { block() }
            } else {
                block()
            }
        }
    }

    fun setOnboardingCompleted(completed: Boolean = true) {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(completed)
        }
    }

    fun setBackdropTheme(theme: BackdropTheme) {
        viewModelScope.launch {
            preferencesRepository.setBackdropTheme(theme)
        }
    }

    fun setGlassTuning(ior: Float, refractionStrength: Float, frostDiffusion: Float) {
        viewModelScope.launch {
            preferencesRepository.setGlassTuning(ior, refractionStrength, frostDiffusion)
        }
    }

    suspend fun exportListeningJson(): String = withContext(Dispatchers.IO) {
        val sessions = sessionDao.getAllOnce()
        val exportedIso = Instant.ofEpochMilli(nowEpochMsProvider()).toString()
        ListeningJsonExporter.toJson(sessions, exportedIso)
    }

    fun wipeAllData() {
        viewModelScope.launch {
            val block: suspend () -> Unit = {
                sessionDao.deleteAll()
                dailyAggregateDao.deleteAll()
            }
            if (database != null) {
                database.withTransaction { block() }
            } else {
                block()
            }
        }
    }

    fun clearCloudAccountPreservingLocal() {
        viewModelScope.launch {
            preferencesRepository.clearCloudIdentityPreservingLocalData()
        }
    }

    fun saveProfileAndAvatar(
        displayName: String,
        vibeTag: String,
        shapeId: Int,
        hueIndex: Int,
        frameId: Int
    ) {
        viewModelScope.launch {
            preferencesRepository.saveProfileAndAvatar(displayName, vibeTag, shapeId, hueIndex, frameId)
        }
    }

    private fun sinceEpochFor(filter: TimeframeFilter): Long {
        val daysBack = filter.daysBack ?: return 0L
        return todayProvider()
            .minusDays(daysBack.toLong())
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    class Factory(
        private val database: FrostDatabase,
        private val preferencesRepository: UserPreferencesRepository,
        private val activeTrackFlow: StateFlow<ActiveTrackSnapshot?>,
        private val installedAppsLoader: suspend () -> List<InstalledAppInfo>
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FrostCapsuleViewModel(
                sessionDao = database.listeningSessionDao(),
                dailyAggregateDao = database.dailyAggregateDao(),
                allowedAppDao = database.allowedAppDao(),
                preferencesRepository = preferencesRepository,
                activeTrackFlow = activeTrackFlow,
                installedAppsLoader = installedAppsLoader,
                database = database
            ) as T
        }
    }
}
