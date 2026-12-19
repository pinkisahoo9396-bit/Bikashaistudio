package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

private const val TAG = "AppCheckInitDebug"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

/**
 * Debug-only App Check provider installer.
 * Compiled ONLY into the debug variant so firebase-appcheck-debug never enters release APKs.
 */
internal object AppCheckVariantInstaller {

    const val isDebugProviderCompiled: Boolean = true

    fun install(context: Context, intent: Intent?) {
        val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
        val hasIntentToken = !debugToken.isNullOrEmpty()
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        if (hasIntentToken) {
            // Synchronous commit ensures App Check picks up the debug secret before first token fetch
            prefs.edit()
                .putString(DEBUG_SECRET_KEY, debugToken)
                .commit()
            Log.d(TAG, "App Check debug secret configured.")
        } else {
            Log.d(TAG, "Debug build: installing DebugAppCheckProviderFactory.")
        }
        val hasStoredSecret = !prefs.getString(DEBUG_SECRET_KEY, null).isNullOrBlank()

        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
        AppCheckDiagnostics.update(
            AppCheckDiagnosticSnapshot(
                configureCalled = true,
                providerInstalled = true,
                providerMode = "DebugAppCheckProviderFactory",
                debugTokenExtraPresent = hasIntentToken,
                debugSecretStoredInPrefs = hasStoredSecret,
                initError = null
            )
        )
    }
}
