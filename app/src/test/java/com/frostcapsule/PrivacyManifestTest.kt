package com.frostcapsule

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrivacyManifestTest {

    @Test
    fun manifest_allowsOptionalInternetAndOmitsInvasivePermissions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(
            "INTERNET is required for opt-in ecosystem services",
            Manifest.permission.INTERNET in requested
        )
        assertFalse(
            "ACCESS_NETWORK_STATE must not be requested unnecessarily",
            Manifest.permission.ACCESS_NETWORK_STATE in requested
        )
        assertFalse(
            "QUERY_ALL_PACKAGES must never be requested",
            Manifest.permission.QUERY_ALL_PACKAGES in requested
        )
        assertFalse(
            "READ_CONTACTS must never be requested",
            Manifest.permission.READ_CONTACTS in requested
        )
        assertFalse(
            "READ_SMS must never be requested",
            Manifest.permission.READ_SMS in requested
        )
        assertFalse(
            "ACCESS_FINE_LOCATION must never be requested",
            Manifest.permission.ACCESS_FINE_LOCATION in requested
        )
        assertEquals(33, context.applicationInfo.minSdkVersion)
        assertEquals("com.frostcapsule.FrostCapsuleApp", context.applicationContext.javaClass.name)
    }
}
