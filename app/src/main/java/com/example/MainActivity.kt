package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.configureAppCheck
import com.example.data.privacy.AnalyticsConsentStore
import com.example.ui.MainShell
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.AnalyticsConsentScreen
import com.example.ui.theme.XsoftCmmsTheme
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        runCatching {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.setCustomKey("version_name", BuildConfig.VERSION_NAME)
            crashlytics.setCustomKey("is_debug", BuildConfig.IS_DEBUG)
        }
        val deepLink: Uri? = intent?.data?.takeIf { it.host == "xsoftcmms.example.com" }
        enableEdgeToEdge()
        setContent {
            XsoftCmmsTheme {
                AppEntry(deepLink = deepLink)
            }
        }
    }
}

private fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val auth = Firebase.auth
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    awaitClose { auth.removeAuthStateListener(listener) }
}

@Composable
private fun AppEntry(deepLink: Uri?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val consentStore = remember(context) { AnalyticsConsentStore(context.applicationContext) }
    val hasDecided by consentStore.hasDecided.collectAsStateWithLifecycle(initialValue = true)
    val analyticsConsented by consentStore.analyticsConsent.collectAsStateWithLifecycle(initialValue = false)

    LaunchedEffect(analyticsConsented) {
        runCatching {
            FirebaseAnalytics.getInstance(context).setAnalyticsCollectionEnabled(analyticsConsented)
        }
    }

    if (!hasDecided) {
        AnalyticsConsentScreen(
            onDecision = { enabled ->
                scope.launch {
                    consentStore.setConsent(enabled)
                    runCatching {
                        FirebaseAnalytics.getInstance(context).setAnalyticsCollectionEnabled(enabled)
                    }
                }
            },
        )
    } else {
        AppNavigation(deepLink = deepLink)
    }
}

@Composable
private fun AppNavigation(deepLink: Uri?) {
    val authFlow = remember { authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                // AuthStateListener updates currentUser reactively
            },
        )
    } else {
        key(user.uid) {
            MainShell(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                userDisplayName = user.displayName.orEmpty(),
                initialDeepLink = deepLink,
            )
        }
    }
}
