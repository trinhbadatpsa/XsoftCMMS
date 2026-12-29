package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.os.Bundle
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.example.ui.auth.AuthUiState
import com.example.ui.auth.AuthViewModel
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Status
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkObject
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthRepositoryTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var repo: FirebaseAuthRepositoryImpl
    private lateinit var credentialManager: CredentialManager

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        auth = mockk(relaxed = true)
        firestore = mockk(relaxed = true)
        credentialManager = mockk(relaxed = true)
        mockkObject(CredentialManager.Companion)
        every { CredentialManager.create(any()) } returns credentialManager
        coEvery { credentialManager.clearCredentialState(any()) } just Runs
        repo = FirebaseAuthRepositoryImpl(auth = auth, firestore = firestore, appContext = context)
    }

    @After
    fun tearDown() {
        unmockkObject(CredentialManager.Companion)
        unmockkObject(GoogleIdTokenCredential.Companion)
        unmockkStatic(GoogleAuthProvider::class)
        Dispatchers.resetMain()
    }

    private fun <T> immediateTask(value: T): Task<T> {
        val task = mockk<Task<T>>(relaxed = true)
        every { task.addOnSuccessListener(any()) } answers {
            firstArg<OnSuccessListener<in T>>().onSuccess(value)
            task
        }
        every { task.addOnFailureListener(any()) } returns task
        every { task.addOnCanceledListener(any()) } returns task
        return task
    }

    private fun <T> failingTask(error: Exception): Task<T> {
        val task = mockk<Task<T>>(relaxed = true)
        every { task.addOnSuccessListener(any()) } returns task
        every { task.addOnFailureListener(any()) } answers {
            firstArg<OnFailureListener>().onFailure(error)
            task
        }
        every { task.addOnCanceledListener(any()) } returns task
        return task
    }

    @Test
    fun currentUser_whenSignedOut_returnsNull() {
        every { auth.currentUser } returns null
        assertNull(repo.currentUser())
    }

    @Test
    fun authState_emitsNullThenUserThenNull() = runTest {
        val mockUser = mockk<FirebaseUser>(relaxed = true)
        var capturedListener: FirebaseAuth.AuthStateListener? = null
        every { auth.currentUser } returns null
        every { auth.addAuthStateListener(any()) } answers {
            capturedListener = firstArg()
            capturedListener?.onAuthStateChanged(auth)
        }

        repo.authState().test {
            assertNull(awaitItem())
            every { auth.currentUser } returns mockUser
            capturedListener?.onAuthStateChanged(auth)
            assertEquals(mockUser, awaitItem())
            every { auth.currentUser } returns null
            capturedListener?.onAuthStateChanged(auth)
            assertNull(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        verify(exactly = 1) { auth.removeAuthStateListener(any()) }
    }

    @Test
    fun signOut_whenSignedOut_doesNotThrowAndCallsAuthSignOut() = runTest {
        every { auth.currentUser } returns null
        repo.signOut()
        verify(exactly = 1) { auth.signOut() }
    }

    @Test
    fun signOut_whenClearCredentialStateThrows_stillCallsAuthSignOut() = runTest {
        coEvery { credentialManager.clearCredentialState(any()) } throws RuntimeException("No provider")
        repo.signOut()
        verify(exactly = 1) { auth.signOut() }
    }

    @Test
    fun signInWithGoogle_withNonActivityContext_returnsFailure() = runTest {
        val result = repo.signInWithGoogle(context)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun signInWithGoogle_whenApiException10_returnsFailure() = runTest {
        val activity: Activity = Robolectric.buildActivity(Activity::class.java).create().get()
        coEvery { credentialManager.getCredential(any<Context>(), any<GetCredentialRequest>()) } throws ApiException(Status(10, "DEVELOPER_ERROR"))

        val result = repo.signInWithGoogle(activity)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ApiException)
        assertEquals(10, (result.exceptionOrNull() as ApiException).statusCode)
    }

    @Test
    fun signInWithGoogle_whenCancelled_returnsCancellationFailure() = runTest {
        val activity: Activity = Robolectric.buildActivity(Activity::class.java).create().get()
        coEvery { credentialManager.getCredential(any<Context>(), any<GetCredentialRequest>()) } throws GetCredentialCancellationException("dismissed")

        val result = repo.signInWithGoogle(activity)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is GetCredentialCancellationException)
    }

    @Test
    fun signInWithGoogle_withInvalidCredentialType_returnsFailure() = runTest {
        val activity: Activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val wrongCred = CustomCredential("com.example.WRONG_TYPE", Bundle())
        val response = mockk<GetCredentialResponse>()
        every { response.credential } returns wrongCred
        coEvery { credentialManager.getCredential(any<Context>(), any<GetCredentialRequest>()) } returns response

        val result = repo.signInWithGoogle(activity)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun signInWithGoogle_success_returnsUserAndUpsertsProfile() = runTest {
        val activity: Activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val customCred = mockk<CustomCredential>(relaxed = true)
        every { customCred.type } returns TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        every { customCred.data } returns Bundle()
        val response = mockk<GetCredentialResponse>()
        val tokenCred = mockk<GoogleIdTokenCredential>()
        val authResult = mockk<AuthResult>()
        val mockUser = mockk<FirebaseUser>(relaxed = true)
        val usersCol = mockk<CollectionReference>(relaxed = true)
        val userDoc = mockk<DocumentReference>(relaxed = true)

        every { response.credential } returns customCred
        coEvery { credentialManager.getCredential(any<Context>(), any<GetCredentialRequest>()) } returns response

        mockkObject(GoogleIdTokenCredential.Companion)
        every { GoogleIdTokenCredential.createFrom(any()) } returns tokenCred
        every { tokenCred.idToken } returns "fake-id-token"

        mockkStatic(GoogleAuthProvider::class)
        every { GoogleAuthProvider.getCredential("fake-id-token", null) } returns mockk(relaxed = true)

        every { auth.signInWithCredential(any()) } returns immediateTask(authResult)
        every { authResult.user } returns mockUser
        every { mockUser.uid } returns "uid_123"
        every { mockUser.email } returns "tech@xsoft.vn"
        every { mockUser.displayName } returns "Engineer"

        every { firestore.collection("users") } returns usersCol
        every { usersCol.document("uid_123") } returns userDoc
        every { userDoc.set(any<Map<String, Any>>(), SetOptions.merge()) } returns immediateTask(null)

        val result = repo.signInWithGoogle(activity)
        assertTrue(result.isSuccess)
        val user = result.getOrThrow()
        assertNotNull(user.uid)
        assertNotNull(user.email)
        assertNotNull(user.displayName)
        verify(exactly = 1) { userDoc.set(any<Map<String, Any>>(), SetOptions.merge()) }
    }

    @Test
    fun deleteAccount_whenSignedIn_deletesProfileDocAndAuthUser() = runTest {
        val mockUser = mockk<FirebaseUser>(relaxed = true)
        val usersCol = mockk<CollectionReference>(relaxed = true)
        val userDoc = mockk<DocumentReference>(relaxed = true)

        every { auth.currentUser } returns mockUser
        every { mockUser.uid } returns "uid_del_1"
        every { firestore.collection("users") } returns usersCol
        every { usersCol.document("uid_del_1") } returns userDoc
        every { userDoc.delete() } returns immediateTask(null)
        every { mockUser.delete() } returns immediateTask(null)

        val result = repo.deleteAccount()
        assertTrue(result.isSuccess)
        verify(exactly = 1) { userDoc.delete() }
        verify(exactly = 1) { mockUser.delete() }
    }

    @Test
    fun deleteAccount_whenFirestoreDeleteFails_returnsFailureAndDoesNotDeleteAuthUser() = runTest {
        val mockUser = mockk<FirebaseUser>(relaxed = true)
        val usersCol = mockk<CollectionReference>(relaxed = true)
        val userDoc = mockk<DocumentReference>(relaxed = true)

        every { auth.currentUser } returns mockUser
        every { mockUser.uid } returns "uid_del_err"
        every { firestore.collection("users") } returns usersCol
        every { usersCol.document("uid_del_err") } returns userDoc
        every { userDoc.delete() } returns failingTask(IllegalStateException("PERMISSION_DENIED"))

        val result = repo.deleteAccount()
        assertTrue(result.isFailure)
        verify(exactly = 0) { mockUser.delete() }
    }

    @Test
    fun deleteAccount_whenAuthDeleteFails_returnsFailure() = runTest {
        val mockUser = mockk<FirebaseUser>(relaxed = true)
        val usersCol = mockk<CollectionReference>(relaxed = true)
        val userDoc = mockk<DocumentReference>(relaxed = true)

        every { auth.currentUser } returns mockUser
        every { mockUser.uid } returns "uid_del_auth_err"
        every { firestore.collection("users") } returns usersCol
        every { usersCol.document("uid_del_auth_err") } returns userDoc
        every { userDoc.delete() } returns immediateTask(null)
        every { mockUser.delete() } returns failingTask(IllegalStateException("Recent login required"))

        val result = repo.deleteAccount()
        assertTrue(result.isFailure)
        verify(exactly = 1) { userDoc.delete() }
        verify(exactly = 1) { mockUser.delete() }
    }

    @Test
    fun deleteAccount_whenNoUser_returnsFailure() = runTest {
        every { auth.currentUser } returns null
        val result = repo.deleteAccount()
        assertTrue(result.isFailure)
    }

    @Test
    fun authViewModel_deleteAccount_updatesStateAndInvokesCallback() = runTest {
        val fakeRepo = mockk<AuthRepository>(relaxed = true)
        val mockUser = mockk<FirebaseUser>(relaxed = true)
        every { fakeRepo.currentUser() } returns mockUser
        every { fakeRepo.authState() } returns flowOf(mockUser)
        coEvery { fakeRepo.deleteAccount() } returns Result.success(Unit)

        val vm = AuthViewModel(fakeRepo)
        advanceUntilIdle()

        var callbackResult: Boolean? = null
        vm.deleteAccount { callbackResult = it }
        advanceUntilIdle()

        assertEquals(true, callbackResult)
        assertEquals(AuthUiState.Idle, vm.uiState.value)
        coVerify(exactly = 1) { fakeRepo.deleteAccount() }
    }

    @Test
    fun authViewModel_deleteAccountFailure_setsErrorState() = runTest {
        val fakeRepo = mockk<AuthRepository>(relaxed = true)
        every { fakeRepo.currentUser() } returns null
        every { fakeRepo.authState() } returns emptyFlow()
        coEvery { fakeRepo.deleteAccount() } returns Result.failure(IllegalStateException("Recent login required"))

        val vm = AuthViewModel(fakeRepo)
        var callbackResult: Boolean? = null
        vm.deleteAccount { callbackResult = it }
        advanceUntilIdle()

        assertEquals(false, callbackResult)
        assertTrue(vm.uiState.value is AuthUiState.Error)
    }
}
