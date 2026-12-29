package com.example.core

import android.content.Context
import android.content.Intent
import com.example.BuildConfig
import com.example.R
import com.example.data.firestore.awaitTask
import com.example.data.iot.FeatureFlags
import com.example.util.AppLog
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kotlinx.coroutines.CancellationException

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

class AppCheckException(message: String, cause: Throwable? = null) : Exception(message, cause)

suspend fun ensureAppCheckToken(forceRefresh: Boolean = false): String {
    return try {
        val result = FirebaseAppCheck.getInstance().getAppCheckToken(forceRefresh).awaitTask()
        val token = result.token
        if (token.isNullOrBlank()) {
            throw AppCheckException("Cần xác thực thiết bị (App Check token trống).")
        }
        token
    } catch (e: CancellationException) {
        throw e
    } catch (e: AppCheckException) {
        runCatching { FirebaseCrashlytics.getInstance().recordException(e) }
        throw e
    } catch (e: Exception) {
        AppLog.e(TAG, "Failed to acquire App Check token", e)
        val wrapped = AppCheckException("Cần xác thực thiết bị trước khi gọi AI.", e)
        runCatching { FirebaseCrashlytics.getInstance().recordException(wrapped) }
        throw wrapped
    }
}

/**
 * Resolves the appropriate App Check provider factory based on debug mode,
 * [providerName] (`"recaptcha"` | `"play_integrity"`), and configured resources.
 * Falls back safely to Recaptcha when Play Integrity cloud project number is absent.
 */
fun resolveAppCheckProviderFactory(
    context: Context,
    isDebug: Boolean = BuildConfig.DEBUG,
    providerName: String = FeatureFlags.APP_CHECK_PROVIDER,
): AppCheckProviderFactory? {
    if (isDebug) {
        AppLog.d(TAG, "Selecting DebugAppCheckProviderFactory.")
        return DebugAppCheckProviderFactory.getInstance()
    }

    if (providerName.equals("play_integrity", ignoreCase = true)) {
        val projectNumber = runCatching {
            context.getString(R.string.play_integrity_cloud_project_number).trim()
        }.getOrDefault("")
        if (projectNumber.isNotEmpty()) {
            AppLog.d(TAG, "Selecting PlayIntegrityAppCheckProviderFactory.")
            return PlayIntegrityAppCheckProviderFactory.getInstance()
        }
        AppLog.w(TAG, "play_integrity_cloud_project_number is blank; falling back to Recaptcha.")
    }

    val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
    if (resId != 0) {
        val siteKey = context.getString(resId)
        if (siteKey.isNotBlank()) {
            AppLog.d(TAG, "Selecting RecaptchaAppCheckProviderFactory.")
            return RecaptchaAppCheckProviderFactory.getInstance(siteKey)
        }
        AppLog.e(TAG, "recaptcha_site_key resource string is blank.")
    } else {
        AppLog.e(TAG, "recaptcha_site_key string resource not found in package.")
    }
    return null
}

fun configureAppCheck(
    context: Context,
    intent: Intent?,
    isDebug: Boolean = BuildConfig.DEBUG,
    providerName: String = FeatureFlags.APP_CHECK_PROVIDER,
) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (isDebug) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE,
                )
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                AppLog.d(TAG, "App Check debug secret configured successfully.")
            } else {
                AppLog.w(TAG, "No debug token found in Intent extra.")
            }
        }

        val factory = resolveAppCheckProviderFactory(
            context = context,
            isDebug = isDebug,
            providerName = providerName,
        )
        if (factory != null) {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(factory)
        }
    } catch (e: Exception) {
        AppLog.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
