package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed interface AuthResult {
    data class Success(val uid: String, val email: String?) : AuthResult
    data object Cancelled : AuthResult
    data object NoCredential : AuthResult
    data class Failure(val message: String) : AuthResult
}

object GoogleAuthHelper {
    private const val TAG = "GoogleAuthHelper"

    private fun webClientId(context: Context): String =
        context.getString(R.string.default_web_client_id)

    suspend fun attemptAutoSignIn(context: Context): AuthResult {
        val activity = context.findActivity() ?: return AuthResult.NoCredential
        return try {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId(context))
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val response = credentialManager.getCredential(request = request, context = activity)
            signInWithCredentialResponse(response.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            AuthResult.NoCredential
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Auto sign-in cancelled", e)
            AuthResult.Cancelled
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Auto sign-in unavailable: ${e.message}")
            AuthResult.NoCredential
        } catch (e: Exception) {
            Log.e(TAG, "Auto sign-in error", e)
            AuthResult.Failure(e.message ?: "Unable to verify saved Google session.")
        }
    }

    suspend fun signInWithGoogle(context: Context): AuthResult {
        val activity = context.findActivity()
            ?: return AuthResult.Failure("Unable to locate active screen for sign-in.")
        return try {
            val credentialManager = CredentialManager.create(activity)
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId(context))
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val response = credentialManager.getCredential(request = request, context = activity)
            signInWithCredentialResponse(response.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google sign-in cancelled by user", e)
            AuthResult.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google account available on device", e)
            AuthResult.NoCredential
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Google sign-in credential error", e)
            AuthResult.Failure(e.message ?: "Google sign-in failed. Please try again.")
        } catch (e: Exception) {
            Log.e(TAG, "Google sign-in unexpected error", e)
            AuthResult.Failure(e.message ?: "Authentication error occurred.")
        }
    }

    private suspend fun signInWithCredentialResponse(credential: androidx.credentials.Credential): AuthResult {
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return AuthResult.Failure("Unsupported credential type returned.")
        }
        val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
        val result = Firebase.auth.signInWithCredential(firebaseCred).await()
        val user = result.user ?: return AuthResult.Failure("Firebase returned an empty user session.")
        return AuthResult.Success(uid = user.uid, email = user.email)
    }

    suspend fun signOut(context: Context, onBeforeSignOut: suspend () -> Unit = {}) {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
            } catch (e: Exception) {
                Log.w(TAG, "Pre-sign-out cleanup warning", e)
            }
            try {
                Firebase.auth.signOut()
            } catch (e: Exception) {
                Log.e(TAG, "Firebase sign-out failed", e)
            }
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "ClearCredentialState warning", e)
            }
        }
    }
}
