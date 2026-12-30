package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import com.example.ui.ActionState
import com.example.ui.screens.LoginGateScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.NawashefTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w393dp-h852dp")
class NawashefRedesignFlowRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `LoginGateScreen Dark Glass renders 1to1 prototype CTAs bullets error banner and triggers actions`() {
        var backClicked = false
        var googleClicked = false
        var guestClicked = false
        composeRule.setContent {
            NawashefTheme(
                themeMode = ThemeMode.DARK,
                language = AppLanguage.ARABIC,
                userReducedMotion = true
            ) {
                LoginGateScreen(
                    themeMode = ThemeMode.DARK,
                    language = AppLanguage.ARABIC,
                    actionState = ActionState.Error("تعذر الاتصال بخدمة Google"),
                    onBack = { backClicked = true },
                    onThemeChange = {},
                    onLanguageChange = {},
                    onGoogleSignIn = { googleClicked = true },
                    onContinueAsGuest = { guestClicked = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_gate_screen").assertIsDisplayed()
        composeRule.onNodeWithText("أهلاً بك في نواشف").assertIsDisplayed()
        composeRule.onNodeWithText("رفيقك الذكي للأكل الصحي والوصفات المتوازنة.").assertIsDisplayed()
        composeRule.onNodeWithText("تعذر الاتصال بخدمة Google").assertIsDisplayed()
        composeRule.onNodeWithText("الخصوصية والشروط").assertIsDisplayed()
        composeRule.onNodeWithTag("login_google_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("login_continue_guest_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("top_theme_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("login_gate_back_button").performClick()
        composeRule.waitForIdle()

        assertTrue(googleClicked)
        assertTrue(guestClicked)
        assertTrue(backClicked)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun `LoginGateScreen Fresh Organic Compact renders safely with reduced motion`() {
        var guestClicked = false
        composeRule.setContent {
            NawashefTheme(
                themeMode = ThemeMode.LIGHT,
                language = AppLanguage.ARABIC,
                userReducedMotion = true
            ) {
                LoginGateScreen(
                    themeMode = ThemeMode.LIGHT,
                    language = AppLanguage.ARABIC,
                    actionState = ActionState.Idle,
                    onBack = {},
                    onThemeChange = {},
                    onLanguageChange = {},
                    onGoogleSignIn = {},
                    onContinueAsGuest = { guestClicked = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_gate_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("login_google_button").assertIsDisplayed()
        composeRule.onNodeWithTag("login_continue_guest_button").performClick()
        composeRule.waitForIdle()
        assertTrue(guestClicked)
    }

    @Test
    fun `OnboardingScreen Arabic Light renders all 8 3D editorial preference steps cleanly`() {
        var completedUser: UserAccount? = null
        composeRule.setContent {
            NawashefTheme(
                themeMode = ThemeMode.LIGHT,
                language = AppLanguage.ARABIC
            ) {
                OnboardingScreen(
                    account = UserAccount(
                        userId = "u_ar_luxury",
                        email = "sara@nawashef.app",
                        displayName = "سارة"
                    ),
                    themeMode = ThemeMode.LIGHT,
                    language = AppLanguage.ARABIC,
                    isSaving = false,
                    onThemeToggle = {},
                    onLanguageSelect = {},
                    onCompleteOnboarding = { completedUser = it }
                )
            }
        }
        composeRule.waitForIdle()

        // Q1
        composeRule.onNodeWithText("1 من 8").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_q1_LOSE_WEIGHT").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_next_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Q2
        composeRule.onNodeWithText("2 من 8").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_diet_BALANCED").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_next_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Q3
        composeRule.onNodeWithText("3 من 8").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_allergy_none_card").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_next_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Q4
        composeRule.onNodeWithText("4 من 8").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_fav_Chicken").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_next_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Q5 (Optional)
        composeRule.onNodeWithText("5 من 8").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_skip_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Q6
        composeRule.onNodeWithText("6 من 8").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_cuisine_Jordanian").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_next_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Q7
        composeRule.onNodeWithText("7 من 8").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_activity_MODERATE").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_next_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Q8
        composeRule.onNodeWithText("8 من 8").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_review_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_complete_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val result = requireNotNull(completedUser)
        assertTrue(result.onboardingCompleted)
        assertEquals("LOSE_WEIGHT", result.detailedGoal)
        assertEquals("BALANCED", result.dietaryStyle)
        assertTrue(result.allergies.isEmpty())
    }
}
