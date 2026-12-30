package com.frostcapsule.ui.navigation

import java.nio.charset.StandardCharsets
import java.util.Base64

object FrostRoute {
    // Section A: Onboarding Flow (5 screens)
    const val ONBOARDING_WELCOME = "onboarding/welcome"
    const val ONBOARDING_PRIVACY = "onboarding/privacy"
    const val ONBOARDING_PERMISSIONS = "onboarding/permissions"
    const val ONBOARDING_APPS = "onboarding/apps"
    const val ONBOARDING_PROFILE = "onboarding/profile"

    // Primary 4-Tab Destinations
    const val TAB_CAPSULE = "tab/capsule"
    const val TAB_QUESTS = "tab/quests" // XpHubScreen
    const val TAB_HISTORY = "tab/history"
    const val TAB_SETTINGS = "tab/settings"

    // Section B: Capsule Deep-Dives (5 contextual screens)
    const val CAPSULE_SONG_PATTERN = "capsule/song/{title}/{artist}"
    const val CAPSULE_ARTIST_PATTERN = "capsule/artist/{artist}"
    const val CAPSULE_CALENDAR = "capsule/calendar"
    const val CAPSULE_WRAPPED = "capsule/wrapped"
    const val CAPSULE_LIVE = "capsule/live"

    // Section C: Gamification & Arena (4 contextual screens + TAB_QUESTS)
    const val QUESTS_CHALLENGES = "quests/challenges"
    const val QUESTS_BADGES = "quests/badges"
    const val QUESTS_ARENA = "quests/arena"
    const val QUESTS_INVITE = "quests/invite"

    // Section D: Store, Account & Privacy (6 contextual screens)
    const val STORE_PRESETS = "store/presets"
    const val STORE_PRO = "store/pro"
    const val ACCOUNT_AUTH = "account/auth"
    const val PRIVACY_AUDIT = "privacy/audit"
    const val CLOUD_ACCOUNT_DATA = "privacy/cloud_data"
    const val ALLOWED_APPS = "privacy/allowed_apps"

    val primaryTabs = setOf(TAB_CAPSULE, TAB_QUESTS, TAB_HISTORY, TAB_SETTINGS)

    val allRoutes = listOf(
        ONBOARDING_WELCOME,
        ONBOARDING_PRIVACY,
        ONBOARDING_PERMISSIONS,
        ONBOARDING_APPS,
        ONBOARDING_PROFILE,
        TAB_CAPSULE,
        TAB_QUESTS,
        TAB_HISTORY,
        TAB_SETTINGS,
        CAPSULE_SONG_PATTERN,
        CAPSULE_ARTIST_PATTERN,
        CAPSULE_CALENDAR,
        CAPSULE_WRAPPED,
        CAPSULE_LIVE,
        QUESTS_CHALLENGES,
        QUESTS_BADGES,
        QUESTS_ARENA,
        QUESTS_INVITE,
        STORE_PRESETS,
        STORE_PRO,
        ACCOUNT_AUTH,
        PRIVACY_AUDIT,
        CLOUD_ACCOUNT_DATA,
        ALLOWED_APPS
    )

    fun isPrimaryTab(route: String?): Boolean = route in primaryTabs

    fun isOnboarding(route: String?): Boolean = route?.startsWith("onboarding/") == true

    fun songDetail(normalizedTitle: String, normalizedArtist: String): String =
        "capsule/song/${encodeArg(normalizedTitle)}/${encodeArg(normalizedArtist)}"

    fun artistDetail(normalizedArtist: String): String =
        "capsule/artist/${encodeArg(normalizedArtist)}"

    fun encodeArg(value: String): String {
        val safe = value.ifEmpty { " " }
        return Base64.getUrlEncoder().withoutPadding()
            .encodeToString(safe.toByteArray(StandardCharsets.UTF_8))
    }

    fun decodeArg(encoded: String): String =
        runCatching {
            val decoded = String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8)
            if (decoded == " ") "" else decoded
        }.getOrDefault("")

    fun titleForRoute(route: String?): String = when {
        route == CAPSULE_CALENDAR -> "Streak Calendar"
        route == CAPSULE_WRAPPED -> "Wrapped Studio"
        route == CAPSULE_LIVE -> "Now Playing"
        route?.startsWith("capsule/song/") == true -> "Track Insights"
        route?.startsWith("capsule/artist/") == true -> "Artist Insights"
        route == QUESTS_CHALLENGES -> "Challenges"
        route == QUESTS_BADGES -> "Badge Vault"
        route == QUESTS_ARENA -> "Frost Arena"
        route == QUESTS_INVITE -> "Invite Friends"
        route == STORE_PRESETS -> "Frost Store"
        route == STORE_PRO -> "FrostCapsule Pro"
        route == ACCOUNT_AUTH -> "Account"
        route == PRIVACY_AUDIT -> "Privacy Audit"
        route == CLOUD_ACCOUNT_DATA -> "Data & Cloud"
        route == ALLOWED_APPS -> "Allowed Apps"
        else -> "FrostCapsule"
    }
}
