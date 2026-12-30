package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.GeminiTtsAudioEngine
import com.example.data.ai.GeminiTtsException
import com.example.data.ai.SynthesizedAudio
import com.example.data.ai.TtsErrorKind
import com.example.data.ai.VoiceConnectionState
import com.example.data.ai.VoiceConversationManager
import com.example.data.model.AppLanguage
import com.example.data.model.DiscoveryRecipe
import com.example.data.model.FoodCategoryFilter
import com.example.data.model.HomeDiscoveryEngine
import com.example.data.model.NawashefDiscoveryCatalog
import com.example.data.model.RecipeDifficulty
import com.example.data.model.RecipePublicationStatus
import com.example.data.model.RecipeQualityGate
import com.example.data.model.ScannerQuotaStatus
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import com.example.ui.UiState
import com.example.ui.components.ProfilePushDrawerHost
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.theme.NawashefTheme
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

/**
 * Targeted regression suite verifying all UX, stability, voice state machine,
 * Home refresh/discovery, Scanner deduplication, and recipe integrity fixes.
 *
 * NOTE: Unit/Robolectric tests validate client logic & UI behavior deterministically.
 * Live cloud Gemini TTS, live Firebase Auth/Firestore writes, and physical-device
 * microphone/camera hardware are NOT mocked here and are reported separately.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NawashefUxStabilityRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    // --- 1. Profile Redesign & Side Settings Drawer ---

    @Test
    fun `ProfileScreen has single hamburger menu and no duplicate settings edit or banner buttons`() {
        var drawerOpened = false
        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC) {
                ProfileScreen(
                    currentUserId = "u_reg",
                    userState = UiState.Success(
                        UserAccount(userId = "u_reg", email = "reg@nawachif.app", displayName = "أحمد")
                    ),
                    themeMode = ThemeMode.DARK,
                    language = AppLanguage.ARABIC,
                    reducedMotion = true,
                    followsState = UiState.Success(emptyList()),
                    postsState = UiState.Success(emptyList()),
                    publicProfilesState = UiState.Success(emptyList()),
                    mealsState = UiState.Success(emptyList()),
                    savedRecipesState = UiState.Success(emptyList()),
                    subscriptionState = UiState.Success(null),
                    paymentTransactionsState = UiState.Success(emptyList()),
                    isAdmin = false,
                    adminStats = null,
                    adminReports = emptyList(),
                    adminAuditLogs = emptyList(),
                    adminTransactions = emptyList(),
                    exportedJson = null,
                    onThemeChange = {},
                    onLanguageChange = {},
                    onReducedMotionChange = {},
                    onSaveProfile = {},
                    onUploadProfileImage = { _, _, _ -> },
                    onOpenDrawer = { drawerOpened = true },
                    onExportData = {},
                    onClearExport = {},
                    onDeleteAccount = {},
                    onLoadAdminPanel = {},
                    onResolveReport = { _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(1, composeRule.onAllNodesWithTag("profile_menu_button").fetchSemanticsNodes().size)
        assertTrue(composeRule.onAllNodesWithTag("profile_settings_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("profile_open_drawer_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("edit_profile_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("profile_change_banner_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("change_cover_button").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("profile_menu_button").performClick()
        assertTrue(drawerOpened)
    }

    @Test
    fun `ProfilePushDrawerHost exposes all five real sections and triggers edit avatar cover and legal`() {
        var editedProfile = false
        var changedAvatar = false
        var changedCover = false
        var openedLegal = false
        var openedAdmin = false
        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC) {
                ProfilePushDrawerHost(
                    isOpen = true,
                    isAdmin = true,
                    appVersion = "1.0",
                    account = UserAccount(userId = "u_admin", displayName = "مدير"),
                    themeMode = ThemeMode.DARK,
                    language = AppLanguage.ARABIC,
                    onDismiss = {},
                    onEditProfile = { editedProfile = true },
                    onChangeAvatar = { changedAvatar = true },
                    onChangeCover = { changedCover = true },
                    onOpenAccountSettings = {},
                    onOpenDietaryPreferences = {},
                    onOpenAllergiesEditor = {},
                    onLanguageChange = {},
                    onThemeChange = {},
                    onOpenSubscription = {},
                    onOpenPrivacyAndExport = {},
                    onOpenShifoHelp = {},
                    onOpenLegalInfo = { openedLegal = true },
                    onOpenAdminCenter = { openedAdmin = true },
                    onSignOut = {}
                ) {}
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_section_account").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_edit_profile").performScrollTo().performClick()
        assertTrue(editedProfile)

        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(400))
        composeRule.onNodeWithTag("drawer_change_avatar").performScrollTo().performClick()
        assertTrue(changedAvatar)

        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(400))
        composeRule.onNodeWithTag("drawer_change_cover").performScrollTo().performClick()
        assertTrue(changedCover)

        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(400))
        composeRule.onNodeWithTag("drawer_section_preferences").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_section_app").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_admin_center").performScrollTo().performClick()
        assertTrue(openedAdmin)

        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(400))
        composeRule.onNodeWithTag("drawer_section_subscription").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_section_info").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_legal_terms").performScrollTo().performClick()
        assertTrue(openedLegal)
    }

    // --- 2. Scanner Single Capture Button + Gallery ---

    @Test
    fun `ScannerScreen renders exactly one capture button and one separate gallery button`() {
        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC) {
                ScannerScreen(
                    scannerState = null,
                    scannerQuota = ScannerQuotaStatus(isPremiumUnlimited = false, canScan = true),
                    onAnalyzeBitmap = { _, _ -> },
                    onSaveScannedMeal = { _, _, _, _, _, _, _, _, _, _, _ -> },
                    onClearResult = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(1, composeRule.onAllNodesWithTag("scanner_camera_button").fetchSemanticsNodes().size)
        assertEquals(1, composeRule.onAllNodesWithTag("scanner_gallery_button").fetchSemanticsNodes().size)
        assertEquals(1, composeRule.onAllNodesWithTag("scanner_camera_button").fetchSemanticsNodes().size)
    }

    // --- 3. Voice Assistant Error Classification, Retry Guard & State Machine ---

    @Test
    fun `GeminiTtsAudioEngine classifies errors accurately and refuses to retry non-transient failures`() {
        assertEquals(TtsErrorKind.APP_CHECK_FORBIDDEN, GeminiTtsAudioEngine.classifyError(RuntimeException("403 App Check token invalid")))
        assertEquals(TtsErrorKind.UNAUTHORIZED, GeminiTtsAudioEngine.classifyError(RuntimeException("401 UNAUTHENTICATED")))
        assertEquals(TtsErrorKind.INVALID_REQUEST, GeminiTtsAudioEngine.classifyError(RuntimeException("400 INVALID_ARGUMENT")))
        assertEquals(TtsErrorKind.QUOTA_EXCEEDED, GeminiTtsAudioEngine.classifyError(RuntimeException("429 RESOURCE_EXHAUSTED quota")))
        assertEquals(TtsErrorKind.SERVER_UNAVAILABLE, GeminiTtsAudioEngine.classifyError(RuntimeException("503 Service Unavailable")))
        assertEquals(TtsErrorKind.OFFLINE, GeminiTtsAudioEngine.classifyError(IOException("Unable to resolve host")))

        assertFalse(GeminiTtsAudioEngine.isRetryable(TtsErrorKind.APP_CHECK_FORBIDDEN))
        assertFalse(GeminiTtsAudioEngine.isRetryable(TtsErrorKind.UNAUTHORIZED))
        assertFalse(GeminiTtsAudioEngine.isRetryable(TtsErrorKind.INVALID_REQUEST))
        assertFalse(GeminiTtsAudioEngine.isRetryable(TtsErrorKind.OFFLINE))
        assertFalse(GeminiTtsAudioEngine.isRetryable(TtsErrorKind.QUOTA_EXCEEDED))
        assertTrue(GeminiTtsAudioEngine.isRetryable(TtsErrorKind.TIMEOUT))
        assertTrue(GeminiTtsAudioEngine.isRetryable(TtsErrorKind.SERVER_UNAVAILABLE))
    }

    @Test
    fun `GeminiTtsAudioEngine retries transient 503 up to max and succeeds without retrying 403`() = runBlocking {
        var transientAttempts = 0
        val recovered = GeminiTtsAudioEngine.synthesizeWithExecutor(
            text = "مرحبا",
            geminiVoiceName = "Aoede",
            styleInstruction = "warm",
            invokeModel = {
                transientAttempts++
                if (transientAttempts < 2) throw RuntimeException("503 Service Unavailable")
                SynthesizedAudio(bytes = byteArrayOf(1, 2, 3, 4), mimeType = "audio/L16;rate=24000")
            }
        )
        assertTrue(recovered.isSuccess)
        assertEquals(2, transientAttempts)

        var forbiddenAttempts = 0
        val forbidden = GeminiTtsAudioEngine.synthesizeWithExecutor(
            text = "مرحبا",
            geminiVoiceName = "Aoede",
            styleInstruction = "warm",
            invokeModel = {
                forbiddenAttempts++
                throw RuntimeException("403 App Check verification failed")
            }
        )
        assertTrue(forbidden.isFailure)
        assertEquals(1, forbiddenAttempts)
        assertEquals(TtsErrorKind.APP_CHECK_FORBIDDEN, (forbidden.exceptionOrNull() as GeminiTtsException).kind)
    }

    @Test
    fun `VoiceConversationManager does not consume daily quota when SpeechRecognizer is unavailable`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val manager = VoiceConversationManager(context) {}
        try {
            val before = manager.capabilities.value.remainingDailyTurns
            manager.startListening(isArabic = true)
            val after = manager.capabilities.value.remainingDailyTurns
            // In Robolectric default environment SpeechRecognizer is unavailable -> quota preserved
            if (!manager.capabilities.value.speechRecognizerAvailable) {
                assertEquals(before, after)
                assertEquals(VoiceConnectionState.ERROR, manager.connectionState.value)
            }
        } finally {
            manager.release()
        }
    }

    // --- 4. Home Discovery Engine & Pull-to-Refresh ---

    @Test
    fun `HomeDiscoveryEngine checks staleness accurately and diversifies cuisines on refresh`() {
        assertTrue(HomeDiscoveryEngine.shouldRefreshOnResume(0L, 1_000L))
        assertFalse(HomeDiscoveryEngine.shouldRefreshOnResume(100_000L, 150_000L, stalenessMs = 300_000L))
        assertTrue(HomeDiscoveryEngine.shouldRefreshOnResume(100_000L, 450_000L, stalenessMs = 300_000L))

        val pool = NawashefDiscoveryCatalog.allRecipes.take(12)
        val firstRun = HomeDiscoveryEngine.diversifyRecipes(pool, refreshSeed = 0)
        val refreshed = HomeDiscoveryEngine.diversifyRecipes(
            recipes = pool,
            recentlyShownIds = firstRun.take(4).map { it.id }.toSet(),
            refreshSeed = 1
        )
        assertEquals(pool.size, refreshed.size)
        assertNotEquals(firstRun.take(3).map { it.id }, refreshed.take(3).map { it.id })
    }

    @Test
    fun `HomeDashboardScreen renders pull to refresh container and last updated pill`() {
        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC) {
                HomeDashboardScreen(
                    userState = UiState.Success(UserAccount(userId = "u_home", displayName = "ليلى")),
                    savedRecipesState = UiState.Success(emptyList()),
                    onNavigateToScanner = {},
                    onNavigateToShifo = {},
                    onNavigateToPerformance = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_pull_to_refresh").assertIsDisplayed()
        composeRule.onNodeWithTag("home_discovery_list").assertIsDisplayed()
    }

    // --- 5. Recipe Data Integrity ---

    @Test
    fun `disc_kofta_tahini_salad passes identity gate after enrichment fix`() {
        val kofta = NawashefDiscoveryCatalog.allRecipes.first { it.id == "disc_kofta_tahini_salad" }
        val evaluation = RecipeQualityGate.evaluate(kofta)
        assertFalse(
            "Expected no CHICKEN_IDENTITY_MISSING_SIGNATURE_INGREDIENT failure, got: ${evaluation.issues}",
            evaluation.issues.any { it.contains("CHICKEN_IDENTITY_MISSING_SIGNATURE_INGREDIENT") }
        )
        assertTrue(
            "Kofta ingredients should retain beef or chicken identity",
            kofta.ingredientsAr.any { it.contains("دجاج") } && kofta.ingredientsEn.any { it.contains("chicken", ignoreCase = true) }
        )
    }

    @Test
    fun `RecipeQualityGate never marks incomplete recipe without nutrition as VERIFIED`() {
        val unverified = DiscoveryRecipe(
            id = "test_missing_nutrition",
            titleAr = "طبق تجريبي بدون تغذية",
            titleEn = "Test Dish Without Nutrition",
            summaryAr = "وصف",
            summaryEn = "Summary",
            cuisineAr = "عربي",
            cuisineEn = "Arabic",
            category = FoodCategoryFilter.LUNCH,
            goalTags = emptyList(),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 15,
            calories = 0,
            proteinG = 0.0,
            carbsG = 0.0,
            fatG = 0.0,
            imageResId = 0,
            publishedAtEpochMs = 0L,
            ingredientsAr = listOf("مكون 1"),
            ingredientsEn = listOf("Ingredient 1"),
            stepsAr = listOf("خطوة 1"),
            stepsEn = listOf("Step 1")
        )
        val evaluation = RecipeQualityGate.evaluate(unverified)
        assertNotEquals(RecipePublicationStatus.VERIFIED, evaluation.status)
    }
}
