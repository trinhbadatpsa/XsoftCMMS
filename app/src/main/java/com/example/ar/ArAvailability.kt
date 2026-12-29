package com.example.ar

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.ar.core.ArCoreApk

private const val TAG = "ArAvailability"

object ArAvailability {

    fun checkAvailability(context: Context): ArCoreApk.Availability {
        return try {
            ArCoreApk.getInstance().checkAvailability(context)
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to query ARCore availability", e)
            ArCoreApk.Availability.UNKNOWN_ERROR
        }
    }

    fun isArCoreSupported(context: Context): Boolean {
        val availability = checkAvailability(context)
        return availability.isSupported
    }

    fun requiresInstall(context: Context): Boolean {
        val availability = checkAvailability(context)
        return availability == ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD ||
            availability == ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED
    }

    fun requestInstallIfNeeded(
        activity: Activity,
        userRequestedInstall: Boolean,
    ): ArCoreApk.InstallStatus {
        return try {
            ArCoreApk.getInstance().requestInstall(activity, userRequestedInstall)
        } catch (e: Throwable) {
            Log.w(TAG, "ARCore install request failed or unavailable", e)
            ArCoreApk.InstallStatus.INSTALLED
        }
    }
}
