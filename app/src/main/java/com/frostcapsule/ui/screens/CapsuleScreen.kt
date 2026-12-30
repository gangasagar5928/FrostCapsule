package com.frostcapsule.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.data.model.TimeframeFilter
import com.frostcapsule.ui.CapsuleUiState
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.CrystalFrostFloatingPill
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.motion.FrostMotion
import com.frostcapsule.ui.motion.tactilePress
import com.frostcapsule.ui.theme.FrostTokens
import kotlin.math.roundToInt

@Composable
fun CapsuleScreen(
    state: CapsuleUiState,
    glassParams: GlassShaderParams,
    isGuestMode: Boolean,
    onOpenAccountOrSettings: () -> Unit,
    onSeeFullHistory: () -> Unit,
    onOpenSongDetail: (String, String) -> Unit = { _, _ -> },
    onOpenArtistDetail: (String) -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenWrapped: () -> Unit = {},
    onOpenLiveNow: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Scrollable Capsule body recorded into Tier-2 underlay; sticky timeframe pill floats in MainActivity overlay
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 74.dp,
            bottom = 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Sound Capsule",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = if (isGuestMode) "Personal Offline Capsule" else "Synced Capsule",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD9C5CC)
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(FrostTokens.Radius.pill))
                        .background(Color(0x28FFFFFF))
                        .tactilePress(role = Role.Button, onClick = onOpenAccountOrSettings)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.AccountCircle,
                        contentDescription = "Account",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isGuestMode) "Guest" else "Account",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }

        state.activeTrack?.let { live ->
            item {
                CrystalFrostCard(
                    params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
                    modifier = Modifier.fillMaxWidth().tactilePress(role = Role.Button, onClick = onOpenLiveNow)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (live.isPlaying) Color(0xFF4ADE80) else Color(0xFFFBBF24))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = live.trackTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = live.artistName.ifBlank { live.packageName },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xD9FFFFFF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (live.sourceType == SourceType.KDE_CONNECT) "Laptop · KDE" else "Phone",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (live.sourceType == SourceType.KDE_CONNECT) Color(0xFF79C0FF) else Color(0xFFFF8BA7)
                        )
                    }
                }
            }
        }

        item {
            HeroCapsuleCard(state = state, glassParams = glassParams)
        }

        item {
            CapsuleStoryPager(state = state, glassParams = glassParams)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                CrystalFrostCard(
                    params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
                    modifier = Modifier.weight(1f).tactilePress(role = Role.Button, onClick = onOpenCalendar)
                ) {
                    Row(modifier = Modifier.padding(FrostTokens.Space.md), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarMonth, null, tint = FrostTokens.ColorRamp.SemanticAmber, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(FrostTokens.Space.sm))
                        Text("Streak Calendar", style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary)
                    }
                }
                CrystalFrostCard(
                    params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
                    modifier = Modifier.weight(1f).tactilePress(role = Role.Button, onClick = onOpenWrapped)
                ) {
                    Row(modifier = Modifier.padding(FrostTokens.Space.md), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = FrostTokens.ColorRamp.AccentRose, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(FrostTokens.Space.sm))
                        Text("Wrapped Studio", style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Top Songs", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                    "See all",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFFF8BA7),
                    modifier = Modifier.clickable(onClick = onSeeFullHistory)
                )
            }
        }

        if (state.topSongs.isEmpty()) {
            item {
                CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No tracked plays yet. Listen to music on your phone or laptop (KDE Connect) to populate your Sound Capsule.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xD9FFFFFF),
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            itemsIndexed(state.topSongs.take(5)) { index, song ->
                CrystalFrostCard(
                    params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactilePress(role = Role.Button) { onOpenSongDetail(song.normalizedTitle, song.normalizedArtist) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFFFF8BA7),
                            modifier = Modifier.width(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.trackTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.artistName.ifBlank { "Unknown Artist" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xB3FFFFFF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (song.primarySource == SourceType.KDE_CONNECT) {
                            Icon(
                                Icons.Rounded.LaptopMac,
                                contentDescription = "KDE Connect",
                                tint = Color(0xFF79C0FF),
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(16.dp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${song.playCount} plays",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${song.totalListenedMs / 60_000L} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xB3FFFFFF)
                            )
                        }
                    }
                }
            }
        }

        if (state.topArtists.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Top Artists", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        "See all",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFF8BA7),
                        modifier = Modifier.clickable(onClick = onSeeFullHistory)
                    )
                }
            }
            itemsIndexed(state.topArtists.take(5)) { index, artist ->
                CrystalFrostCard(
                    params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactilePress(role = Role.Button) { onOpenArtistDetail(artist.normalizedArtist) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${index + 1}", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFF8BA7), modifier = Modifier.width(24.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(artist.artistName, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${artist.playCount} plays", style = MaterialTheme.typography.labelMedium, color = Color(0xB3FFFFFF))
                        }
                        Text("${artist.totalListenedMs / 60_000L} min", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun CapsuleTimeframeFloatingPill(
    selectedTimeframe: TimeframeFilter,
    glassParams: GlassShaderParams,
    onSelectTimeframe: (TimeframeFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    CrystalFrostFloatingPill(
        params = glassParams.copy(cornerRadiusDp = 999f, bevelWidthDp = 14f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TimeframeFilter.entries.forEach { filter ->
                val selected = selectedTimeframe == filter
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(FrostTokens.Radius.pill))
                        .background(if (selected) Color(0x45FFFFFF) else Color.Transparent)
                        .tactilePress(role = Role.Tab) { onSelectTimeframe(filter) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = FrostTokens.ColorRamp.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroCapsuleCard(
    state: CapsuleUiState,
    glassParams: GlassShaderParams
) {
    val animatedMinutes by animateIntAsState(
        targetValue = state.totalMinutes.toInt(),
        animationSpec = tween(durationMillis = 280, easing = FrostMotion.EaseOut),
        label = "hero_minutes"
    )
    val animatedPhoneFrac by animateFloatAsState(
        targetValue = (state.phoneSharePercent / 100f).coerceIn(0f, 1f),
        animationSpec = FrostMotion.SnappySpring,
        label = "hero_phone_split"
    )

    CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${state.timeframe.label} capsule",
                    style = MaterialTheme.typography.labelMedium,
                    color = FrostTokens.ColorRamp.AccentRoseSoft
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = FrostTokens.ColorRamp.SemanticAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(FrostTokens.Space.xs))
                    Text(
                        "${state.currentStreakDays}d streak",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostTokens.ColorRamp.TextPrimary
                    )
                }
            }
            Spacer(Modifier.height(FrostTokens.Space.sm))
            Text(
                text = "$animatedMinutes min",
                style = MaterialTheme.typography.displayLarge,
                color = FrostTokens.ColorRamp.TextPrimary
            )
            Text(
                text = "${state.totalPlays} plays · ${state.uniqueSongsOrTracksLabel()}",
                style = MaterialTheme.typography.bodyMedium,
                color = FrostTokens.ColorRamp.TextSecondary
            )
            Spacer(Modifier.height(FrostTokens.Space.md))

            val hasSplit = state.phoneMinutes + state.kdeMinutes > 0L
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(FrostTokens.Radius.pill))
                    .background(Color(0x33FFFFFF))
            ) {
                if (hasSplit) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (animatedPhoneFrac > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(animatedPhoneFrac.coerceAtLeast(0.02f))
                                    .height(8.dp)
                                    .background(FrostTokens.ColorRamp.AccentRose)
                            )
                        }
                        val kdeFraction = (1f - animatedPhoneFrac).coerceAtLeast(0f)
                        if (kdeFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(kdeFraction.coerceAtLeast(0.02f))
                                    .height(8.dp)
                                    .background(FrostTokens.ColorRamp.AccentSky)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(FrostTokens.Space.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PhoneAndroid, null, tint = FrostTokens.ColorRamp.AccentRoseSoft, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(FrostTokens.Space.xs))
                    Text(
                        "Phone ${state.phoneMinutes}m (${state.phoneSharePercent.roundToInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostTokens.ColorRamp.TextSecondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LaptopMac, null, tint = FrostTokens.ColorRamp.AccentSky, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(FrostTokens.Space.xs))
                    Text(
                        "Laptop ${state.kdeMinutes}m (${state.kdeSharePercent.roundToInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostTokens.ColorRamp.TextSecondary
                    )
                }
            }
        }
    }
}

private fun CapsuleUiState.uniqueSongsOrTracksLabel(): String =
    "$uniqueTracks songs · $uniqueArtists artists"
