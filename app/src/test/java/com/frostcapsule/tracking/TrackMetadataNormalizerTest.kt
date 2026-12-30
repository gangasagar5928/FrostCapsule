package com.frostcapsule.tracking

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackMetadataNormalizerTest {

    @Test
    fun resolveTitleAndArtist_splitsCombinedDashWhenArtistBlank() {
        val (title, artist) = TrackMetadataNormalizer.resolveTitleAndArtist(
            rawTitle = "CRXSXDE - HARDCORE FREAK",
            rawArtist = ""
        )
        assertEquals("HARDCORE FREAK", title)
        assertEquals("CRXSXDE", artist)
    }

    @Test
    fun resolveTitleAndArtist_preservesExplicitArtistWithoutSplittingTitle() {
        val (title, artist) = TrackMetadataNormalizer.resolveTitleAndArtist(
            rawTitle = "Part 1 - Intro",
            rawArtist = "Daft Punk"
        )
        assertEquals("Part 1 - Intro", title)
        assertEquals("Daft Punk", artist)
    }

    @Test
    fun normalizeKey_stripsFeaturingAndExtraWhitespace() {
        val a = TrackMetadataNormalizer.normalizeKey("Midnight City (feat. M83)", "  M83  ")
        val b = TrackMetadataNormalizer.normalizeKey("midnight   city", "m83")
        val c = TrackMetadataNormalizer.normalizeKey("Midnight City feat. M83", "M83")
        assertEquals(a, b)
        assertEquals(a, c)
        assertEquals("midnight city", a.normalizedTitle)
        assertEquals("m83", a.normalizedArtist)
    }
}
