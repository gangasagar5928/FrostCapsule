package com.frostcapsule.ui.screens.arena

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.ChallengeProgress
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams

@Composable
fun ChallengesScreen(
    challenges: List<ChallengeProgress>,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Challenges track live Room listening automatically — focused on variety and cross-device discovery.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFD9C5CC)
            )
        }
        items(challenges, key = { it.id }) { item ->
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            text = if (item.isCompleted) "Completed" else "+${item.rewardXp} XP",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (item.isCompleted) Color(0xFF4ADE80) else Color(0xFFFF8BA7)
                        )
                    }
                    Text(item.description, style = MaterialTheme.typography.bodyMedium, color = Color(0xCCFFFFFF))
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)).background(Color(0x28FFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(item.progressFraction.coerceAtLeast(0.03f))
                                .height(8.dp)
                                .background(if (item.isCompleted) Color(0xFF4ADE80) else Color(0xFFFF5E7E))
                        )
                    }
                    Text(
                        "${item.current} / ${item.target} · ${if (item.isWeekly) "Weekly" else "Daily"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xB3FFFFFF)
                    )
                }
            }
        }
    }
}
