package com.frostcapsule.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "allowed_apps")
data class AllowedAppEntity(
    @PrimaryKey
    val packageName: String,
    val displayLabel: String,
    val addedAtEpochMs: Long
)
