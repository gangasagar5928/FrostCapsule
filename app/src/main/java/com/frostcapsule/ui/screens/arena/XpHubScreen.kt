package com.frostcapsule.ui.screens.arena

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.FrostAvatarConfig
import com.frostcapsule.data.model.GamificationState
import com.frostcapsule.data.model.UserPreferencesState
import com.frostcapsule.ui.components.CrystalAvatarBadge
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.motion.FrostMotion
import com.frostcapsule.ui.motion.tactilePress
import com.frostcapsule.ui.theme.FrostTokens

@Composable
fun XpHubScreen(
    prefs: UserPreferencesState,
    gamification: GamificationState,
    glassParams: GlassShaderParams,
    onOpenChallenges: () -> Unit,
    onOpenBadges: () -> Unit,
    onOpenArena: () -> Unit,
    onOpenInviteQr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val avatar = FrostAvatarConfig(prefs.avatarShapeId, prefs.avatarHueIndex, prefs.avatarFrameId)
    val animatedXp by animateIntAsState(
        targetValue = gamification.totalXp,
        animationSpec = tween(durationMillis = 280, easing = FrostMotion.EaseOut),
        label = "xp_total"
    )
    val levelProgress by animateFloatAsState(
        targetValue = (gamification.xpIntoLevel.toFloat() / gamification.xpForNextLevel.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = FrostMotion.SnappySpring,
        label = "xp_progress"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Quests & Identity", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text("Healthy XP from real local listening", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD9C5CC))
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CrystalAvatarBadge(config = avatar, size = 60.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prefs.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(prefs.vibeTag, style = MaterialTheme.typography.labelMedium, color = Color(0xFFFF8BA7))
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x44FF5E7E))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("LVL ${gamification.level}", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$animatedXp Total XP", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextPrimary)
                            Text("${gamification.xpIntoLevel}/${gamification.xpForNextLevel} to next", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
                        }
                        Box(
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)).background(Color(0x28FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(levelProgress.coerceAtLeast(0.03f)).height(8.dp).background(Color(0xFFFF5E7E))
                            )
                        }
                    }

                    Text(
                        "Today's Healthy Cap: ${gamification.todayXp} / ${gamification.dailyXpCap} XP (loops never farm extra XP)",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD9C5CC)
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                QuestTile(
                    icon = Icons.Rounded.Flag,
                    title = "Challenges",
                    subtitle = "${gamification.challenges.count { it.isCompleted }}/${gamification.challenges.size} done",
                    accent = Color(0xFF4ADE80),
                    glassParams = glassParams,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenChallenges
                )
                QuestTile(
                    icon = Icons.Rounded.MilitaryTech,
                    title = "Badge Vault",
                    subtitle = "${gamification.badges.count { it.isUnlocked }}/${gamification.badges.size} unlocked",
                    accent = Color(0xFFFFB74D),
                    glassParams = glassParams,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBadges
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                QuestTile(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "Frost Arena",
                    subtitle = "Opt-in preview",
                    accent = Color(0xFF79C0FF),
                    glassParams = glassParams,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenArena
                )
                QuestTile(
                    icon = Icons.Rounded.QrCode2,
                    title = "Invite QR",
                    subtitle = "Local friend card",
                    accent = Color(0xFFC084FC),
                    glassParams = glassParams,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenInviteQr
                )
            }
        }
    }
}

@Composable
private fun QuestTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    CrystalFrostCard(
        params = glassParams.copy(cornerRadiusDp = 22f, bevelWidthDp = 12f),
        modifier = modifier.tactilePress(role = Role.Button, onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(FrostTokens.Space.md), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = accent)
            Text(title, style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextSecondary)
        }
    }
}
