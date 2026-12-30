package com.frostcapsule.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
import java.util.UUID

private val Context.frostPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "frost_capsule_prefs"
)

class UserPreferencesRepository(private val context: Context) {

    private val profileInitMutex = Mutex()

    val preferences: Flow<UserPreferencesState> = context.frostPreferencesDataStore.data
        .onStart { ensureLocalProfileId() }
        .map { prefs ->
            UserPreferencesState(
                localProfileId = prefs[KEY_LOCAL_PROFILE_ID] ?: ensureLocalProfileId(),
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
        context.frostPreferencesDataStore.edit { prefs ->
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
        context.frostPreferencesDataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setBackdropTheme(theme: BackdropTheme) {
        context.frostPreferencesDataStore.edit { prefs ->
            prefs[KEY_BACKDROP_THEME] = theme.id
        }
    }

    suspend fun setGlassTuning(ior: Float, refractionStrength: Float, frostDiffusion: Float) {
        context.frostPreferencesDataStore.edit { prefs ->
            prefs[KEY_IOR] = ior.coerceIn(1.10f, 2.00f)
            prefs[KEY_REFRACTION_STRENGTH] = refractionStrength.coerceIn(0f, 2f)
            prefs[KEY_FROST_DIFFUSION] = frostDiffusion.coerceIn(0f, 1f)
        }
    }

    suspend fun setCloudAccount(cloudUserId: String, syncEnabled: Boolean) {
        ensureLocalProfileId()
        context.frostPreferencesDataStore.edit { prefs ->
            prefs[KEY_CLOUD_USER_ID] = cloudUserId
            prefs[KEY_CLOUD_SYNC_ENABLED] = syncEnabled
        }
    }

    suspend fun clearCloudIdentityPreservingLocalData() {
        ensureLocalProfileId()
        context.frostPreferencesDataStore.edit { prefs ->
            prefs.remove(KEY_CLOUD_USER_ID)
            prefs[KEY_CLOUD_SYNC_ENABLED] = false
            prefs.remove(KEY_LAST_SYNCED_AT)
        }
    }

    private companion object {
        val KEY_LOCAL_PROFILE_ID = stringPreferencesKey("local_profile_id")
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
