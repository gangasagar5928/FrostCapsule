package com.frostcapsule.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.frostcapsule.data.model.BackdropTheme
import com.frostcapsule.data.model.UserPreferencesState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.util.UUID

private val Context.frostPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "frost_capsule_prefs"
)

class UserPreferencesRepository(
    context: Context,
    private val dataStore: DataStore<Preferences> = context.applicationContext.frostPreferencesDataStore
) {

    private val profileInitMutex = Mutex()

    val preferences: Flow<UserPreferencesState> = dataStore.data
        .onStart { ensureLocalProfileId() }
        .map { prefs ->
            UserPreferencesState(
                localProfileId = prefs[KEY_LOCAL_PROFILE_ID] ?: ensureLocalProfileId(),
                displayName = prefs[KEY_DISPLAY_NAME]?.takeIf { it.isNotBlank() } ?: "Listener",
                vibeTag = prefs[KEY_VIBE_TAG]?.takeIf { it.isNotBlank() } ?: "Pure Acoustics",
                avatarShapeId = (prefs[KEY_AVATAR_SHAPE] ?: 0).coerceIn(0, 4),
                avatarHueIndex = (prefs[KEY_AVATAR_HUE] ?: 0).coerceIn(0, 5),
                avatarFrameId = (prefs[KEY_AVATAR_FRAME] ?: 0).coerceIn(0, 3),
                unlockedBadges = parseBadgesJson(prefs[KEY_UNLOCKED_BADGES_JSON]),
                cloudUserId = prefs[KEY_CLOUD_USER_ID],
                cloudSyncEnabled = prefs[KEY_CLOUD_SYNC_ENABLED] ?: false,
                lastSyncedAtEpochMs = prefs[KEY_LAST_SYNCED_AT],
                backdropTheme = BackdropTheme.fromId(prefs[KEY_BACKDROP_THEME]),
                ior = (prefs[KEY_IOR] ?: 1.52f).coerceIn(1.10f, 2.00f),
                refractionStrength = (prefs[KEY_REFRACTION_STRENGTH] ?: 1.0f).coerceIn(0f, 2f),
                frostDiffusion = (prefs[KEY_FROST_DIFFUSION] ?: 0.55f).coerceIn(0f, 1f),
                onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false
            )
        }

    suspend fun ensureLocalProfileId(): String = profileInitMutex.withLock {
        var assigned = ""
        dataStore.edit { prefs ->
            val existing = prefs[KEY_LOCAL_PROFILE_ID]
            if (existing.isNullOrBlank()) {
                val created = UUID.randomUUID().toString()
                prefs[KEY_LOCAL_PROFILE_ID] = created
                assigned = created
            } else {
                assigned = existing
            }
        }
        assigned
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setBackdropTheme(theme: BackdropTheme) {
        dataStore.edit { prefs ->
            prefs[KEY_BACKDROP_THEME] = theme.id
        }
    }

    suspend fun setGlassTuning(ior: Float, refractionStrength: Float, frostDiffusion: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_IOR] = ior.coerceIn(1.10f, 2.00f)
            prefs[KEY_REFRACTION_STRENGTH] = refractionStrength.coerceIn(0f, 2f)
            prefs[KEY_FROST_DIFFUSION] = frostDiffusion.coerceIn(0f, 1f)
        }
    }

    suspend fun setCloudAccount(cloudUserId: String, syncEnabled: Boolean) {
        ensureLocalProfileId()
        dataStore.edit { prefs ->
            prefs[KEY_CLOUD_USER_ID] = cloudUserId
            prefs[KEY_CLOUD_SYNC_ENABLED] = syncEnabled
        }
    }

    suspend fun clearCloudIdentityPreservingLocalData() {
        ensureLocalProfileId()
        dataStore.edit { prefs ->
            prefs.remove(KEY_CLOUD_USER_ID)
            prefs[KEY_CLOUD_SYNC_ENABLED] = false
            prefs.remove(KEY_LAST_SYNCED_AT)
        }
    }

    suspend fun saveProfileAndAvatar(
        displayName: String,
        vibeTag: String,
        shapeId: Int,
        hueIndex: Int,
        frameId: Int
    ) {
        dataStore.edit { prefs ->
            prefs[KEY_DISPLAY_NAME] = displayName.trim().ifEmpty { "Listener" }.take(28)
            prefs[KEY_VIBE_TAG] = vibeTag.trim().ifEmpty { "Pure Acoustics" }.take(40)
            prefs[KEY_AVATAR_SHAPE] = shapeId.coerceIn(0, 4)
            prefs[KEY_AVATAR_HUE] = hueIndex.coerceIn(0, 5)
            prefs[KEY_AVATAR_FRAME] = frameId.coerceIn(0, 3)
        }
    }

    suspend fun mergeUnlockedBadges(newTimestamps: Map<String, Long>) {
        if (newTimestamps.isEmpty()) return
        dataStore.edit { prefs ->
            val current = parseBadgesJson(prefs[KEY_UNLOCKED_BADGES_JSON]).toMutableMap()
            var changed = false
            for ((id, ts) in newTimestamps) {
                if (id !in current) {
                    current[id] = ts
                    changed = true
                }
            }
            if (changed) {
                val obj = JSONObject()
                current.forEach { (k, v) -> obj.put(k, v) }
                prefs[KEY_UNLOCKED_BADGES_JSON] = obj.toString()
            }
        }
    }

    private fun parseBadgesJson(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = obj.optLong(key, 0L)
            }
            result.toMap()
        }.getOrDefault(emptyMap())
    }

    private companion object {
        val KEY_LOCAL_PROFILE_ID = stringPreferencesKey("local_profile_id")
        val KEY_DISPLAY_NAME = stringPreferencesKey("profile_display_name")
        val KEY_VIBE_TAG = stringPreferencesKey("profile_vibe_tag")
        val KEY_AVATAR_SHAPE = intPreferencesKey("avatar_shape_id")
        val KEY_AVATAR_HUE = intPreferencesKey("avatar_hue_index")
        val KEY_AVATAR_FRAME = intPreferencesKey("avatar_frame_id")
        val KEY_UNLOCKED_BADGES_JSON = stringPreferencesKey("unlocked_badges_json")
        val KEY_CLOUD_USER_ID = stringPreferencesKey("cloud_user_id")
        val KEY_CLOUD_SYNC_ENABLED = booleanPreferencesKey("cloud_sync_enabled")
        val KEY_LAST_SYNCED_AT = longPreferencesKey("last_synced_at_epoch_ms")
        val KEY_BACKDROP_THEME = stringPreferencesKey("backdrop_theme")
        val KEY_IOR = floatPreferencesKey("glass_ior")
        val KEY_REFRACTION_STRENGTH = floatPreferencesKey("glass_refraction_strength")
        val KEY_FROST_DIFFUSION = floatPreferencesKey("glass_frost_diffusion")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }
}
