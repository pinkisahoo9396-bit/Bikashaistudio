package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "AuthManager"

/**
 * Safely unwraps [ContextWrapper] chains (e.g. Hilt / Compose theme wrappers) to find the host [Activity]
 * required by Android Jetpack Credential Manager.
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class AuthManager(private val context: Context) {

    private val auth: FirebaseAuth = Firebase.auth
    private val credentialManager: CredentialManager = CredentialManager.create(context)

    private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    init {
        auth.addAuthStateListener { firebaseAuth ->
            _currentUser.value = firebaseAuth.currentUser
        }
    }

    /**
     * Silent Auto-Sign-In on app startup using a single [GetGoogleIdOption] request.
     */
    fun attemptAutoSignIn(
        scope: CoroutineScope,
        activity: Activity? = null,
        onSuccess: (FirebaseUser) -> Unit = {},
        onUnauthenticated: () -> Unit = {}
    ) {
        val activeUser = auth.currentUser
        if (activeUser != null) {
            _currentUser.value = activeUser
            onSuccess(activeUser)
            return
        }

        val clientId = resolveDefaultWebClientId(context)
        if (clientId == null) {
            Log.w(TAG, "default_web_client_id not available for silent sign-in")
            onUnauthenticated()
            return
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        if (activity == null) {
            onUnauthenticated()
            return
        }

        val manager = CredentialManager.create(activity)

        scope.launch {
            try {
                val result = manager.getCredential(activity, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    val authResult = auth.signInWithCredential(authCredential).await()
                    val user = authResult.user
                    if (user != null) {
                        _currentUser.value = user
                        onSuccess(user)
                    } else {
                        onUnauthenticated()
                    }
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.d(TAG, "Silent auto-sign-in skipped or no credential: ${e.message}")
                onUnauthenticated()
            }
        }
    }

    /**
     * Interactive Google Sign-In with visible button and Jetpack Credential Manager
     * using a single [GetSignInWithGoogleOption] per request.
     */
    fun signInWithGoogle(
        activity: Activity,
        scope: CoroutineScope,
        onSuccess: (FirebaseUser) -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit = {}
    ) {
        val clientId = resolveDefaultWebClientId(activity)
        if (clientId == null) {
            onError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        val activityCredentialManager = CredentialManager.create(activity)

        scope.launch {
            try {
                val result = activityCredentialManager.getCredential(activity, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    val authResult = auth.signInWithCredential(authCredential).await()
                    val user = authResult.user
                    if (user != null) {
                        _currentUser.value = user
                        onSuccess(user)
                    } else {
                        onError("Firebase user is null after credential sign-in.")
                    }
                } else {
                    onError("Unexpected credential type received.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onCancelled()
            } catch (e: NoCredentialException) {
                Log.w(TAG, "No Google credential available on device: ${e.message}", e)
                onError("No Google account found on this device. Add a Google account in Android Settings and try again.")
            } catch (e: GetCredentialException) {
                Log.e(TAG, "Google Credential Manager error: ${e.type} - ${e.message}", e)
                onError(e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: e.localizedMessage ?: "Google Sign-In failed.")
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onError(e.localizedMessage ?: "Google Sign-In failed.")
            }
        }
    }

    /**
     * Clear credential state and sign out of Firebase.
     */
    fun signOut(scope: CoroutineScope, onComplete: () -> Unit = {}) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    auth.signOut()
                    _currentUser.value = null
                    onComplete()
                }
            }
        }
    }

    /**
     * Updates user display name and profile avatar.
     */
    fun updateProfile(
        scope: CoroutineScope,
        displayName: String?,
        photoUri: Uri?,
        onSuccess: (FirebaseUser) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = auth.currentUser
        if (user == null) {
            onError("No active user session")
            return
        }

        scope.launch {
            try {
                val builder = UserProfileChangeRequest.Builder()
                if (displayName != null) builder.setDisplayName(displayName.trim())
                if (photoUri != null) builder.setPhotoUri(photoUri)

                user.updateProfile(builder.build()).await()
                user.reload().await()
                _currentUser.value = auth.currentUser
                onSuccess(auth.currentUser ?: user)
            } catch (e: Exception) {
                Log.e(TAG, "Profile update error: ${e.message}", e)
                onError(e.localizedMessage ?: "Profile update failed")
            }
        }
    }

    /**
     * Deletes the user account permanently according to Google Play data privacy rules.
     */
    fun deleteAccount(
        scope: CoroutineScope,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val user = auth.currentUser
        if (user == null) {
            onError("No active user session to delete")
            return
        }

        scope.launch {
            try {
                user.delete().await()
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
                _currentUser.value = null
                onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "Account deletion error: ${e.message}", e)
                onError(e.localizedMessage ?: "Account deletion requires recent sign-in. Please sign in again and retry.")
            }
        }
    }

    /**
     * Role-based check: determines whether the current authenticated user has administrator privileges.
     */
    fun isAdminUser(): Boolean {
        val email = _currentUser.value?.email?.lowercase() ?: return false
        val adminEmails = setOf(
            "pinkisahoo9396@gmail.com",
            "admin@bikashcinema.com",
            "director@bikashcinema.com"
        )
        return adminEmails.contains(email) || email.endsWith("@bikashcinema.com")
    }

    /**
     * Resolves the Google Services plugin-generated `default_web_client_id` string resource
     * without introducing a hard compile-time `R.string` dependency when CI builds run without
     * the secret `app/google-services.json`. Never fabricates or hardcodes an OAuth client ID.
     */
    private fun resolveDefaultWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId == 0) return null
        return runCatching { context.getString(resId).trim() }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }
}
