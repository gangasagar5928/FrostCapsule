package com.frostcapsule.tracking

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSuggestedMusicOrKde: Boolean,
    val isKdeConnect: Boolean,
    val icon: Drawable?
)

class InstalledAppRepository(private val context: Context) {

    suspend fun loadLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        val seen = HashSet<String>()
        val result = ArrayList<InstalledAppInfo>(resolved.size)

        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || !seen.add(pkg)) continue
            val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
            val icon = runCatching { info.loadIcon(pm) }.getOrNull()
            val isKde = pkg == SessionTrackerEngine.KDE_CONNECT_PACKAGE
            val isSuggested = isKde || pkg in SUGGESTED_PACKAGES
            result += InstalledAppInfo(
                packageName = pkg,
                label = label,
                isSuggestedMusicOrKde = isSuggested,
                isKdeConnect = isKde,
                icon = icon
            )
        }

        // Ensure KDE Connect still surfaces if installed without launcher activity match
        if (SessionTrackerEngine.KDE_CONNECT_PACKAGE !in seen) {
            runCatching {
                val appInfo = pm.getApplicationInfo(SessionTrackerEngine.KDE_CONNECT_PACKAGE, 0)
                val label = pm.getApplicationLabel(appInfo).toString()
                val icon = pm.getApplicationIcon(appInfo)
                result += InstalledAppInfo(
                    packageName = SessionTrackerEngine.KDE_CONNECT_PACKAGE,
                    label = label,
                    isSuggestedMusicOrKde = true,
                    isKdeConnect = true,
                    icon = icon
                )
            }
        }

        result.sortedWith(
            compareByDescending<InstalledAppInfo> { it.isKdeConnect }
                .thenByDescending { it.isSuggestedMusicOrKde }
                .thenBy { it.label.lowercase() }
        )
    }

    companion object {
        val SUGGESTED_PACKAGES = setOf(
            "org.kde.kdeconnect_tp",
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.apple.android.music",
            "com.amazon.mp3",
            "com.sec.android.app.music",
            "com.soundcloud.android",
            "com.tidal.wave",
            "com.maxmpz.audioplayer",
            "in.krosbits.musicolet",
            "app.revanced.android.apps.youtube.music",
            "com.jio.media.jiobeats",
            "com.gaana",
            "com.bsbportal.music"
        )
    }
}
