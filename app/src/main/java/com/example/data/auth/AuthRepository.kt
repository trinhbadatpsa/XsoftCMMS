package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.core.resilience.ResilienceChecker
import com.example.core.resilience.ResilienceSignal
import com.example.data.firestore.awaitTask
import com.example.data.iot.FeatureFlags
import com.example.util.AppLog
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

private const val TAG = "AuthRepository"

interface AuthRepository {
    suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser>
    suspend fun signOut()
    suspend fun deleteAccount(): Result<Unit>
    fun currentUser(): FirebaseUser?
    fun authState(): Flow<FirebaseUser?>
}

class FirebaseAuthRepositoryImpl(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val appContext: Context,
    private val resilienceChecker: ResilienceChecker? = null,
) : AuthRepository {

    override fun currentUser(): FirebaseUser? = auth.currentUser

    override fun authState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
        resilienceChecker?.let { checker ->
            val signal = checker.evaluate()
            if (signal != ResilienceSignal.NONE) {
                AppLog.w(TAG, "Resilience signal detected: $signal")
                runCatching {
                    val crashlytics = FirebaseCrashlytics.getInstance()
                    crashlytics.setCustomKey("resilience_signal", signal.name)
                    crashlytics.recordException(IllegalStateException("Resilience signal: $signal"))
                }
                if (FeatureFlags.RESILIENCE_ENFORCE) {
                    return Result.failure(SecurityException("Thiết bị không đạt kiểm tra toàn vẹn ($signal)."))
                }
            }
        }
        return try {
            val clientId = try {
                appContext.getString(R.string.default_web_client_id)
            } catch (e: Exception) {
                return Result.failure(
                    IllegalStateException("Thiếu cấu hình default_web_client_id trong google-services.json", e),
                )
            }

            val activity = activityContext.findActivity()
                ?: return Result.failure(IllegalStateException("Không tìm thấy Activity để mở hộp thoại đăng nhập."))

            val credentialManager = CredentialManager.create(activity)
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            val credential = credentialManager.getCredential(activity, request).credential
            if (credential !is CustomCredential || credential.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                return Result.failure(IllegalStateException("Loại thông tin xác thực không hợp lệ."))
            }

            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val authResult = auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).awaitTask()
            val user = authResult.user
                ?: return Result.failure(IllegalStateException("Không nhận được thông tin người dùng Firebase."))

            // Upsert user profile with server timestamp (best effort; does not block login if offline)
            runCatching {
                firestore.collection("users")
                    .document(user.uid)
                    .set(
                        mapOf(
                            "userId" to user.uid,
                            "email" to user.email.orEmpty().take(160),
                            "displayName" to user.displayName.orEmpty().take(120),
                            "lastLoginAt" to FieldValue.serverTimestamp(),
                        ),
                        SetOptions.merge(),
                    )
                    .awaitTask()
            }.onFailure { err ->
                AppLog.w(TAG, "Unable to sync user profile timestamp", err)
            }

            Result.success(user)
        } catch (e: GetCredentialCancellationException) {
            AppLog.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.e(TAG, "Google Sign-In failed", e)
            Result.failure(e)
        }
    }

    override suspend fun signOut() {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                AppLog.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                auth.signOut()
            }
        }
    }

    override suspend fun deleteAccount(): Result<Unit> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Không có tài khoản đang đăng nhập."))
            val uid = user.uid
            firestore.collection("users").document(uid).delete().awaitTask()
            user.delete().awaitTask()
            runCatching {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.e(TAG, "Account deletion failed", e)
            Result.failure(e)
        }
    }

    private fun Context?.findActivity(): Activity? {
        var current = this
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }
}
