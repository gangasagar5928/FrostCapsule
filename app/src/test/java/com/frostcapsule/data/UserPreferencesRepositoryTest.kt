package com.frostcapsule.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.frostcapsule.data.local.UserPreferencesRepository
import com.frostcapsule.data.model.BackdropTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UserPreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun preferences_defaultsToGuestOfflineAndPreservesLocalIdOnCloudAccountDelete() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val testStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { tempFolder.newFile("user_prefs_test.preferences_pb") }
            )
            val repo = UserPreferencesRepository(context, testStore)
            val initial = repo.preferences.first()
            assertTrue(initial.localProfileId.isNotBlank())
            assertNull(initial.cloudUserId)
            assertFalse(initial.cloudSyncEnabled)
            assertEquals(BackdropTheme.CRIMSON_WAVE, initial.backdropTheme)

            repo.setCloudAccount(cloudUserId = "supa-user-99", syncEnabled = true)
            val linked = repo.preferences.first()
            assertEquals("supa-user-99", linked.cloudUserId)
            assertTrue(linked.cloudSyncEnabled)

            repo.clearCloudIdentityPreservingLocalData()
            val afterDelete = repo.preferences.first()
            assertEquals(initial.localProfileId, afterDelete.localProfileId)
            assertNull(afterDelete.cloudUserId)
            assertFalse(afterDelete.cloudSyncEnabled)
            assertNotNull(afterDelete.localProfileId)

            repo.saveProfileAndAvatar("Mukul", "Late Night Synth", shapeId = 3, hueIndex = 2, frameId = 1)
            repo.mergeUnlockedBadges(mapOf("first_spin" to 55_555L))
            repo.mergeUnlockedBadges(mapOf("first_spin" to 99_999L, "cross_device" to 77_777L))
            val updated = repo.preferences.first()
            assertEquals("Mukul", updated.displayName)
            assertEquals("Late Night Synth", updated.vibeTag)
            assertEquals(3, updated.avatarShapeId)
            assertEquals(55_555L, updated.unlockedBadges["first_spin"])
            assertEquals(77_777L, updated.unlockedBadges["cross_device"])
        } finally {
            scope.cancel()
        }
    }
}
