package com.frostcapsule.tracking

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.frostcapsule.FrostCapsuleApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MediaNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var allowlistCollectorJob: Job? = null

    @Volatile
    private var allowedPackages: Set<String> = emptySet()

    private val activeCallbacks = mutableMapOf<MediaController, MediaController.Callback>()
    private var mediaSessionManager: MediaSessionManager? = null
    private var sessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    private val appContainer: AppContainer by lazy {
        (application as FrostCapsuleApp).container
    }

    override fun onCreate() {
        super.onCreate()
        allowlistCollectorJob = serviceScope.launch {
            appContainer.database.allowedAppDao().observeAll().collect { list ->
                val updated = list.map { it.packageName }.toSet()
                allowedPackages = updated
                appContainer.trackerEngine.updateAllowedPackages(updated)
                refreshSessionsNow()
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        val listenerComponent = ComponentName(this, MediaNotificationListenerService::class.java)
        val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            handleActiveSessions(controllers)
        }
        sessionsListener = listener
        runCatching {
            mediaSessionManager?.addOnActiveSessionsChangedListener(listener, listenerComponent)
            handleActiveSessions(mediaSessionManager?.getActiveSessions(listenerComponent))
        }
    }

    override fun onListenerDisconnected() {
        unregisterAllControllerCallbacks()
        sessionsListener?.let { listener ->
            runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(listener) }
        }
        sessionsListener = null
        appContainer.trackerEngine.onShutdownFlush(
            eventElapsedMs = SystemClock.elapsedRealtime(),
            eventEpochMs = System.currentTimeMillis()
        )
        appContainer.refreshActiveSnapshot()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        // Line-1 privacy gate: exit before inspecting any notification content
        if (posted.packageName !in allowedPackages) return

        // Prefer active MediaSession for same package when available
        val hasSessionController = activeCallbacks.keys.any { it.packageName == posted.packageName }
        if (hasSessionController) return

        val signal = NotificationPlaybackExtractor.extract(
            sbn = posted,
            elapsedMs = SystemClock.elapsedRealtime(),
            epochMs = System.currentTimeMillis()
        ) ?: return

        appContainer.trackerEngine.onPlaybackSignal(signal)
        appContainer.refreshActiveSnapshot()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val removed = sbn ?: return
        // Line-1 privacy gate
        if (removed.packageName !in allowedPackages) return

        val hasSessionController = activeCallbacks.keys.any { it.packageName == removed.packageName }
        if (hasSessionController) return

        appContainer.trackerEngine.onSourceRemoved(
            packageName = removed.packageName,
            eventElapsedMs = SystemClock.elapsedRealtime(),
            eventEpochMs = System.currentTimeMillis()
        )
        appContainer.refreshActiveSnapshot()
    }

    override fun onDestroy() {
        unregisterAllControllerCallbacks()
        appContainer.trackerEngine.onShutdownFlush(
            eventElapsedMs = SystemClock.elapsedRealtime(),
            eventEpochMs = System.currentTimeMillis()
        )
        appContainer.refreshActiveSnapshot()
        allowlistCollectorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun refreshSessionsNow() {
        val listenerComponent = ComponentName(this, MediaNotificationListenerService::class.java)
        runCatching {
            handleActiveSessions(mediaSessionManager?.getActiveSessions(listenerComponent))
        }
    }

    private fun handleActiveSessions(controllers: List<MediaController>?) {
        // Line-1 privacy gate for MediaSession controllers
        val allowedControllers = controllers
            .orEmpty()
            .filter { it.packageName in allowedPackages }

        val allowedSet = allowedControllers.toSet()
        val removed = activeCallbacks.keys.filter { it !in allowedSet }
        for (controller in removed) {
            activeCallbacks.remove(controller)?.let { callback ->
                runCatching { controller.unregisterCallback(callback) }
            }
            appContainer.trackerEngine.onSourceRemoved(
                packageName = controller.packageName,
                eventElapsedMs = SystemClock.elapsedRealtime(),
                eventEpochMs = System.currentTimeMillis()
            )
        }

        for (controller in allowedControllers) {
            if (controller !in activeCallbacks) {
                val callback = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        emitFromController(controller)
                    }

                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        emitFromController(controller)
                    }

                    override fun onSessionDestroyed() {
                        activeCallbacks.remove(controller)
                        appContainer.trackerEngine.onSourceRemoved(
                            packageName = controller.packageName,
                            eventElapsedMs = SystemClock.elapsedRealtime(),
                            eventEpochMs = System.currentTimeMillis()
                        )
                        appContainer.refreshActiveSnapshot()
                    }
                }
                activeCallbacks[controller] = callback
                controller.registerCallback(callback)
                emitFromController(controller)
            }
        }
        appContainer.refreshActiveSnapshot()
    }

    private fun emitFromController(controller: MediaController) {
        val pkg = controller.packageName
        if (pkg !in allowedPackages) return
        val metadata = controller.metadata ?: return
        val state = controller.playbackState ?: return

        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
        if (title.isEmpty()) return
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim()
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.trim().orEmpty()
        val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM)?.trim().orEmpty()
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        val isPlaying = state.state == PlaybackState.STATE_PLAYING
        val position = state.position.takeIf { it >= 0L }

        appContainer.trackerEngine.onPlaybackSignal(
            PlaybackSignal(
                packageName = pkg,
                rawTitle = title,
                rawArtist = artist,
                albumName = album,
                isPlaying = isPlaying,
                durationMs = duration,
                positionMs = position,
                isFromMediaSession = true,
                eventElapsedMs = SystemClock.elapsedRealtime(),
                eventEpochMs = System.currentTimeMillis()
            )
        )
        appContainer.refreshActiveSnapshot()
    }

    private fun unregisterAllControllerCallbacks() {
        for ((controller, callback) in activeCallbacks) {
            runCatching { controller.unregisterCallback(callback) }
        }
        activeCallbacks.clear()
    }
}
