package com.frostcapsule.ui.screens.capsule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.local.StreakCalculator
import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.ui.components.FrostMetricChip
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

data class DayActivity(
    val date: LocalDate,
    val totalMinutes: Long,
    val playCount: Int
)

data class MonthHeatmapGrid(
    val yearMonth: YearMonth,
    val leadingBlanks: Int,
    val days: List<DayActivity>,
    val longestStreakAllTime: Int
)

object CalendarHeatmapBuilder {
    fun buildMonthGrid(yearMonth: YearMonth, sessions: List<ListeningSessionEntity>): MonthHeatmapGrid {
        val byDay = sessions.groupBy { it.dayKey }
        val days = (1..yearMonth.lengthOfMonth()).map { day ->
            val date = yearMonth.atDay(day)
            val key = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val rows = byDay[key].orEmpty()
            DayActivity(
                date = date,
                totalMinutes = rows.sumOf { it.listenedMs } / 60_000L,
                playCount = rows.count { it.countedAsPlay }
            )
        }
        val leadingBlanks = yearMonth.atDay(1).dayOfWeek.value - 1 // Mon=0..Sun=6
        val longest = computeLongestStreak(sessions.filter { it.countedAsPlay || it.listenedMs >= 30_000L }.map { it.dayKey })
        return MonthHeatmapGrid(yearMonth, leadingBlanks, days, longest)
    }

    private fun computeLongestStreak(dayKeys: List<String>): Int {
        val dates = dayKeys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.distinct().sorted()
        if (dates.isEmpty()) return 0
        var best = 1
        var cur = 1
        for (i in 1 until dates.size) {
            if (dates[i] == dates[i - 1].plusDays(1)) {
                cur++
                if (cur > best) best = cur
            } else {
                cur = 1
            }
        }
        return best
    }
}

@Composable
fun StreakCalendarScreen(
    allSessions: List<ListeningSessionEntity>,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    var activeMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    val grid = remember(activeMonth, allSessions) {
        CalendarHeatmapBuilder.buildMonthGrid(activeMonth, allSessions)
    }
    val currentStreak = remember(allSessions) {
        StreakCalculator.computeCurrentStreak(
            allSessions.filter { it.countedAsPlay || it.listenedMs >= 30_000L }.map { it.dayKey },
            LocalDate.now()
        )
    }
    val selectedDay = grid.days.firstOrNull { it.date == selectedDate }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FrostMetricChip("Current Streak", "${currentStreak}d", Color(0xFFFFB74D), Modifier.weight(1f))
                FrostMetricChip("Longest Streak", "${grid.longestStreakAllTime}d", Color(0xFFFF8BA7), Modifier.weight(1f))
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { activeMonth = activeMonth.minusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month", tint = Color.White)
                        }
                        Text(
                            "${activeMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${activeMonth.year}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        IconButton(onClick = { activeMonth = activeMonth.plusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month", tint = Color.White)
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text(d, style = MaterialTheme.typography.labelMedium, color = Color(0x99FFFFFF))
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))

                    val totalCells = grid.leadingBlanks + grid.days.size
                    val rows = (totalCells + 6) / 7
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (c in 0 until 7) {
                                val index = r * 7 + c - grid.leadingBlanks
                                if (index in grid.days.indices) {
                                    val cell = grid.days[index]
                                    val isSelected = cell.date == selectedDate
                                    val bg = when {
                                        cell.totalMinutes >= 45 -> Color(0xCCFF4D6D)
                                        cell.totalMinutes >= 15 -> Color(0x88FF5E7E)
                                        cell.totalMinutes > 0 || cell.playCount > 0 -> Color(0x44FF8BA7)
                                        else -> Color(0x18FFFFFF)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bg)
                                            .border(
                                                width = if (isSelected) 2.dp else 0.dp,
                                                color = if (isSelected) Color.White else Color.Transparent,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedDate = cell.date },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "${cell.date.dayOfMonth}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = if (cell.playCount > 0) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        if (selectedDay != null && (selectedDay.totalMinutes > 0 || selectedDay.playCount > 0)) {
                            "${selectedDay.totalMinutes} minutes · ${selectedDay.playCount} full plays logged"
                        } else {
                            "No listening logged on this date."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD9C5CC)
                    )
                }
            }
        }
    }
}
