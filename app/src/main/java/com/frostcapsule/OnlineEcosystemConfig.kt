package com.frostcapsule

/**
 * Controls opt-in online ecosystem features (Supabase auth, Arena, Store).
 * Both flags default to false so the offline core runs with zero network traffic.
 */
data class OnlineEcosystemConfig(
    val onlineFeaturesEnabled: Boolean = false,
    val supabaseConfigured: Boolean = false
)
