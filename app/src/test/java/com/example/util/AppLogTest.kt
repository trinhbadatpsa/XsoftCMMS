package com.example.util

import android.util.Log
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.After
import org.junit.Before
import org.junit.Test

class AppLogTest {

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.v(any(), any()) } returns 0
        every { Log.d(any(), any()) } returns 0
        every { Log.i(any(), any()) } returns 0
        every { Log.w(any<String>(), any<String>()) } returns 0
        every { Log.w(any<String>(), any<String>(), any()) } returns 0
        every { Log.e(any<String>(), any<String>()) } returns 0
        every { Log.e(any<String>(), any<String>(), any()) } returns 0
    }

    @After
    fun tearDown() {
        AppLog.isDebugProvider = { com.example.BuildConfig.DEBUG }
        unmockkStatic(Log::class)
    }

    @Test
    fun whenNotDebug_allLevelsAreNoOp() {
        AppLog.isDebugProvider = { false }
        val err = RuntimeException("secret")
        AppLog.v("TAG", "v")
        AppLog.d("TAG", "d")
        AppLog.i("TAG", "i")
        AppLog.w("TAG", "w")
        AppLog.w("TAG", "w2", err)
        AppLog.e("TAG", "e")
        AppLog.e("TAG", "e2", err)

        verify(exactly = 0) { Log.v(any(), any()) }
        verify(exactly = 0) { Log.d(any(), any()) }
        verify(exactly = 0) { Log.i(any(), any()) }
        verify(exactly = 0) { Log.w(any<String>(), any<String>()) }
        verify(exactly = 0) { Log.w(any<String>(), any<String>(), any()) }
        verify(exactly = 0) { Log.e(any<String>(), any<String>()) }
        verify(exactly = 0) { Log.e(any<String>(), any<String>(), any()) }
    }

    @Test
    fun whenDebug_forwardsToAndroidLog() {
        AppLog.isDebugProvider = { true }
        val err = RuntimeException("boom")
        AppLog.v("TAG", "v")
        AppLog.d("TAG", "d")
        AppLog.i("TAG", "i")
        AppLog.w("TAG", "w")
        AppLog.w("TAG", "w2", err)
        AppLog.e("TAG", "e")
        AppLog.e("TAG", "e2", err)

        verify(exactly = 1) { Log.v("TAG", "v") }
        verify(exactly = 1) { Log.d("TAG", "d") }
        verify(exactly = 1) { Log.i("TAG", "i") }
        verify(exactly = 1) { Log.w("TAG", "w") }
        verify(exactly = 1) { Log.w("TAG", "w2", err) }
        verify(exactly = 1) { Log.e("TAG", "e") }
        verify(exactly = 1) { Log.e("TAG", "e2", err) }
    }
}
