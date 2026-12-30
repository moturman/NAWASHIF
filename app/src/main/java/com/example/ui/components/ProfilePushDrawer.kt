package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.NawashefHelpers
import com.example.data.model.NutritionGoal
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.SkyBlue
import kotlinx.coroutines.delay

/**
 * Actions dispatched from the Profile side settings panel directly into ProfileScreen
 * so existing edit dialogs, image pickers, and legal sheets are reused with zero duplication.
 */
enum class ProfileDrawerAction {
    EDIT_PROFILE,
    CHANGE_AVATAR,
    CHANGE_COVER,
    OPEN_LEGAL,
    OPEN_NUTRITION_GOALS
}

@Composable
fun ProfilePushDrawerHost(
    isOpen: Boolean,
    account: UserAccount?,
    themeMode: ThemeMode,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenDietaryPreferences: () -> Unit,
    onOpenAllergiesEditor: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenPrivacyAndExport: () -> Unit,
    onOpenShifoHelp: () -> Unit,
    onSignOut: () -> Unit,
    isAdmin: Boolean = false,
    appVersion: String = "1.0",
    onEditProfile: () -> Unit = onOpenAccountSettings,
    onChangeAvatar: () -> Unit = onOpenAccountSettings,
    onChangeCover: () -> Unit = onOpenAccountSettings,
    onOpenNutritionGoals: () -> Unit = onOpenDietaryPreferences,
    onOpenNotifications: () -> Unit = {},
    onOpenScannerSettings: () -> Unit = {},
    onOpenVoiceSettings: () -> Unit = onOpenShifoHelp,
    onOpenLegalInfo: () -> Unit = onOpenPrivacyAndExport,
    onOpenAdminCenter: () -> Unit = {},
    content: @Composable () -> Unit
) {
    val glass = LocalGlassColors.current
    val isArabic = LocalIsArabic.current
    val reducedMotion = LocalReducedMotion.current
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current

    var showHelpDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var itemRevealActive by remember { mutableStateOf(false) }
    var lastActionDispatchMs by remember { mutableStateOf(-1000L) }

    LaunchedEffect(isOpen) {
        if (isOpen) {
            dragOffsetPx = 0f
            itemRevealActive = true
            lastActionDispatchMs = -1000L
        } else {
            dragOffsetPx = 0f
            itemRevealActive = false
            lastActionDispatchMs = -1000L
        }
    }

    val dismissThresholdPx = with(density) { 88.dp.toPx() }
    val signDir = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
    val animatedDragOffsetPx by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "drawerDragOffset"
    )

    BackHandler(enabled = isOpen) {
        onDismiss()
    }

    val safeDispatch: (() -> Unit) -> Unit = { action ->
        val now = android.os.SystemClock.elapsedRealtime()
        if (lastActionDispatchMs < 0L || now - lastActionDispatchMs > 300L) {
            lastActionDispatchMs = now
            onDismiss()
            action()
        }
    }

    val pushProgress by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = 0.84f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "drawerPushProgress"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Main app content scales & shifts cleanly with push motion (RTL-aware)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val effectiveProgress = (pushProgress * (1f - (kotlin.math.abs(animatedDragOffsetPx) / (size.width.coerceAtLeast(1f) * 0.85f)))).coerceIn(0f, 1f)
                    val scale = 1f - (0.05f * effectiveProgress)
                    scaleX = scale
                    scaleY = scale
                    translationX = size.width * 0.64f * effectiveProgress * signDir
                }
                .clip(RoundedCornerShape((22 * pushProgress).dp))
        ) {
            content()
        }

        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(tween(if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(if (reducedMotion) 0 else 190, easing = FastOutSlowInEasing))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DeepNavy.copy(alpha = 0.52f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onDismiss() }
                    .testTag("profile_drawer_scrim")
            )
        }

        AnimatedVisibility(
            visible = isOpen,
            enter = slideInHorizontally(
                animationSpec = if (reducedMotion) tween(0) else spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetX = { if (layoutDirection == LayoutDirection.Rtl) it else -it }
            ) + fadeIn(tween(if (reducedMotion) 0 else 210)),
            exit = slideOutHorizontally(
                animationSpec = if (reducedMotion) tween(0) else tween(200, easing = FastOutSlowInEasing),
                targetOffsetX = { if (layoutDirection == LayoutDirection.Rtl) it else -it }
            ) + fadeOut(tween(if (reducedMotion) 0 else 170))
        ) {
            val isPremium = account?.subscriptionStatus == "ACTIVE"
            val goal = NutritionGoal.fromRaw(account?.nutritionGoal)

            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 380.dp)
                    .graphicsLayer {
                        translationX = animatedDragOffsetPx
                    }
                    .pointerInput(layoutDirection) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val swipedOut = if (layoutDirection == LayoutDirection.Rtl) {
                                    dragOffsetPx > dismissThresholdPx
                                } else {
                                    dragOffsetPx < -dismissThresholdPx
                                }
                                if (swipedOut) {
                                    onDismiss()
                                }
                                dragOffsetPx = 0f
                            },
                            onDragCancel = { dragOffsetPx = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                val next = dragOffsetPx + dragAmount
                                dragOffsetPx = if (layoutDirection == LayoutDirection.Rtl) {
                                    next.coerceAtLeast(0f)
                                } else {
                                    next.coerceAtMost(0f)
                                }
                            }
                        )
                    }
                    .background(
                        Brush.verticalGradient(listOf(glass.bgTop, glass.bgMid, glass.bgBottom))
                    )
                    .border(
                        width = 1.dp,
                        color = glass.glassBorderTop.copy(alpha = 0.85f)
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .testTag("profile_push_drawer")
            ) {
                // Header: Avatar, Name, Verified Badge, Handle & Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(glass.accentSoft)
                                .border(1.5.dp, SkyBlue, CircleShape)
                                .clickable { safeDispatch(onChangeAvatar) },
                            contentAlignment = Alignment.Center
                        ) {
                            val drawerPhotoUrl = account?.photoUrl.orEmpty()
                            if (drawerPhotoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = drawerPhotoUrl,
                                    contentDescription = account?.displayName ?: "Profile",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = glass.accent, modifier = Modifier.size(28.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = account?.displayName?.ifBlank { "Nawashef" } ?: "Nawashef",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isPremium) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = "Premium",
                                        tint = SkyBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            val handle = if (account != null) {
                                NawashefHelpers.formatHandle(account.email, account.displayName, account.username)
                            } else ""
                            val goalLabel = if (isArabic) goal.arLabel else goal.enLabel
                            Text(
                                text = if (handle.isNotBlank()) "$handle • $goalLabel" else goalLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("drawer_close_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = if (isArabic) "إغلاق القائمة" else "Close drawer",
                            tint = glass.textPrimary
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = glass.glassBorderTop.copy(alpha = 0.5f), thickness = 0.7.dp)
                Spacer(Modifier.height(12.dp))

                // SECTION 1: الحساب الشخصي
                DrawerSectionHeader(
                    title = if (isArabic) "الحساب الشخصي" else "Personal Account",
                    testTag = "drawer_section_account"
                )
                DrawerRowItem(
                    index = 0,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.Edit,
                    title = if (isArabic) "تعديل الملف الشخصي" else "Edit Profile",
                    subtitle = if (isArabic) "الاسم، اسم المستخدم والبيانات الأساسية" else "Display name, @username & bio",
                    testTag = "drawer_edit_profile",
                    onClick = { safeDispatch(onEditProfile) }
                )
                DrawerRowItem(
                    index = 1,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.PhotoCamera,
                    title = if (isArabic) "تغيير الصورة الشخصية" else "Change Profile Photo",
                    subtitle = if (isArabic) "اختيار صورة جديدة من المعرض" else "Pick a new avatar from gallery",
                    testTag = "drawer_change_avatar",
                    onClick = { safeDispatch(onChangeAvatar) }
                )
                DrawerRowItem(
                    index = 2,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.CameraAlt,
                    title = if (isArabic) "تغيير صورة الغلاف" else "Change Cover Banner",
                    subtitle = if (isArabic) "تخصيص خلفية بطاقة الملف الشخصي" else "Customize profile header banner",
                    testTag = "drawer_change_cover",
                    onClick = { safeDispatch(onChangeCover) }
                )
                DrawerRowItem(
                    index = 3,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.ManageAccounts,
                    title = if (isArabic) "معلومات الحساب" else "Account Info",
                    subtitle = if (isArabic) "الإعدادات الكاملة وإدارة الحساب" else "Identity, body metrics & account controls",
                    testTag = "drawer_account_settings",
                    onClick = { safeDispatch(onOpenAccountSettings) }
                )

                DrawerSectionDivider()

                // SECTION 2: التفضيلات
                DrawerSectionHeader(
                    title = if (isArabic) "التفضيلات" else "Preferences",
                    testTag = "drawer_section_preferences"
                )
                DrawerRowItem(
                    index = 4,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.Tune,
                    title = if (isArabic) "التفضيلات الغذائية" else "Dietary Preferences",
                    subtitle = if (isArabic) "تحديث الاستبيان والأطعمة المفضلة" else "Questionnaire & favorite foods",
                    testTag = "drawer_dietary_preferences",
                    onClick = { safeDispatch(onOpenDietaryPreferences) }
                )
                val drawerAllergies = account?.allergies.orEmpty()
                DrawerRowItem(
                    index = 5,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.WarningAmber,
                    title = if (isArabic) "الحساسية والقيود الغذائية" else "Allergies & Restrictions",
                    subtitle = if (drawerAllergies.isEmpty()) {
                        if (isArabic) "لا توجد حساسيات محددة" else "None specified"
                    } else {
                        drawerAllergies.joinToString(", ")
                    },
                    testTag = "drawer_allergies",
                    onClick = { safeDispatch(onOpenAllergiesEditor) }
                )
                DrawerRowItem(
                    index = 6,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.Flag,
                    title = if (isArabic) "الأهداف الغذائية" else "Nutrition Goals",
                    subtitle = if (isArabic) {
                        "السعرات اليومية: ${account?.dailyCalorieTarget ?: 2000} kcal"
                    } else {
                        "Daily target: ${account?.dailyCalorieTarget ?: 2000} kcal"
                    },
                    testTag = "drawer_nutrition_goals",
                    onClick = { safeDispatch(onOpenNutritionGoals) }
                )
                DrawerRowItem(
                    index = 7,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.Notifications,
                    title = if (isArabic) "الإشعارات" else "Notifications",
                    subtitle = if (isArabic) "تذكيرات الماء والوجبات والمجتمع" else "Hydration, meals & community alerts",
                    testTag = "drawer_notifications",
                    onClick = { safeDispatch(onOpenNotifications) }
                )

                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isArabic) "اللغة" else "Language",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .testTag("drawer_language_chips")
                ) {
                    GlassChip("العربية", language == AppLanguage.ARABIC, onClick = { onLanguageChange(AppLanguage.ARABIC) })
                    GlassChip("English", language == AppLanguage.ENGLISH, onClick = { onLanguageChange(AppLanguage.ENGLISH) })
                    GlassChip(if (isArabic) "النظام" else "System", language == AppLanguage.SYSTEM, onClick = { onLanguageChange(AppLanguage.SYSTEM) })
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isArabic) "إعدادات الواجهة والمظهر" else "Interface & Theme",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .testTag("drawer_theme_chips")
                ) {
                    GlassChip(if (isArabic) "نهاري" else "Light", themeMode == ThemeMode.LIGHT, onClick = { onThemeChange(ThemeMode.LIGHT) })
                    GlassChip(if (isArabic) "ليلي" else "Dark", themeMode == ThemeMode.DARK, onClick = { onThemeChange(ThemeMode.DARK) })
                    GlassChip(if (isArabic) "تلقائي" else "System", themeMode == ThemeMode.SYSTEM, onClick = { onThemeChange(ThemeMode.SYSTEM) })
                }

                DrawerSectionDivider()

                // SECTION 3: إعدادات التطبيق
                DrawerSectionHeader(
                    title = if (isArabic) "إعدادات التطبيق" else "App Settings",
                    testTag = "drawer_section_app"
                )
                DrawerRowItem(
                    index = 8,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.DocumentScanner,
                    title = if (isArabic) "الماسح الذكي للوجبات" else "Smart Food Scanner",
                    subtitle = if (isArabic) "تحليل الصور والمكونات والملصقات" else "Analyze photos, ingredients & labels",
                    testTag = "drawer_scanner_settings",
                    onClick = { safeDispatch(onOpenScannerSettings) }
                )
                DrawerRowItem(
                    index = 9,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (isArabic) "المساعد الذكي شيفو" else "Shifo AI Assistant",
                    subtitle = if (isArabic) "إعدادات المحادثة والاقتراحات الذكية" else "Cooking chat & smart guidance",
                    testTag = "drawer_shifo_settings",
                    onClick = { safeDispatch(onOpenShifoHelp) }
                )
                DrawerRowItem(
                    index = 10,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.GraphicEq,
                    title = if (isArabic) "إعدادات الصوت" else "Voice Settings",
                    subtitle = if (isArabic) "صوت Gemini السحابي وبديل الجهاز" else "Gemini cloud voice & fallback",
                    testTag = "drawer_voice_settings",
                    onClick = { safeDispatch(onOpenVoiceSettings) }
                )
                DrawerRowItem(
                    index = 11,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.Shield,
                    title = if (isArabic) "الخصوصية والأمان وتصدير البيانات" else "Privacy, Security & Export",
                    subtitle = if (isArabic) "موافقة الذكاء الاصطناعي وتصدير JSON" else "AI consent, security & JSON export",
                    testTag = "drawer_privacy",
                    onClick = { safeDispatch(onOpenPrivacyAndExport) }
                )
                if (isAdmin) {
                    DrawerRowItem(
                        index = 12,
                        revealed = itemRevealActive,
                        icon = Icons.Rounded.AdminPanelSettings,
                        title = if (isArabic) "مركز الإدارة" else "Admin Center",
                        subtitle = if (isArabic) "إدارة البلاغات والإحصائيات" else "Moderation, stats & logs",
                        testTag = "drawer_admin_center",
                        accentOverride = SkyBlue,
                        onClick = { safeDispatch(onOpenAdminCenter) }
                    )
                }

                DrawerSectionDivider()

                // SECTION 4: الاشتراك
                DrawerSectionHeader(
                    title = if (isArabic) "الاشتراك" else "Subscription",
                    testTag = "drawer_section_subscription"
                )
                DrawerRowItem(
                    index = 13,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.WorkspacePremium,
                    title = if (isArabic) "حالة الاشتراك والمزايا" else "Nawashef Premium",
                    subtitle = if (isPremium) {
                        val activePlan = account?.subscriptionPlan.orEmpty()
                        if (isArabic) "اشتراك مفعّل ($activePlan) • إدارة الباقة" else "Active ($activePlan) • Manage plan"
                    } else {
                        if (isArabic) "الباقة المجانية • استعرض مزايا بريميوم" else "Free plan • View Premium benefits"
                    },
                    testTag = "drawer_subscription",
                    onClick = { safeDispatch(onOpenSubscription) }
                )

                DrawerSectionDivider()

                // SECTION 5: معلومات
                DrawerSectionHeader(
                    title = if (isArabic) "معلومات" else "Information",
                    testTag = "drawer_section_info"
                )
                DrawerRowItem(
                    index = 14,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.Info,
                    title = if (isArabic) "حول التطبيق" else "About Nawashef",
                    subtitle = if (isArabic) "الإصدار v$appVersion • منصة نواشف للتغذية" else "Version v$appVersion • Nawashef Platform",
                    testTag = "drawer_about_version",
                    onClick = { showAboutDialog = true }
                )
                DrawerRowItem(
                    index = 15,
                    revealed = itemRevealActive,
                    icon = Icons.Rounded.Gavel,
                    title = if (isArabic) "سياسة الخصوصية والشروط" else "Privacy Policy & Terms",
                    subtitle = if (isArabic) "الشفافية القانونية وحقوق الاستخدام" else "Legal notices & usage terms",
                    testTag = "drawer_legal_terms",
                    onClick = { safeDispatch(onOpenLegalInfo) }
                )
                DrawerRowItem(
                    index = 16,
                    revealed = itemRevealActive,
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    title = if (isArabic) "المساعدة والدعم" else "Help & Support",
                    subtitle = if (isArabic) "دليل Nawashef والتواصل المباشر" else "Guidance & direct support",
                    testTag = "drawer_help",
                    onClick = { showHelpDialog = true }
                )

                Spacer(Modifier.height(16.dp))
                GlassOutlinedButton(
                    text = if (isArabic) "تسجيل الخروج" else "Sign Out",
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    onClick = { safeDispatch(onSignOut) },
                    testTag = "drawer_sign_out_btn",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Nawashef v$appVersion • ${stringResource(id = R.string.yanson_copyright_notice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textSecondary.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_yanson_copyright")
                )
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text(if (isArabic) "المساعدة والدعم • Nawashef" else "Help & Support • Nawashef") },
            text = {
                Text(
                    if (isArabic) {
                        "• يمكنك تعديل تفضيلاتك الغذائية والحساسيات في أي وقت من القائمة الجانبية.\n" +
                            "• الماسح الذكي يقرأ الوجبات والملصقات الغذائية مع تنبيهات الحساسية.\n" +
                            "• للاستفسارات والدعم الفني: support@nawashef.app"
                    } else {
                        "• Update dietary preferences and allergies anytime from this menu.\n" +
                            "• Smart Scanner reads meal photos and nutrition labels with allergen warnings.\n" +
                            "• Direct support: support@nawashef.app"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showHelpDialog = false
                        safeDispatch(onOpenShifoHelp)
                    }
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isArabic) "اسأل شيفو" else "Ask Shifo")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text(if (isArabic) "حول Nawashef" else "About Nawashef") },
            text = {
                Text(
                    if (isArabic) {
                        "الإصدار: v$appVersion\nمنصة ذكية لاكتشاف الوصفات العربية والعالمية، تحليل الوجبات بالكاميرا، ومتابعة الأهداف الغذائية بمساعدة شيفو."
                    } else {
                        "Version: v$appVersion\nAn intelligent Arabic & global recipe discovery, meal scanning, and nutrition companion powered by Shifo AI."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAboutDialog = false
                        safeDispatch(onOpenLegalInfo)
                    }
                ) {
                    Text(if (isArabic) "الخصوصية والشروط" else "Privacy & Terms")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            }
        )
    }
}

@Composable
private fun DrawerSectionHeader(title: String, testTag: String) {
    val glass = LocalGlassColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = glass.accent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(testTag)
    )
}

@Composable
private fun DrawerSectionDivider() {
    val glass = LocalGlassColors.current
    Spacer(Modifier.height(8.dp))
    HorizontalDivider(color = glass.glassBorderTop.copy(alpha = 0.42f), thickness = 0.7.dp)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun DrawerRowItem(
    index: Int,
    revealed: Boolean,
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    accentOverride: Color? = null,
    onClick: () -> Unit
) {
    val glass = LocalGlassColors.current
    val reducedMotion = LocalReducedMotion.current
    val layoutDirection = LocalLayoutDirection.current
    var itemVisible by remember { mutableStateOf(reducedMotion) }

    LaunchedEffect(revealed) {
        if (revealed) {
            if (reducedMotion) {
                itemVisible = true
            } else {
                delay((index.coerceAtMost(8) * 24L))
                itemVisible = true
            }
        } else {
            itemVisible = reducedMotion
        }
    }

    val itemAlpha by animateFloatAsState(
        targetValue = if (itemVisible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220, easing = FastOutSlowInEasing),
        label = "drawerItemAlpha_$index"
    )
    val itemScale by animateFloatAsState(
        targetValue = if (itemVisible) 1f else 0.88f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "drawerItemScale_$index"
    )
    val itemSlidePx by animateFloatAsState(
        targetValue = if (itemVisible) 0f else if (layoutDirection == LayoutDirection.Rtl) 18f else -18f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "drawerItemSlide_$index"
    )

    val tint = accentOverride ?: glass.accent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                alpha = itemAlpha
                translationX = itemSlidePx
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .graphicsLayer {
                        scaleX = itemScale
                        scaleY = itemScale
                    }
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = glass.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = glass.textSecondary
        )
    }
}
