package com.example.util

/**
 * Safe, non-secret snapshot of Firebase App Check initialization state for diagnostics.
 * Never stores or exposes any debug token secret or API key.
 */
data class AppCheckDiagnosticSnapshot(
    val configureCalled: Boolean = false,
    val providerInstalled: Boolean = false,
    val providerMode: String = "Not initialized",
    val debugTokenExtraPresent: Boolean? = null,
    val debugSecretStoredInPrefs: Boolean? = null,
    val initError: String? = null
)

object AppCheckDiagnostics {
    @Volatile
    private var latest: AppCheckDiagnosticSnapshot = AppCheckDiagnosticSnapshot()

    fun snapshot(): AppCheckDiagnosticSnapshot = latest

    fun update(snapshot: AppCheckDiagnosticSnapshot) {
        latest = snapshot
    }
}
