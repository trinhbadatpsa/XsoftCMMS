package com.example.data.auth

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.example.ui.auth.AuthUiState
import com.example.ui.auth.AuthViewModel
import com.google.firebase.auth.FirebaseUser
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun fakeRepo(
        initialUser: FirebaseUser? = null,
        onSignIn: suspend () -> Result<FirebaseUser> = { Result.failure(IllegalStateException("unused")) },
        onSignOut: suspend () -> Unit = {},
        onDelete: suspend () -> Result<Unit> = { Result.success(Unit) },
        authFlow: MutableStateFlow<FirebaseUser?> = MutableStateFlow(initialUser),
    ): AuthRepository = object : AuthRepository {
        override suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> = onSignIn()
        override suspend fun signOut() {
            onSignOut()
            authFlow.value = null
        }
        override suspend fun deleteAccount(): Result<Unit> = onDelete()
        override fun currentUser(): FirebaseUser? = authFlow.value
        override fun authState(): Flow<FirebaseUser?> = authFlow
    }

    @Test
    fun `signIn emits Loading then Error when repository returns failure`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val deferred = CompletableDeferred<Result<FirebaseUser>>()
        val vm = AuthViewModel(fakeRepo(onSignIn = { deferred.await() }))

        vm.uiState.test {
            assertEquals(AuthUiState.Idle, awaitItem())
            vm.signIn(context)
            runCurrent()
            assertEquals(AuthUiState.Loading, awaitItem())
            deferred.complete(Result.failure(IllegalStateException("Network error")))
            advanceUntilIdle()
            val error = awaitItem()
            assertTrue(error is AuthUiState.Error)
            assertEquals("Network error", (error as AuthUiState.Error).message)
            vm.clearError()
            assertEquals(AuthUiState.Idle, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signIn emits Loading then Error when repository throws exception`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = AuthViewModel(fakeRepo(onSignIn = { throw RuntimeException("Crash") }))
        vm.signIn(context)
        advanceUntilIdle()
        val state = vm.uiState.value
        assertTrue(state is AuthUiState.Error)
        assertEquals("Crash", (state as AuthUiState.Error).message)
    }

    @Test
    fun `signIn emits Loading then Success on valid user`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mockUser = mockk<FirebaseUser>(relaxed = true)
        val deferred = CompletableDeferred<Result<FirebaseUser>>()
        val vm = AuthViewModel(fakeRepo(onSignIn = { deferred.await() }))

        vm.uiState.test {
            assertEquals(AuthUiState.Idle, awaitItem())
            vm.signIn(context)
            runCurrent()
            assertEquals(AuthUiState.Loading, awaitItem())
            deferred.complete(Result.success(mockUser))
            advanceUntilIdle()
            val success = awaitItem()
            assertTrue(success is AuthUiState.Success)
            assertEquals(mockUser, (success as AuthUiState.Success).user)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signIn ignores duplicate call while Loading`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var calls = 0
        val deferred = CompletableDeferred<Result<FirebaseUser>>()
        val vm = AuthViewModel(fakeRepo(onSignIn = {
            calls++
            deferred.await()
        }))
        vm.signIn(context)
        runCurrent()
        vm.signIn(context)
        runCurrent()
        assertEquals(1, calls)
        deferred.complete(Result.failure(IllegalStateException("done")))
        advanceUntilIdle()
    }

    @Test
    fun `user cancellation resets Loading back to Idle without showing error`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = AuthViewModel(fakeRepo(onSignIn = {
            Result.failure(GetCredentialCancellationException("User cancelled"))
        }))
        vm.signIn(context)
        advanceUntilIdle()
        assertEquals(AuthUiState.Idle, vm.uiState.value)
    }

    @Test
    fun `signOut invokes repository and emits Idle`() = runTest {
        var signedOut = false
        val vm = AuthViewModel(fakeRepo(onSignOut = { signedOut = true }))
        vm.signOut()
        advanceUntilIdle()
        assertTrue(signedOut)
        assertEquals(AuthUiState.Idle, vm.uiState.value)
    }

    @Test
    fun `deleteAccount success invokes callback true and emits Idle`() = runTest {
        val mockUser = mockk<FirebaseUser>(relaxed = true)
        val vm = AuthViewModel(fakeRepo(initialUser = mockUser, onDelete = { Result.success(Unit) }))
        advanceUntilIdle()
        var ok: Boolean? = null
        vm.deleteAccount { ok = it }
        advanceUntilIdle()
        assertEquals(true, ok)
        assertEquals(AuthUiState.Idle, vm.uiState.value)
    }

    @Test
    fun `deleteAccount failure invokes callback false and sets Error`() = runTest {
        val vm = AuthViewModel(fakeRepo(onDelete = { Result.failure(IllegalStateException("Failed")) }))
        var ok: Boolean? = null
        vm.deleteAccount { ok = it }
        advanceUntilIdle()
        assertEquals(false, ok)
        assertTrue(vm.uiState.value is AuthUiState.Error)
    }

    @Test
    fun `deleteAccount throwing exception invokes callback false and sets Error`() = runTest {
        val vm = AuthViewModel(fakeRepo(onDelete = { throw RuntimeException("Boom") }))
        var ok: Boolean? = null
        vm.deleteAccount { ok = it }
        advanceUntilIdle()
        assertEquals(false, ok)
        assertTrue(vm.uiState.value is AuthUiState.Error)
        assertEquals("Boom", (vm.uiState.value as AuthUiState.Error).message)
    }
}
