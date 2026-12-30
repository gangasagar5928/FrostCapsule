package com.frostcapsule.ui

import com.frostcapsule.ui.navigation.FrostRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FrostRouteTest {

    @Test
    fun songAndArtistRoutes_roundTripSpecialCharactersSafely() {
        val route = FrostRoute.songDetail(
            normalizedTitle = "part 1 / intro? #1",
            normalizedArtist = "daft & punk"
        )
        val encodedParts = route.removePrefix("capsule/song/").split("/")
        assertEquals(2, encodedParts.size)
        assertEquals("part 1 / intro? #1", FrostRoute.decodeArg(encodedParts[0]))
        assertEquals("daft & punk", FrostRoute.decodeArg(encodedParts[1]))

        val artistRoute = FrostRoute.artistDetail("AC/DC ★")
        val encodedArtist = artistRoute.removePrefix("capsule/artist/")
        assertEquals("AC/DC ★", FrostRoute.decodeArg(encodedArtist))
    }

    @Test
    fun primaryTabCheck_identifiesFourMainTabsOnly() {
        assertTrue(FrostRoute.isPrimaryTab(FrostRoute.TAB_CAPSULE))
        assertTrue(FrostRoute.isPrimaryTab(FrostRoute.TAB_QUESTS))
        assertTrue(FrostRoute.isPrimaryTab(FrostRoute.TAB_HISTORY))
        assertTrue(FrostRoute.isPrimaryTab(FrostRoute.TAB_SETTINGS))
        assertFalse(FrostRoute.isPrimaryTab(FrostRoute.ONBOARDING_WELCOME))
        assertFalse(FrostRoute.isPrimaryTab(FrostRoute.CAPSULE_WRAPPED))
        assertFalse(FrostRoute.isPrimaryTab(FrostRoute.STORE_PRO))
    }
}
