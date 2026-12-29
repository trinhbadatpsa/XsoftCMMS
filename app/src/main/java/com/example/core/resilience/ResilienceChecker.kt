package com.example.core.resilience

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import com.example.BuildConfig
import java.io.File
import java.security.MessageDigest

enum class ResilienceSignal {
    NONE,
    ROOTED,
    DEBUGGER,
    TAMPERED,
    MULTIPLE,
}

/**
 * Basic non-blocking root, debugger, and APK signature tamper checks (ADR-0007).
 * Uses pure Android SDK APIs with zero extra dependencies.
 * Expected signing SHA-256 is read exclusively from BuildConfig (populated via env).
 */
class ResilienceChecker(
    private val context: Context? = null,
    private val buildTagsProvider: () -> String? = { Build.TAGS },
    private val fileExistsProvider: (String) -> Boolean = { path -> runCatching { File(path).exists() }.getOrDefault(false) },
    private val mountsProvider: () -> String = { runCatching { File("/proc/mounts").readText() }.getOrDefault("") },
    private val debuggerCheck: () -> Boolean = { Debug.isDebuggerConnected() },
    private val expectedSha256Provider: () -> String = { BuildConfig.EXPECTED_CERT_SHA256 },
    private val runtimeSha256Provider: () -> String? = { readAppSignatureSha256(context) },
) {
    fun isRooted(): Boolean {
        val tags = buildTagsProvider().orEmpty()
        if ("test-keys" in tags) return true

        val rootPaths = listOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/xbin/su",
            "/system/bin/su",
            "/system/xbin/busybox",
            "/system/bin/busybox",
        )
        if (rootPaths.any(fileExistsProvider)) return true

        val mounts = mountsProvider()
        val systemRw = mounts.lineSequence().any { line ->
            val parts = line.trim().split(Regex("\\s+"))
            parts.size >= 4 && parts[1] == "/system" && parts[3].split(",").contains("rw")
        }
        return systemRw
    }

    fun isDebuggerAttached(): Boolean = runCatching { debuggerCheck() }.getOrDefault(false)

    fun isTampered(): Boolean {
        val expected = expectedSha256Provider().trim().replace(":", "").lowercase()
        if (expected.isEmpty()) return false
        val actual = runtimeSha256Provider()?.trim()?.replace(":", "")?.lowercase().orEmpty()
        if (actual.isEmpty()) return false
        return actual != expected
    }

    fun evaluate(): ResilienceSignal {
        val signals = buildList {
            if (isRooted()) add(ResilienceSignal.ROOTED)
            if (isDebuggerAttached()) add(ResilienceSignal.DEBUGGER)
            if (isTampered()) add(ResilienceSignal.TAMPERED)
        }
        return when (signals.size) {
            0 -> ResilienceSignal.NONE
            1 -> signals.first()
            else -> ResilienceSignal.MULTIPLE
        }
    }

    companion object {
        @Suppress("DEPRECATION")
        private fun readAppSignatureSha256(context: Context?): String? {
            if (context == null) return null
            return runCatching {
                val pm = context.packageManager
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                } else {
                    pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                }
                val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pkgInfo.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
                } else {
                    pkgInfo.signatures?.firstOrNull()?.toByteArray()
                } ?: return null
                MessageDigest.getInstance("SHA-256")
                    .digest(certBytes)
                    .joinToString("") { "%02x".format(it) }
            }.getOrNull()
        }
    }
}
