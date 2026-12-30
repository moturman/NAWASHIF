package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.firebase.PayTabsCheckoutResponse
import com.example.data.model.AppLanguage
import com.example.data.model.SubscriptionRecord
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import com.example.ui.ActionState
import com.example.ui.UiState
import com.example.ui.screens.LoginGateScreen
import com.example.ui.screens.SubscriptionPaymentPhase
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.computePlanSavings
import com.example.ui.screens.resolvePaymentPhase
import com.example.ui.theme.NawashefTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FinalLaunchReadinessTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `computePlanSavings matches exact JOD subscription pricing`() {
        val summary = computePlanSavings("1.5 JD", "16 JD")
        assertEquals(1.5, summary.monthlyAmount, 0.001)
        assertEquals(16.0, summary.yearlyAmount, 0.001)
        assertEquals(18.0, summary.annualizedAmount, 0.001)
        assertEquals(2.0, summary.savingsAmount, 0.001)
        assertEquals(11, summary.savingsPercent)
        assertEquals(1.333, summary.monthlyEquivalent, 0.01)
        assertEquals("JD", summary.currency)
    }

    @Test
    fun `resolvePaymentPhase maps all five explicit checkout states accurately`() {
        assertEquals(
            SubscriptionPaymentPhase.IDLE,
            resolvePaymentPhase(ActionState.Idle, null, isActive = false, latestStatus = null)
        )
        assertEquals(
            SubscriptionPaymentPhase.PROCESSING,
            resolvePaymentPhase(ActionState.Loading, null, isActive = false, latestStatus = null)
        )
        assertEquals(
            SubscriptionPaymentPhase.PENDING_VERIFICATION,
            resolvePaymentPhase(
                ActionState.Idle,
                PayTabsCheckoutResponse(redirectUrl = "https://secure.paytabs.com/page/test", tranRef = "PT_99"),
                isActive = false,
                latestStatus = null
            )
        )
        assertEquals(
            SubscriptionPaymentPhase.SUCCESS,
            resolvePaymentPhase(ActionState.Success("تم التفعيل"), null, isActive = true, latestStatus = "PAID")
        )
        assertEquals(
            SubscriptionPaymentPhase.FAILED,
            resolvePaymentPhase(ActionState.Error("Payment declined"), null, isActive = false, latestStatus = "FAILED")
        )
        assertEquals(
            SubscriptionPaymentPhase.CANCELLED,
            resolvePaymentPhase(ActionState.Error("تم إلغاء عملية الدفع"), null, isActive = false, latestStatus = "CANCELLED")
        )
    }

    @Test
    fun `LoginGateScreen renders Arctic Blue Arabic login and handles actions cleanly`() {
        var googleClicked = false
        var guestClicked = false
        var backClicked = false

        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.ARABIC, userReducedMotion = true) {
                LoginGateScreen(
                    themeMode = ThemeMode.LIGHT,
                    language = AppLanguage.ARABIC,
                    actionState = ActionState.Idle,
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
        composeRule.onNodeWithTag("login_google_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("login_continue_guest_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("login_gate_back_button").performClick()
        composeRule.waitForIdle()
        assertTrue(googleClicked)
        assertTrue(guestClicked)
        assertTrue(backClicked)
    }

    @Test
    fun `LoginGateScreen supports English Dark Mode and surfaces auth errors`() {
        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ENGLISH, userReducedMotion = true) {
                LoginGateScreen(
                    themeMode = ThemeMode.DARK,
                    language = AppLanguage.ENGLISH,
                    actionState = ActionState.Error("Google sign-in failed. Please retry."),
                    onBack = {},
                    onThemeChange = {},
                    onLanguageChange = {},
                    onGoogleSignIn = {},
                    onContinueAsGuest = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Welcome to Nawashef").assertIsDisplayed()
        composeRule.onNodeWithText("Google sign-in failed. Please retry.").assertIsDisplayed()
    }

    @Test
    fun `SubscriptionScreen requires review confirmation and keeps PayTabs pending card on Verify`() {
        var verifiedRef: String? = null
        var cleared = false
        var launchedPlan: String? = null

        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.ARABIC, userReducedMotion = true) {
                SubscriptionScreen(
                    account = UserAccount(userId = "u_qa", email = "qa@nawashef.app", displayName = "QA User"),
                    subscription = SubscriptionRecord(status = "FREE", plan = "FREE"),
                    paymentTransactionsState = UiState.Success(emptyList()),
                    payTabsCheckout = PayTabsCheckoutResponse(
                        redirectUrl = "https://secure.paytabs.com/payment/page/qa",
                        tranRef = "PT_VERIFY_1"
                    ),
                    actionState = ActionState.Idle,
                    onLaunchPlayBilling = { launchedPlan = it },
                    onStartCheckout = {},
                    onVerifyPayment = { verifiedRef = it },
                    onSyncSubscription = {},
                    onCancelSubscription = {},
                    onClearCheckout = { cleared = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("صحنك يحكي، وشيفو يفهمه").assertIsDisplayed()
        composeRule.onNodeWithTag("subscription_screen").performScrollToNode(hasTestTag("subscribe_yearly_button"))
        composeRule.onNodeWithText("16 دينار").assertIsDisplayed()
        composeRule.onNodeWithTag("subscription_screen").performScrollToNode(hasTestTag("subscribe_monthly_button"))
        composeRule.onNodeWithText("1.5 دينار").assertIsDisplayed()

        // Review sheet must guard purchase initiation via plan selector + primary CTA
        composeRule.onNodeWithTag("subscription_screen").performScrollToNode(hasTestTag("subscribe_yearly_button"))
        composeRule.onNodeWithTag("subscribe_yearly_button").performClick()
        composeRule.waitForIdle()
        assertEquals(null, launchedPlan)
        composeRule.onNodeWithTag("subscription_screen").performScrollToNode(hasTestTag("subscribe_primary_cta"))
        composeRule.onNodeWithTag("subscribe_primary_cta").performClick()
        composeRule.waitForIdle()
        assertEquals(null, launchedPlan)
        composeRule.onNodeWithTag("subscription_confirm_proceed_btn").assertExists()
        composeRule.onNodeWithText("الدفع عبر Google Play").assertExists()
        composeRule.onNodeWithTag("subscription_confirm_proceed_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("YEARLY", launchedPlan)
        assertTrue(composeRule.onAllNodesWithTag("subscribe_paytabs_button").fetchSemanticsNodes().isEmpty())

        // Verify MUST NOT clear pending PayTabs checkout before server confirms
        composeRule.onNodeWithTag("subscription_screen").performScrollToNode(hasTestTag("paytabs_pending_card"))
        composeRule.onNodeWithTag("paytabs_pending_card").assertIsDisplayed()
        composeRule.onNodeWithText("تحقق من الخادم").performClick()
        composeRule.waitForIdle()
        assertEquals("PT_VERIFY_1", verifiedRef)
        assertFalse(cleared)
    }
}
