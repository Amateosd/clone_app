package com.cloneapp.data

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.core.GmsCore
import top.niunaijun.blackbox.core.env.BEnvironment

data class ClonedApp(
    val packageName: String,
    val userId: Int,
    val name: String,
    val icon: Drawable?,
)

data class InstalledApp(
    val packageName: String,
    val name: String,
    val icon: Drawable?,
    val cloneCount: Int,
)

object CloneRepository {

    suspend fun getInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = BlackBoxCore.getPackageManager()
        val packages = pm.getInstalledPackages(0)
        val hostPkg = BlackBoxCore.getHostPkg()

        val cloneCounts = getClonedApps().groupBy { it.packageName }.mapValues { it.value.size }

        packages
            .filter { pkg ->
                pkg.packageName != hostPkg &&
                    pkg.applicationInfo != null &&
                    (pkg.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0 &&
                    pm.getLaunchIntentForPackage(pkg.packageName) != null
            }
            .map { pkg ->
                InstalledApp(
                    packageName = pkg.packageName,
                    name = pkg.applicationInfo.loadLabel(pm).toString(),
                    icon = pkg.applicationInfo.loadIcon(pm),
                    cloneCount = cloneCounts[pkg.packageName] ?: 0,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    suspend fun getClonedApps(): List<ClonedApp> = withContext(Dispatchers.IO) {
        val pm = BlackBoxCore.getPackageManager()
        val users = BlackBoxCore.get().getUsers() ?: emptyList()
        val result = mutableListOf<ClonedApp>()

        for (user in users) {
            val apps = BlackBoxCore.get().getInstalledApplications(0, user.id) ?: continue
            for (app in apps) {
                val label = try {
                    pm.getApplicationInfo(app.packageName, 0).loadLabel(pm).toString()
                } catch (_: Exception) {
                    app.packageName
                }
                val icon = try {
                    pm.getApplicationInfo(app.packageName, 0).loadIcon(pm)
                } catch (_: Exception) {
                    null
                }
                result.add(
                    ClonedApp(
                        packageName = app.packageName,
                        userId = user.id,
                        name = label,
                        icon = icon,
                    )
                )
            }
        }

        // Also check user 0 (default)
        val defaultApps = BlackBoxCore.get().getInstalledApplications(0, 0) ?: emptyList()
        for (app in defaultApps) {
            if (result.none { it.packageName == app.packageName && it.userId == 0 }) {
                val label = try {
                    pm.getApplicationInfo(app.packageName, 0).loadLabel(pm).toString()
                } catch (_: Exception) {
                    app.packageName
                }
                val icon = try {
                    pm.getApplicationInfo(app.packageName, 0).loadIcon(pm)
                } catch (_: Exception) {
                    null
                }
                result.add(
                    ClonedApp(
                        packageName = app.packageName,
                        userId = 0,
                        name = label,
                        icon = icon,
                    )
                )
            }
        }

        result.sortedWith(compareBy({ it.packageName }, { it.userId }))
    }

    suspend fun installClone(packageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Find next available userId
            val existingUsers = BlackBoxCore.get().getUsers()?.map { it.id } ?: emptyList()
            val installedInDefault = BlackBoxCore.get().isInstalled(packageName, 0)

            val userId = if (!installedInDefault) {
                0
            } else {
                // Find next free user id
                var nextId = 1
                while (nextId in existingUsers && isAppInUser(packageName, nextId)) {
                    nextId++
                }
                // Create user if needed
                if (nextId !in existingUsers) {
                    BlackBoxCore.get().createUser(nextId)
                }
                nextId
            }

            // Install GMS so Maps SDK can initialize (CameraUpdateFactory needs it).
            // GMS processes may crash with SecurityException but CrashHandler now
            // handles that cleanly instead of creating zombie processes.
            if (GmsCore.isSupportGms() && !GmsCore.isInstalledGoogleService(userId)) {
                Log.d(TAG, "Installing Google Play Services for userId=$userId")
                GmsCore.installGApps(userId)
            }

            // Use installBySystem (package name) to preserve split APK paths
            val result = BlackBoxCore.get().installPackageAsUser(packageName, userId)
            if (result.success) {
                copyNativeLibsToVirtual(packageName)
                Result.success(Unit)
            } else {
                Result.failure(Exception(result.msg ?: "Install failed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Copy native libs into the virtual app's lib dir:
     * 1. From the real app's nativeLibraryDir (needed because installBySystem doesn't copy)
     * 2. From our host app (libconscrypt_jni.so - needed for APEX libs on Android 12+)
     */
    private fun copyNativeLibsToVirtual(packageName: String) {
        try {
            val context = BlackBoxCore.getContext()
            val virtualLibDir = BEnvironment.getAppLibDir(packageName)
            virtualLibDir.mkdirs()

            // 1. Copy the real app's native libs to virtual lib dir
            val pm = BlackBoxCore.getPackageManager()
            val realAppInfo = pm.getApplicationInfo(packageName, 0)
            val realNativeDir = java.io.File(realAppInfo.nativeLibraryDir)
            if (realNativeDir.exists() && realNativeDir.isDirectory) {
                realNativeDir.listFiles()?.forEach { lib ->
                    val dst = java.io.File(virtualLibDir, lib.name)
                    if (!dst.exists()) {
                        lib.copyTo(dst, overwrite = false)
                        Log.d(TAG, "Copied ${lib.name} from real app")
                    }
                }
            }

            // 2. Copy host app libs that virtual processes may need (Conscrypt for TLS)
            val hostNativeDir = java.io.File(context.applicationInfo.nativeLibraryDir)
            for (libName in listOf("libconscrypt_jni.so")) {
                val src = java.io.File(hostNativeDir, libName)
                if (src.exists()) {
                    val dst = java.io.File(virtualLibDir, libName)
                    if (!dst.exists()) {
                        src.copyTo(dst, overwrite = false)
                        Log.d(TAG, "Copied $libName from host app")
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to copy native libs: ${e.message}")
        }
    }

    private const val TAG = "CloneRepository"

    private fun isAppInUser(packageName: String, userId: Int): Boolean {
        return BlackBoxCore.get().isInstalled(packageName, userId)
    }

    suspend fun launchClone(packageName: String, userId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            BlackBoxCore.get().launchApk(packageName, userId)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun removeClone(packageName: String, userId: Int) = withContext(Dispatchers.IO) {
        try {
            BlackBoxCore.get().uninstallPackageAsUser(packageName, userId)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
