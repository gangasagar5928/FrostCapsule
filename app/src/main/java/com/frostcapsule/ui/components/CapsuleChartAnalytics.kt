package com.frostcapsule.ui.components

import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class DailyTrendPoint(
    val dayKey: String,
    val shortLabel: String,
    val totalMinutes: Long,
    val phoneMinutes: Long,
    val kdeMinutes: Long,
    val plays: Int
)

data class WeekdayMomentumPoint(
    val dayOfWeek: DayOfWeek,
    val shortLabel: String,
    val totalMinutes: Long,
    val plays: Int
)

data class ListeningMoodSummary(
    val label: String,
    val detail: String
)

object CapsuleChartAnalytics {

    private val SHORT_DAY_FMT = DateTimeFormatter.ofPattern("d MMM", Locale.US)

    fun buildDailyTrend(
        sessions: List<ListeningSessionEntity>,
        days: Int = 7,
        today: LocalDate = LocalDate.now()
    ): List<DailyTrendPoint> {
        val safeDays = days.coerceIn(1, 30)
        val byDay = sessions.groupBy { it.dayKey }
        val result = ArrayList<DailyTrendPoint>(safeDays)
        for (offset in (safeDays - 1) downTo 0) {
            val date = today.minusDays(offset.toLong())
            val key = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val rows = byDay[key].orEmpty()
            var totalMs = 0L
            var phoneMs = 0L
            var kdeMs = 0L
            var plays = 0
            for (row in rows) {
                totalMs += row.listenedMs
                if (row.sourceType == SourceType.KDE_CONNECT) kdeMs += row.listenedMs else phoneMs += row.listenedMs
                if (row.countedAsPlay) plays++
            }
            result += DailyTrendPoint(
                dayKey = key,
                shortLabel = date.format(SHORT_DAY_FMT),
                totalMinutes = totalMs / 60_000L,
                phoneMinutes = phoneMs / 60_000L,
                kdeMinutes = kdeMs / 60_000L,
                plays = plays
            )
        }
        return result
    }

    fun buildWeekdayMomentum(sessions: List<ListeningSessionEntity>): List<WeekdayMomentumPoint> {
        val buckets = DayOfWeek.entries.associateWith { mutableListOf<ListeningSessionEntity>() }
        for (s in sessions) {
            val date = runCatching { LocalDate.parse(s.dayKey) }.getOrNull() ?: continue
            buckets[date.dayOfWeek]?.add(s)
        }
        return DayOfWeek.entries.map { dow ->
            val rows = buckets[dow].orEmpty()
            WeekdayMomentumPoint(
                dayOfWeek = dow,
                shortLabel = dow.getDisplayName(TextStyle.SHORT, Locale.US),
                totalMinutes = rows.sumOf { it.listenedMs } / 60_000L,
                plays = rows.count { it.countedAsPlay }
            )
        }
    }

    fun classifyMood(sessions: List<ListeningSessionEntity>): ListeningMoodSummary {
        if (sessions.isEmpty()) {
            return ListeningMoodSummary(
                label = "Awaiting First Play",
                detail = "Play a track to reveal your listening signature"
            )
        }
        val hourTotals = LongArray(24)
        var kdeCount = 0
        for (s in sessions) {
            if (s.hourOfDay in 0..23) {
                hourTotals[s.hourOfDay] += s.listenedMs
            }
            if (s.sourceType == SourceType.KDE_CONNECT) kdeCount++
        }
        val peakHour = hourTotals.indices.maxByOrNull { hourTotals[it] } ?: 12
        val baseLabel = when (peakHour) {
            in 22..23, in 0..4 -> "Night Owl Listener"
            in 5..11 -> "Morning Fuel"
            in 12..17 -> "Afternoon Flow"
            else -> "Evening Unwind"
        }
        val detail = if (kdeCount > 0) {
            "Cross-device listener across Phone & Laptop"
        } else {
            "On-the-go mobile listening signature"
        }
        return ListeningMoodSummary(label = baseLabel, detail = detail)
    }
}
