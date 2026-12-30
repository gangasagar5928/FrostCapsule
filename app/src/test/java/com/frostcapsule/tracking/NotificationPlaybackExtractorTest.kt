package com.frostcapsule.tracking

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationPlaybackExtractorTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun dummyPendingIntent(): PendingIntent =
        PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE)

    @Test
    fun kdeConnectNotification_withPauseAction_extractsPlayingSignal() {
        val notification = Notification.Builder(context, "media")
            .setContentTitle("Nightcall")
            .setContentText("Kavinsky")
            .setSubText("OutRun")
            .addAction(
                Notification.Action.Builder(null, "Pause", dummyPendingIntent()).build()
            )
            .build()

        val signal = NotificationPlaybackExtractor.extract(
            packageName = "org.kde.kdeconnect_tp",
            notification = notification,
            elapsedMs = 1_000L,
            epochMs = 2_000L
        )

        assertNotNull(signal)
        assertEquals("Nightcall", signal!!.rawTitle)
        assertEquals("Kavinsky", signal.rawArtist)
        assertEquals("OutRun", signal.albumName)
        assertTrue(signal.isPlaying)
        assertFalse(signal.isFromMediaSession)
    }

    @Test
    fun kdeConnectNotification_withPlayAction_extractsPausedSignal() {
        val notification = Notification.Builder(context, "media")
            .setContentTitle("Nightcall")
            .setContentText("Kavinsky")
            .addAction(
                Notification.Action.Builder(null, "Play", dummyPendingIntent()).build()
            )
            .build()

        val signal = NotificationPlaybackExtractor.extract(
            packageName = "org.kde.kdeconnect_tp",
            notification = notification,
            elapsedMs = 5_000L,
            epochMs = 6_000L
        )

        assertNotNull(signal)
        assertFalse(signal!!.isPlaying)
    }

    @Test
    fun nonMediaNotificationFromKdeConnect_returnsNull() {
        val notification = Notification.Builder(context, "status")
            .setContentTitle("Laptop Connected")
            .setContentText("Battery 85%")
            .build()

        val signal = NotificationPlaybackExtractor.extract(
            packageName = "org.kde.kdeconnect_tp",
            notification = notification,
            elapsedMs = 1_000L,
            epochMs = 2_000L
        )

        assertNull(signal)
    }

    @Test
    fun substringWordLikeDisplayOrPlaylist_doesNotTriggerFalseMediaSignal() {
        val notification = Notification.Builder(context, "status")
            .setContentTitle("Display connected")
            .setContentText("Syncing playlist")
            .addAction(Notification.Action.Builder(null, "Display", dummyPendingIntent()).build())
            .build()

        val signal = NotificationPlaybackExtractor.extract(
            packageName = "org.kde.kdeconnect_tp",
            notification = notification,
            elapsedMs = 1_000L,
            epochMs = 2_000L
        )

        assertNull(signal)
    }

    @Test
    fun kdeConnectNotification_withLocalizedActionAndOngoingTransport_extractsPlayingSignal() {
        val notification = Notification.Builder(context, "media")
            .setContentTitle("Starboy")
            .setContentText("The Weeknd")
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Pausa", dummyPendingIntent()).build())
            .build()

        val signal = NotificationPlaybackExtractor.extract(
            packageName = "org.kde.kdeconnect_tp",
            notification = notification,
            elapsedMs = 1_000L,
            epochMs = 2_000L
        )

        assertNotNull(signal)
        assertTrue(signal!!.isPlaying)
    }
}
