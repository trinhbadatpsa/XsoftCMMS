package com.example.core

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Resources
import com.example.R
import com.example.data.firestore.awaitTask
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.AppCheckToken
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppCheckHelperTest {

    @After
    fun tearDown() {
        unmockkStatic(FirebaseApp::class)
        unmockkStatic(FirebaseAppCheck::class)
        unmockkStatic(FirebaseCrashlytics::class)
        unmockkStatic("com.example.data.firestore.FirestoreErrorsKt")
    }

    private fun mockAppContext(
        siteKey: String = "site-key-123",
        projectNumber: String = "",
        siteKeyResId: Int = 101,
    ): Context {
        val resources = mockk<Resources>(relaxed = true) {
            every { getIdentifier("recaptcha_site_key", "string", "com.example") } returns siteKeyResId
        }
        return mockk(relaxed = true) {
            every { packageName } returns "com.example"
            every { this@mockk.resources } returns resources
            every { getString(101) } returns siteKey
            every { getString(R.string.play_integrity_cloud_project_number) } returns projectNumber
        }
    }

    @Test
    fun debugBuild_alwaysSelectsDebugFactoryRegardlessOfProvider() {
        val ctx = mockAppContext(projectNumber = "123456789")
        val f1 = resolveAppCheckProviderFactory(ctx, isDebug = true, providerName = "play_integrity")
        val f2 = resolveAppCheckProviderFactory(ctx, isDebug = true, providerName = "recaptcha")
        assertTrue(f1 is DebugAppCheckProviderFactory)
        assertTrue(f2 is DebugAppCheckProviderFactory)
    }

    @Test
    fun releaseRecaptcha_selectsRecaptchaFactory() {
        val ctx = mockAppContext(siteKey = "test-site-key")
        val factory = resolveAppCheckProviderFactory(ctx, isDebug = false, providerName = "recaptcha")
        assertTrue(factory is RecaptchaAppCheckProviderFactory)
    }

    @Test
    fun releasePlayIntegrityWithProjectNumber_selectsPlayIntegrityFactory() {
        val ctx = mockAppContext(projectNumber = "555298807292")
        val factory = resolveAppCheckProviderFactory(ctx, isDebug = false, providerName = "play_integrity")
        assertTrue(factory is PlayIntegrityAppCheckProviderFactory)
    }

    @Test
    fun releasePlayIntegrityMissingProjectNumber_fallsBackToRecaptcha() {
        val ctx = mockAppContext(siteKey = "fallback-key", projectNumber = "")
        val factory = resolveAppCheckProviderFactory(ctx, isDebug = false, providerName = "play_integrity")
        assertTrue(factory is RecaptchaAppCheckProviderFactory)
    }

    @Test
    fun releaseMissingOrBlankSiteKey_returnsNull() {
        val blankKeyCtx = mockAppContext(siteKey = "   ", projectNumber = "")
        assertNull(resolveAppCheckProviderFactory(blankKeyCtx, isDebug = false, providerName = "recaptcha"))

        val missingResCtx = mockAppContext(siteKeyResId = 0, projectNumber = "")
        assertNull(resolveAppCheckProviderFactory(missingResCtx, isDebug = false, providerName = "recaptcha"))
    }

    @Test
    fun resolveAppCheckProviderFactory_usesDefaultArguments() {
        val ctx = mockAppContext(siteKey = "default-key")
        val factory = resolveAppCheckProviderFactory(ctx)
        assertTrue(factory != null)
    }

    @Test
    fun ensureAppCheckToken_returnsValidToken() = runTest {
        mockkStatic(FirebaseAppCheck::class)
        mockkStatic("com.example.data.firestore.FirestoreErrorsKt")
        val task = mockk<Task<AppCheckToken>>(relaxed = true)
        val tokenObj = mockk<AppCheckToken> { every { token } returns "valid-token-abc" }
        val appCheck = mockk<FirebaseAppCheck> {
            every { getAppCheckToken(false) } returns task
        }
        every { FirebaseAppCheck.getInstance() } returns appCheck
        coEvery { task.awaitTask() } returns tokenObj

        assertEquals("valid-token-abc", ensureAppCheckToken(false))
    }

    @Test
    fun ensureAppCheckToken_blankTokenThrowsAppCheckExceptionAndRecordsCrashlytics() = runTest {
        mockkStatic(FirebaseAppCheck::class)
        mockkStatic(FirebaseCrashlytics::class)
        mockkStatic("com.example.data.firestore.FirestoreErrorsKt")
        val crashlytics = mockk<FirebaseCrashlytics>(relaxed = true)
        every { FirebaseCrashlytics.getInstance() } returns crashlytics

        val task = mockk<Task<AppCheckToken>>(relaxed = true)
        val blankToken = mockk<AppCheckToken> { every { token } returns "   " }
        val appCheck = mockk<FirebaseAppCheck> {
            every { getAppCheckToken(true) } returns task
        }
        every { FirebaseAppCheck.getInstance() } returns appCheck
        coEvery { task.awaitTask() } returns blankToken

        val err = runCatching { ensureAppCheckToken(true) }.exceptionOrNull()
        assertTrue(err is AppCheckException)
        verify { crashlytics.recordException(any<AppCheckException>()) }
    }

    @Test
    fun ensureAppCheckToken_sdkFailureWrapsAsAppCheckException() = runTest {
        mockkStatic(FirebaseAppCheck::class)
        mockkStatic(FirebaseCrashlytics::class)
        mockkStatic("com.example.data.firestore.FirestoreErrorsKt")
        val crashlytics = mockk<FirebaseCrashlytics>(relaxed = true)
        every { FirebaseCrashlytics.getInstance() } returns crashlytics

        val task = mockk<Task<AppCheckToken>>(relaxed = true)
        val appCheck = mockk<FirebaseAppCheck> {
            every { getAppCheckToken(false) } returns task
        }
        every { FirebaseAppCheck.getInstance() } returns appCheck
        coEvery { task.awaitTask() } throws IllegalStateException("Network error")

        val err = runCatching { ensureAppCheckToken() }.exceptionOrNull()
        assertTrue(err is AppCheckException)
        verify { crashlytics.recordException(any<AppCheckException>()) }
    }

    @Test
    fun ensureAppCheckToken_cancellationExceptionIsRethrown() = runTest {
        mockkStatic(FirebaseAppCheck::class)
        val appCheck = mockk<FirebaseAppCheck> {
            every { getAppCheckToken(false) } throws CancellationException("cancelled")
        }
        every { FirebaseAppCheck.getInstance() } returns appCheck

        val err = runCatching { ensureAppCheckToken(false) }.exceptionOrNull()
        assertTrue(err is CancellationException)
    }

    @Test
    fun configureAppCheck_initializesDebugTokenAndInstallsProvider() {
        mockkStatic(FirebaseApp::class)
        mockkStatic(FirebaseAppCheck::class)
        val editor = mockk<SharedPreferences.Editor>(relaxed = true) {
            every { putString(any(), any()) } returns this
            every { commit() } returns true
        }
        val prefs = mockk<SharedPreferences>(relaxed = true) { every { edit() } returns editor }
        val app = mockk<FirebaseApp>(relaxed = true) { every { persistenceKey } returns "pk-1" }
        val appCheck = mockk<FirebaseAppCheck>(relaxed = true)
        val ctx = mockAppContext(siteKey = "release-key")
        every { ctx.getSharedPreferences(any(), Context.MODE_PRIVATE) } returns prefs

        every { FirebaseApp.getApps(ctx) } returns emptyList()
        every { FirebaseApp.initializeApp(ctx) } returns app
        every { FirebaseApp.getInstance() } returns app
        every { FirebaseAppCheck.getInstance() } returns appCheck

        val intentWithToken = mockk<Intent>(relaxed = true) {
            every { getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN") } returns "debug-uuid-123"
        }
        configureAppCheck(ctx, intentWithToken, isDebug = true, providerName = "recaptcha")
        verify { FirebaseApp.initializeApp(ctx) }
        verify { editor.putString("com.google.firebase.appcheck.debug.DEBUG_SECRET", "debug-uuid-123") }
        verify { appCheck.installAppCheckProviderFactory(any<DebugAppCheckProviderFactory>()) }

        // Release path with existing FirebaseApp
        every { FirebaseApp.getApps(ctx) } returns listOf(app)
        configureAppCheck(ctx, null, isDebug = false, providerName = "recaptcha")
        verify { appCheck.installAppCheckProviderFactory(any<RecaptchaAppCheckProviderFactory>()) }

        // Debug without token extra logs warning cleanly
        configureAppCheck(ctx, null, isDebug = true, providerName = "recaptcha")

        // Exception inside initializeApp is swallowed cleanly
        every { FirebaseApp.getApps(ctx) } throws RuntimeException("init boom")
        configureAppCheck(ctx, null, isDebug = false, providerName = "recaptcha")
    }
}
