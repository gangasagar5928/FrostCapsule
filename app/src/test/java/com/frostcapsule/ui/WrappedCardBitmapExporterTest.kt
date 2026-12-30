package com.frostcapsule.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.frostcapsule.data.model.BackdropTheme
import com.frostcapsule.data.model.TopArtistProjection
import com.frostcapsule.data.model.TopSongProjection
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.ui.screens.capsule.WrappedCardBitmapExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WrappedCardBitmapExporterTest {

    @Test
    fun exportWrappedPng_handlesBothEmptyAndPopulatedCapsuleStates() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val emptyFile = WrappedCardBitmapExporter.renderToCachePng(
            context = context,
            state = CapsuleUiState(),
            displayName = "Listener",
            theme = BackdropTheme.CRIMSON_WAVE,
            cardIndex = 0
        )
        assertTrue(emptyFile.exists())
        val emptyBytes = emptyFile.readBytes()
        assertTrue(emptyBytes.size > 100)
        // PNG magic header: 0x89 0x50 0x4E 0x47
        assertEquals(0x89.toByte(), emptyBytes[0])
        assertEquals(0x50.toByte(), emptyBytes[1])
        assertEquals(0x4E.toByte(), emptyBytes[2])
        assertEquals(0x47.toByte(), emptyBytes[3])

        val populatedFile = WrappedCardBitmapExporter.renderToCachePng(
            context = context,
            state = CapsuleUiState(
                totalMinutes = 420L,
                totalPlays = 95,
                currentStreakDays = 6,
                phoneMinutes = 260L,
                kdeMinutes = 160L,
                topSongs = listOf(
                    TopSongProjection("Nightcall", "Kavinsky", "nightcall", "kavinsky", 18, 540_000L, SourceType.KDE_CONNECT)
                ),
                topArtists = listOf(
                    TopArtistProjection("Kavinsky", "kavinsky", 24, 900_000L, "Nightcall")
                )
            ),
            displayName = "Mukul",
            theme = BackdropTheme.SAPPHIRE_DEEP,
            cardIndex = 1
        )
        assertTrue(populatedFile.exists() && populatedFile.length() > 100)
    }
}
