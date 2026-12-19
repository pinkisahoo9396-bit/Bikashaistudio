package com.example.testing

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import java.util.UUID

/**
 * Deterministic FirebaseApp lifecycle helper for shared-JVM Robolectric unit tests.
 *
 * FirebaseApp stores instances in a static JVM-wide map. Any test that initializes a FirebaseApp
 * without deleting it leaks global Firebase state into subsequent tests running in the same JVM
 * worker. This utility guarantees:
 *  - Clean pre-test & post-test deletion of test FirebaseApp instances.
 *  - Support for uniquely named isolated FirebaseApp instances when direct injection is used.
 *  - Clean default-app initialization with guaranteed teardown for legacy singletons that call
 *    `FirebaseApp.getInstance()`.
 */
object FirebaseTestIsolation {

    fun clearAllFirebaseApps(context: Context) {
        val apps = runCatching { FirebaseApp.getApps(context).toList() }.getOrDefault(emptyList())
        apps.forEach { app ->
            runCatching { app.delete() }
        }
    }

    fun deleteFirebaseApp(app: FirebaseApp?) {
        if (app == null) return
        runCatching { app.delete() }
    }

    fun initIsolatedDefaultFirebaseApp(
        context: Context,
        applicationId: String,
        projectId: String,
        apiKey: String = "unit-test-placeholder-only"
    ): FirebaseApp {
        clearAllFirebaseApps(context)
        return FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder()
                .setApplicationId(applicationId)
                .setApiKey(apiKey)
                .setProjectId(projectId)
                .build()
        )
    }

    fun initUniqueNamedFirebaseApp(
        context: Context,
        namePrefix: String,
        applicationId: String,
        projectId: String,
        apiKey: String = "unit-test-placeholder-only"
    ): FirebaseApp {
        val uniqueName = "$namePrefix-${UUID.randomUUID()}"
        return FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder()
                .setApplicationId(applicationId)
                .setApiKey(apiKey)
                .setProjectId(projectId)
                .build(),
            uniqueName
        )
    }
}
