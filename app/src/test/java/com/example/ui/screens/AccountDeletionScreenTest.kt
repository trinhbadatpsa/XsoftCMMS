package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.auth.AuthRepository
import com.example.ui.auth.AuthViewModel
import com.example.ui.theme.XsoftCmmsTheme
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountDeletionScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun confirmDelete_onSuccess_callsDeleteAccountAndOnDone() {
        val repo = mockk<AuthRepository>(relaxed = true)
        every { repo.currentUser() } returns null
        every { repo.authState() } returns emptyFlow()
        coEvery { repo.deleteAccount() } returns Result.success(Unit)
        val vm = AuthViewModel(repo)
        var doneCalled = 0

        composeRule.setContent {
            XsoftCmmsTheme {
                AccountDeletionScreen(vm = vm, isVi = false, onCancel = {}, onDone = { doneCalled++ })
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("account_delete_confirm_button").performClick()
        composeRule.waitForIdle()

        coVerify(exactly = 1) { repo.deleteAccount() }
        assertEquals(1, doneCalled)
    }

    @Test
    fun confirmDelete_onFailure_displaysErrorMessageAndDoesNotCallOnDone() {
        val repo = mockk<AuthRepository>(relaxed = true)
        every { repo.currentUser() } returns null
        every { repo.authState() } returns emptyFlow()
        coEvery { repo.deleteAccount() } returns Result.failure(IllegalStateException("Recent login required"))
        val vm = AuthViewModel(repo)
        var doneCalled = false

        composeRule.setContent {
            XsoftCmmsTheme {
                AccountDeletionScreen(vm = vm, isVi = false, onCancel = {}, onDone = { doneCalled = true })
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("account_delete_confirm_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("account_delete_error_text").assertIsDisplayed()
        assertEquals(false, doneCalled)
    }

    @Test
    fun cancelButton_invokesOnCancel() {
        val repo = mockk<AuthRepository>(relaxed = true)
        every { repo.currentUser() } returns null
        every { repo.authState() } returns emptyFlow()
        val vm = AuthViewModel(repo)
        var cancelled = false

        composeRule.setContent {
            XsoftCmmsTheme {
                AccountDeletionScreen(vm = vm, isVi = true, onCancel = { cancelled = true }, onDone = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("account_delete_cancel_button").performClick()
        composeRule.waitForIdle()
        assertTrue(cancelled)
    }
}
