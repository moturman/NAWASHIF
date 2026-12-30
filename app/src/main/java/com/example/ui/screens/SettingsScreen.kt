package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.data.firebase.AdminDashboardStats
import com.example.data.firebase.signOutUser
import com.google.firebase.auth.auth
import com.example.data.local.NotificationHelper
import com.example.data.model.AdminRole
import com.example.data.model.AppLanguage
import com.example.data.model.AuditLog
import com.example.data.model.DietaryStyleOption
import com.example.data.model.FavoritesAnalysisSummary
import com.example.data.model.MealEntry
import com.example.data.model.ModerationReport
import com.example.data.model.NutritionGoal
import com.example.data.model.NutritionProfileEngine
import com.example.data.model.PRIMARY_OWNER_EMAIL
import com.example.data.model.PaymentTransaction
import com.example.data.model.SavedRecipe
import com.example.data.model.SubscriptionRecord
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import com.example.ui.UiState
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PureWhite

@Composable
fun SettingsScreen(
    account: UserAccount?,
    themeMode: ThemeMode,
    language: AppLanguage,
    reducedMotion: Boolean,
    isAdmin: Boolean,
    adminStats: AdminDashboardStats?,
    adminReports: List<ModerationReport>,
    adminAuditLogs: List<AuditLog>,
    adminTransactions: List<PaymentTransaction>,
    exportedJson: String?,
    onBack: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onSaveProfile: (UserAccount) -> Unit,
    onOpenEditPreferences: () -> Unit,
    onOpenSubscriptionScreen: () -> Unit,
    onExportData: () -> Unit,
    onClearExport: () -> Unit,
    onDeleteAccount: () -> Unit,
    onLoadAdminPanel: () -> Unit,
    onResolveReport: (ModerationReport, Boolean, String) -> Unit,
    adminRole: AdminRole = if (isAdmin) AdminRole.ADMIN else AdminRole.MEMBER,
    onOpenAdminCenter: (() -> Unit)? = null,
    onRefreshAdminClaims: (() -> Unit)? = null,
    onActivateOwnerBootstrap: ((String) -> Unit)? = null,
    onBeforeSignOut: suspend () -> Unit = {},
    meals: List<MealEntry> = emptyList(),
    savedRecipes: List<SavedRecipe> = emptyList(),
    subscription: SubscriptionRecord? = null,
    favoritesAnalysisState: UiState<FavoritesAnalysisSummary>? = null,
    onDeleteSavedRecipe: (String) -> Unit = {},
    onLogRecipeAsMeal: (SavedRecipe) -> Unit = {},
    onRunFavoritesAnalysis: (UserAccount, List<SavedRecipe>) -> Unit = { _, _ -> },
    onOpenFavoritesAnalysis: () -> Unit = {},
    onOpenPerformance: () -> Unit = {},
    onCheckUsername: (suspend (String) -> Result<Boolean>)? = null,
    reminderIntervalMinutes: Int = NotificationHelper.DEFAULT_REMINDER_INTERVAL_MINUTES,
    onReminderIntervalChange: (Int) -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { runCatching { CredentialManager.create(context) }.getOrNull() }
    val glass = LocalGlassColors.current
    val isArabic = LocalIsArabic.current

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showPrivacyControls by remember { mutableStateOf(false) }
    var showNotificationControls by remember { mutableStateOf(true) }
    var showAppearanceControls by remember { mutableStateOf(false) }
    var showSavedRecipesSheet by remember { mutableStateOf(false) }
    var showMealHistorySheet by remember { mutableStateOf(false) }
    var showLegalSheet by remember { mutableStateOf(false) }
    var showAdminSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showBootstrapDialog by remember { mutableStateOf(false) }
    var bootstrapSecretInput by remember { mutableStateOf("") }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (account != null) {
            onSaveProfile(account.copy(notificationsEnabled = granted))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Private Health & Measurements (moved here from Profile so it stays private behind Settings)
        if (account != null) {
            item {
                val goal = NutritionGoal.fromRaw(account.nutritionGoal)
                val dietStyle = DietaryStyleOption.fromRaw(account.dietaryStyle)
                val notSet = if (isArabic) "غير محدد" else "Not set"
                val ageText = account.age?.toString() ?: notSet
                val heightText = account.heightCm?.let { "${it.toInt()} ${if (isArabic) "سم" else "cm"}" } ?: notSet
                val weightText = account.weightKg?.let { "$it ${if (isArabic) "كغ" else "kg"}" } ?: notSet
                val analysisStatus = NutritionProfileEngine.analysisReasonLabel(account, isArabic)
                val lastAnalyzedFormatted = runCatching {
                    account.lastAnalyzedAt?.toDate()?.let { d ->
                        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(d)
                    }
                }.getOrNull() ?: notSet
                GlassCard(
                    elevated = true,
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "البيانات الصحية والقياسات (خاص 🔒)" else "Health & Measurements (Private 🔒)",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) "مرئي لك فقط داخل الإعدادات — لا يظهر في ملفك العام" else "Visible only to you inside Settings",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accent
                            )
                        }
                        TextButton(onClick = onOpenEditPreferences) {
                            Text(if (isArabic) "تعديل" else "Edit", color = glass.accent)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isArabic) {
                            "الهدف: ${goal.arLabel} • النظام: ${dietStyle.arLabel} • السعرات: ${account.dailyCalorieTarget} سعرة\n" +
                                "معدل الحرق الأساسي (BMR): ${account.bmr} • الاحتياج اليومي (TDEE): ${account.tdee} • الألياف: ${account.dailyFiberTargetG}g\n" +
                                "العمر: $ageText • الطول: $heightText • الوزن: $weightText\n" +
                                "الحساسية: ${account.allergies.joinToString().ifBlank { "لا يوجد" }}\n" +
                                "المفضلات: ${account.favoriteFoods.joinToString().ifBlank { "غير مسجل" }}\n" +
                                "حالة التحليل: $analysisStatus • آخر تحليل: $lastAnalyzedFormatted"
                        } else {
                            "Goal: ${goal.enLabel} • Style: ${dietStyle.enLabel} • Target: ${account.dailyCalorieTarget} kcal\n" +
                                "Basal Metabolic Rate (BMR): ${account.bmr} • Total Daily Needs (TDEE): ${account.tdee} • Fiber: ${account.dailyFiberTargetG}g\n" +
                                "Age: $ageText • Height: $heightText • Weight: $weightText\n" +
                                "Allergies: ${account.allergies.joinToString().ifBlank { "None" }}\n" +
                                "Favorites: ${account.favoriteFoods.joinToString().ifBlank { "Not set" }}\n" +
                                "Analysis: $analysisStatus • Last analyzed: $lastAnalyzedFormatted"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassOutlinedButton(
                            text = if (isArabic) "إعادة التحليل" else "Re-analyze",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = {
                                onRunFavoritesAnalysis(account, savedRecipes)
                                onOpenFavoritesAnalysis()
                            },
                            testTag = "profile_reanalyze_button",
                            modifier = Modifier.weight(1f)
                        )
                        GlassOutlinedButton(
                            text = if (isArabic) "تعديل التفضيلات" else "Edit Preferences",
                            icon = Icons.Rounded.Tune,
                            onClick = onOpenEditPreferences,
                            testTag = "profile_edit_preferences_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Library & Tools (moved from Profile to Settings)
            item {
                val isPremium = (subscription?.status ?: account.subscriptionStatus) == "ACTIVE"
                GlassCard(
                    elevated = true,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isArabic) "أدواتي وسجلاتي" else "Library & Tools",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                    SettingsRowItem(
                        icon = Icons.Rounded.Bookmark,
                        title = if (isArabic) "الوصفات المحفوظة" else "Saved Recipes",
                        subtitle = if (isArabic) "${savedRecipes.size} وصفة محفوظة" else "${savedRecipes.size} saved recipes",
                        testTag = "profile_saved_recipes_row",
                        onClick = { showSavedRecipesSheet = true }
                    )
                    HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 12.dp))
                    SettingsRowItem(
                        icon = Icons.Rounded.History,
                        title = if (isArabic) "سجل الوجبات" else "Meal History",
                        subtitle = if (isArabic) "${meals.size} وجبة مسجلة" else "${meals.size} logged meals",
                        testTag = "profile_meal_history_row",
                        onClick = { showMealHistorySheet = true }
                    )
                    HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 12.dp))
                    SettingsRowItem(
                        icon = Icons.Rounded.AutoAwesome,
                        title = if (isArabic) "تحليل المفضلات والتخصيص" else "Favorites Analysis",
                        subtitle = if (favoritesAnalysisState is UiState.Success) {
                            favoritesAnalysisState.data.preferenceSummary.take(46)
                        } else {
                            if (isArabic) "رسوم التفضيلات والمطابخ وتنبيهات الحساسية" else "Visual taste breakdown & suggestions"
                        },
                        testTag = "profile_favorites_row",
                        onClick = {
                            if (favoritesAnalysisState == null) {
                                onRunFavoritesAnalysis(account, savedRecipes)
                            }
                            onOpenFavoritesAnalysis()
                        }
                    )
                    HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 12.dp))
                    SettingsRowItem(
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        title = if (isArabic) "أدائي وتقدمي" else "My Performance",
                        subtitle = if (isArabic) "السعرات والوزن والنشاط (7 أيام / شهر)" else "Calories, weight, activity & 7D/30D",
                        testTag = "profile_analytics_row",
                        onClick = onOpenPerformance
                    )
                    HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 12.dp))
                    SettingsRowItem(
                        icon = Icons.Rounded.WorkspacePremium,
                        title = "Nawashef Premium",
                        subtitle = if (isPremium) {
                            val rawPlan = (subscription?.plan ?: account.subscriptionPlan).uppercase()
                            val planLabel = when (rawPlan) {
                                "YEARLY" -> if (isArabic) "سنوي" else "Yearly"
                                "MONTHLY" -> if (isArabic) "شهري" else "Monthly"
                                else -> if (isArabic) "مجاني" else "Free"
                            }
                            if (isArabic) "اشتراك مفعّل ($planLabel)" else "Active ($planLabel)"
                        } else {
                            if (isArabic) "1.5 دينار شهرياً أو 16 دينار سنوياً" else "1.5 JOD/mo or 16 JOD/yr"
                        },
                        testTag = "profile_billing_row",
                        onClick = onOpenSubscriptionScreen
                    )
                }
            }
        }

        // Mockup #6 grouped glass settings rows
        item {
            GlassCard(
                elevated = true,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(vertical = 6.dp, horizontal = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SettingsRowItem(
                    icon = Icons.Rounded.Person,
                    title = if (isArabic) "الحساب" else "Account",
                    subtitle = account?.email ?: if (isArabic) "تعديل الاسم والبيانات الشخصية" else "Edit display name & metrics",
                    testTag = "settings_account_row",
                    onClick = { if (account != null) showEditProfileDialog = true }
                )

                HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 12.dp))

                SettingsRowItem(
                    icon = Icons.Rounded.Lock,
                    title = if (isArabic) "الخصوصية" else "Privacy",
                    subtitle = if (isArabic) "موافقة الذكاء الاصطناعي والسياسات" else "AI health consent, policies & terms",
                    testTag = "settings_privacy_row",
                    onClick = { showPrivacyControls = !showPrivacyControls }
                )

                AnimatedVisibility(visible = showPrivacyControls && account != null) {
                    if (account != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettingsToggleRow(
                                label = if (isArabic) "مشاركة الحساسيات والحالات الصحية مع شيفو والماسح" else "Share allergies & health goals with AI",
                                checked = account.allowHealthDataInAi,
                                onCheckedChange = { onSaveProfile(account.copy(allowHealthDataInAi = it)) }
                            )
                            Text(
                                text = if (isArabic) {
                                    "يمكنك التحكم في الإشعارات وتكرار التذكير من قسم «الإشعارات والتذكيرات» أدناه."
                                } else {
                                    "Manage notifications and reminder frequency under Notifications & Reminders below."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textSecondary
                            )
                            GlassOutlinedButton(
                                text = if (isArabic) "عرض سياسة الخصوصية والشروط" else "View Privacy Policy & Terms",
                                onClick = { showLegalSheet = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 12.dp))

                val notificationsActive = account?.notificationsEnabled ?: true
                SettingsRowItem(
                    icon = Icons.Rounded.NotificationsActive,
                    title = if (isArabic) "الإشعارات والتذكيرات" else "Notifications & Reminders",
                    subtitle = if (!notificationsActive) {
                        if (isArabic) "متوقفة مؤقتاً • فعّلها لاستلام التذكيرات" else "Paused • Enable to receive reminders"
                    } else if (isArabic) {
                        "كل $reminderIntervalMinutes دقائق • قابل للتعديل من إعدادات الهاتف"
                    } else {
                        "Every $reminderIntervalMinutes min • Customizable in Phone Settings"
                    },
                    testTag = "settings_notifications_row",
                    onClick = { showNotificationControls = !showNotificationControls }
                )

                AnimatedVisibility(visible = showNotificationControls) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (account != null) {
                            SettingsToggleRow(
                                label = if (isArabic) "تفعيل الإشعارات" else "Enable Notifications",
                                checked = account.notificationsEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSaveProfile(account.copy(notificationsEnabled = enabled))
                                    }
                                }
                            )
                            SettingsToggleRow(
                                label = if (isArabic) "تذكير شرب الماء" else "Water Reminders",
                                checked = account.waterRemindersEnabled && notificationsActive,
                                onCheckedChange = {
                                    if (notificationsActive) onSaveProfile(account.copy(waterRemindersEnabled = it))
                                }
                            )
                            SettingsToggleRow(
                                label = if (isArabic) "تذكير تسجيل الوجبات" else "Meal Reminders",
                                checked = account.mealRemindersEnabled && notificationsActive,
                                onCheckedChange = {
                                    if (notificationsActive) onSaveProfile(account.copy(mealRemindersEnabled = it))
                                }
                            )
                        }
                        Text(
                            text = if (!notificationsActive) {
                                if (isArabic) "تكرار التذكير (معطّل لأن الإشعارات متوقفة):" else "Reminder interval (disabled while notifications are off):"
                            } else {
                                if (isArabic) "تكرار التذكير التلقائي:" else "Automatic reminder interval:"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NotificationHelper.supportedIntervalsMinutes.forEach { mins ->
                                val label = when (mins) {
                                    5 -> if (isArabic) "5 د" else "5m"
                                    15 -> if (isArabic) "15 د" else "15m"
                                    30 -> if (isArabic) "30 د" else "30m"
                                    60 -> if (isArabic) "ساعة" else "1h"
                                    else -> if (isArabic) "ساعتان" else "2h"
                                }
                                GlassChip(
                                    label = label,
                                    selected = reminderIntervalMinutes == mins,
                                    enabled = notificationsActive,
                                    onClick = { onReminderIntervalChange(mins) },
                                    modifier = Modifier.testTag("notif_interval_$mins")
                                )
                            }
                        }
                        Text(
                            text = if (isArabic) {
                                "ملاحظة: قد يؤخر نظام Android (وضع توفير الطاقة / Doze) إشعارات كل 5 دقائق عند إغلاق الشاشة لتوفير البطارية. يمكنك تعديل إعدادات البطارية والإشعارات من إعدادات الهاتف."
                            } else {
                                "Note: Android Doze and battery optimization may defer 5-minute alarms when the screen is off. You can adjust battery and notification settings in Phone Settings."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary
                        )
                        GlassOutlinedButton(
                            text = if (isArabic) "تعديل من إعدادات الهاتف" else "Open Phone Notification Settings",
                            icon = Icons.Rounded.NotificationsActive,
                            onClick = { NotificationHelper.openSystemNotificationSettings(context) },
                            testTag = "open_phone_notification_settings_btn",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 12.dp))

                SettingsRowItem(
                    icon = Icons.Rounded.FavoriteBorder,
                    title = if (isArabic) "إعداد التفضيلات" else "Preferences Setup",
                    subtitle = if (isArabic) "الأهداف والنظام الغذائي والحساسية" else "Goals, diet style, allergies & favorites",
                    testTag = "settings_preferences_row",
                    onClick = onOpenEditPreferences
                )

                HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 12.dp))

                SettingsRowItem(
                    icon = Icons.Rounded.CreditCard,
                    title = if (isArabic) "إعدادات الدفع" else "Payment Settings",
                    subtitle = if (isArabic) "اشتراك Nawashef Premium عبر Google Play" else "Nawashef Premium billing via Google Play",
                    testTag = "settings_payment_row",
                    onClick = onOpenSubscriptionScreen
                )

                HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 12.dp))

                SettingsRowItem(
                    icon = Icons.Rounded.Tune,
                    title = if (isArabic) "المظهر واللغة وإمكانية الوصول" else "Appearance, Language & Motion",
                    subtitle = if (isArabic) "الوضع الليلي واللغة وتقليل الحركة" else "Theme mode, language & reduced motion",
                    testTag = "settings_appearance_row",
                    onClick = { showAppearanceControls = !showAppearanceControls }
                )

                AnimatedVisibility(visible = showAppearanceControls) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(if (isArabic) "الوضع الليلي / النهاري" else "Theme Mode", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassChip(if (isArabic) "تلقائي" else "System", themeMode == ThemeMode.SYSTEM, onClick = { onThemeChange(ThemeMode.SYSTEM) })
                            GlassChip(if (isArabic) "نهاري" else "Light", themeMode == ThemeMode.LIGHT, onClick = { onThemeChange(ThemeMode.LIGHT) })
                            GlassChip(if (isArabic) "ليلي" else "Dark", themeMode == ThemeMode.DARK, onClick = { onThemeChange(ThemeMode.DARK) })
                        }
                        Text(if (isArabic) "اللغة" else "Language", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassChip("العربية", language == AppLanguage.ARABIC, onClick = { onLanguageChange(AppLanguage.ARABIC) })
                            GlassChip("English", language == AppLanguage.ENGLISH, onClick = { onLanguageChange(AppLanguage.ENGLISH) })
                            GlassChip(if (isArabic) "النظام" else "System", language == AppLanguage.SYSTEM, onClick = { onLanguageChange(AppLanguage.SYSTEM) })
                        }
                        SettingsToggleRow(
                            label = if (isArabic) "تقليل الحركة (Reduced Motion)" else "Reduced Motion",
                            checked = reducedMotion,
                            onCheckedChange = onReducedMotionChange
                        )
                    }
                }

                HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 12.dp))

                SettingsRowItem(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    title = if (isArabic) "المساعدة والدعم" else "Help & Support",
                    subtitle = if (isArabic) "الأسئلة الشائعة والتواصل مع فريق الدعم" else "FAQ, privacy links & support contact",
                    testTag = "settings_help_support_row",
                    onClick = { showHelpDialog = true }
                )

                HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 12.dp))

                SettingsRowItem(
                    icon = Icons.Rounded.Download,
                    title = if (isArabic) "تنزيل المعلومات" else "Download Information",
                    subtitle = if (isArabic) "تصدير ملف بياناتك بصيغة JSON" else "Export all account records as JSON",
                    testTag = "settings_export_row",
                    onClick = onExportData
                )

                HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 12.dp))

                SettingsRowItem(
                    icon = Icons.Rounded.DeleteOutline,
                    title = if (isArabic) "حذف الحساب" else "Delete Account",
                    subtitle = if (isArabic) "حذف الحساب وجميع السجلات نهائياً" else "Permanently delete profile and logs",
                    iconTint = glass.error,
                    titleTint = glass.error,
                    testTag = "settings_delete_account_row",
                    onClick = { showDeleteConfirm = true }
                )
            }
        }

        if (adminRole.canAccessAdminCenter) {
            item {
                GlassActionButton(
                    text = if (isArabic) {
                        "مركز إدارة نواشف (${adminRole.arLabel})"
                    } else {
                        "Nawashef Admin Center (${adminRole.enLabel})"
                    },
                    icon = Icons.Rounded.AdminPanelSettings,
                    containerColor = NavyBlue,
                    onClick = { onOpenAdminCenter?.invoke() ?: run { showAdminSheet = true } },
                    testTag = "settings_open_admin_center_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else if (
            account?.email?.equals(PRIMARY_OWNER_EMAIL, ignoreCase = true) == true &&
            (onRefreshAdminClaims != null || onActivateOwnerBootstrap != null)
        ) {
            item {
                GlassCard(
                    selectedGlow = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_owner_claim_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = glass.accent)
                        Text(
                            text = if (isArabic) "تفعيل صلاحية المالك (Server Claim)" else "Owner Admin Claim Verification",
                            style = MaterialTheme.typography.titleSmall,
                            color = glass.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isArabic) {
                            "يتم التحقق من صلاحية المالك حصراً عبر Firebase Custom Claims على الخادم."
                        } else {
                            "Admin access requires a server-issued Firebase Custom Claim. Refresh token or verify owner secret."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onRefreshAdminClaims != null) {
                            GlassOutlinedButton(
                                text = if (isArabic) "تحديث الجلسة" else "Refresh Claims",
                                icon = Icons.Rounded.Refresh,
                                onClick = onRefreshAdminClaims,
                                testTag = "settings_refresh_claims_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (onActivateOwnerBootstrap != null) {
                            GlassActionButton(
                                text = if (isArabic) "تفعيل الصلاحية" else "Activate Owner",
                                icon = Icons.Rounded.Key,
                                containerColor = NavyBlue,
                                onClick = {
                                    bootstrapSecretInput = ""
                                    showBootstrapDialog = true
                                },
                                testTag = "settings_owner_bootstrap_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Mockup #6 Coral/Rose full-width "تسجيل الخروج" CTA
        item {
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val cm = credentialManager ?: runCatching { CredentialManager.create(context) }.getOrNull()
                    if (cm != null) {
                        signOutUser(cm, scope, onBeforeSignOut = onBeforeSignOut)
                    } else {
                        runCatching { com.google.firebase.Firebase.auth.signOut() }
                    }
                },
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = glass.error.copy(alpha = 0.14f),
                    contentColor = glass.error
                ),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .border(1.dp, glass.error.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isArabic) "تسجيل الخروج" else "Sign Out",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item {
            Text(
                text = stringResource(id = R.string.yanson_copyright_notice),
                style = MaterialTheme.typography.labelSmall,
                color = glass.textSecondary.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 8.dp)
                    .testTag("settings_yanson_copyright")
            )
        }
    }

    if (showEditProfileDialog && account != null) {
        EditProfileDialog(
            account = account,
            isArabic = isArabic,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onSaveProfile(updated)
                showEditProfileDialog = false
            },
            onCheckUsername = onCheckUsername
        )
    }

    if (showSavedRecipesSheet) {
        SavedRecipesBottomSheet(
            recipes = savedRecipes,
            isArabic = isArabic,
            onLogRecipeAsMeal = { recipe ->
                onLogRecipeAsMeal(recipe)
                showSavedRecipesSheet = false
            },
            onDeleteRecipe = onDeleteSavedRecipe,
            onSelectRecipe = { showSavedRecipesSheet = false },
            onDismiss = { showSavedRecipesSheet = false }
        )
    }

    if (showMealHistorySheet) {
        MealHistoryBottomSheet(
            meals = meals,
            isArabic = isArabic,
            onDismiss = { showMealHistorySheet = false }
        )
    }

    if (showLegalSheet) {
        LegalAndPrivacyBottomSheet(isArabic = isArabic, onDismiss = { showLegalSheet = false })
    }

    if (showAdminSheet && adminRole.canAccessAdminCenter) {
        AdminDashboardSheet(
            isArabic = isArabic,
            stats = adminStats,
            reports = adminReports,
            auditLogs = adminAuditLogs,
            transactions = adminTransactions,
            onLoadData = onLoadAdminPanel,
            onResolveReport = onResolveReport,
            onDismiss = { showAdminSheet = false }
        )
    }

    if (showBootstrapDialog) {
        AlertDialog(
            onDismissRequest = { showBootstrapDialog = false },
            title = { Text(if (isArabic) "تفعيل صلاحية المالك" else "Activate Owner Claim") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) {
                            "أدخل رمز تفعيل الخادم (ADMIN_BOOTSTRAP_SECRET) لإصدار مطالبة SUPER_ADMIN."
                        } else {
                            "Enter server ADMIN_BOOTSTRAP_SECRET to issue the SUPER_ADMIN Custom Claim."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                    OutlinedTextField(
                        value = bootstrapSecretInput,
                        onValueChange = { bootstrapSecretInput = it },
                        label = { Text(if (isArabic) "رمز الخادم" else "Bootstrap Secret") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_bootstrap_secret_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = bootstrapSecretInput.isNotBlank(),
                    onClick = {
                        val secret = bootstrapSecretInput.trim()
                        showBootstrapDialog = false
                        onActivateOwnerBootstrap?.invoke(secret)
                    },
                    modifier = Modifier.testTag("settings_bootstrap_confirm_button")
                ) {
                    Text(if (isArabic) "تفعيل" else "Activate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBootstrapDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    if (!exportedJson.isNullOrBlank()) {
        ExportedDataDialog(jsonText = exportedJson, isArabic = isArabic, onDismiss = onClearExport)
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isArabic) "تأكيد حذف الحساب" else "Confirm Account Deletion") },
            text = {
                Text(
                    if (isArabic) {
                        "سيتم حذف ملفك الشخصي ووجباتك وسجلاتك ووصفاتك ومنشوراتك بشكل دائم عبر الخادم."
                    } else {
                        "Your profile, meals, hydration logs, recipes, and posts will be permanently deleted server-side."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    }
                ) {
                    Text(if (isArabic) "حذف نهائي" else "Delete", color = glass.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text(if (isArabic) "المساعدة والدعم" else "Help & Support", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) {
                            "• هل السعرات دقيقة تماماً؟\nالقيم الغذائية في الماسح هي تقديرات ذكية، وفي الوصفات المرفقة نوضح مصدر كل قيمة وحالة المراجعة.\n\n" +
                                "• لماذا تتوقف الإشعارات أحياناً؟\nنظام Android (وضع Doze) قد يؤجل التذكيرات عند إغلاق الشاشة لتوفير البطارية.\n\n" +
                                "• لإدارة الاشتراك أو الاسترجاع:\nافتح صفحة الاشتراك أو اشتراكات Google Play."
                        } else {
                            "• Are calorie scans exact?\nAI scan results are estimates; bundled recipes clearly show source and verification status.\n\n" +
                                "• Why are reminders delayed?\nAndroid Doze mode may defer background alarms when the screen is off.\n\n" +
                                "• Billing & refunds:\nManage directly from the Subscription screen or Google Play Subscriptions."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textPrimary
                    )
                    GlassOutlinedButton(
                        text = if (isArabic) "سياسة الخصوصية والشروط" else "Privacy Policy & Terms",
                        onClick = {
                            showHelpDialog = false
                            showLegalSheet = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showHelpDialog = false
                        val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:support@nawashef.app")
                            putExtra(Intent.EXTRA_SUBJECT, "Nawashef Support")
                        }
                        runCatching { context.startActivity(mailIntent) }
                    }
                ) {
                    Text(if (isArabic) "مراسلة الدعم" else "Email Support")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            }
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    iconTint: androidx.compose.ui.graphics.Color? = null,
    titleTint: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit
) {
    val glass = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background((iconTint ?: glass.accent).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint ?: glass.accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = titleTint ?: glass.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = glass.textSecondary
        )
    }
}

@Composable
private fun SettingsToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val glass = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = glass.textPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
