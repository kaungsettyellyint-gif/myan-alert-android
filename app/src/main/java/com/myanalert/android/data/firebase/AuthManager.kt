package com.myanalert.android.data.firebase

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.myanalert.android.BuildConfig
import com.myanalert.android.core.model.UserProfileModel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class AuthUserSnapshot(
    val uid: String,
    val email: String,
    val displayName: String,
    val isEmailVerified: Boolean,
)

class AuthManager(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) {
    val authStateFlow: Flow<AuthUserSnapshot?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toSnapshot())
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.toSnapshot())
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun currentUser(): AuthUserSnapshot? = auth.currentUser?.toSnapshot()

    /**
     * Native Android Credential Manager Google Sign-In using the existing project's Web Client ID,
     * preserving the exact same Firebase UID as the production Myan+ Alert web application.
     */
    suspend fun signInWithGoogle(activityContext: Context): Result<AuthUserSnapshot> {
        return runCatching {
            val credentialManager = CredentialManager.create(activityContext)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(
                request = request,
                context = activityContext,
            )

            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleToken.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val user = authResult.user ?: error("Firebase authentication returned null user.")
                user.toSnapshot()
            } else {
                error("Unexpected credential type returned by Credential Manager.")
            }
        }.recoverCatching { ex ->
            if (ex is GetCredentialCancellationException) {
                throw IllegalStateException("Google Sign-In cancelled by user.", ex)
            }
            throw ex
        }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<AuthUserSnapshot> {
        return runCatching {
            val res = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = res.user ?: error("Sign-in succeeded without user session.")
            user.toSnapshot()
        }
    }

    suspend fun signOut(context: Context) {
        auth.signOut()
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    suspend fun requestAccountDeletion(): Result<Unit> {
        return runCatching {
            val user = auth.currentUser ?: error("Not signed in.")
            user.delete().await()
        }
    }

    /**
     * Upserts `users/{uid}` strictly respecting the allowed field allowlist in `firestore.rules`
     * (`isValidUserProfile`, lines 99–121).
     */
    suspend fun syncUserProfile(profile: UserProfileModel): Result<Unit> {
        return runCatching {
            val user = auth.currentUser ?: return@runCatching
            if (!user.isEmailVerified) return@runCatching
            val docRef = firestore.collection("users").document(user.uid)
            val existing = runCatching { docRef.get().await() }.getOrNull()

            val payload = hashMapOf<String, Any>(
                "uid" to user.uid,
                "email" to (user.email ?: profile.email).take(254),
                "displayName" to (profile.displayName.ifBlank { user.displayName.orEmpty() }).take(120),
                "preferredLanguage" to if (profile.preferredLanguage == "en") "en" else "my",
                "theme" to if (profile.theme == "dark") "dark" else "light",
                "primaryRegion" to profile.primaryRegion.take(100),
                "primaryTownship" to profile.primaryTownship.take(120),
                "primaryVillage" to profile.primaryVillage.take(120),
                "notificationEnabled" to profile.notificationEnabled,
                "alarmSound" to if (profile.alarmSound in listOf("siren", "emergency_tone", "pulse_chime", "soft_chime")) {
                    profile.alarmSound
                } else {
                    "siren"
                },
                "vibrationEnabled" to profile.vibrationEnabled,
                "repeatAlarm" to profile.repeatAlarm,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (existing == null || !existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            docRef.set(payload, SetOptions.merge()).await()
        }
    }

    private fun FirebaseUser.toSnapshot(): AuthUserSnapshot = AuthUserSnapshot(
        uid = uid,
        email = email.orEmpty(),
        displayName = displayName.orEmpty(),
        isEmailVerified = isEmailVerified,
    )
}
