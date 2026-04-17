package com.cloneapp

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import top.niunaijun.blackbox.BlackBoxCore

@RunWith(AndroidJUnit4::class)
class CloneInstallTest {

    @Test
    fun installAndVerifyCalculator() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager

        // Try to find a simple app to test with (Calculator or Settings)
        val testPackages = listOf(
            "com.android.calculator2",
            "com.google.android.calculator",
            "com.sec.android.app.popupcalculator", // Samsung
        )

        var testPkg: String? = null
        for (pkg in testPackages) {
            try {
                pm.getApplicationInfo(pkg, 0)
                testPkg = pkg
                break
            } catch (_: Exception) {
                continue
            }
        }

        if (testPkg == null) {
            // No calculator found, skip test
            println("No suitable test app found, skipping install test")
            return@runBlocking
        }

        val appInfo = pm.getApplicationInfo(testPkg, 0)
        val result = BlackBoxCore.get().installPackageAsUser(
            java.io.File(appInfo.sourceDir), 0
        )
        assertTrue(
            "Installing $testPkg should succeed: ${result.msg}",
            result.success,
        )

        // Verify it's installed
        assertTrue(
            "$testPkg should be installed in virtual space",
            BlackBoxCore.get().isInstalled(testPkg, 0),
        )

        // Clean up
        BlackBoxCore.get().uninstallPackageAsUser(testPkg, 0)
        assertFalse(
            "$testPkg should be uninstalled after cleanup",
            BlackBoxCore.get().isInstalled(testPkg, 0),
        )
    }
}
