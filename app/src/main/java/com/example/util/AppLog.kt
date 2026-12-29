package com.example.util

import android.util.Log
import com.example.BuildConfig

/**
 * Debug-gated logger (MASVS-CODE): suppresses all verbose/diagnostic log output
 * when running in non-debug builds unless explicitly overridden in unit tests.
 */
object AppLog {
    @Volatile
    var isDebugProvider: () -> Boolean = { BuildConfig.DEBUG }

    fun v(tag: String, msg: String) {
        if (isDebugProvider()) Log.v(tag, msg)
    }

    fun d(tag: String, msg: String) {
        if (isDebugProvider()) Log.d(tag, msg)
    }

    fun i(tag: String, msg: String) {
        if (isDebugProvider()) Log.i(tag, msg)
    }

    fun w(tag: String, msg: String, throwable: Throwable? = null) {
        if (!isDebugProvider()) return
        if (throwable != null) Log.w(tag, msg, throwable) else Log.w(tag, msg)
    }

    fun e(tag: String, msg: String, throwable: Throwable? = null) {
        if (!isDebugProvider()) return
        if (throwable != null) Log.e(tag, msg, throwable) else Log.e(tag, msg)
    }
}
