package com.cloneapp

import android.app.Application
import android.content.Context
import android.util.Log
import org.conscrypt.Conscrypt
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.app.configuration.ClientConfiguration
import java.io.File
import java.security.Security

class CloneApp : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)

        // Register Conscrypt as the primary TLS provider BEFORE anything else.
        // This bundles libconscrypt_jni.so in our APK so virtual processes can load it
        // instead of relying on APEX paths (which aren't accessible from virtual space).
        try {
            Security.insertProviderAt(Conscrypt.newProvider(), 1)
            Log.d(TAG, "Conscrypt provider registered successfully")
        } catch (e: Throwable) {
            Log.w(TAG, "Conscrypt registration failed (non-fatal): ${e.message}")
        }

        try {
            BlackBoxCore.get().closeCodeInit()
        } catch (e: Throwable) {
            Log.e(TAG, "closeCodeInit error: ${e.message}")
        }

        try {
            BlackBoxCore.get().onBeforeMainApplicationAttach(this, base)
        } catch (e: Throwable) {
            Log.e(TAG, "onBeforeMainApplicationAttach error: ${e.message}")
        }

        // This calls Reflection.unseal() which unblocks hidden API access
        // Required BEFORE doCreate() / NativeCore.init()
        try {
            BlackBoxCore.get().doAttachBaseContext(base, object : ClientConfiguration() {
                override fun getHostPackageName(): String = base.packageName
                override fun isHideRoot(): Boolean = false
                override fun isEnableDaemonService(): Boolean = false
                override fun isUseVpnNetwork(): Boolean = false
                override fun isDisableFlagSecure(): Boolean = false
                override fun requestInstallPackage(file: File?, userId: Int): Boolean = false
            })
        } catch (e: Throwable) {
            Log.e(TAG, "doAttachBaseContext error: ${e.message}")
        }

        try {
            BlackBoxCore.get().onAfterMainApplicationAttach(this, base)
        } catch (e: Throwable) {
            Log.e(TAG, "onAfterMainApplicationAttach error: ${e.message}")
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        try {
            BlackBoxCore.get().doCreate()
        } catch (e: Throwable) {
            Log.e(TAG, "doCreate error: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "CloneApp"
        lateinit var instance: CloneApp
            private set
    }
}
