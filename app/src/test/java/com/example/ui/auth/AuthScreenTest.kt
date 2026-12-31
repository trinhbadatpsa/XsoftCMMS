package com.example.ui.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.theme.XsoftCmmsTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class AuthScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var mockAuth: FirebaseAuth

    @Before
    fun setUp() {
        mockAuth = mockk(relaxed = true)
        every { mockAuth.currentUser } returns null
        mockkStatic("com.google.firebase.auth.AuthKt")
        every { Firebase.auth } returns mockAuth
    }

    @After
    fun tearDown() {
        unmockkStatic("com.google.firebase.auth.AuthKt")
    }

    @Test
    fun idleState_displaysFeaturesAndTriggersSignInOnButtonClick() {
        composeRule.mainClock.autoAdvance = false
        val state = MutableStateFlow<AuthUiState>(AuthUiState.Success(null))
        val vm = mockk<AuthViewModel>(relaxed = true)
        every { vm.uiState } returns state

        composeRule.setContent {
            XsoftCmmsTheme {
                AuthScreen(onAuthSuccess = {}, vm = vm)
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithText("Xsoft CMMS").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().performClick()

        verify { vm.clearError() }
        verify { vm.signIn(any()) }
    }

    @Test
    fun loadingState_disablesSignInButtonAndErrorShowsMessage() {
        composeRule.mainClock.autoAdvance = false
        val state = MutableStateFlow<AuthUiState>(AuthUiState.Loading)
        val vm = mockk<AuthViewModel>(relaxed = true)
        every { vm.uiState } returns state

        composeRule.setContent {
            XsoftCmmsTheme {
                AuthScreen(onAuthSuccess = {}, vm = vm)
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsNotEnabled()

        state.value = AuthUiState.Error("Đăng nhập thất bại")
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("Đăng nhập thất bại").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun signedInSuccessState_invokesOnAuthSuccess() {
        composeRule.mainClock.autoAdvance = false
        var success = false
        val mockUser = mockk<FirebaseUser>(relaxed = true)
        val state = MutableStateFlow<AuthUiState>(AuthUiState.Success(mockUser))
        val vm = mockk<AuthViewModel>(relaxed = true)
        every { vm.uiState } returns state

        composeRule.setContent {
            XsoftCmmsTheme {
                AuthScreen(onAuthSuccess = { success = true }, vm = vm)
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(100)
        assertTrue(success)
    }
}
