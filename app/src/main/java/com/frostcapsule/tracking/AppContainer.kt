package com.frostcapsule.tracking

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.room.withTransaction
import com.frostcapsule.data.local.FrostDatabase
import com.frostcapsule.data.local.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: FrostDatabase = FrostDatabase.getInstance(appContext)
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(appContext)
    val installedAppRepository: InstalledAppRepository = InstalledAppRepository(appContext)

    private val _activeTrack = MutableStateFlow<ActiveTrackSnapshot?>(null)
    val activeTrack: StateFlow<ActiveTrackSnapshot?> = _activeTrack.asStateFlow()

    val trackerEngine: SessionTrackerEngine = SessionTrackerEngine(
        onSessionFinalized = { session ->
            ioScope.launch {
                database.withTransaction {
                    val inserted = database.listeningSessionDao().insert(session)
                    if (inserted != -1L) {
                        database.dailyAggregateDao().recomputeForDay(
                            dayKey = session.dayKey,
                            updatedAtEpochMs = session.endedAtEpochMs
                        )
                    }
                }
            }
        }
    )

    init {
        ioScope.launch {
            database.allowedAppDao().observeAll().collect { apps ->
                trackerEngine.updateAllowedPackages(apps.map { it.packageName }.toSet())
            }
        }
    }

    fun refreshActiveSnapshot() {
        _activeTrack.value = trackerEngine.currentSnapshot()
    }
}

object NotificationListenerStatusHelper {
    fun isNotificationAccessEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val flat = ComponentName(context, MediaNotificationListenerService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(flat, ignoreCase = true) }
    }

    fun requestRebind(context: Context) {
        if (isNotificationAccessEnabled(context)) {
            runCatching {
                NotificationListenerService.requestRebind(
                    ComponentName(context, MediaNotificationListenerService::class.java)
                )
            }
        }
    }
}
