package com.frostcapsule.data.local

import androidx.room.TypeConverter
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.data.model.SyncState

class FrostConverters {
    @TypeConverter
    fun fromSourceType(value: SourceType): String = value.name

    @TypeConverter
    fun toSourceType(raw: String): SourceType =
        SourceType.entries.firstOrNull { it.name == raw } ?: SourceType.PHONE

    @TypeConverter
    fun fromSyncState(value: SyncState): String = value.name

    @TypeConverter
    fun toSyncState(raw: String): SyncState =
        SyncState.entries.firstOrNull { it.name == raw } ?: SyncState.LOCAL_ONLY
}
