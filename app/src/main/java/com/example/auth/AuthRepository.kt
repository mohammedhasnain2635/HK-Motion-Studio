package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.remote.CloudStudioRepository
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class AuthRepository(
    private val cloudRepo: CloudStudioRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null

    fun currentUser(): FirebaseUser? = auth.currentUser

    suspend fun attemptAutoSignIn(context: Context): Boolean {
        if (auth.currentUser != null) return true
        val activity = context.findActivity() ?: return false
        val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
            ?: return false

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val credentialManager = CredentialManager.create(context)
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                true
            } else {
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun signInWithGoogle(
        context: Context,
        preferredLanguage: String,
        linkToExistingUser: Boolean = false
    ): Result<FirebaseUser> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Unable to launch Google Sign-In without an Activity context."))
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return Result.failure(IllegalStateException("Google Sign-In configuration missing: default_web_client_id not found."))
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

        return try {
            val credentialManager = CredentialManager.create(context)
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
                val user = completeCredentialAuth(firebaseCred, linkToExistingUser, preferredLanguage)
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Unexpected credential type returned by Google."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(
                IllegalStateException(
                    "This Google account is already linked to another HK Motion Studio profile. Sign out and sign in with Google directly to avoid duplicate accounts."
                )
            )
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            Result.failure(e)
        }
    }

    fun startPhoneVerification(
        activity: Activity,
        e164Phone: String,
        isResend: Boolean,
        onCodeSent: (verificationId: String) -> Unit,
        onAutoVerified: (PhoneAuthCredential) -> Unit,
        onFailed: (String) -> Unit
    ) {
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                onAutoVerified(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.w("Auth", "Phone verification failed: ${e.message}", e)
                val msg = when {
                    e is FirebaseAuthException && e.errorCode == "ERROR_OPERATION_NOT_ALLOWED" ->
                        "Phone OTP provider is not enabled yet in your Firebase Console (Authentication → Sign-in method → Phone). Enable Phone Sign-In & Play Integrity/reCAPTCHA, or use Google Sign-In."
                    e.message?.contains("SMS", ignoreCase = true) == true ->
                        e.localizedMessage ?: "SMS verification failed. Check network and Firebase Console Phone Auth setup."
                    else -> e.localizedMessage ?: "Phone verification failed. Ensure Phone Auth is enabled in Firebase Console."
                }
                onFailed(msg)
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                resendToken = token
                onCodeSent(verificationId)
            }
        }

        val builder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(e164Phone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (isResend && resendToken != null) {
            builder.setForceResendingToken(resendToken!!)
        }

        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    suspend fun verifyPhoneOtpCredential(
        credential: PhoneAuthCredential,
        preferredLanguage: String,
        linkOrUpdateExisting: Boolean
    ): Result<FirebaseUser> {
        return try {
            val current = auth.currentUser
            val user = if (linkOrUpdateExisting && current != null) {
                val hasPhone = current.providerData.any { it.providerId == PhoneAuthProvider.PROVIDER_ID }
                if (hasPhone) {
                    current.updatePhoneNumber(credential).await()
                    current.reload().await()
                    auth.currentUser ?: current
                } else {
                    current.linkWithCredential(credential).await().user ?: current
                }
            } else {
                auth.signInWithCredential(credential).await().user
                    ?: return Result.failure(IllegalStateException("Phone sign-in succeeded without user record."))
            }
            syncUserProfileToFirestore(user, preferredLanguage)
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(
                IllegalStateException(
                    "This phone number is already registered to another HK Motion Studio account. Log out and sign in with that phone number to prevent duplicate accounts."
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun completeCredentialAuth(
        credential: AuthCredential,
        linkToExistingUser: Boolean,
        preferredLanguage: String
    ): FirebaseUser {
        val current = auth.currentUser
        val user = if (linkToExistingUser && current != null) {
            current.linkWithCredential(credential).await().user ?: current
        } else {
            auth.signInWithCredential(credential).await().user
                ?: throw IllegalStateException("Authentication succeeded without FirebaseUser.")
        }
        syncUserProfileToFirestore(user, preferredLanguage)
        return user
    }

    suspend fun syncUserProfileToFirestore(user: FirebaseUser, preferredLanguage: String): Result<Unit> {
        val providers = user.providerData
            .map { it.providerId }
            .filter { it != "firebase" && it.isNotBlank() }
            .distinct()
        val fallbackName = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.phoneNumber?.let { "Creator ${it.takeLast(4)}" }
            ?: "HK Creator"

        return cloudRepo.upsertUserProfile(
            displayName = fallbackName,
            phoneNumber = user.phoneNumber,
            email = user.email,
            photoUrl = user.photoUrl?.toString(),
            preferredLanguage = preferredLanguage,
            linkedProviders = providers
        )
    }

    suspend fun updateDisplayName(newName: String, preferredLanguage: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val clean = newName.trim().ifBlank { "HK Creator" }.take(80)
            user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(clean).build()).await()
            syncUserProfileToFirestore(user, preferredLanguage)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                auth.signOut()
            }
        }
    }

    suspend fun deleteAccount(context: Context): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            cloudRepo.deleteAllUserCloudData()
            user.delete().await()
            withContext(NonCancellable) {
                runCatching {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(
                IllegalStateException("For security, please log out and sign back in right before deleting your account.")
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
