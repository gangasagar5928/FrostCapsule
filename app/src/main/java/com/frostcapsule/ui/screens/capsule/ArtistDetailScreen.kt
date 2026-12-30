package com.frostcapsule.ui.screens.capsule

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.ui.components.FrostMetricChip
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import kotlin.math.roundToInt

@Composable
fun ArtistDetailScreen(
    normalizedArtist: String,
    allSessions: List<ListeningSessionEntity>,
    glassParams: GlassShaderParams,
    onOpenSong: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val stats = remember(normalizedArtist, allSessions) {
        SongArtistStatsAggregator.buildArtistDetail(normalizedArtist, allSessions)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stats.artistName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FrostMetricChip("Plays", "${stats.playCount}", Color(0xFFFF8BA7), Modifier.weight(1f))
                        FrostMetricChip("Minutes", "${stats.totalListenedMs / 60_000L}m", Color.White, Modifier.weight(1f))
                        FrostMetricChip("Share", "${stats.shareOfTotalPercent.roundToInt()}%", Color(0xFF79C0FF), Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Phone: ${stats.phoneMs / 60_000L}m", color = Color(0xFFFF8BA7), style = MaterialTheme.typography.labelMedium)
                        Text("Laptop · KDE: ${stats.kdeMs / 60_000L}m", color = Color(0xFF79C0FF), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item {
            Text("Tracks by ${stats.artistName} (${stats.rankedSongs.size})", style = MaterialTheme.typography.titleMedium, color = Color.White)
        }

        itemsIndexed(stats.rankedSongs) { idx, song ->
            CrystalFrostCard(
                params = glassParams.copy(cornerRadiusDp = 18f, bevelWidthDp = 10f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSong(song.normalizedTitle, normalizedArtist) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${idx + 1}. ", color = Color(0xFFFF8BA7), fontWeight = FontWeight.Bold)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(song.trackTitle, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (song.primarySource == SourceType.KDE_CONNECT) "Includes Laptop · KDE Connect" else "Phone",
                            color = Color(0xB3FFFFFF),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Text("${song.playCount}× · ${song.totalListenedMs / 60_000L}m", color = Color.White)
                }
            }
        }
    }
}
