package com.frostcapsule.tracking

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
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

    private data class ControllerRegistration(
        val controller: MediaController,
        val callback: MediaController.Callback,
        var hasEmittedValidSignal: Boolean = false
    )

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var allowlistCollectorJob: Job? = null

    @Volatile
    private var allowedPackages: Set<String> = emptySet()

    private val activeCallbacks = mutableMapOf<MediaSession.Token, ControllerRegistration>()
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
                appContainer.trackerEngine.updateAllowedPackages(
                    packages = updated,
                    eventElapsedMs = SystemClock.elapsedRealtime(),
                    eventEpochMs = System.currentTimeMillis()
                )
                refreshSessionsNow()
                appContainer.refreshActiveSnapshot()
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
        cleanupSessionsListener()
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

        // Only skip notification fallback if a MediaSession controller for this package actually emitted valid track data
        val hasWorkingSession = activeCallbacks.values.any {
            it.controller.packageName == posted.packageName && it.hasEmittedValidSignal
        }
        if (hasWorkingSession) return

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

        val hasWorkingSession = activeCallbacks.values.any {
            it.controller.packageName == removed.packageName && it.hasEmittedValidSignal
        }
        if (hasWorkingSession) return

        appContainer.trackerEngine.onSourceRemoved(
            packageName = removed.packageName,
            eventElapsedMs = SystemClock.elapsedRealtime(),
            eventEpochMs = System.currentTimeMillis()
        )
        appContainer.refreshActiveSnapshot()
    }

    override fun onDestroy() {
        cleanupSessionsListener()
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

        val allowedTokens = allowedControllers.map { it.sessionToken }.toSet()
        val removedTokens = activeCallbacks.keys.filter { it !in allowedTokens }
        val removedPackages = mutableSetOf<String>()

        for (token in removedTokens) {
            val reg = activeCallbacks.remove(token) ?: continue
            runCatching { reg.controller.unregisterCallback(reg.callback) }
            removedPackages += reg.controller.packageName
        }

        // Only emit onSourceRemoved if no active controller remains for that package
        for (pkg in removedPackages) {
            if (activeCallbacks.values.none { it.controller.packageName == pkg }) {
                appContainer.trackerEngine.onSourceRemoved(
                    packageName = pkg,
                    eventElapsedMs = SystemClock.elapsedRealtime(),
                    eventEpochMs = System.currentTimeMillis()
                )
            }
        }

        for (controller in allowedControllers) {
            val token = controller.sessionToken
            if (token !in activeCallbacks) {
                lateinit var reg: ControllerRegistration
                val callback = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        emitFromController(reg)
                    }

                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        emitFromController(reg)
                    }

                    override fun onSessionDestroyed() {
                        activeCallbacks.remove(token)
                        val pkg = controller.packageName
                        if (activeCallbacks.values.none { it.controller.packageName == pkg }) {
                            appContainer.trackerEngine.onSourceRemoved(
                                packageName = pkg,
                                eventElapsedMs = SystemClock.elapsedRealtime(),
                                eventEpochMs = System.currentTimeMillis()
                            )
                        }
                        appContainer.refreshActiveSnapshot()
                    }
                }
                reg = ControllerRegistration(controller, callback)
                runCatching {
                    controller.registerCallback(callback)
                    activeCallbacks[token] = reg
                    emitFromController(reg)
                }
            }
        }
        appContainer.refreshActiveSnapshot()
    }

    private fun emitFromController(reg: ControllerRegistration) {
        val controller = reg.controller
        val pkg = controller.packageName
        if (pkg !in allowedPackages) return
        val metadata = controller.metadata ?: return
        val state = controller.playbackState ?: return

        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
        if (title.isEmpty()) return
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim()
            .takeUnless { it.isNullOrBlank() }
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.trim().orEmpty()
        val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM)?.trim().orEmpty()
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        val isPlaying = state.state == PlaybackState.STATE_PLAYING
        val position = state.position.takeIf { it >= 0L }

        reg.hasEmittedValidSignal = true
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

    private fun cleanupSessionsListener() {
        for (reg in activeCallbacks.values) {
            runCatching { reg.controller.unregisterCallback(reg.callback) }
        }
        activeCallbacks.clear()
        sessionsListener?.let { listener ->
            runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(listener) }
        }
        sessionsListener = null
    }
}
