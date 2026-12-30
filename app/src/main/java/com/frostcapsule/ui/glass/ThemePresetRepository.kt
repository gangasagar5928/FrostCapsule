package com.frostcapsule.ui.glass

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.frostcapsule.data.model.BackdropTheme
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class CrystalThemePreset(
    val id: String,
    val displayName: String,
    val paletteStops: List<Color>,
    val tintColor: Color,
    val defaultParams: GlassShaderParams = GlassShaderParams(),
    val isBuiltIn: Boolean = true,
    val cachedJsonPath: String? = null
)

object ThemePresetRepository {

    fun builtInPresets(): List<CrystalThemePreset> = listOf(
        CrystalThemePreset(
            id = BackdropTheme.CRIMSON_WAVE.id,
            displayName = BackdropTheme.CRIMSON_WAVE.displayName,
            paletteStops = listOf(
                Color(0xFF1A0208),
                Color(0xFF6B081E),
                Color(0xFFD61D3D),
                Color(0xFFFF7A96)
            ),
            tintColor = Color(0x4A180308)
        ),
        CrystalThemePreset(
            id = BackdropTheme.SAPPHIRE_DEEP.id,
            displayName = BackdropTheme.SAPPHIRE_DEEP.displayName,
            paletteStops = listOf(
                Color(0xFF030B1D),
                Color(0xFF0D2F6E),
                Color(0xFF1F6FEB),
                Color(0xFF79C0FF)
            ),
            tintColor = Color(0x4A061022)
        ),
        CrystalThemePreset(
            id = BackdropTheme.OBSIDIAN_AURORA.id,
            displayName = BackdropTheme.OBSIDIAN_AURORA.displayName,
            paletteStops = listOf(
                Color(0xFF09090E),
                Color(0xFF281947),
                Color(0xFF6D28D9),
                Color(0xFFC084FC)
            ),
            tintColor = Color(0x4E0C0A16)
        ),
        CrystalThemePreset(
            id = BackdropTheme.EMERALD_PRISM.id,
            displayName = BackdropTheme.EMERALD_PRISM.displayName,
            paletteStops = listOf(
                Color(0xFF031712),
                Color(0xFF064E3B),
                Color(0xFF10B981),
                Color(0xFF6EE7B7)
            ),
            tintColor = Color(0x4A031812)
        )
    )

    fun presetFor(theme: BackdropTheme): CrystalThemePreset =
        builtInPresets().firstOrNull { it.id == theme.id } ?: builtInPresets().first()

    /**
     * Loads offline built-in presets plus any locally cached Frost Store theme JSON descriptors.
     */
    fun loadAvailablePresets(context: Context): List<CrystalThemePreset> {
        val base = builtInPresets().toMutableList()
        val cacheDir = File(context.filesDir, "cached_themes")
        if (!cacheDir.isDirectory) return base
        val files = cacheDir.listFiles { file -> file.extension == "json" }.orEmpty()
        for (file in files) {
            runCatching {
                val obj = JSONObject(file.readText())
                val stopsJson = obj.getJSONArray("paletteStops")
                val stops = (0 until stopsJson.length()).map { idx ->
                    Color(android.graphics.Color.parseColor(stopsJson.getString(idx)))
                }
                if (stops.size >= 4) {
                    base += CrystalThemePreset(
                        id = obj.getString("id"),
                        displayName = obj.getString("displayName"),
                        paletteStops = stops,
                        tintColor = Color(0x1E141418),
                        isBuiltIn = false,
                        cachedJsonPath = file.absolutePath
                    )
                }
            }
        }
        return base
    }
}
