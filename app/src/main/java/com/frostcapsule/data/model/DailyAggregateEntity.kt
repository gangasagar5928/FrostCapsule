package com.frostcapsule.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_aggregates")
data class DailyAggregateEntity(
    @PrimaryKey
    val dayKey: String,
    val totalListenedMs: Long,
    val totalPlays: Int,
    val phoneMs: Long,
    val kdeConnectMs: Long,
    val updatedAtEpochMs: Long
)
