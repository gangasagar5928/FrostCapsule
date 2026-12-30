package com.frostcapsule.ui.screens.account

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.frostcapsule.OnlineEcosystemConfig
import com.frostcapsule.data.model.FrostAvatarConfig
import com.frostcapsule.data.model.UserPreferencesState
import com.frostcapsule.ui.components.CrystalAvatarBadge
import com.frostcapsule.ui.components.HonestPreviewBanner
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams

@Composable
fun AuthEntryScreen(
    prefs: UserPreferencesState,
    onlineConfig: OnlineEcosystemConfig,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    val avatar = FrostAvatarConfig(prefs.avatarShapeId, prefs.avatarHueIndex, prefs.avatarFrameId)

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    CrystalAvatarBadge(config = avatar, size = 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(prefs.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            if (prefs.cloudUserId == null) "Guest Mode Active · 100% Local"
                            else "Cloud ID: ${prefs.cloudUserId}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF4ADE80)
                        )
                        Text("Local ID: ${prefs.localProfileId.take(12)}…", style = MaterialTheme.typography.labelMedium, color = Color(0x99FFFFFF))
                    }
                }
            }
        }

        item {
            HonestPreviewBanner(
                title = "Optional Cloud Sign-In",
                detail = if (onlineConfig.supabaseConfigured) "Supabase Auth ready."
                else "Google & Email sign-in activate in Phase 2 (Task 7). Guest mode stays fully functional offline with no forced login.",
                badgeLabel = "Supabase Pending",
                glassParams = glassParams
            )
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {},
                        enabled = onlineConfig.supabaseConfigured,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4D6D))
                    ) {
                        Text("Continue with Google (Phase 2)", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {},
                        enabled = onlineConfig.supabaseConfigured,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Sign In / Create Account with Email (Phase 2)", color = Color(0xCCFFFFFF))
                    }
                }
            }
        }
    }
}
