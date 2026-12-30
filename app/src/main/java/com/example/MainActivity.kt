package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import com.example.data.firebase.configureAppCheck
import com.example.data.local.LocalAppSettings
import com.example.data.local.NawashefCrashReporter
import com.example.data.local.NotificationHelper
import com.example.data.local.UserPreferencesStore
import com.example.ui.NawashefApp
import com.example.ui.theme.NawashefTheme

class MainActivity : ComponentActivity() {
    private var pendingDeepLinkRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NawashefCrashReporter.install(applicationContext)
        // Must configure App Check synchronously before any Firebase.ai / Firestore calls.
        configureAppCheck(this, intent)
        extractDeepLinkRoute(intent)?.let { pendingDeepLinkRoute = it }
        enableEdgeToEdge()
        setContent {
            val prefsStore = remember(applicationContext) { UserPreferencesStore(applicationContext) }
            var settings by remember(prefsStore) { mutableStateOf(LocalAppSettings()) }
            var enableThemeAnimations by remember(prefsStore) { mutableStateOf(false) }
            LaunchedEffect(prefsStore) {
                var hydrated = false
                prefsStore.settingsFlow.collect { loaded ->
                    settings = loaded
                    if (!hydrated) {
                        hydrated = true
                        withFrameNanos { }
                        enableThemeAnimations = true
                    }
                }
            }
            NawashefTheme(
                themeMode = settings.themeMode,
                language = settings.language,
                userReducedMotion = settings.reducedMotion,
                animateThemeChanges = enableThemeAnimations
            ) {
                NawashefApp(
                    prefsStore = prefsStore,
                    settings = settings,
                    pendingDeepLinkRoute = pendingDeepLinkRoute,
                    onDeepLinkConsumed = { pendingDeepLinkRoute = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLinkRoute(intent)?.let { pendingDeepLinkRoute = it }
    }

    private fun extractDeepLinkRoute(intent: Intent?): String? {
        val action = intent?.action
        if (action == "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" ||
            action == "android.intent.action.VIEW_PERMISSION_USAGE"
        ) {
            return "performance"
        }
        return intent?.getStringExtra(NotificationHelper.EXTRA_NAVIGATE_ROUTE)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }
}
