package com.frostcapsule.tracking

import android.app.Notification
import android.service.notification.StatusBarNotification

object NotificationPlaybackExtractor {

    private val PAUSE_TOKEN_REGEX = Regex("""\b(pause|stop|pausa|pausar|anhalten)\b""", RegexOption.IGNORE_CASE)
    private val PLAY_TOKEN_REGEX = Regex("""\b(play|resume|reproducir|wiedergabe|abspielen)\b""", RegexOption.IGNORE_CASE)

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
            ?.mapNotNull { it.title?.toString()?.trim() }
            .orEmpty()

        val hasPauseAction = actionTitles.any { PAUSE_TOKEN_REGEX.containsMatchIn(it) }
        val hasPlayAction = actionTitles.any { PLAY_TOKEN_REGEX.containsMatchIn(it) }
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        val isKdeTransport = packageName == SessionTrackerEngine.KDE_CONNECT_PACKAGE &&
            (notification.category == Notification.CATEGORY_TRANSPORT || (isOngoing && actionTitles.isNotEmpty()))

        // Require explicit media style/token, whole-word transport action, or KDE transport category
        if (!hasMediaSession && !hasPauseAction && !hasPlayAction && !isKdeTransport) {
            return null
        }

        val isPlaying = when {
            hasPauseAction -> true
            hasPlayAction -> false
            else -> isOngoing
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
