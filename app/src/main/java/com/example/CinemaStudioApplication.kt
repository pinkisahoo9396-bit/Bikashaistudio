package com.example

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point enabling Hilt dependency injection across BIKASH AI STUDIO,
 * including singleton orchestration of the 20 cinematic engines.
 *
 * Security Notes:
 * - Firebase App Check is configured strictly in [MainActivity.onCreate] with the launch Intent
 *   (never in Application.onCreate) so debug attestation tokens are preserved.
 * - Zero third-party API secrets are loaded at app startup or embedded in the APK.
 */
@HiltAndroidApp
class CinemaStudioApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        com.example.util.AppRuntimeConfig.firestoreDatabaseId =
            runCatching { getString(R.string.firestore_database_id) }.getOrDefault("")
        com.example.util.AppRuntimeConfig.isDebugBuild = BuildConfig.DEBUG
        com.example.util.AppRuntimeConfig.applicationId = BuildConfig.APPLICATION_ID
        com.example.util.AppRuntimeConfig.versionName = BuildConfig.VERSION_NAME
        if (!com.example.util.CinemaFirebaseInitializer.isRobolectricRuntime()) {
            com.example.util.CinemaFirebaseInitializer.ensureFirebaseAppInitialized(this)
        }
    }
}
