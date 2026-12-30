package com.frostcapsule.ui.screens.arena

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.UserPreferencesState
import com.frostcapsule.ui.components.HonestPreviewBanner
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams

@Composable
fun InviteQrScreen(
    prefs: UserPreferencesState,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val inviteCode = remember(prefs.localProfileId) {
        "FROST-${prefs.localProfileId.take(8).uppercase()}"
    }
    val qrMatrix = remember(prefs.localProfileId) {
        SimpleQrMatrix.encode("frostcapsule://profile/${prefs.localProfileId}")
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HonestPreviewBanner(
                title = "Friend Invites · Supabase Pending",
                detail = "Your local profile QR is ready, and friend linking will activate once Supabase Auth & Profiles ship in Phase 2 (Task 7–8).",
                badgeLabel = "Phase 2 Pending",
                glassParams = glassParams
            )
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(prefs.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Canvas(modifier = Modifier.size(190.dp)) {
                        val n = qrMatrix.size
                        val cell = size.minDimension / n
                        drawRect(color = Color.White, size = Size(size.minDimension, size.minDimension))
                        for (r in 0 until n) {
                            for (c in 0 until n) {
                                if (qrMatrix[r][c]) {
                                    drawRect(
                                        color = Color(0xFF1A0208),
                                        topLeft = Offset(c * cell, r * cell),
                                        size = Size(cell, cell)
                                    )
                                }
                            }
                        }
                    }
                    Text("Code: $inviteCode", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFF8BA7))
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(inviteCode))
                            Toast.makeText(context, "Copied local profile code", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4D6D))
                    ) {
                        Text("Copy Local Profile Code", color = Color.White)
                    }
                }
            }
        }
    }
}
