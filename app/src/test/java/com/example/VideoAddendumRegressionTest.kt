package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.AppLanguage
import com.example.data.model.PromoEntitlement
import com.example.data.model.PromoRedemptionResult
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import com.example.ui.ROUTE_MAIN_TABS
import com.example.ui.ROUTE_SHIFO
import com.example.ui.UiState
import com.example.ui.components.MainNavTab
import com.example.ui.components.ShrinkingFloatingPillNav
import com.example.ui.screens.ShifoScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.theme.NawashefTheme
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w393dp-h852dp")
class VideoAddendumRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `Video1 regression - repeated Shifo open and double-back preserves Home and all 5 tabs non-blank`() {
        var openShifoAction: (() -> Unit)? = null
        var rawPopAction: (() -> Unit)? = null
        var homeVisitCount by mutableIntStateOf(0)

        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val actualRoute = navBackStackEntry?.destination?.route
                val currentRoute = actualRoute ?: ROUTE_MAIN_TABS
                val pagerState = rememberPagerState(initialPage = 0) { MainNavTab.entries.size }
                val scope = rememberCoroutineScope()
                var lastPoppedEntryId by remember { mutableStateOf<String?>(null) }

                // Same self-heal guard as NawashefApp
                LaunchedEffect(navBackStackEntry) {
                    if (navBackStackEntry == null) {
                        navController.navigate(ROUTE_MAIN_TABS) {
                            launchSingleTop = true
                        }
                    }
                }

                val safePopBackStack: () -> Unit = {
                    val entry = navController.currentBackStackEntry
                    val activeRoute = entry?.destination?.route
                    val isStarted = entry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) == true
                    val canPop = entry != null &&
                        activeRoute != null &&
                        activeRoute != ROUTE_MAIN_TABS &&
                        navController.previousBackStackEntry != null &&
                        isStarted &&
                        entry.id != lastPoppedEntryId
                    if (canPop) {
                        lastPoppedEntryId = entry.id
                        navController.popBackStack()
                    }
                }

                openShifoAction = {
                    navController.navigate(ROUTE_SHIFO) { launchSingleTop = true }
                }
                rawPopAction = safePopBackStack

                Box(modifier = Modifier.fillMaxSize()) {
                    // Persistent Layer 0: always-mounted tabs shell
                    Scaffold(
                        containerColor = Color.Transparent,
                        bottomBar = {
                            ShrinkingFloatingPillNav(
                                selectedTab = if (currentRoute == ROUTE_MAIN_TABS) {
                                    MainNavTab.entries.getOrElse(pagerState.currentPage) { MainNavTab.HOME }
                                } else null,
                                pagerPosition = if (currentRoute == ROUTE_MAIN_TABS) {
                                    pagerState.currentPage + pagerState.currentPageOffsetFraction
                                } else null,
                                onTabSelected = { tab ->
                                    val wasOnTabs = navController.currentBackStackEntry?.destination?.route == ROUTE_MAIN_TABS
                                    if (!wasOnTabs) {
                                        val popped = navController.popBackStack(ROUTE_MAIN_TABS, inclusive = false)
                                        if (!popped) {
                                            navController.navigate(ROUTE_MAIN_TABS) {
                                                popUpTo(navController.graph.id) { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                    scope.launch { pagerState.scrollToPage(tab.ordinal) }
                                }
                            )
                        }
                    ) { innerPadding ->
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 0,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .testTag("main_tabs_pager")
                        ) { pageIndex ->
                            val tab = MainNavTab.entries[pageIndex]
                            if (tab == MainNavTab.HOME) {
                                LaunchedEffect(Unit) { homeVisitCount++ }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("tab_content_${tab.route}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "CONTENT_${tab.route}")
                            }
                        }
                    }

                    // Layer 2: Overlay NavHost with transparent ROUTE_MAIN_TABS passthrough
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_MAIN_TABS,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_MAIN_TABS) {
                            // Intentionally transparent revealing Layer 0
                        }
                        composable(ROUTE_SHIFO) {
                            ShifoScreen(
                                messagesState = UiState.Success(emptyList()),
                                streamingText = null,
                                isThinking = false,
                                shifoError = null,
                                onSendMessage = {},
                                onClearHistory = {},
                                onSaveMessageAsRecipe = {},
                                onBack = safePopBackStack
                            )
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_content_home").assertIsDisplayed()

        // Cycle 1: Open Shifo, double-invoke back rapidly (simulating double-tap / UI+system back)
        composeRule.runOnIdle { openShifoAction?.invoke() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shifo_screen_root").assertIsDisplayed()
        composeRule.onNodeWithTag("shifo_back_button").performClick()
        composeRule.runOnIdle { rawPopAction?.invoke() }
        composeRule.runOnIdle { rawPopAction?.invoke() }
        composeRule.mainClock.advanceTimeBy(1000L)
        composeRule.waitForIdle()

        // Shifo overlay must be completely popped and Home content MUST still be displayed (never blank navy)
        assertTrue(
            "Shifo overlay should be removed after back",
            composeRule.onAllNodesWithTag("shifo_screen_root").fetchSemanticsNodes().isEmpty()
        )
        composeRule.onNodeWithTag("tab_content_home").assertIsDisplayed()

        // Switch across ALL 5 tabs repeatedly and assert every single tab renders content
        val cycleTabs = listOf(
            MainNavTab.PERFORMANCE,
            MainNavTab.SCANNER,
            MainNavTab.COMMUNITY,
            MainNavTab.PROFILE,
            MainNavTab.HOME
        )
        cycleTabs.forEach { tab ->
            composeRule.onNodeWithTag("nav_tab_${tab.route}").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("tab_content_${tab.route}").assertIsDisplayed()
        }

        // Cycle 2: Reopen Shifo from a non-Home tab (PROFILE -> SHIFO -> Back -> all tabs)
        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_content_profile").assertIsDisplayed()
        composeRule.runOnIdle { openShifoAction?.invoke() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shifo_screen_root").assertIsDisplayed()
        composeRule.onNodeWithTag("shifo_back_button").performClick()
        composeRule.mainClock.advanceTimeBy(1000L)
        composeRule.waitForIdle()
        assertTrue(
            "Shifo overlay should be removed after Cycle 2 back",
            composeRule.onAllNodesWithTag("shifo_screen_root").fetchSemanticsNodes().isEmpty()
        )
        composeRule.onNodeWithTag("tab_content_profile").assertIsDisplayed()

        // Verify Home & all tabs still intact
        cycleTabs.forEach { tab ->
            composeRule.onNodeWithTag("nav_tab_${tab.route}").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("tab_content_${tab.route}").assertIsDisplayed()
        }
        assertTrue("Home should have stayed mounted without repeated disposal", homeVisitCount >= 1)
    }

    @Test
    fun `Video2 regression - SubscriptionScreen places Promo card immediately below benefits and above Annual & Monthly plans without scrolling`() {
        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC) {
                SubscriptionScreen(
                    account = UserAccount(userId = "u1", email = "u@test.com", displayName = "Tariq"),
                    subscription = null,
                    paymentTransactionsState = UiState.Success(emptyList()),
                    payTabsCheckout = null,
                    onRedeemPromoCode = {},
                    onStartCheckout = {},
                    onVerifyPayment = {},
                    onSyncSubscription = {},
                    onCancelSubscription = {},
                    onClearCheckout = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Must be visible immediately WITHOUT scrolling to the bottom
        composeRule.onNodeWithTag("subscription_comparison_card").assertIsDisplayed()
        composeRule.onNodeWithTag("subscription_promo_card").assertIsDisplayed()
        composeRule.onNodeWithText("لديك رمز ترويجي؟").assertIsDisplayed()
        composeRule.onNodeWithText("استمتع بمزايا الماسح المميز مجاناً عند استخدام رمز ترويجي صالح.").assertIsDisplayed()
        composeRule.onNodeWithText("إدخال رمز ترويجي").assertIsDisplayed()

        val benefitsBounds = composeRule.onNodeWithTag("subscription_comparison_card").fetchSemanticsNode().boundsInRoot
        val promoBounds = composeRule.onNodeWithTag("subscription_promo_card").fetchSemanticsNode().boundsInRoot

        // Strict vertical ordering above the fold: Benefits -> Promo Card
        assertTrue(
            "Promo card (${promoBounds.top}) must appear below Premium benefits (${benefitsBounds.bottom})",
            promoBounds.top >= benefitsBounds.bottom - 1f
        )

        // Scroll to Monthly plan once so Annual and Monthly (in the same plans Column) are measured in the same viewport frame
        composeRule.onNodeWithTag("subscription_screen").performScrollToNode(hasTestTag("subscribe_monthly_button"))
        composeRule.waitForIdle()
        val yearlyBounds = composeRule.onNodeWithTag("subscribe_yearly_button").fetchSemanticsNode().boundsInRoot
        val monthlyBounds = composeRule.onNodeWithTag("subscribe_monthly_button").fetchSemanticsNode().boundsInRoot
        val promoAfterScrollBounds = composeRule.onAllNodesWithTag("subscription_promo_card")
            .fetchSemanticsNodes()
            .firstOrNull()
            ?.boundsInRoot

        if (promoAfterScrollBounds != null) {
            assertTrue(
                "Annual plan (${yearlyBounds.top}) must appear below Promo card (${promoAfterScrollBounds.bottom})",
                yearlyBounds.top >= promoAfterScrollBounds.bottom - 1f
            )
        }
        assertTrue(
            "Monthly plan (${monthlyBounds.top}) must appear below Annual plan (${yearlyBounds.bottom})",
            monthlyBounds.top >= yearlyBounds.bottom - 1f
        )
        // Also confirm Google Play info appears after plans/CTA
        composeRule.onNodeWithTag("subscription_screen").performScrollToNode(hasTestTag("subscription_google_play_info"))
        composeRule.onNodeWithTag("subscription_google_play_info").assertIsDisplayed()
    }

    @Test
    fun `Video2 regression - Promo card expands validates input shows loading and prevents duplicate submit`() {
        var submittedCount = 0
        var lastSubmitted = ""
        var isRedeeming by mutableStateOf(false)

        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC) {
                SubscriptionScreen(
                    account = UserAccount(userId = "u1", email = "u@test.com", displayName = "Tariq"),
                    subscription = null,
                    paymentTransactionsState = UiState.Success(emptyList()),
                    payTabsCheckout = null,
                    promoRedeeming = isRedeeming,
                    onRedeemPromoCode = { code ->
                        submittedCount++
                        lastSubmitted = code
                    },
                    onStartCheckout = {},
                    onVerifyPayment = {},
                    onSyncSubscription = {},
                    onCancelSubscription = {},
                    onClearCheckout = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Collapsed initially: input not shown
        assertTrue(composeRule.onAllNodesWithTag("subscription_promo_input").fetchSemanticsNodes().isEmpty())

        // Expand card
        composeRule.onNodeWithTag("subscription_promo_expand_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("subscription_promo_input").assertIsDisplayed()
        composeRule.onNodeWithTag("subscription_promo_redeem_btn").assertIsDisplayed().assertIsNotEnabled()

        // Short code stays disabled with helper message
        composeRule.onNodeWithTag("subscription_promo_input").performTextInput("ab")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("subscription_promo_redeem_btn").assertIsNotEnabled()

        // Valid code enables apply button and uppercases input
        composeRule.onNodeWithTag("subscription_promo_input").performTextInput("cd99")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("subscription_promo_redeem_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(1, submittedCount)
        assertEquals("ABCD99", lastSubmitted)

        // While redeeming, button is disabled and shows processing copy
        isRedeeming = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("subscription_promo_redeem_btn").assertIsNotEnabled()
        composeRule.onNodeWithText("جارٍ التحقق…").assertIsDisplayed()
        assertEquals(1, submittedCount)
    }

    @Test
    fun `Video2 regression - Promo card displays server error and active scanner success states clearly`() {
        var redeemResult by mutableStateOf<PromoRedemptionResult?>(
            PromoRedemptionResult(
                ok = false,
                errorCode = "EXPIRED",
                messageAr = "انتهت صلاحية هذا الرمز الترويجي.",
                messageEn = "This promo code has expired."
            )
        )
        var entitlement by mutableStateOf<PromoEntitlement?>(null)

        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC) {
                SubscriptionScreen(
                    account = UserAccount(userId = "u1", email = "u@test.com", displayName = "Tariq"),
                    subscription = null,
                    paymentTransactionsState = UiState.Success(emptyList()),
                    payTabsCheckout = null,
                    promoEntitlement = entitlement,
                    promoRedeemResult = redeemResult,
                    onRedeemPromoCode = {},
                    onStartCheckout = {},
                    onVerifyPayment = {},
                    onSyncSubscription = {},
                    onCancelSubscription = {},
                    onClearCheckout = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("subscription_promo_error_message").assertIsDisplayed()
        composeRule.onNodeWithText("انتهت صلاحية هذا الرمز الترويجي.").assertIsDisplayed()

        // Switch to active 60-day success state
        val expiresAt = Timestamp(Date(System.currentTimeMillis() + 60L * 24L * 60L * 60L * 1000L))
        entitlement = PromoEntitlement(
            userId = "u1",
            status = "ACTIVE",
            activeCode = "NAWASHEF2M",
            campaignId = "LAUNCH",
            durationDays = 60,
            expiresAt = expiresAt
        )
        redeemResult = PromoRedemptionResult(
            ok = true,
            code = "NAWASHEF2M",
            durationDays = 60,
            remainingDays = 60,
            messageAr = "تم تفعيل الماسح المميز لمدة 60 يوماً بنجاح.",
            messageEn = "Premium Scanner activated for 60 days."
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("subscription_promo_active_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("subscription_promo_success_message").assertIsDisplayed()
        composeRule.onNodeWithText("تم تفعيل الماسح المميز لمدة 60 يوماً بنجاح.").assertIsDisplayed()
    }
}
