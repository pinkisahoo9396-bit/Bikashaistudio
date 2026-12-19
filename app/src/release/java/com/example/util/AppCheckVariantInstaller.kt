package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInitRelease"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

/**
 * Release-only App Check provider installer.
 * Uses RecaptchaAppCheckProviderFactory exclusively; DebugAppCheckProviderFactory is absent
 * from release builds at both dependency and source-set levels.
 */
internal object AppCheckVariantInstaller {

    const val isDebugProviderCompiled: Boolean = false

    fun install(context: Context, intent: Intent?) {
        val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
        if (resId == 0) {
            Log.w(TAG, "Production App Check skipped: recaptcha_site_key resource not configured.")
            AppCheckDiagnostics.update(
                AppCheckDiagnosticSnapshot(
                    configureCalled = true,
                    providerInstalled = false,
                    providerMode = "RecaptchaAppCheckProviderFactory",
                    debugTokenExtraPresent = null,
                    initError = "recaptcha_site_key resource not found."
                )
            )
            return
        }
        val siteKey = context.getString(resId).trim()
        if (siteKey.isEmpty()) {
            Log.w(TAG, "Production App Check skipped: recaptcha_site_key is empty.")
            AppCheckDiagnostics.update(
                AppCheckDiagnosticSnapshot(
                    configureCalled = true,
                    providerInstalled = false,
                    providerMode = "RecaptchaAppCheckProviderFactory",
                    debugTokenExtraPresent = null,
                    initError = "recaptcha_site_key resource is blank."
                )
            )
            return
        }

        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
        )
        AppCheckDiagnostics.update(
            AppCheckDiagnosticSnapshot(
                configureCalled = true,
                providerInstalled = true,
                providerMode = "RecaptchaAppCheckProviderFactory",
                debugTokenExtraPresent = null,
                initError = null
            )
        )
        Log.i(TAG, "Production RecaptchaAppCheckProviderFactory installed.")
    }
}
