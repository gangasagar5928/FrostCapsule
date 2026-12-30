package com.frostcapsule.tracking

import android.app.Notification
import android.service.notification.StatusBarNotification

object NotificationPlaybackExtractor {

    private val PAUSE_WORDS = listOf("pause", "stop")
    private val PLAY_WORDS = listOf("play", "resume")

    fun extract(
        sbn: StatusBarNotification,
        elapsedMs: Long,
        epochMs: Long
    ): PlaybackSignal? {
        val notification = sbn.notification ?: return null
        return extract(sbn.packageName, notification, elapsedMs, epochMs)
    }

    fun extract(
        packageName: String,
        notification: Notification,
        elapsedMs: Long,
        epochMs: Long
    ): PlaybackSignal? {
        val extras = notification.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        if (title.isEmpty()) return null

        val artist = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val album = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

        val hasMediaSession = extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
            extras.getString(Notification.EXTRA_TEMPLATE) == Notification.MediaStyle::class.java.name

        val actionTitles = notification.actions
            ?.mapNotNull { it.title?.toString()?.trim()?.lowercase() }
            .orEmpty()

        val hasPauseAction = actionTitles.any { label -> PAUSE_WORDS.any { word -> word in label } }
        val hasPlayAction = actionTitles.any { label -> PLAY_WORDS.any { word -> word in label } }

        // Require explicit media style/token or transport action so status notifications (e.g. KDE battery) never log as songs
        if (!hasMediaSession && !hasPauseAction && !hasPlayAction) {
            return null
        }

        val isPlaying = when {
            hasPauseAction -> true
            hasPlayAction -> false
            else -> (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        }

        return PlaybackSignal(
            packageName = packageName,
            rawTitle = title,
            rawArtist = artist,
            albumName = album,
            isPlaying = isPlaying,
            durationMs = 0L,
            positionMs = null,
            isFromMediaSession = false,
            eventElapsedMs = elapsedMs,
            eventEpochMs = epochMs
        )
    }
}
