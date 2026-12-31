package com.example.core

import android.content.Context
import com.example.R
import com.example.data.iot.FeatureFlags
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppModuleTest {

    private lateinit var mockAuth: FirebaseAuth
    private lateinit var mockFirestore: FirebaseFirestore
    private lateinit var mockContext: Context
    private lateinit var mockAppContext: Context

    @Before
    fun setUp() {
        mockAuth = mockk(relaxed = true)
        mockFirestore = mockk(relaxed = true)
        mockAppContext = mockk(relaxed = true) {
            every { getString(R.string.firestore_database_id) } returns "test-named-db"
            every { applicationContext } returns this
        }
        mockContext = mockk(relaxed = true) {
            every { applicationContext } returns mockAppContext
        }

        mockkStatic("com.google.firebase.auth.AuthKt")
        mockkStatic(FirebaseFirestore::class)
        mockkStatic(FirebaseApp::class)
        every { Firebase.auth } returns mockAuth
        every { FirebaseFirestore.getInstance("test-named-db") } returns mockFirestore
    }

    @After
    fun tearDown() {
        unmockkStatic("com.google.firebase.auth.AuthKt")
        unmockkStatic(FirebaseFirestore::class)
        unmockkStatic(FirebaseApp::class)
    }

    @Test
    fun firebaseProviders_returnSameUnderlyingSingletonsForNamedDatabase() {
        assertSame(mockAuth, AppModule.provideFirebaseAuth())
        assertSame(mockAuth, AppModule.provideFirebaseAuth())
        assertSame(mockFirestore, AppModule.provideFirestore(mockContext))
        assertSame(mockFirestore, AppModule.provideFirestore(mockContext))
        verify(atLeast = 2) { FirebaseFirestore.getInstance("test-named-db") }
    }

    @Test
    fun dependencyGraph_allProvidersReturnNonNullWithoutInitializingFirebaseApp() {
        val authRepo = AppModule.provideAuthRepository(mockContext)
        val cmmsRepo = AppModule.provideCmmsRepository(mockContext)
        val monitor = AppModule.provideConnectivityMonitor(mockContext)

        assertNotNull(authRepo)
        assertNotNull(cmmsRepo)
        assertNotNull(monitor)
        verify(exactly = 0) { FirebaseApp.initializeApp(any()) }
    }

    @Test
    fun featureFlags_matchSafeProductionDefaults() {
        assertFalse(FeatureFlags.IOT_ENABLED)
        assertFalse(FeatureFlags.RESILIENCE_ENFORCE)
        assertFalse(FeatureFlags.SYNC_QUEUE_ENCRYPTED)
        assertEquals("recaptcha", FeatureFlags.APP_CHECK_PROVIDER)
    }
}
