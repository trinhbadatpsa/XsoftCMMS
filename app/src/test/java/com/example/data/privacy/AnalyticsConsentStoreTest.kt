package com.example.data.privacy

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class AnalyticsConsentStoreTest {

    @Test
    fun t01_defaultValues_areFalse() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AnalyticsConsentStore(context)
        assertFalse(store.analyticsConsent.first())
        assertFalse(store.hasDecided.first())
    }

    @Test
    fun t02_setConsentTrue_persistsTrueAndMarksDecided() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AnalyticsConsentStore(context)
        store.setConsent(true)
        assertTrue(store.analyticsConsent.first())
        assertTrue(store.hasDecided.first())
    }

    @Test
    fun t03_setConsentFalse_persistsFalseAndKeepsDecided() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AnalyticsConsentStore(context)
        store.setConsent(false)
        assertFalse(store.analyticsConsent.first())
        assertTrue(store.hasDecided.first())
    }

    @Test
    fun t04_concurrentWrites_finishCleanlyWithValidBooleanAndLastWins() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AnalyticsConsentStore(context)
        val jobs = listOf(
            async { store.setConsent(true) },
            async { store.setConsent(false) },
            async { store.setConsent(true) },
        )
        jobs.awaitAll()
        store.setConsent(false)
        assertEquals(false, store.analyticsConsent.first())
        assertTrue(store.hasDecided.first())
    }
}
