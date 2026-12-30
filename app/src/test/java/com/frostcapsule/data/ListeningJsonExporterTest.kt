package com.frostcapsule.data

import com.frostcapsule.data.local.ListeningJsonExporter
import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.data.model.SyncState
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ListeningJsonExporterTest {

    @Test
    fun toJson_emptyListProducesValidZeroCountJson() {
        val json = ListeningJsonExporter.toJson(emptyList(), "2026-12-30T14:30:00Z")
        val parsed = JSONObject(json)
        assertEquals(1, parsed.getInt("schemaVersion"))
        assertEquals(0, parsed.getInt("sessionCount"))
        assertEquals(0, parsed.getJSONArray("sessions").length())
    }

    @Test
    fun toJson_escapesSpecialCharactersAndIncludesSourceType() {
        val session = ListeningSessionEntity(
            id = 7L,
            clientSessionUuid = "abc-123",
            trackTitle = "Quote \"Song\"\nLine2",
            normalizedTitle = "quote song line2",
            artistName = "Artist \\ One",
            normalizedArtist = "artist one",
            albumName = "Album",
            packageName = "org.kde.kdeconnect_tp",
            sourceType = SourceType.KDE_CONNECT,
            startedAtEpochMs = 1000L,
            endedAtEpochMs = 61000L,
            listenedMs = 60000L,
            trackDurationMs = 180000L,
            countedAsPlay = true,
            dayKey = "2026-12-30",
            hourOfDay = 14,
            syncState = SyncState.LOCAL_ONLY
        )
        val parsed = JSONObject(ListeningJsonExporter.toJson(listOf(session), "2026-12-30T14:30:00Z"))
        assertEquals(1, parsed.getInt("sessionCount"))
        val item = parsed.getJSONArray("sessions").getJSONObject(0)
        assertEquals("Quote \"Song\"\nLine2", item.getString("trackTitle"))
        assertEquals("KDE_CONNECT", item.getString("sourceType"))
    }
}
