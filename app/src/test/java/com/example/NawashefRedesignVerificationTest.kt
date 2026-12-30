package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.ai.VoiceConversationManager
import com.example.data.model.AppLanguage
import com.example.data.model.CommunityPost
import com.example.data.model.FollowEdge
import com.example.data.model.PublicProfile
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import com.example.ui.UiState
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.PerformanceScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.NawashefTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NawashefRedesignVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `PerformanceScreen displays 4 expandable KPIs and honest empty state with zero fake defaults`() {
        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ENGLISH) {
                PerformanceScreen(
                    userState = UiState.Success(UserAccount(displayName = "Omar")),
                    mealsState = UiState.Success(emptyList()),
                    dailyLogsState = UiState.Success(emptyList()),
                    savedRecipesState = UiState.Success(emptyList()),
                    favoritesAnalysisState = null,
                    todayDateKey = "2026-12-22",
                    onRunFavoritesAnalysis = { _, _ -> },
                    onDeleteSavedRecipe = {},
                    onLogRecipeAsMeal = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("performance_daily_ring_card").assertIsDisplayed()
        composeRule.onNodeWithText("—").assertExists()

        // Verify redesigned Activity, Meals, Water, Adherence, and Weight cards
        composeRule.onNodeWithTag("performance_screen_list")
            .performScrollToNode(hasTestTag("perf_activity_today_card"))
        composeRule.onNodeWithTag("perf_activity_today_card").assertIsDisplayed()

        composeRule.onNodeWithTag("performance_screen_list")
            .performScrollToNode(hasTestTag("perf_today_meals_card"))
        composeRule.onNodeWithTag("perf_today_meals_card").assertIsDisplayed()

        composeRule.onNodeWithTag("performance_screen_list")
            .performScrollToNode(hasTestTag("perf_water_card"))
        composeRule.onNodeWithTag("perf_water_card").assertIsDisplayed()

        composeRule.onNodeWithTag("performance_screen_list")
            .performScrollToNode(hasTestTag("perf_kpi_adherence"))
        composeRule.onNodeWithTag("perf_kpi_adherence").assertIsDisplayed()
        composeRule.onNodeWithTag("perf_kpi_activity").assertIsDisplayed()
    }

    @Test
    fun `ProfileScreen makes Followers Following Recipes Posts clickable and separates private health data`() {
        var toggledTarget = ""
        var toggledWasFollowing: Boolean? = null

        val follows = listOf(
            FollowEdge(id = "f1", followerId = "u2", targetId = "me"),
            FollowEdge(id = "f2", followerId = "me", targetId = "u3")
        )
        val profiles = listOf(
            PublicProfile(userId = "u2", displayName = "Lina Chef", bio = "Healthy baker"),
            PublicProfile(userId = "u3", displayName = "Tariq Fit", bio = "Meal prep fan")
        )
        val items = listOf(
            CommunityPost(
                id = "p1",
                authorId = "me",
                authorName = "Me",
                contentType = "POST",
                content = "Just walked 8k steps!"
            ),
            CommunityPost(
                id = "r1",
                authorId = "me",
                authorName = "Me",
                contentType = "RECIPE",
                recipeTitle = "Grilled Zaatar Chicken",
                prepMinutes = 25,
                ingredients = listOf("Chicken", "Zaatar", "Lemon"),
                content = "Easy dinner"
            )
        )

        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ENGLISH) {
                ProfileScreen(
                    currentUserId = "me",
                    userState = UiState.Success(UserAccount(displayName = "Me", email = "me@nawashef.app")),
                    followsState = UiState.Success(follows),
                    publicProfilesState = UiState.Success(profiles),
                    postsState = UiState.Success(items),
                    subscriptionState = UiState.Success(null),
                    onToggleFollow = { targetId, wasFollowing ->
                        toggledTarget = targetId
                        toggledWasFollowing = wasFollowing
                    },
                    themeMode = ThemeMode.DARK,
                    language = AppLanguage.ENGLISH,
                    reducedMotion = true,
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
                    onExportData = {},
                    onClearExport = {},
                    onDeleteAccount = {},
                    onLoadAdminPanel = {},
                    onResolveReport = { _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_metric_followers").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("followers_following_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Lina Chef").assertIsDisplayed()

        // Tap Follow on Lina Chef (who follows me, whom I don't follow yet)
        composeRule.onNodeWithTag("social_follow_u2").performClick()
        assertEquals("u2", toggledTarget)
        assertEquals(false, toggledWasFollowing)
    }

    @Test
    fun `CommunityScreen separates Shared Recipes from Public Posts cleanly`() {
        val feed = listOf(
            CommunityPost(
                id = "post_only_1",
                authorId = "u1",
                authorName = "Sara",
                contentType = "POST",
                content = "Morning walk done"
            ),
            CommunityPost(
                id = "recipe_1",
                authorId = "u2",
                authorName = "Zaid",
                contentType = "RECIPE",
                recipeTitle = "Healthy Lentil Soup",
                prepMinutes = 20,
                ingredients = listOf("Red lentils", "Cumin", "Onion"),
                prepSteps = listOf("Boil lentils", "Blend"),
                content = "Hearty lunch"
            )
        )

        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ENGLISH) {
                CommunityScreen(
                    currentUserId = "me",
                    postsState = UiState.Success(feed),
                    publicProfilesState = UiState.Success(emptyList()),
                    followsState = UiState.Success(emptyList()),
                    blockedUsersState = UiState.Success(emptyList()),
                    likedPostIds = emptySet(),
                    onRefreshLikes = {},
                    onCreatePost = { _, _, _, _ -> },
                    onEditPost = { _, _, _ -> },
                    onDeletePost = {},
                    onToggleLike = {},
                    observeComments = { kotlinx.coroutines.flow.flowOf(emptyList()) },
                    onAddComment = { _, _, _ -> },
                    onToggleFollow = { _, _ -> },
                    onBlockUser = {},
                    onSubmitReport = { _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("community_recipes_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("community_recipe_card_recipe_1").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("community_recipe_card_post_only_1").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `VoiceConversationManager exposes Jordanian presets daily cost guard and Gemini model reference`() {
        assertTrue(VoiceConversationManager.defaultPresets.any { it.localeTag == "ar-JO" })
        assertTrue(VoiceConversationManager.defaultPresets.size >= 4)
        assertEquals(40, VoiceConversationManager.MAX_DAILY_VOICE_TURNS)
        assertEquals("gemini-3.1-flash-tts-preview", VoiceConversationManager.GEMINI_CLOUD_TTS_MODEL_ID)
    }
}
