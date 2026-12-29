package com.example.data.privacy

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.privacyDataStore by preferencesDataStore(name = "xsoft_privacy_prefs")

/**
 * GDPR/CCPA consent storage backed by Jetpack DataStore Preferences.
 * Analytics collection stays disabled until the user explicitly opts in.
 */
class AnalyticsConsentStore(private val context: Context) {

    private val consentKey = booleanPreferencesKey("user_consent_analytics")
    private val promptSeenKey = booleanPreferencesKey("user_consent_analytics_decided")

    val analyticsConsent: Flow<Boolean> = context.privacyDataStore.data.map { prefs ->
        prefs[consentKey] ?: false
    }

    val hasDecided: Flow<Boolean> = context.privacyDataStore.data.map { prefs ->
        prefs[promptSeenKey] ?: false
    }

    suspend fun setConsent(enabled: Boolean) {
        context.privacyDataStore.edit { prefs ->
            prefs[consentKey] = enabled
            prefs[promptSeenKey] = true
        }
    }
}
