package com.frostcapsule.ui.screens.arena

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.FrostBadge
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun BadgeVaultScreen(
    badges: List<FrostBadge>,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(badges, key = { it.id }) { badge ->
            CrystalFrostCard(
                params = glassParams.copy(cornerRadiusDp = 22f, bevelWidthDp = 12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            if (badge.isUnlocked) Icons.Rounded.Verified else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (badge.isUnlocked) Color(0xFF4ADE80) else Color(0x88FFFFFF)
                        )
                        Text(
                            badge.requirementLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (badge.isUnlocked) Color(0xFFFF8BA7) else Color(0x99FFFFFF)
                        )
                    }
                    Text(badge.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(badge.description, style = MaterialTheme.typography.labelMedium, color = Color(0xCCFFFFFF))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (badge.isUnlocked && badge.unlockedAtEpochMs != null) {
                            "Unlocked ${formatBadgeDate(badge.unlockedAtEpochMs)}"
                        } else {
                            "Locked"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (badge.isUnlocked) Color(0xFF4ADE80) else Color(0x88FFFFFF)
                    )
                }
            }
        }
    }
}

private fun formatBadgeDate(epochMs: Long): String = runCatching {
    Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ISO_LOCAL_DATE)
}.getOrDefault("")
