package com.frostcapsule.data.model

enum class SourceType {
    PHONE,
    KDE_CONNECT
}

enum class SyncState {
    LOCAL_ONLY,
    PENDING_SYNC,
    SYNCED
}

enum class TimeframeFilter(val label: String, val daysBack: Int?) {
    TODAY("Today", 0),
    SEVEN_DAYS("7D", 6),
    THIRTY_DAYS("30D", 29),
    ALL_TIME("All", null)
}

enum class BackdropTheme(val id: String, val displayName: String) {
    CRIMSON_WAVE("crimson_wave", "Crimson Wave"),
    SAPPHIRE_DEEP("sapphire_deep", "Sapphire Deep"),
    OBSIDIAN_AURORA("obsidian_aurora", "Obsidian Aurora"),
    EMERALD_PRISM("emerald_prism", "Emerald Prism");

    companion object {
        fun fromId(id: String?): BackdropTheme =
            entries.firstOrNull { it.id == id } ?: CRIMSON_WAVE
    }
}
