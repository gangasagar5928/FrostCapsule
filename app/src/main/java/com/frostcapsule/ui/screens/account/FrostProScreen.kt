package com.frostcapsule.ui.screens.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.frostcapsule.OnlineEcosystemConfig
import com.frostcapsule.ui.components.HonestPreviewBanner
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams

private data class TierRow(val feature: String, val free: String, val pro: String)

@Composable
fun FrostProScreen(
    onlineConfig: OnlineEcosystemConfig,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        TierRow("Playback & KDE Connect Tracking", "Included", "Included"),
        TierRow("Personal History & JSON Export", "Included", "Included"),
        TierRow("Global & Friends Leaderboards", "Included", "Included"),
        TierRow("Core Crystal Frost Themes", "4 Built-In", "All Packs"),
        TierRow("Wrapped Story Customization", "Standard", "Pro Studio"),
        TierRow("Advanced Sound Insights", "Standard", "Full Depth")
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HonestPreviewBanner(
                title = "FrostCapsule Pro · Target Tiers",
                detail = if (onlineConfig.playBillingConfigured) "Billing connected."
                else "Monthly (₹79) & Annual (₹499) plans launch with Google Play Billing in Phase 6 (Task 11). Core tracking & Arena remain free forever.",
                badgeLabel = "Play Billing Pending",
                glassParams = glassParams
            )
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Feature", fontWeight = FontWeight.Bold, color = Color(0xFFFF8BA7), modifier = Modifier.weight(1.5f))
                    Text("Free ₹0", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(0.75f))
                    Text("Pro", fontWeight = FontWeight.Bold, color = Color(0xFF79C0FF), modifier = Modifier.weight(0.75f))
                }
            }
        }

        items(rows) { row ->
            CrystalFrostCard(
                params = glassParams.copy(cornerRadiusDp = 18f, bevelWidthDp = 10f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(row.feature, color = Color.White, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.5f))
                    Text(row.free, color = Color(0xCCFFFFFF), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.75f))
                    Text(row.pro, color = Color(0xFF79C0FF), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.75f))
                }
            }
        }
    }
}
