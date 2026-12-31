package com.frostcapsule.ui.screens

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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.FrostAvatarConfig
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.data.model.TimeframeFilter
import com.frostcapsule.data.model.UserPreferencesState
import com.frostcapsule.tracking.NotificationListenerStatusHelper
import com.frostcapsule.ui.CapsuleUiState
import com.frostcapsule.ui.components.CrystalAvatarBadge
import com.frostcapsule.ui.components.ListeningTrendLineChart
import com.frostcapsule.ui.components.LiveSpectrumPreviewCanvas
import com.frostcapsule.ui.components.SourceSplitDonutChart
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
    prefs: UserPreferencesState,
    allowedAppsCount: Int,
    glassParams: GlassShaderParams,
    onOpenAccountOrSettings: () -> Unit,
    onSeeFullHistory: () -> Unit,
    onOpenSongDetail: (String, String) -> Unit = { _, _ -> },
    onOpenArtistDetail: (String) -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenWrapped: () -> Unit = {},
    onOpenLiveNow: () -> Unit = {},
    onOpenQuests: () -> Unit = {},
    onOpenStore: () -> Unit = {},
    onOpenPrivacyAudit: () -> Unit = {},
    onOpenAllowedApps: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listenerActive = NotificationListenerStatusHelper.isNotificationAccessEnabled(context)
    val avatar = FrostAvatarConfig(prefs.avatarShapeId, prefs.avatarHueIndex, prefs.avatarFrameId)
    var trendDays by remember { mutableIntStateOf(7) }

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
        // Personalized Crystal Avatar Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .tactilePress(role = Role.Button, onClick = onOpenAccountOrSettings)
                ) {
                    CrystalAvatarBadge(config = avatar, size = 48.dp)
                    Column {
                        Text(
                            text = "${prefs.displayName}'s Capsule",
                            style = MaterialTheme.typography.headlineMedium,
                            color = FrostTokens.ColorRamp.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${prefs.vibeTag} · ${state.listeningMood.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = FrostTokens.ColorRamp.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(FrostTokens.Radius.pill))
                        .background(Color(0x28FFFFFF))
                        .tactilePress(role = Role.Button, onClick = onOpenPrivacyAudit)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (listenerActive) FrostTokens.ColorRamp.SemanticSuccess else FrostTokens.ColorRamp.SemanticAmber)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (listenerActive) "Listening" else "Setup",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostTokens.ColorRamp.TextPrimary
                    )
                }
            }
        }

        // Live Track Card when playing
        state.activeTrack?.let { live ->
            item {
                CrystalFrostCard(
                    params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
                    modifier = Modifier.fillMaxWidth().tactilePress(role = Role.Button, onClick = onOpenLiveNow)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (live.isPlaying) FrostTokens.ColorRamp.SemanticSuccess else FrostTokens.ColorRamp.SemanticAmber)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(live.trackTitle, style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(live.artistName.ifBlank { live.packageName }, style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                text = if (live.sourceType == SourceType.KDE_CONNECT) "Laptop · KDE" else "Phone",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (live.sourceType == SourceType.KDE_CONNECT) FrostTokens.ColorRamp.AccentSky else FrostTokens.ColorRamp.AccentRoseSoft
                            )
                        }
                        if (live.isPlaying) {
                            LiveSpectrumPreviewCanvas(modifier = Modifier.fillMaxWidth().height(24.dp))
                        }
                    }
                }
            }
        }

        // Engaging Live Quick-Start Checklist when user just entered app or hasn't finished setup
        if (state.totalPlays == 0 || !listenerActive || allowedAppsCount == 0) {
            item {
                QuickStartReadinessCard(
                    listenerActive = listenerActive,
                    allowedAppsCount = allowedAppsCount,
                    hasPlays = state.totalPlays > 0,
                    glassParams = glassParams,
                    onOpenPrivacyAudit = onOpenPrivacyAudit,
                    onOpenAllowedApps = onOpenAllowedApps
                )
            }
        }

        // Hero Sound Capsule Card with Donut Graph
        item {
            HeroCapsuleCard(state = state, glassParams = glassParams)
        }

        // Dedicated Daily Listening Trend Graph Card
        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Listening Trend", style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary)
                            Text("Minutes per day · tap points", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(7, 14).forEach { days ->
                                val selected = trendDays == days
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(FrostTokens.Radius.pill))
                                        .background(if (selected) Color(0x55FF5E7E) else Color(0x22FFFFFF))
                                        .tactilePress { trendDays = days }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text("${days}D", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextPrimary)
                                }
                            }
                        }
                    }
                    ListeningTrendLineChart(points = state.dailyTrend14.takeLast(trendDays))
                }
            }
        }

        // 6-Page Interactive Capsule Story Carousel (includes Weekly Bars, Line Graph, Donut, 24h Clock)
        item {
            CapsuleStoryPager(state = state, glassParams = glassParams)
        }

        // 2x2 Bento Quick-Access Hub
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    BentoActionTile(Icons.Rounded.CalendarMonth, "Streak Calendar", "${state.currentStreakDays}d streak", FrostTokens.ColorRamp.SemanticAmber, glassParams, Modifier.weight(1f), onOpenCalendar)
                    BentoActionTile(Icons.Rounded.AutoAwesome, "Wrapped Studio", "Share PNG card", FrostTokens.ColorRamp.AccentRose, glassParams, Modifier.weight(1f), onOpenWrapped)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    BentoActionTile(Icons.Rounded.EmojiEvents, "Quests & XP", "Badges & Arena", FrostTokens.ColorRamp.AccentSky, glassParams, Modifier.weight(1f), onOpenQuests)
                    BentoActionTile(Icons.Rounded.Palette, "Crystal Themes", "4 live shaders", Color(0xFFC084FC), glassParams, Modifier.weight(1f), onOpenStore)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Top Songs", style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary)
                Text(
                    "See all",
                    style = MaterialTheme.typography.labelMedium,
                    color = FrostTokens.ColorRamp.AccentRoseSoft,
                    modifier = Modifier.clickable(onClick = onSeeFullHistory)
                )
            }
        }

        if (state.topSongs.isEmpty()) {
            item {
                CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Your Top Songs and Artists graphs populate automatically the moment your first 30s track plays on Phone or Laptop (KDE Connect).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FrostTokens.ColorRamp.TextSecondary,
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
                        Text("${index + 1}", style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.AccentRoseSoft, modifier = Modifier.width(24.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(song.trackTitle, style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song.artistName.ifBlank { "Unknown Artist" }, style = MaterialTheme.typography.bodyMedium, color = FrostTokens.ColorRamp.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (song.primarySource == SourceType.KDE_CONNECT) {
                            Icon(Icons.Rounded.LaptopMac, "KDE Connect", tint = FrostTokens.ColorRamp.AccentSky, modifier = Modifier.padding(end = 8.dp).size(16.dp))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${song.playCount} plays", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = FrostTokens.ColorRamp.TextPrimary)
                            Text("${song.totalListenedMs / 60_000L} min", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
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
                    Text("Top Artists", style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary)
                    Text(
                        "See all",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostTokens.ColorRamp.AccentRoseSoft,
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
                        Text("${index + 1}", style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.AccentRoseSoft, modifier = Modifier.width(24.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(artist.artistName, style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${artist.playCount} plays", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
                        }
                        Text("${artist.totalListenedMs / 60_000L} min", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStartReadinessCard(
    listenerActive: Boolean,
    allowedAppsCount: Int,
    hasPlays: Boolean,
    glassParams: GlassShaderParams,
    onOpenPrivacyAudit: () -> Unit,
    onOpenAllowedApps: () -> Unit
) {
    CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Live Tracker Readiness", style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary)
                LiveSpectrumPreviewCanvas(modifier = Modifier.width(56.dp).height(18.dp), barCount = 10)
            }
            ReadinessRow(
                icon = if (listenerActive) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                label = if (listenerActive) "Notification Access active" else "Enable Notification Access (tap)",
                done = listenerActive,
                onClick = onOpenPrivacyAudit
            )
            ReadinessRow(
                icon = if (allowedAppsCount > 0) Icons.Rounded.CheckCircle else Icons.Rounded.Apps,
                label = if (allowedAppsCount > 0) "$allowedAppsCount music / KDE Connect app(s) allowed" else "Pick music apps & KDE Connect (tap)",
                done = allowedAppsCount > 0,
                onClick = onOpenAllowedApps
            )
            ReadinessRow(
                icon = if (hasPlays) Icons.Rounded.CheckCircle else Icons.Rounded.LaptopMac,
                label = if (hasPlays) "First track logged" else "Play any track on Phone or Laptop to start",
                done = hasPlays,
                onClick = {}
            )
        }
    }
}

@Composable
private fun ReadinessRow(icon: ImageVector, label: String, done: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x1CFFFFFF))
            .tactilePress(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (done) FrostTokens.ColorRamp.SemanticSuccess else FrostTokens.ColorRamp.AccentRoseSoft,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = FrostTokens.ColorRamp.TextPrimary)
    }
}

@Composable
private fun BentoActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    CrystalFrostCard(
        params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
        modifier = modifier.tactilePress(role = Role.Button, onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(FrostTokens.Space.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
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

    CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${state.timeframe.label} capsule",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostTokens.ColorRamp.AccentRoseSoft
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, null, tint = FrostTokens.ColorRamp.SemanticAmber, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("${state.currentStreakDays}d", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextPrimary)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "$animatedMinutes min",
                    style = MaterialTheme.typography.displayLarge,
                    color = FrostTokens.ColorRamp.TextPrimary
                )
                Text(
                    text = "${state.totalPlays} plays · ${state.uniqueTracks} songs · ${state.uniqueArtists} artists",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FrostTokens.ColorRamp.TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PhoneAndroid, null, tint = FrostTokens.ColorRamp.AccentRose, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${state.phoneMinutes}m (${state.phoneSharePercent.roundToInt()}%)", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LaptopMac, null, tint = FrostTokens.ColorRamp.AccentSky, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${state.kdeMinutes}m (${state.kdeSharePercent.roundToInt()}%)", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextSecondary)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            SourceSplitDonutChart(
                phoneMinutes = state.phoneMinutes,
                kdeMinutes = state.kdeMinutes,
                size = 92.dp
            )
        }
    }
}
