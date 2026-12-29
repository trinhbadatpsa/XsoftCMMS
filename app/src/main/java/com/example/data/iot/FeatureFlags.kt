package com.example.data.iot

object FeatureFlags {
    const val IOT_ENABLED: Boolean = false
    const val RESILIENCE_ENFORCE: Boolean = false
    const val APP_CHECK_PROVIDER: String = "recaptcha" // "recaptcha" | "play_integrity"
    const val SYNC_QUEUE_ENCRYPTED: Boolean = false
}
