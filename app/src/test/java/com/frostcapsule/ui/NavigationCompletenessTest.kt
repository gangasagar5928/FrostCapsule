package com.frostcapsule.ui

import com.frostcapsule.ui.navigation.FrostRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationCompletenessTest {

    @Test
    fun allRegisteredRoutes_areUniqueAndCover22PlusConnectedScreens() {
        val routes = FrostRoute.allRoutes
        assertEquals(routes.distinct().size, routes.size)
        assertTrue(routes.size >= 22)
        assertTrue(FrostRoute.ONBOARDING_WELCOME in routes)
        assertTrue(FrostRoute.TAB_CAPSULE in routes)
        assertTrue(FrostRoute.TAB_QUESTS in routes)
        assertTrue(FrostRoute.TAB_HISTORY in routes)
        assertTrue(FrostRoute.TAB_SETTINGS in routes)
        assertTrue(FrostRoute.STORE_PRESETS in routes)
        assertTrue(FrostRoute.STORE_PRO in routes)
        assertTrue(FrostRoute.ACCOUNT_AUTH in routes)
        assertTrue(FrostRoute.PRIVACY_AUDIT in routes)
        assertTrue(FrostRoute.CLOUD_ACCOUNT_DATA in routes)
        assertTrue(FrostRoute.ALLOWED_APPS in routes)
    }
}
