package com.example.util

import android.content.Context
import android.content.pm.ApplicationInfo

/**
 * Shared runtime configuration bridge populated by [com.example.CinemaStudioApplication] in `:app`
 * so modular non-app libraries (`:core-engines`, `:core-production`, `:feature-enterprise`) can
 * resolve the named Firestore database ID and build metadata cleanly without depending on `:app`.
 */
object AppRuntimeConfig {
    @Volatile
    var firestoreDatabaseId: String = ""

    @Volatile
    var isDebugBuild: Boolean? = null

    @Volatile
    var applicationId: String = "com.aistudio.bikashcinema.kmp"

    @Volatile
    var versionName: String = "1.0"

    fun resolveFirestoreDatabaseId(context: Context): String {
        val cached = firestoreDatabaseId.trim()
        if (cached.isNotEmpty()) return cached
        val resId = context.resources.getIdentifier(
            "firestore_database_id",
            "string",
            context.packageName
        )
        if (resId != 0) {
            val resolved = runCatching { context.getString(resId) }.getOrDefault("").trim()
            if (resolved.isNotEmpty()) {
                firestoreDatabaseId = resolved
                return resolved
            }
        }
        return ""
    }

    fun isDebug(context: Context? = null): Boolean {
        isDebugBuild?.let { return it }
        val ctx = context ?: return false
        return runCatching {
            (ctx.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        }.getOrDefault(false)
    }
}
