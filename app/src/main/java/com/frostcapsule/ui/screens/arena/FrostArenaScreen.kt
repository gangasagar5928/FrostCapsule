package com.frostcapsule.ui.screens.arena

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.frostcapsule.OnlineEcosystemConfig
import com.frostcapsule.data.model.FrostAvatarConfig
import com.frostcapsule.data.model.GamificationState
import com.frostcapsule.data.model.UserPreferencesState
import com.frostcapsule.ui.CapsuleUiState
import com.frostcapsule.ui.components.CrystalAvatarBadge
import com.frostcapsule.ui.components.HonestPreviewBanner
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams

@Composable
fun FrostArenaScreen(
    prefs: UserPreferencesState,
    capsule: CapsuleUiState,
    gamification: GamificationState,
    onlineConfig: OnlineEcosystemConfig,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    var selectedBoard by remember { mutableIntStateOf(0) }
    val boards = listOf("Global Weekly", "Global Monthly", "Friends", "Artists")
    val avatar = FrostAvatarConfig(prefs.avatarShapeId, prefs.avatarHueIndex, prefs.avatarFrameId)

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HonestPreviewBanner(
                title = "Frost Arena · Offline Preview",
                detail = if (onlineConfig.arenaOnlineEnabled && onlineConfig.supabaseConfigured) {
                    "Connected to Arena."
                } else {
                    "Supabase leaderboards and anti-cheat score verification activate in Phase 2 (Task 8). Zero fabricated players or fake rankings are displayed."
                },
                badgeLabel = "Phase 2 Pending",
                glassParams = glassParams
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                boards.forEachIndexed { idx, label ->
                    val selected = selectedBoard == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) Color(0x66FF5E7E) else Color(0x28FFFFFF))
                            .clickable { selectedBoard = idx }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Your Real Local Score (${boards[selectedBoard]})", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFF8BA7))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CrystalAvatarBadge(config = avatar, size = 50.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prefs.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Unranked offline · Level ${gamification.level}", style = MaterialTheme.typography.labelMedium, color = Color(0xCCFFFFFF))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${capsule.totalMinutes} min", fontWeight = FontWeight.Bold, color = Color.White)
                            Text("${capsule.totalPlays} plays · ${gamification.totalXp} XP", style = MaterialTheme.typography.labelMedium, color = Color(0xFF79C0FF))
                        }
                    }
                }
            }
        }
    }
}
