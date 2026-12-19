package com.example.base

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.testing.FirebaseTestIsolation
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
abstract class FirestoreEmulatorTestBase {

    protected lateinit var firestore: FirebaseFirestore
    protected lateinit var auth: FirebaseAuth
    protected lateinit var databaseId: String
    private var isolatedFirebaseApp: FirebaseApp? = null

    @Before
    open fun setUpFirebase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resId = context.resources.getIdentifier(
            "firestore_database_id",
            "string",
            context.packageName
        )
        databaseId = if (resId != 0) context.getString(resId) else DEFAULT_DATABASE_ID

        // Use a unique apiKey per isolated FirebaseApp so firebase-auth's internal
        // apiKey-indexed emulator listener map never invokes a previously deleted FirebaseApp.
        val uniqueApiKey = "fake-api-key-${UUID.randomUUID()}"
        val app = FirebaseTestIsolation.initUniqueNamedFirebaseApp(
            context = context,
            namePrefix = "firestore-emulator-test",
            applicationId = "com.aistudio.bikashcinema.kmp",
            projectId = PROJECT_ID,
            apiKey = uniqueApiKey
        )
        isolatedFirebaseApp = app

        val newFirestore = FirebaseFirestore.getInstance(app, databaseId)
        newFirestore.useEmulator(EMULATOR_HOST, FIRESTORE_PORT)
        newFirestore.firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
            .build()

        val newAuth = FirebaseAuth.getInstance(app)
        newAuth.useEmulator(EMULATOR_HOST, AUTH_PORT)

        firestore = newFirestore
        auth = newAuth
    }

    @After
    open fun tearDownFirebase() {
        if (::auth.isInitialized) {
            runCatching { auth.signOut() }
        }
        if (::firestore.isInitialized) {
            runCatching {
                runBlocking {
                    withTimeout(TEARDOWN_TIMEOUT_MS) {
                        firestore.terminate().await()
                    }
                }
            }
        }
        FirebaseTestIsolation.deleteFirebaseApp(isolatedFirebaseApp)
        isolatedFirebaseApp = null
    }

    protected suspend fun signInTestUser(email: String): String = withContext(Dispatchers.IO) {
        withTimeout(AUTH_TIMEOUT_MS) {
            val result = try {
                auth.signInWithEmailAndPassword(email, DEFAULT_PASSWORD).await()
            } catch (_: FirebaseAuthInvalidUserException) {
                auth.createUserWithEmailAndPassword(email, DEFAULT_PASSWORD).await()
            }
            checkNotNull(result.user?.uid) { "User auth failed" }
        }
    }

    protected fun Throwable.unwrapFirestoreException(): FirebaseFirestoreException? {
        var current: Throwable? = this
        while (current != null) {
            if (current is FirebaseFirestoreException) return current
            current = current.cause
        }
        return null
    }

    private companion object {
        const val EMULATOR_HOST = "127.0.0.1"
        const val FIRESTORE_PORT = 8085
        const val AUTH_PORT = 9099
        const val PROJECT_ID = "demo-no-project"
        const val DEFAULT_DATABASE_ID = "ai-studio-android-bikashai-6062c703-d56a-4c1c-854d-b3915fea174a"
        const val DEFAULT_PASSWORD = "password123"
        const val AUTH_TIMEOUT_MS = 5000L
        const val TEARDOWN_TIMEOUT_MS = 3000L
    }
}
