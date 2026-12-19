package com.example.util

import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

/**
 * Safe FirebaseApp bootstrap helper for Application, background WorkManager workers, and AI guards.
 *
 * Security Invariants:
 * - Reads configuration exclusively from compiled `google-services.json` Android resources via
 *   [FirebaseOptions.fromResource] — never embeds hardcoded keys or tokens.
 * - Never installs Firebase App Check here (`configureAppCheck` remains strictly inside
 *   `MainActivity.onCreate` / `onNewIntent`).
 * - Skips auto-init under Robolectric unit test runners so [com.example.testing.FirebaseTestIsolation]
 *   keeps deterministic control over test FirebaseApp lifecycles.
 */
object CinemaFirebaseInitializer {

    fun isRobolectricRuntime(): Boolean {
        val fp = Build.FINGERPRINT.orEmpty()
        val hw = Build.HARDWARE.orEmpty()
        val brand = Build.BRAND.orEmpty()
        return fp.equals("robolectric", ignoreCase = true) ||
            hw.equals("robolectric", ignoreCase = true) ||
            brand.equals("robolectric", ignoreCase = true)
    }

    fun isDefaultFirebaseAppInitialized(): Boolean = runCatching {
        FirebaseApp.getInstance()
        true
    }.getOrDefault(false)

    fun ensureFirebaseAppInitialized(context: Context): Boolean {
        val appContext = context.applicationContext ?: context
        if (runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)) {
            return true
        }
        val options = runCatching { FirebaseOptions.fromResource(appContext) }.getOrNull() ?: return false
        return runCatching {
            FirebaseApp.initializeApp(appContext, options) != null
        }.getOrDefault(false)
    }
}
