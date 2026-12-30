package com.frostcapsule.ui.screens.account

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.AllowedAppEntity
import com.frostcapsule.tracking.InstalledAppInfo
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.screens.onboarding.AllowedAppRow

@Composable
fun AllowedAppsScreen(
    allowedApps: List<AllowedAppEntity>,
    installedApps: List<InstalledAppInfo>,
    isLoadingApps: Boolean,
    glassParams: GlassShaderParams,
    onToggleApp: (String, String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val allowedSet = remember(allowedApps) { allowedApps.map { it.packageName }.toSet() }
    val filtered = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) installedApps else {
            installedApps.filter {
                it.label.contains(searchQuery.trim(), ignoreCase = true) ||
                    it.packageName.contains(searchQuery.trim(), ignoreCase = true)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 76.dp, bottom = 16.dp)
    ) {
        Text(
            "${allowedSet.size} app(s) allowed · Non-selected apps are ignored line-1",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFD9C5CC)
        )
        Spacer(Modifier.height(8.dp))
        CrystalFrostCard(
            params = glassParams.copy(cornerRadiusDp = 999f, bevelWidthDp = 12f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, null, tint = Color(0xFFD9C5CC))
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) Text("Filter installed apps...", color = Color(0x99FFFFFF))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                        cursorBrush = SolidColor(Color(0xFFFF6B8B)),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (isLoadingApps) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFFFF6B8B))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(filtered, key = { it.packageName }) { app ->
                    val selected = app.packageName in allowedSet
                    AllowedAppRow(app = app, selected = selected, glassParams = glassParams) {
                        onToggleApp(app.packageName, app.label, !selected)
                    }
                }
            }
        }
    }
}
