package com.cloneapp

import android.Manifest
import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocationPermissionTest {

    @Test
    fun manifestDeclaresFineLocation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val permissions = info.requestedPermissions?.toList() ?: emptyList()
        assertTrue(
            "ACCESS_FINE_LOCATION must be declared in manifest",
            permissions.contains(Manifest.permission.ACCESS_FINE_LOCATION),
        )
    }

    @Test
    fun manifestDeclaresCoarseLocation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val permissions = info.requestedPermissions?.toList() ?: emptyList()
        assertTrue(
            "ACCESS_COARSE_LOCATION must be declared in manifest",
            permissions.contains(Manifest.permission.ACCESS_COARSE_LOCATION),
        )
    }

    @Test
    fun manifestDeclaresBackgroundLocation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val permissions = info.requestedPermissions?.toList() ?: emptyList()
        assertTrue(
            "ACCESS_BACKGROUND_LOCATION must be declared in manifest",
            permissions.contains(Manifest.permission.ACCESS_BACKGROUND_LOCATION),
        )
    }
}
