package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.billing.NawashefPlayBillingCatalog
import com.example.data.firebase.PayTabsCheckoutResponse
import com.example.data.model.PaymentTransaction
import com.example.data.model.SubscriptionRecord
import com.example.data.model.UserAccount
import com.example.ui.ActionState
import com.example.ui.UiState
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.components.GlassTextField
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NawashefDimensions
import com.example.ui.theme.NawashefPalette
import java.text.SimpleDateFormat
import java.util.Locale

enum class SubscriptionPaymentPhase {
    IDLE,
    PROCESSING,
    PENDING_VERIFICATION,
    SUCCESS,
    FAILED,
    CANCELLED
}

data class PlanSavingsSummary(
    val monthlyAmount: Double,
    val yearlyAmount: Double,
    val annualizedAmount: Double,
    val savingsAmount: Double,
    val savingsPercent: Int,
    val monthlyEquivalent: Double,
    val currency: String
)

fun computePlanSavings(monthlyDisplayPrice: String, yearlyDisplayPrice: String): PlanSavingsSummary {
    fun parseNumeric(raw: String): Double? {
        val cleaned = raw.replace(",", "")
        return Regex("""\d+(?:\.\d+)?""").find(cleaned)?.value?.toDoubleOrNull()
    }
    val monthlyVal = parseNumeric(monthlyDisplayPrice) ?: 0.0
    val yearlyVal = parseNumeric(yearlyDisplayPrice) ?: 0.0
    val annualized = monthlyVal * 12.0
    val savings = (annualized - yearlyVal).coerceAtLeast(0.0)
    val pct = if (annualized > 0.0) kotlin.math.round((savings / annualized) * 100.0).toInt() else 0
    val monthlyEq = if (yearlyVal > 0.0) yearlyVal / 12.0 else 0.0
    val currency = Regex("""[A-Za-z$€£]+""").find(yearlyDisplayPrice)?.value.orEmpty()
    return PlanSavingsSummary(
        monthlyAmount = monthlyVal,
        yearlyAmount = yearlyVal,
        annualizedAmount = annualized,
        savingsAmount = savings,
        savingsPercent = pct,
        monthlyEquivalent = monthlyEq,
        currency = currency
    )
}

fun resolvePaymentPhase(
    actionState: ActionState,
    payTabsCheckout: PayTabsCheckoutResponse?,
    isActive: Boolean,
    latestStatus: String?
): SubscriptionPaymentPhase = when {
    actionState is ActionState.Loading -> SubscriptionPaymentPhase.PROCESSING
    payTabsCheckout != null -> SubscriptionPaymentPhase.PENDING_VERIFICATION
    actionState is ActionState.Error -> {
        val lower = actionState.message.lowercase(Locale.ROOT)
        if ("cancel" in lower || "ملغ" in lower || "إلغاء" in lower) {
            SubscriptionPaymentPhase.CANCELLED
        } else {
            SubscriptionPaymentPhase.FAILED
        }
    }
    isActive && actionState is ActionState.Success -> SubscriptionPaymentPhase.SUCCESS
    latestStatus.equals("CANCELLED", ignoreCase = true) -> SubscriptionPaymentPhase.CANCELLED
    latestStatus.equals("FAILED", ignoreCase = true) -> SubscriptionPaymentPhase.FAILED
    else -> SubscriptionPaymentPhase.IDLE
}

/**
 * Nawashef Plus — Redesigned Subscriptions Screen.
 * Matches the approved Dark (#0A1E33) & Light (#EEF6F8) visual language using the unified
 * Theme tokens and Alexandria typography using Google Play Billing as the primary
 * subscription checkout with server-side verification and restore/sync support.
 * Prices are read strictly from Google Play Billing (`playCatalogByPlan`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    account: UserAccount?,
    subscription: SubscriptionRecord?,
    paymentTransactionsState: UiState<List<PaymentTransaction>>,
    payTabsCheckout: PayTabsCheckoutResponse?,
    playCatalogByPlan: Map<String, com.example.data.billing.PlayPlanCatalogItem> = emptyMap(),
    actionState: ActionState = ActionState.Idle,
    isGuest: Boolean = false,
    applySafeInsets: Boolean = false,
    onRequestSignIn: () -> Unit = {},
    onLaunchPlayBilling: ((String) -> Unit)? = null,
    onStartCheckout: (String) -> Unit,
    onVerifyPayment: (String) -> Unit,
    onSyncSubscription: () -> Unit,
    onCancelSubscription: () -> Unit,
    onClearCheckout: () -> Unit,
    onRequestRefund: ((PaymentTransaction, String) -> Unit)? = null,
    promoEntitlement: com.example.data.model.PromoEntitlement? = null,
    promoRedeeming: Boolean = false,
    promoRedeemResult: com.example.data.model.PromoRedemptionResult? = null,
    onRedeemPromoCode: ((String) -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val glass = LocalGlassColors.current
    val isArabic = LocalIsArabic.current
    val reducedMotion = LocalReducedMotion.current

    val activePlan = subscription?.plan ?: account?.subscriptionPlan ?: "NONE"
    val status = subscription?.status ?: account?.subscriptionStatus ?: "FREE"
    val isActive = status == "ACTIVE"
    val expiryText = remember(subscription?.expiresAt) {
        subscription?.expiresAt?.toDate()?.let {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(it)
        }
    }

    // Prefer live Google Play Billing price; otherwise display official configured Nawashef JD pricing.
    val storeMonthlyPrice = playCatalogByPlan["MONTHLY"]?.formattedPrice?.takeIf { it.isNotBlank() }
    val storeYearlyPrice = playCatalogByPlan["YEARLY"]?.formattedPrice?.takeIf { it.isNotBlank() }

    val yearlyDisplayPrice = storeYearlyPrice
        ?: if (isArabic) "16 دينار" else NawashefPlayBillingCatalog.FALLBACK_PRICE_YEARLY
    val monthlyDisplayPrice = storeMonthlyPrice
        ?: if (isArabic) "1.5 دينار" else NawashefPlayBillingCatalog.FALLBACK_PRICE_MONTHLY

    val hasBothStorePrices = storeMonthlyPrice != null && storeYearlyPrice != null
    val savings = remember(monthlyDisplayPrice, yearlyDisplayPrice) {
        computePlanSavings(monthlyDisplayPrice, yearlyDisplayPrice)
    }

    var selectedPlan by remember { mutableStateOf("YEARLY") }
    var reviewPlanForConfirm by remember { mutableStateOf<String?>(null) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    var showLegalSheet by remember { mutableStateOf(false) }
    var refundTargetTx by remember { mutableStateOf<PaymentTransaction?>(null) }
    var refundReasonInput by remember { mutableStateOf("") }

    val txList = (paymentTransactionsState as? UiState.Success)?.data.orEmpty()
    val paymentPhase = remember(actionState, payTabsCheckout, isActive, txList.firstOrNull()?.status) {
        resolvePaymentPhase(actionState, payTabsCheckout, isActive, txList.firstOrNull()?.status)
    }

    fun executePurchase(plan: String, preferPayTabs: Boolean = false) {
        selectedPlan = plan
        if (isGuest) {
            onRequestSignIn()
        } else if (preferPayTabs && onLaunchPlayBilling == null) {
            onStartCheckout(plan)
        } else if (onLaunchPlayBilling != null) {
            onLaunchPlayBilling(plan)
        } else {
            onStartCheckout(plan)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.bgTop)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Minimal Premium Top Bar (Close × | Title | Optional Theme Switch)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (applySafeInsets) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
                    .padding(horizontal = NawashefDimensions.ScreenHorizontalPadding, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onDismiss != null) {
                    SubscriptionCircleHeaderButton(
                        onClick = onDismiss,
                        contentDescription = if (isArabic) "إغلاق" else "Close",
                        modifier = Modifier.testTag("subscription_skip_top_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isArabic) "إغلاق" else "Close",
                            tint = glass.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.size(NawashefDimensions.TouchTargetMin))
                }

                Text(
                    text = if (isArabic) "نواشف بلس" else "Nawashef Plus",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = glass.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (onToggleTheme != null) {
                    SubscriptionCircleHeaderButton(
                        onClick = onToggleTheme,
                        contentDescription = if (isArabic) "تبديل الوضع الليلي والنهاري" else "Toggle theme",
                        modifier = Modifier.testTag("subscription_theme_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (glass.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = null,
                            tint = glass.gold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.size(NawashefDimensions.TouchTargetMin))
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("subscription_screen"),
                contentPadding = PaddingValues(
                    start = NawashefDimensions.ScreenHorizontalPadding,
                    end = NawashefDimensions.ScreenHorizontalPadding,
                    top = 4.dp,
                    bottom = 36.dp
                ),
                verticalArrangement = Arrangement.spacedBy(NawashefDimensions.SectionSpacing)
            ) {
                // 2. Hero Circular Plate with Orbit Ring & Scanning Beam
                item {
                    SubscriptionScannerPlateHero(
                        accentColor = glass.accent,
                        borderColor = glass.border,
                        cardColor = glass.card,
                        goldColor = glass.gold,
                        greenColor = glass.chartGreen,
                        plateBlueColor = glass.plateBlue,
                        reducedMotion = reducedMotion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    )
                }

                // 3. Headline & Subtitle
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isArabic) "صحنك يحكي، وشيفو يفهمه" else "Your plate speaks, Shifo understands",
                            style = MaterialTheme.typography.headlineMedium,
                            color = glass.textPrimary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isArabic) {
                                "مدربك الذكي للتغذية، على كل أجهزتك"
                            } else {
                                "Your smart nutrition coach, on every device"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        if (isActive) {
                            Spacer(Modifier.height(2.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = glass.chartGreen.copy(alpha = if (glass.isDark) 0.20f else 0.12f),
                                border = BorderStroke(1.dp, glass.chartGreen.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = glass.chartGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    val localizedActivePlan = when (activePlan.uppercase(Locale.US)) {
                                        "YEARLY" -> if (isArabic) "سنوي" else "Yearly"
                                        "MONTHLY" -> if (isArabic) "شهري" else "Monthly"
                                        else -> if (isArabic) "مجاني" else "Free"
                                    }
                                    Text(
                                        text = if (isArabic) {
                                            "مفعّل ($localizedActivePlan)${if (!expiryText.isNullOrBlank()) " • حتى $expiryText" else ""}"
                                        } else {
                                            "Active ($localizedActivePlan)${if (!expiryText.isNullOrBlank()) " • until $expiryText" else ""}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.chartGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Explicit Payment Status Banner when processing / pending / error / success
                if (paymentPhase != SubscriptionPaymentPhase.IDLE && payTabsCheckout == null) {
                    item {
                        PaymentStateBanner(
                            phase = paymentPhase,
                            detailMessage = when (actionState) {
                                is ActionState.Error -> actionState.message
                                is ActionState.Success -> actionState.message
                                else -> null
                            },
                            isArabic = isArabic
                        )
                    }
                }

                // 5. Concise Benefits List (matching reference mockup)
                item {
                    val perks = if (isArabic) {
                        listOf(
                            "ماسح الطعام الذكي ومدرب شيفو",
                            "وصفات مفصّلة على أهدافك",
                            "تنبيهات الحساسية ومزامنة تفضيلاتك"
                        )
                    } else {
                        listOf(
                            "Smart food scanner & Shifo coach",
                            "Recipes tailored to your goals",
                            "Allergy alerts & preference sync"
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .testTag("subscription_comparison_card"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        perks.forEach { perk ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = glass.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = perk,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = glass.textPrimary
                                )
                            }
                        }
                    }
                }

                // 3. Promotional Code Card — compact, visible without scrolling, right below benefits & ABOVE plans
                if (onRedeemPromoCode != null || promoEntitlement?.isActiveAt() == true) {
                    item(key = "promo_code_section") {
                        SubscriptionPromoCodeCard(
                            promoEntitlement = promoEntitlement,
                            promoRedeeming = promoRedeeming,
                            promoRedeemResult = promoRedeemResult,
                            isGuest = isGuest,
                            isArabic = isArabic,
                            reducedMotion = reducedMotion,
                            onRedeemPromoCode = onRedeemPromoCode,
                            onRequestSignIn = onRequestSignIn
                        )
                    }
                }

                // 4. Annual & Monthly Subscription Plans
                item(key = "subscription_plans_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val yearlyBadge = if (savings.savingsPercent > 0) {
                            if (isArabic) "★ الأوفر (${savings.savingsPercent}%)" else "★ Best value (${savings.savingsPercent}%)"
                        } else {
                            if (isArabic) "★ الأوفر" else "★ Best value"
                        }
                        val yearlySubtitle = if (savings.savingsAmount > 0.0) {
                            val savedFormatted = if (savings.savingsAmount % 1.0 == 0.0) {
                                savings.savingsAmount.toInt().toString()
                            } else {
                                "%.1f".format(Locale.US, savings.savingsAmount)
                            }
                            val currencySuffix = if (isArabic) "د.أ" else savings.currency.ifBlank { "JD" }
                            if (isArabic) "دفعة واحدة كل سنة • وفّر $savedFormatted $currencySuffix"
                            else "Billed yearly • Save $savedFormatted $currencySuffix"
                        } else {
                            if (isArabic) "دفعة واحدة كل سنة" else "Billed once a year"
                        }
                        SubscriptionPlanSelectorCard(
                            title = if (isArabic) "سنوي" else "Yearly",
                            badge = yearlyBadge,
                            subtitle = yearlySubtitle,
                            priceText = yearlyDisplayPrice,
                            isStorePriceLoaded = true,
                            selected = selectedPlan == "YEARLY",
                            reducedMotion = reducedMotion,
                            testTag = "subscribe_yearly_button",
                            onSelect = { selectedPlan = "YEARLY" }
                        )

                        SubscriptionPlanSelectorCard(
                            title = if (isArabic) "شهري" else "Monthly",
                            badge = null,
                            subtitle = if (isArabic) "مرونة شهراً بشهر" else "Flexible month-to-month",
                            priceText = monthlyDisplayPrice,
                            isStorePriceLoaded = true,
                            selected = selectedPlan == "MONTHLY",
                            reducedMotion = reducedMotion,
                            testTag = "subscribe_monthly_button",
                            onSelect = { selectedPlan = "MONTHLY" }
                        )
                    }
                }

                // 7. Primary Shiny CTA Button (#0F7699, 56dp height) with active-plan double-charge guard
                item {
                    val isAlreadyOnSelectedPlan = isActive && selectedPlan.equals(activePlan, ignoreCase = true)
                    val ctaLabel = when {
                        isAlreadyOnSelectedPlan -> if (isArabic) "خطتك الحالية مفعّلة ✓" else "Current Plan Active ✓"
                        isActive && selectedPlan == "YEARLY" -> if (isArabic) "الترقية إلى الخطة السنوية" else "Switch to Yearly Plan"
                        isActive && selectedPlan == "MONTHLY" -> if (isArabic) "التبديل إلى الخطة الشهرية" else "Switch to Monthly Plan"
                        selectedPlan == "YEARLY" -> if (isArabic) "ابدأ الاشتراك السنوي" else "Start Yearly Plan"
                        else -> if (isArabic) "ابدأ الاشتراك الشهري" else "Start Monthly Plan"
                    }
                    if (isAlreadyOnSelectedPlan) {
                        Surface(
                            shape = RoundedCornerShape(NawashefDimensions.CtaCornerRadius),
                            color = glass.chartGreen.copy(alpha = if (glass.isDark) 0.22f else 0.14f),
                            border = BorderStroke(1.dp, glass.chartGreen.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("subscribe_current_plan_active_banner")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Text(
                                    text = ctaLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.chartGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        ShinySubscriptionCtaButton(
                            text = ctaLabel,
                            isLoading = actionState is ActionState.Loading,
                            reducedMotion = reducedMotion,
                            onClick = { reviewPlanForConfirm = selectedPlan },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subscribe_primary_cta")
                        )
                    }
                }

                // 7. Renewal & Cancellation Info (auto-renew, cancel if active, restore & legal)
                item(key = "renewal_and_cancel_section") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isArabic) {
                                "يتجدد تلقائياً، ويمكنك الإلغاء في أي وقت"
                            } else {
                                "Renews automatically, cancel anytime"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onSyncSubscription,
                                enabled = !isGuest,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = NawashefDimensions.ButtonMinHeight)
                                    .testTag("subscription_restore_button")
                            ) {
                                Text(
                                    text = if (isArabic) "استعادة المشتريات" else "Restore Purchases",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isGuest) glass.textSecondary.copy(alpha = 0.6f) else glass.textSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = "|",
                                color = glass.border,
                                style = MaterialTheme.typography.labelSmall
                            )
                            TextButton(
                                onClick = { showLegalSheet = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = NawashefDimensions.ButtonMinHeight)
                                    .testTag("subscription_privacy_button")
                            ) {
                                Text(
                                    text = if (isArabic) "الخصوصية والشروط" else "Privacy & Terms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.textSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        if (!isGuest && isActive) {
                            GlassOutlinedButton(
                                text = if (isArabic) "إلغاء الاشتراك الحالي" else "Cancel Active Subscription",
                                icon = Icons.Rounded.Cancel,
                                onClick = { showCancelConfirm = true },
                                testTag = "subscription_cancel_button",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = NawashefDimensions.ButtonMinHeight)
                            )
                        }
                    }
                }

                // 8. Google Play Payment Info
                item(key = "google_play_info_section") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = glass.card,
                        border = BorderStroke(1.dp, glass.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subscription_google_play_info")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = glass.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (!hasBothStorePrices) {
                                    if (isArabic) {
                                        "الدفع الآمن عبر Google Play • الأسعار: 1.5 دينار شهرياً و16 دينار سنوياً — قد تُعرض بعملتك المحلية عند الدفع."
                                    } else {
                                        "Secured by Google Play Billing • Pricing: 1.5 JD/month and 16 JD/year — shown in local currency at checkout."
                                    }
                                } else {
                                    if (isArabic) {
                                        "تُدار المدفوعات بأمان عبر Google Play Billing مع إمكانية الإلغاء أو إدارة الاشتراك في أي وقت."
                                    } else {
                                        "Payments are securely processed through Google Play Billing. Manage or cancel anytime."
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textSecondary
                            )
                        }
                    }
                }

                // 10. Existing PayTabs Pending Verification Card (preserved functionally)
                if (payTabsCheckout != null) {
                    item {
                        GlassCard(
                            elevated = true,
                            selectedGlow = true,
                            cornerRadius = NawashefDimensions.CardCornerRadius,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paytabs_pending_card"),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = glass.gold)
                                Text(
                                    text = if (isArabic) "بانتظار تأكيد الدفع من PayTabs" else "Pending PayTabs Verification",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = glass.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isArabic) {
                                    "رقم المرجع: ${payTabsCheckout.tranRef}\nلا يتم تفعيل الاشتراك إلا بعد تأكيد الخادم لنتيجة العملية."
                                } else {
                                    "Ref: ${payTabsCheckout.tranRef}\nSubscription activates only after server confirmation."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassActionButton(
                                    text = if (isArabic) "إتمام الدفع" else "Pay Now",
                                    containerColor = glass.buttonPrimary,
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(payTabsCheckout.redirectUrl))
                                            context.startActivity(intent)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                GlassOutlinedButton(
                                    text = if (isArabic) "تحقق من الخادم" else "Verify",
                                    onClick = { onVerifyPayment(payTabsCheckout.tranRef) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            TextButton(
                                onClick = onClearCheckout,
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = if (isArabic) "إخفاء الطلب" else "Dismiss",
                                    color = glass.textSecondary
                                )
                            }
                        }
                    }
                }

                // Guest sign-in prompt if browsing as guest
                if (isGuest) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(NawashefDimensions.CardCornerRadius),
                            color = glass.card,
                            border = BorderStroke(1.dp, glass.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = glass.accent)
                                    Text(
                                        text = if (isArabic) {
                                            "سجّل الدخول عبر Google لإتمام الاشتراك وحفظه على حسابك."
                                        } else {
                                            "Sign in with Google to activate and keep your subscription."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                GlassActionButton(
                                    text = if (isArabic) "تسجيل الدخول عبر Google" else "Sign in with Google",
                                    containerColor = glass.buttonPrimary,
                                    onClick = onRequestSignIn,
                                    testTag = "subscription_guest_signin_btn",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = NawashefDimensions.ButtonMinHeight)
                                )
                            }
                        }
                    }
                }

                // 9. Billing & Invoices History (authenticated users)
                if (!isGuest) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(NawashefDimensions.CardCornerRadius),
                            color = glass.card,
                            border = BorderStroke(1.dp, glass.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ReceiptLong,
                                        contentDescription = null,
                                        tint = glass.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (isArabic) "سجل المدفوعات (${txList.size})" else "Billing History (${txList.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = glass.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (txList.isEmpty()) {
                                    Text(
                                        text = if (isArabic) "لا توجد معاملات مالية مسجلة حتى الآن." else "No payment transactions recorded yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.textSecondary
                                    )
                                } else {
                                    txList.take(15).forEach { tx ->
                                        val date = tx.createdAt?.toDate()?.let {
                                            SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault()).format(it)
                                        }.orEmpty()
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = glass.bgTop.copy(alpha = 0.55f),
                                            border = BorderStroke(1.dp, glass.border),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    val localizedTxPlan = when (tx.plan.uppercase(Locale.US)) {
                                                        "YEARLY" -> if (isArabic) "سنوي" else "Yearly"
                                                        "MONTHLY" -> if (isArabic) "شهري" else "Monthly"
                                                        else -> tx.plan
                                                    }
                                                    val localizedTxStatus = when (tx.status.uppercase(Locale.US)) {
                                                        "PAID" -> if (isArabic) "مدفوع" else "Paid"
                                                        "PENDING" -> if (isArabic) "قيد المعالجة" else "Pending"
                                                        "FAILED" -> if (isArabic) "فشل" else "Failed"
                                                        "REFUNDED" -> if (isArabic) "مسترد" else "Refunded"
                                                        "CANCELLED", "CANCELED" -> if (isArabic) "ملغى" else "Cancelled"
                                                        else -> tx.status
                                                    }
                                                    Text(
                                                        text = "$localizedTxPlan • ${tx.amountJod} ${tx.currency} • $localizedTxStatus",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = glass.textPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "${tx.paytabsTranRef.ifBlank { tx.id }}${if (date.isNotBlank()) " • $date" else ""}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = glass.textSecondary
                                                    )
                                                }
                                                if (tx.status.equals("PAID", ignoreCase = true) && onRequestRefund != null) {
                                                    TextButton(
                                                        onClick = {
                                                            refundReasonInput = ""
                                                            refundTargetTx = tx
                                                        },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("subscription_refund_btn_${tx.id.ifBlank { tx.paytabsTranRef }}")
                                                    ) {
                                                        Text(
                                                            text = if (isArabic) "طلب استرداد" else "Refund",
                                                            color = glass.accent,
                                                            fontWeight = FontWeight.SemiBold,
                                                            style = MaterialTheme.typography.labelMedium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                }
            }
        }
    }

    // Review & Confirm Plan Bottom Sheet (existing flow preserved)
    reviewPlanForConfirm?.let { plan ->
        val isYearly = plan == "YEARLY"
        val priceText = if (isYearly) yearlyDisplayPrice else monthlyDisplayPrice
        ModalBottomSheet(
            onDismissRequest = { reviewPlanForConfirm = null },
            containerColor = glass.card
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isArabic) "مراجعة الاشتراك قبل الدفع" else "Review Before Checkout",
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(color = glass.border)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (isArabic) "الخطة المختارة" else "Selected Plan", color = glass.textSecondary)
                    Text(
                        text = if (isYearly) {
                            if (isArabic) "سنوي (12 شهراً)" else "Yearly (12 months)"
                        } else {
                            if (isArabic) "شهري (30 يوماً)" else "Monthly (30 days)"
                        },
                        color = glass.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (isArabic) "المبلغ من المتجر" else "Store Price", color = glass.textSecondary)
                    Text(
                        text = priceText,
                        color = glass.accent,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (isYearly && savings.savingsAmount > 0.0) {
                    Text(
                        text = if (isArabic) {
                            String.format(Locale.US, "توفر %.1f %s مقارنة بالاشتراك الشهري (%d%%).", savings.savingsAmount, savings.currency, savings.savingsPercent)
                        } else {
                            String.format(Locale.US, "You save %.1f %s vs monthly billing (%d%%).", savings.savingsAmount, savings.currency, savings.savingsPercent)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.chartGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                GlassActionButton(
                    text = if (isArabic) "الدفع عبر Google Play" else "Continue with Google Play",
                    containerColor = glass.buttonPrimary,
                    onClick = {
                        reviewPlanForConfirm = null
                        executePurchase(plan, preferPayTabs = false)
                    },
                    testTag = "subscription_confirm_proceed_btn",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = NawashefDimensions.ButtonMinHeight)
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            containerColor = glass.card,
            title = {
                Text(
                    if (isArabic) "تأكيد إلغاء الاشتراك" else "Cancel Subscription?",
                    color = glass.textPrimary
                )
            },
            text = {
                Text(
                    if (isArabic) "سيتم إرسال طلب إلغاء اشتراكك المميز إلى الخادم فوراً."
                    else "Your active Nawashef Premium subscription will be cancelled server-side.",
                    color = glass.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirm = false
                        onCancelSubscription()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text(if (isArabic) "تأكيد الإلغاء" else "Confirm Cancel", color = glass.error) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCancelConfirm = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text(if (isArabic) "تراجع" else "Keep", color = glass.textPrimary) }
            }
        )
    }

    refundTargetTx?.let { targetTx ->
        ModalBottomSheet(
            onDismissRequest = { refundTargetTx = null },
            containerColor = glass.card
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isArabic) "طلب استرداد دفعة" else "Request Payment Refund",
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isArabic) {
                        "المعاملة: ${targetTx.paytabsTranRef.ifBlank { targetTx.id }} (${targetTx.amountJod} ${targetTx.currency})"
                    } else {
                        "Transaction: ${targetTx.paytabsTranRef.ifBlank { targetTx.id }} (${targetTx.amountJod} ${targetTx.currency})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary
                )
                GlassTextField(
                    value = refundReasonInput,
                    onValueChange = { refundReasonInput = it },
                    label = if (isArabic) "سبب طلب الاسترداد" else "Refund Reason",
                    singleLine = false,
                    maxLines = 3,
                    testTag = "subscription_refund_reason_input",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassOutlinedButton(
                        text = if (isArabic) "إلغاء" else "Cancel",
                        onClick = { refundTargetTx = null },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = NawashefDimensions.ButtonMinHeight)
                    )
                    GlassActionButton(
                        text = if (isArabic) "إرسال الطلب" else "Submit Request",
                        containerColor = glass.buttonPrimary,
                        enabled = refundReasonInput.isNotBlank(),
                        onClick = {
                            val reason = refundReasonInput.trim()
                            refundTargetTx = null
                            onRequestRefund?.invoke(targetTx, reason)
                        },
                        testTag = "subscription_refund_submit_button",
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = NawashefDimensions.ButtonMinHeight)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showLegalSheet) {
        LegalAndPrivacyBottomSheet(isArabic = isArabic, onDismiss = { showLegalSheet = false })
    }
}

@Composable
private fun SubscriptionCircleHeaderButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glass = LocalGlassColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(NawashefDimensions.ButtonMinHeight)
            .clip(CircleShape)
            .background(glass.card)
            .border(1.dp, glass.border, CircleShape)
            .clickable(onClickLabel = contentDescription, onClick = onClick)
    ) {
        content()
    }
}

/**
 * Hero circular nutrition plate inside a rounded square frame, encircled by a slowly rotating
 * dashed orbit ring carrying a leaf and gold node, swept by a glowing cyan scanner beam.
 * Respects [reducedMotion] by freezing continuous animations gracefully.
 */
@Composable
private fun SubscriptionScannerPlateHero(
    accentColor: Color,
    borderColor: Color,
    cardColor: Color,
    goldColor: Color,
    greenColor: Color,
    plateBlueColor: Color,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "subscription_hero")
    val orbitAngle by if (reducedMotion) {
        remember { mutableStateOf(0f) }
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_angle"
        )
    }

    val scanProgress by if (reducedMotion) {
        remember { mutableStateOf(0.5f) }
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scan_progress"
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.height(156.dp)
    ) {
        // Rotating dashed orbit ring with leaf & gold satellite dot
        Canvas(
            modifier = Modifier
                .size(152.dp)
                .graphicsLayer { rotationZ = orbitAngle }
        ) {
            val radius = (size.minDimension / 2f) - 1.dp.toPx()
            val dash = 4.dp.toPx()
            drawCircle(
                color = borderColor,
                radius = radius,
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash), 0f)
                )
            )
            // Top leaf shape (green)
            val leafSize = 18.dp.toPx()
            val leafLeft = (size.width - leafSize) / 2f
            val leafTop = -leafSize / 2f + 2.dp.toPx()
            val leafPath = Path().apply {
                moveTo(leafLeft, leafTop + leafSize)
                quadraticTo(leafLeft, leafTop, leafLeft + leafSize, leafTop)
                quadraticTo(leafLeft + leafSize, leafTop + leafSize, leafLeft, leafTop + leafSize)
                close()
            }
            drawPath(path = leafPath, color = greenColor)

            // Bottom gold node
            drawCircle(
                color = goldColor,
                radius = 8.dp.toPx(),
                center = Offset(size.width / 2f, size.height - 1.dp.toPx())
            )
        }

        // Rounded-square scanner chamber (134dp, 34dp radius)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(134.dp)
                .clip(RoundedCornerShape(NawashefDimensions.HeroPlateCornerRadius))
                .background(cardColor)
                .border(
                    width = 1.dp,
                    color = accentColor,
                    shape = RoundedCornerShape(NawashefDimensions.HeroPlateCornerRadius)
                )
        ) {
            // Counter-rotating circular macro plate (116dp)
            Canvas(
                modifier = Modifier
                    .size(116.dp)
                    .graphicsLayer { rotationZ = -orbitAngle }
            ) {
                val outerR = size.minDimension * (56f / 120f)
                val sliceR = size.minDimension * (44f / 120f)
                val center = Offset(size.width / 2f, size.height / 2f)
                val topLeftSlice = Offset(center.x - sliceR, center.y - sliceR)
                val sliceSize = Size(sliceR * 2f, sliceR * 2f)

                drawCircle(
                    color = NawashefPalette.DarkAccent,
                    radius = outerR,
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )
                // Slice 1: Green (#4FAE98) top-right 120°
                drawArc(
                    color = greenColor,
                    startAngle = -90f,
                    sweepAngle = 120f,
                    useCenter = true,
                    topLeft = topLeftSlice,
                    size = sliceSize
                )
                // Slice 2: Gold (#E8C46A) bottom 120°
                drawArc(
                    color = NawashefPalette.DarkGold,
                    startAngle = 30f,
                    sweepAngle = 120f,
                    useCenter = true,
                    topLeft = topLeftSlice,
                    size = sliceSize
                )
                // Slice 3: Plate Blue (#2A8DB5) top-left 120°
                drawArc(
                    color = plateBlueColor,
                    startAngle = 150f,
                    sweepAngle = 120f,
                    useCenter = true,
                    topLeft = topLeftSlice,
                    size = sliceSize
                )
            }

            // Sweeping horizontal scanner beam with soft cyan glow halo
            Canvas(modifier = Modifier.fillMaxSize()) {
                val startY = 18.dp.toPx()
                val endY = size.height - 18.dp.toPx()
                val beamY = startY + (endY - startY) * scanProgress
                val leftX = 14.dp.toPx()
                val rightX = size.width - 14.dp.toPx()

                // Glow halo above & below beam
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accentColor.copy(alpha = 0.42f),
                            accentColor.copy(alpha = 0.42f),
                            Color.Transparent
                        ),
                        startY = beamY - 14.dp.toPx(),
                        endY = beamY + 14.dp.toPx()
                    ),
                    topLeft = Offset(leftX, beamY - 14.dp.toPx()),
                    size = Size(rightX - leftX, 28.dp.toPx())
                )
                // Crisp scanner line (3dp)
                drawLine(
                    color = accentColor,
                    start = Offset(leftX, beamY),
                    end = Offset(rightX, beamY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun SubscriptionPlanSelectorCard(
    title: String,
    badge: String?,
    subtitle: String,
    priceText: String,
    isStorePriceLoaded: Boolean,
    selected: Boolean,
    reducedMotion: Boolean,
    testTag: String,
    onSelect: () -> Unit
) {
    val glass = LocalGlassColors.current
    val animMs = if (reducedMotion) 0 else 280
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.025f else 1f,
        animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
        label = "plan_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) glass.accent else glass.border,
        animationSpec = tween(durationMillis = animMs),
        label = "plan_border"
    )

    Surface(
        shape = RoundedCornerShape(NawashefDimensions.PlanCardCornerRadius),
        color = glass.card,
        border = BorderStroke(NawashefDimensions.SelectedCardBorderWidth, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(NawashefDimensions.PlanCardCornerRadius))
            .semantics {
                this.role = Role.RadioButton
                this.selected = selected
            }
            .testTag(testTag)
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = glass.textPrimary
                    )
                    if (!badge.isNullOrBlank()) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.gold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textSecondary
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = priceText,
                style = if (isStorePriceLoaded) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isStorePriceLoaded) glass.textPrimary else glass.textSecondary,
                maxLines = 1
            )
        }
    }
}

/**
 * Full-width primary pill button (#0F7699, 56dp height) with a sweeping diagonal sheen overlay.
 */
@Composable
private fun ShinySubscriptionCtaButton(
    text: String,
    isLoading: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cta_shine")
    val shineOffset by if (reducedMotion) {
        remember { mutableStateOf(-0.4f) }
    } else {
        infiniteTransition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.45f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shine_offset"
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(NawashefDimensions.PrimaryCtaHeight)
            .clip(RoundedCornerShape(NawashefDimensions.CtaCornerRadius))
            .background(NawashefPalette.ButtonPrimary)
            .clickable(enabled = !isLoading, onClick = onClick)
            .drawWithContent {
                drawContent()
                if (!reducedMotion && !isLoading) {
                    val beamWidth = 60.dp.toPx()
                    val x = size.width * shineOffset
                    val slant = 20.dp.toPx()
                    val sheenPath = Path().apply {
                        moveTo(x + slant, 0f)
                        lineTo(x + slant + beamWidth, 0f)
                        lineTo(x + beamWidth, size.height)
                        lineTo(x, size.height)
                        close()
                    }
                    drawPath(
                        path = sheenPath,
                        color = Color.White.copy(alpha = 0.22f)
                    )
                }
            }
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = NawashefPalette.OnButtonPrimary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NawashefPalette.OnButtonPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PaymentStateBanner(
    phase: SubscriptionPaymentPhase,
    detailMessage: String?,
    isArabic: Boolean
) {
    val glass = LocalGlassColors.current
    val (tint, label) = when (phase) {
        SubscriptionPaymentPhase.PROCESSING -> glass.accent to (if (isArabic) "جاري معالجة الطلب..." else "Processing payment...")
        SubscriptionPaymentPhase.PENDING_VERIFICATION -> glass.gold to (if (isArabic) "بانتظار التحقق من الخادم" else "Pending server verification")
        SubscriptionPaymentPhase.SUCCESS -> glass.chartGreen to (if (isArabic) "تم تفعيل الاشتراك بنجاح" else "Payment Successful")
        SubscriptionPaymentPhase.FAILED -> glass.error to (if (isArabic) "تعذّر إتمام الدفع" else "Payment Failed")
        SubscriptionPaymentPhase.CANCELLED -> glass.gold to (if (isArabic) "تم إلغاء عملية الدفع" else "Payment Cancelled")
        SubscriptionPaymentPhase.IDLE -> return
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tint.copy(alpha = if (glass.isDark) 0.16f else 0.10f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subscription_payment_phase_${phase.name.lowercase(Locale.ROOT)}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (phase == SubscriptionPaymentPhase.PROCESSING) {
                CircularProgressIndicator(color = tint, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Icon(
                    imageVector = when (phase) {
                        SubscriptionPaymentPhase.SUCCESS -> Icons.Rounded.CheckCircle
                        SubscriptionPaymentPhase.FAILED -> Icons.Rounded.ErrorOutline
                        else -> Icons.Rounded.HourglassTop
                    },
                    contentDescription = null,
                    tint = tint
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = glass.textPrimary, fontWeight = FontWeight.Bold)
                if (!detailMessage.isNullOrBlank()) {
                    Text(detailMessage, style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
                }
            }
        }
    }
}

/**
 * Refined, compact, expandable promotional code card placed directly below Premium benefits
 * and above the Annual & Monthly subscription plans. Preserves real server-side redemption
 * via "/api/promo/redeem" with duplicate-submit protection and clear active/error states.
 */
@Composable
private fun SubscriptionPromoCodeCard(
    promoEntitlement: com.example.data.model.PromoEntitlement?,
    promoRedeeming: Boolean,
    promoRedeemResult: com.example.data.model.PromoRedemptionResult?,
    isGuest: Boolean,
    isArabic: Boolean,
    reducedMotion: Boolean,
    onRedeemPromoCode: ((String) -> Unit)?,
    onRequestSignIn: () -> Unit
) {
    val glass = LocalGlassColors.current
    val promoActive = promoEntitlement?.isActiveAt() == true
    val promoDaysLeft = promoEntitlement?.remainingDays() ?: 0
    val promoExpiryText = remember(promoEntitlement?.expiresAt) {
        promoEntitlement?.expiresAt?.toDate()?.let {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(it)
        }.orEmpty()
    }

    var isExpanded by remember(promoRedeemResult, promoRedeeming) {
        mutableStateOf(promoRedeemResult != null || promoRedeeming)
    }
    var promoInput by remember { mutableStateOf("") }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    val cardBorderColor by animateColorAsState(
        targetValue = when {
            promoActive -> com.example.ui.theme.SuccessMint.copy(alpha = 0.58f)
            isExpanded -> glass.accent.copy(alpha = 0.65f)
            else -> glass.border
        },
        animationSpec = tween(if (reducedMotion) 0 else 220),
        label = "promoCardBorder"
    )

    val trimmedCode = promoInput.trim()

    Surface(
        shape = RoundedCornerShape(NawashefDimensions.CardCornerRadius),
        color = glass.card,
        border = BorderStroke(1.dp, cardBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subscription_promo_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: ticket icon + title/subtitle + expand chevron
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = onRedeemPromoCode != null) {
                        isExpanded = !isExpanded
                        if (!isExpanded) localValidationError = null
                    }
                    .testTag("subscription_promo_expand_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = (if (promoActive) com.example.ui.theme.SuccessMint else glass.accent)
                        .copy(alpha = if (glass.isDark) 0.18f else 0.12f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ConfirmationNumber,
                            contentDescription = null,
                            tint = if (promoActive) com.example.ui.theme.SuccessMint else glass.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isArabic) "لديك رمز ترويجي؟" else "Have a promo code?",
                        style = MaterialTheme.typography.titleSmall,
                        color = glass.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isArabic) {
                            "استمتع بمزايا الماسح المميز مجاناً عند استخدام رمز ترويجي صالح."
                        } else {
                            "Enjoy Premium Scanner features free with a valid promo code."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onRedeemPromoCode != null) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (isArabic) "إدخال رمز ترويجي" else "Enter promo code",
                        tint = glass.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Compact inline trigger pill when collapsed so the action is unmistakably discoverable
            if (onRedeemPromoCode != null && !isExpanded) {
                Surface(
                    onClick = { isExpanded = true },
                    shape = RoundedCornerShape(12.dp),
                    color = glass.accent.copy(alpha = if (glass.isDark) 0.14f else 0.10f),
                    border = BorderStroke(1.dp, glass.accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "إدخال رمز ترويجي" else "Enter promo code",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Active promo entitlement status (visible both collapsed and expanded)
            if (promoActive) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = com.example.ui.theme.SuccessMint.copy(alpha = if (glass.isDark) 0.16f else 0.10f),
                    border = BorderStroke(1.dp, com.example.ui.theme.SuccessMint.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subscription_promo_active_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = com.example.ui.theme.SuccessMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isArabic) {
                                    "حالة الماسح: مفعّل • الرمز: ${promoEntitlement.activeCode}"
                                } else {
                                    "Scanner Status: Active • Code: ${promoEntitlement.activeCode}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = com.example.ui.theme.SuccessMint,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isArabic) {
                                "الأيام المتبقية: $promoDaysLeft يوم${if (promoExpiryText.isNotBlank()) " • ينتهي في $promoExpiryText" else ""}"
                            } else {
                                "Remaining: $promoDaysLeft days${if (promoExpiryText.isNotBlank()) " • Expires $promoExpiryText" else ""}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textPrimary
                        )
                    }
                }
            }

            // Expandable redemption input + submit + server feedback
            AnimatedVisibility(
                visible = isExpanded && onRedeemPromoCode != null,
                enter = fadeIn(tween(if (reducedMotion) 0 else 200)) +
                    expandVertically(tween(if (reducedMotion) 0 else 220)),
                exit = fadeOut(tween(if (reducedMotion) 0 else 150)) +
                    shrinkVertically(tween(if (reducedMotion) 0 else 180))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isGuest) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = glass.bgTop.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, glass.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isArabic) "سجّل الدخول لتفعيل الرمز الترويجي" else "Sign in to redeem a promo code",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onRequestSignIn,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = if (isArabic) "تسجيل الدخول" else "Sign In",
                                        color = glass.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else if (onRedeemPromoCode != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassTextField(
                                value = promoInput,
                                onValueChange = { raw ->
                                    localValidationError = null
                                    promoInput = raw.uppercase(Locale.US)
                                        .filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' }
                                        .take(32)
                                },
                                label = if (isArabic) "مثال: NAWASHEF2M" else "e.g. NAWASHEF2M",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("subscription_promo_input")
                            )
                            Surface(
                                onClick = {
                                    if (promoRedeeming) return@Surface
                                    if (trimmedCode.length < 4) {
                                        localValidationError = if (isArabic) {
                                            "يرجى إدخال رمز ترويجي صالح (4 أحرف على الأقل)."
                                        } else {
                                            "Please enter a valid promo code (at least 4 characters)."
                                        }
                                        return@Surface
                                    }
                                    localValidationError = null
                                    onRedeemPromoCode(trimmedCode)
                                },
                                enabled = !promoRedeeming && trimmedCode.length >= 4,
                                shape = RoundedCornerShape(14.dp),
                                color = if (!promoRedeeming && trimmedCode.length >= 4) {
                                    glass.buttonPrimary
                                } else {
                                    glass.buttonPrimary.copy(alpha = 0.45f)
                                },
                                modifier = Modifier
                                    .heightIn(min = NawashefDimensions.ButtonMinHeight)
                                    .testTag("subscription_promo_redeem_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (promoRedeeming) {
                                        CircularProgressIndicator(
                                            color = NawashefPalette.OnButtonPrimary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = if (promoRedeeming) {
                                            if (isArabic) "جارٍ التحقق…" else "Applying…"
                                        } else {
                                            if (isArabic) "تفعيل الرمز" else "Apply Code"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NawashefPalette.OnButtonPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (trimmedCode.isNotEmpty() && trimmedCode.length < 4) {
                            Text(
                                text = if (isArabic) {
                                    "يجب أن يتكون الرمز الترويجي من 4 أحرف أو أرقام على الأقل."
                                } else {
                                    "Promo code must be at least 4 characters."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textSecondary
                            )
                        } else if (trimmedCode.startsWith("NAWACHEF")) {
                            val suggested = "NAWASHEF" + trimmedCode.removePrefix("NAWACHEF")
                            Text(
                                text = if (isArabic) {
                                    "هل تقصد $suggested؟ (بالحرف S بدلاً من C)"
                                } else {
                                    "Did you mean $suggested? (with S instead of C)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.gold,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        promoInput = suggested
                                        localValidationError = null
                                    }
                            )
                        }

                        localValidationError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.error,
                                modifier = Modifier.testTag("subscription_promo_error_message")
                            )
                        }
                    }

                    promoRedeemResult?.let { result ->
                        val msg = if (isArabic) result.messageAr else result.messageEn
                        if (msg.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (result.ok) {
                                    com.example.ui.theme.SuccessMint.copy(alpha = if (glass.isDark) 0.14f else 0.09f)
                                } else {
                                    glass.error.copy(alpha = if (glass.isDark) 0.14f else 0.08f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (result.ok) com.example.ui.theme.SuccessMint.copy(alpha = 0.45f)
                                    else glass.error.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (result.ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (result.ok) com.example.ui.theme.SuccessMint else glass.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (result.ok) com.example.ui.theme.SuccessMint else glass.error,
                                        fontWeight = if (result.ok) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag(
                                                if (result.ok) "subscription_promo_success_message"
                                                else "subscription_promo_error_message"
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

