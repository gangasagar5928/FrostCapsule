package com.frostcapsule

/**
 * Controls opt-in online ecosystem features (Supabase Auth, Frost Arena, Store, Google Play Billing).
 * All flags default to false so the offline core runs with zero network traffic or fabricated online states.
 */
data class OnlineEcosystemConfig(
    val onlineFeaturesEnabled: Boolean = false,
    val supabaseConfigured: Boolean = false,
    val playBillingConfigured: Boolean = false,
    val arenaOnlineEnabled: Boolean = false,
    val storeOnlineEnabled: Boolean = false
)
