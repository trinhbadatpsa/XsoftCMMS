package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ConnectivityMonitorTest {

    private fun mockedContext(
        hasNetwork: Boolean,
        hasInternet: Boolean = true,
        hasValidated: Boolean = true,
        wifi: Boolean = false,
        cellular: Boolean = false,
        ethernet: Boolean = false,
    ): Pair<Context, ConnectivityManager> {
        val context = mockk<Context>(relaxed = true)
        val cm = mockk<ConnectivityManager>(relaxed = true)
        val network = mockk<Network>()
        val caps = mockk<NetworkCapabilities>()

        every { context.getSystemService(Context.CONNECTIVITY_SERVICE) } returns cm
        every { caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) } returns hasInternet
        every { caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) } returns hasValidated
        every { caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) } returns wifi
        every { caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) } returns cellular
        every { caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) } returns ethernet

        if (hasNetwork) {
            every { cm.activeNetwork } returns network
            every { cm.getNetworkCapabilities(network) } returns caps
        } else {
            every { cm.activeNetwork } returns null
            every { cm.getNetworkCapabilities(null) } returns null
        }
        return context to cm
    }

    @Test
    fun initialState_whenNoNetwork_isOffline() {
        val (context, _) = mockedContext(hasNetwork = false)
        val monitor = ConnectivityMonitor(context)
        assertFalse(monitor.isOnline.value)
        assertFalse(monitor.isCurrentlyOnline())
    }

    @Test
    fun refreshOnlineState_transitionsFromOfflineToOnline() {
        val (context, cm) = mockedContext(hasNetwork = false)
        val monitor = ConnectivityMonitor(context)

        assertFalse(monitor.refreshOnlineState())
        assertFalse(monitor.isOnline.value)

        val network = mockk<Network>()
        val caps = mockk<NetworkCapabilities>()
        every { caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) } returns true
        every { caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) } returns true
        every { cm.activeNetwork } returns network
        every { cm.getNetworkCapabilities(network) } returns caps

        assertTrue(monitor.refreshOnlineState())
        assertTrue(monitor.isOnline.value)
    }

    @Test
    fun observeOnlineStatus_registersAndUnregistersCallbackAndEmitsTransitions() = runTest {
        val (context, cm) = mockedContext(hasNetwork = false)
        val callbackSlot = slot<ConnectivityManager.NetworkCallback>()
        every { cm.registerNetworkCallback(any(), capture(callbackSlot)) } returns Unit
        every { cm.unregisterNetworkCallback(any<ConnectivityManager.NetworkCallback>()) } returns Unit

        val monitor = ConnectivityMonitor(context)
        val network = mockk<Network>()

        monitor.observeOnlineStatus().test {
            assertFalse(awaitItem())
            callbackSlot.captured.onAvailable(network)
            assertTrue(awaitItem())
            callbackSlot.captured.onUnavailable()
            assertFalse(awaitItem())
            val validatedCaps = mockk<NetworkCapabilities>()
            every { validatedCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) } returns true
            every { validatedCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) } returns true
            callbackSlot.captured.onCapabilitiesChanged(network, validatedCaps)
            assertTrue(awaitItem())
            callbackSlot.captured.onLost(network)
            assertFalse(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        verify(exactly = 1) { cm.registerNetworkCallback(any(), any<ConnectivityManager.NetworkCallback>()) }
        verify(exactly = 1) { cm.unregisterNetworkCallback(any<ConnectivityManager.NetworkCallback>()) }
    }

    @Test
    fun observeOnlineStatus_whenServiceNull_emitsFalseAndCompletes() = runTest {
        val context = mockk<Context>(relaxed = true)
        every { context.getSystemService(Context.CONNECTIVITY_SERVICE) } returns null
        val monitor = ConnectivityMonitor(context)

        monitor.observeOnlineStatus().test {
            assertFalse(awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun awaitOnline_returnsImmediatelyWhenValidatedNetworkAvailable() = runTest {
        val (context, _) = mockedContext(hasNetwork = true, hasInternet = true, hasValidated = true)
        val monitor = ConnectivityMonitor(context)

        withTimeout(2_000L) {
            monitor.awaitOnline()
        }
        assertTrue(monitor.isOnline.value)
    }

    @Test
    fun awaitOnline_suspendsUntilCallbackSignalsAvailable() = runTest {
        val (context, cm) = mockedContext(hasNetwork = false)
        val callbackSlot = slot<ConnectivityManager.NetworkCallback>()
        every { cm.registerNetworkCallback(any(), capture(callbackSlot)) } returns Unit
        every { cm.unregisterNetworkCallback(any<ConnectivityManager.NetworkCallback>()) } returns Unit

        val monitor = ConnectivityMonitor(context)
        val job = launch {
            monitor.awaitOnline()
        }
        testScheduler.runCurrent()
        assertFalse(job.isCompleted)
        callbackSlot.captured.onAvailable(mockk())
        testScheduler.advanceUntilIdle()
        assertTrue(job.isCompleted)
        assertTrue(monitor.isOnline.value)
    }

    @Test(expected = TimeoutCancellationException::class)
    fun awaitOnline_timesOutWhenNeverConnected() = runTest {
        val (context, cm) = mockedContext(hasNetwork = false)
        every { cm.registerNetworkCallback(any(), any<ConnectivityManager.NetworkCallback>()) } returns Unit
        val monitor = ConnectivityMonitor(context)
        withTimeout(250L) {
            monitor.awaitOnline()
        }
    }

    @Test
    fun getConnectionTransportLabel_coversAllTransports() {
        val (wifiCtx, _) = mockedContext(hasNetwork = true, wifi = true)
        assertEquals("Wi-Fi", ConnectivityMonitor(wifiCtx).getConnectionTransportLabel())

        val (cellCtx, _) = mockedContext(hasNetwork = true, cellular = true)
        assertEquals("4G/5G Di động", ConnectivityMonitor(cellCtx).getConnectionTransportLabel())

        val (ethCtx, _) = mockedContext(hasNetwork = true, ethernet = true)
        assertEquals("Mạng dây", ConnectivityMonitor(ethCtx).getConnectionTransportLabel())

        val (otherCtx, _) = mockedContext(hasNetwork = true)
        assertEquals("Trực tuyến", ConnectivityMonitor(otherCtx).getConnectionTransportLabel())

        val (offlineCtx, _) = mockedContext(hasNetwork = false)
        assertEquals("Ngoại tuyến", ConnectivityMonitor(offlineCtx).getConnectionTransportLabel())

        val nullCtx = mockk<Context>(relaxed = true)
        every { nullCtx.getSystemService(Context.CONNECTIVITY_SERVICE) } returns null
        assertEquals("Không xác định", ConnectivityMonitor(nullCtx).getConnectionTransportLabel())
    }

    @Test
    fun securityException_fallsBackToOfflineGracefully() {
        val context = mockk<Context>(relaxed = true)
        val cm = mockk<ConnectivityManager>(relaxed = true)
        every { context.getSystemService(Context.CONNECTIVITY_SERVICE) } returns cm
        every { cm.activeNetwork } throws SecurityException("Missing ACCESS_NETWORK_STATE")

        val monitor = ConnectivityMonitor(context)
        assertFalse(monitor.isOnline.value)
        assertFalse(monitor.refreshOnlineState())
    }
}
