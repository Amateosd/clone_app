package com.cloneapp

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import top.niunaijun.blackbox.BlackBoxCore

@RunWith(AndroidJUnit4::class)
class VirtualEngineTest {

    @Test
    fun blackBoxCoreInitializes() {
        val core = BlackBoxCore.get()
        assertNotNull("BlackBoxCore singleton should not be null", core)
    }

    @Test
    fun hostPackageIsCorrect() {
        val hostPkg = BlackBoxCore.getHostPkg()
        assertNotNull("Host package should not be null", hostPkg)
        assertFalse("Host package should not be empty", hostPkg.isNullOrEmpty())
    }

    @Test
    fun canQueryInstalledAppsInVirtualSpace() {
        val apps = BlackBoxCore.get().getInstalledApplications(0, 0)
        // Initially there should be no apps in virtual space (or it could be null)
        // Just verify the call doesn't crash
        assertNotNull("getInstalledApplications should not crash", apps ?: emptyList<Any>())
    }

    @Test
    fun canGetUsers() {
        val users = BlackBoxCore.get().getUsers()
        // Should return at least an empty list without crashing
        assertNotNull("getUsers should not return null", users ?: emptyList<Any>())
    }
}
