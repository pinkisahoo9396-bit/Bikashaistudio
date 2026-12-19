package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp

private const val TAG = "AppCheckInit"

/**
 * Returns true only when running a debug build with debug App Check provider compiled in.
 */
fun isDebugAppCheckActive(): Boolean = BuildConfig.DEBUG && AppCheckVariantInstaller.isDebugProviderCompiled

/**
 * Configures Firebase App Check using DebugAppCheckProviderFactory in debug builds
 * and RecaptchaAppCheckProviderFactory in release builds (debug artifact excluded from release).
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        AppCheckVariantInstaller.install(context, intent)
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
        AppCheckDiagnostics.update(
            AppCheckDiagnosticSnapshot(
                configureCalled = true,
                providerInstalled = false,
                providerMode = if (BuildConfig.DEBUG) "DebugAppCheckProviderFactory" else "RecaptchaAppCheckProviderFactory",
                debugTokenExtraPresent = if (BuildConfig.DEBUG) {
                    !intent?.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN").isNullOrEmpty()
                } else null,
                initError = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "Unknown error"}"
            )
        )
    }
}
