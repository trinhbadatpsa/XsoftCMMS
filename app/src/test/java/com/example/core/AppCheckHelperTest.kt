package com.example.core

import android.content.Context
import android.content.res.Resources
import com.example.R
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppCheckHelperTest {

    private fun mockAppContext(siteKey: String = "site-key-123", projectNumber: String = ""): Context {
        val resources = mockk<Resources>(relaxed = true) {
            every { getIdentifier("recaptcha_site_key", "string", "com.example") } returns 101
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
}
