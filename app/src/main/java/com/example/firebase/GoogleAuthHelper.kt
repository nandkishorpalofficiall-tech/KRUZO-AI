package com.example.firebase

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
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "GoogleAuth"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed class AuthResult {
    data class SignedIn(val user: FirebaseUser) : AuthResult()
    data object Cancelled : AuthResult()
    data class Failed(val message: String) : AuthResult()
}

/**
 * Wraps Google Sign-In via Jetpack Credential Manager.
 * Uses GetSignInWithGoogleOption for interactive sign-in and GetGoogleIdOption for silent restore.
 */
object GoogleAuthHelper {

    private fun webClientIdOrNull(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId == 0) return null
        return context.getString(resId).takeIf { it.isNotBlank() }
    }

    suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
        val current = Firebase.auth.currentUser
        if (current != null) return current

        val activity = context.findActivity() ?: return null
        val clientId = webClientIdOrNull(context) ?: return null
        return try {
            val option = GetGoogleIdOption.Builder()
                .setServerClientId(clientId)
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val credential = CredentialManager.create(activity)
                .getCredential(activity, request)
                .credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authCred = GoogleAuthProvider.getCredential(token, null)
                Firebase.auth.signInWithCredential(authCred).await().user
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            null
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Silent sign-in cancelled", e)
            null
        } catch (e: Exception) {
            Log.w(TAG, "Silent sign-in unavailable", e)
            null
        }
    }

    suspend fun signInInteractive(context: Context): AuthResult {
        val activity = context.findActivity()
            ?: return AuthResult.Failed("Couldn't open Google Sign-In on this screen.")
        val clientId = webClientIdOrNull(context)
            ?: return AuthResult.Failed(
                context.getString(R.string.auth_error_missing_client_id)
            )

        return try {
            val option = GetSignInWithGoogleOption.Builder(clientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val credential = CredentialManager.create(activity)
                .getCredential(activity, request)
                .credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authCred = GoogleAuthProvider.getCredential(token, null)
                val user = Firebase.auth.signInWithCredential(authCred).await().user
                if (user != null) {
                    AuthResult.SignedIn(user)
                } else {
                    AuthResult.Failed("Sign-in didn't return an account. Please try again.")
                }
            } else {
                AuthResult.Failed("Unsupported credential type returned. Please try again.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "User cancelled Google Sign-In", e)
            AuthResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google account available", e)
            AuthResult.Failed("No Google account found on this device. Add one in Android Settings and try again.")
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager sign-in failed", e)
            AuthResult.Failed("Google Sign-In failed. Check your connection and try again.")
        } catch (e: Exception) {
            Log.e(TAG, "Firebase sign-in failed", e)
            AuthResult.Failed(e.localizedMessage ?: "Sign-in failed. Please try again.")
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context.applicationContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Clearing Credential Manager state failed", e)
            }
            Firebase.auth.signOut()
        }
    }
}
