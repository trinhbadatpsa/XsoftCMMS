package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources
import android.os.Bundle
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.firestore.awaitTask
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthHelpersTest {

    private lateinit var mockAuth: FirebaseAuth
    private lateinit var credentialManager: CredentialManager
    private lateinit var activity: Activity

    @Before
    fun setUp() {
        mockAuth = mockk(relaxed = true)
        credentialManager = mockk(relaxed = true)
        activity = mockk(relaxed = true)
        val mockRes = mockk<Resources>(relaxed = true) {
            every { getString(R.string.default_web_client_id) } returns "test-client-id"
        }
        every { activity.resources } returns mockRes
        every { activity.getString(R.string.default_web_client_id) } returns "test-client-id"
        every { mockAuth.currentUser } returns null

        mockkStatic("com.google.firebase.auth.AuthKt")
        mockkStatic("com.example.data.firestore.FirestoreErrorsKt")
        mockkStatic(GoogleAuthProvider::class)
        mockkObject(GoogleIdTokenCredential.Companion)
        every { Firebase.auth } returns mockAuth
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun attemptAutoSignIn_alreadySignedIn_callsSuccessImmediately() = runTest {
        every { mockAuth.currentUser } returns mockk<FirebaseUser>(relaxed = true)
        var succeeded = false
        attemptAutoSignIn(activity, credentialManager, { succeeded = true }, {}, this)
        assertTrue(succeeded)
    }

    @Test
    fun attemptAutoSignIn_missingClientId_callsUnauthenticated() = runTest {
        val ctx = mockk<Context>(relaxed = true)
        every { ctx.getString(R.string.default_web_client_id) } throws Resources.NotFoundException()
        var unauth = false
        attemptAutoSignIn(ctx, credentialManager, {}, { unauth = true }, this)
        assertTrue(unauth)
    }

    @Test
    fun attemptAutoSignIn_validGoogleToken_signsInWithFirebase() = runTest {
        val bundle = Bundle()
        val cred = CustomCredential(TYPE_GOOGLE_ID_TOKEN_CREDENTIAL, bundle)
        val response = mockk<GetCredentialResponse> { every { credential } returns cred }
        val googleCred = mockk<GoogleIdTokenCredential> { every { idToken } returns "id-tok-123" }
        val authTask = mockk<Task<AuthResult>>(relaxed = true)

        coEvery { credentialManager.getCredential(any<Context>(), any<GetCredentialRequest>()) } returns response
        every { GoogleIdTokenCredential.createFrom(bundle) } returns googleCred
        every { GoogleAuthProvider.getCredential("id-tok-123", null) } returns mockk(relaxed = true)
        every { mockAuth.signInWithCredential(any()) } returns authTask
        coEvery { authTask.awaitTask() } returns mockk(relaxed = true)

        var succeeded = false
        attemptAutoSignIn(activity, credentialManager, { succeeded = true }, {}, this)
        advanceUntilIdle()
        assertTrue(succeeded)
    }

    @Test
    fun attemptAutoSignIn_unexpectedCredentialOrFailure_callsUnauthenticated() = runTest {
        val response = mockk<GetCredentialResponse> { every { credential } returns mockk<Credential>(relaxed = true) }
        coEvery { credentialManager.getCredential(any<Context>(), any<GetCredentialRequest>()) } returns response
        var unauthCount = 0
        attemptAutoSignIn(activity, credentialManager, {}, { unauthCount++ }, this)
        advanceUntilIdle()
        assertEquals(1, unauthCount)

        coEvery { credentialManager.getCredential(any<Context>(), any<GetCredentialRequest>()) } throws RuntimeException("no creds")
        attemptAutoSignIn(activity, credentialManager, {}, { unauthCount++ }, this)
        advanceUntilIdle()
        assertEquals(2, unauthCount)
    }

    @Test
    fun onGoogleSignInClicked_handlesMissingClientIdAndMissingActivity() = runTest {
        val noClientCtx = mockk<Context>(relaxed = true)
        every { noClientCtx.getString(R.string.default_web_client_id) } throws Resources.NotFoundException()
        var err = ""
        onGoogleSignInClicked(noClientCtx, credentialManager, {}, { err = it }, this)
        assertTrue(err.contains("default_web_client_id"))

        val nonActivityCtx = mockk<Context>(relaxed = true)
        every { nonActivityCtx.getString(R.string.default_web_client_id) } returns "client-id"
        onGoogleSignInClicked(nonActivityCtx, credentialManager, {}, { err = it }, this)
        assertTrue(err.contains("Activity"))
    }

    @Test
    fun onGoogleSignInClicked_unwrapsContextWrapperAndHandlesSuccessCancelError() = runTest {
        val wrapper = ContextWrapper(activity)
        val bundle = Bundle()
        val cred = CustomCredential(TYPE_GOOGLE_ID_TOKEN_CREDENTIAL, bundle)
        val response = mockk<GetCredentialResponse> { every { credential } returns cred }
        val googleCred = mockk<GoogleIdTokenCredential> { every { idToken } returns "tok-ok" }
        val authTask = mockk<Task<AuthResult>>(relaxed = true)

        coEvery { credentialManager.getCredential(activity, any<GetCredentialRequest>()) } returns response
        every { GoogleIdTokenCredential.createFrom(bundle) } returns googleCred
        every { GoogleAuthProvider.getCredential("tok-ok", null) } returns mockk(relaxed = true)
        every { mockAuth.signInWithCredential(any()) } returns authTask
        coEvery { authTask.awaitTask() } returns mockk(relaxed = true)

        var success = false
        onGoogleSignInClicked(wrapper, credentialManager, { success = true }, {}, this)
        advanceUntilIdle()
        assertTrue(success)

        // Cancellation
        coEvery { credentialManager.getCredential(activity, any<GetCredentialRequest>()) } throws GetCredentialCancellationException("cancelled")
        var cancelled = false
        onGoogleSignInClicked(wrapper, credentialManager, {}, {}, this, onAuthCancelled = { cancelled = true })
        advanceUntilIdle()
        assertTrue(cancelled)

        // Generic error
        coEvery { credentialManager.getCredential(activity, any<GetCredentialRequest>()) } throws RuntimeException("boom")
        var errorMsg = ""
        onGoogleSignInClicked(wrapper, credentialManager, {}, { errorMsg = it }, this)
        advanceUntilIdle()
        assertEquals("boom", errorMsg)

        // Invalid credential type
        val invalidResponse = mockk<GetCredentialResponse> {
            every { credential } returns mockk<Credential>(relaxed = true)
        }
        coEvery { credentialManager.getCredential(activity, any<GetCredentialRequest>()) } returns invalidResponse
        onGoogleSignInClicked(wrapper, credentialManager, {}, { errorMsg = it }, this)
        advanceUntilIdle()
        assertTrue(errorMsg.contains("không hợp lệ"))
    }

    @Test
    fun signOutUser_clearsCredentialsEvenOnExceptionAndSignsOutFirebase() = runTest {
        coEvery { credentialManager.clearCredentialState(any<ClearCredentialStateRequest>()) } throws RuntimeException("clear failed")
        var done = false
        signOutUser(credentialManager, this) { done = true }
        advanceUntilIdle()

        assertTrue(done)
        coVerify { credentialManager.clearCredentialState(any<ClearCredentialStateRequest>()) }
        verify { mockAuth.signOut() }
    }
}
