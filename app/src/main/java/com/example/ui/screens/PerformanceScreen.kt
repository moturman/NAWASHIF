package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import com.example.data.health.HealthConnectAvailability
import com.example.data.health.HealthConnectManager
import com.example.data.health.HealthConnectSnapshot
import com.example.data.model.DailyLog
import com.example.data.model.DiscoveryRecipe
import com.example.data.model.FavoritesAnalysisSummary
import com.example.data.model.ManualMealEstimate
import com.example.data.model.MealEntry
import com.example.data.model.MealType
import com.example.data.model.NawashefHelpers
import com.example.data.model.NutritionGoal
import com.example.data.model.RecipeCookingHelp
import com.example.data.model.SavedRecipe
import com.example.data.model.UserAccount
import com.example.ui.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassMacroBar
import com.example.ui.components.GlassSkeletonCard
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.NawashefDimensions
import com.example.ui.theme.NawashefPalette
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TurquoiseAccent
import com.example.ui.theme.TurquoiseBright
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun PerformanceScreen(
    userState: UiState<UserAccount?>,
    mealsState: UiState<List<MealEntry>>,
    dailyLogsState: UiState<List<DailyLog>>,
    savedRecipesState: UiState<List<SavedRecipe>>,
    favoritesAnalysisState: UiState<FavoritesAnalysisSummary>?,
    healthConnectState: HealthConnectSnapshot = HealthConnectSnapshot(),
    todayDateKey: String = "",
    shortcutSignal: Pair<Long, com.example.ui.components.NavShortcutAction>? = null,
    onAdjustWater: (Int, Int) -> Unit = { _, _ -> },
    onSendWaterReminder: () -> Unit = {},
    onAddManualMeal: (String, MealType, String, Int, Double, Double, Double) -> Unit = { _, _, _, _, _, _, _ -> },
    onAddManualMealWithIngredients: ((String, MealType, String, Int, Double, Double, Double, List<String>, String) -> Unit)? = null,
    onUpdateMeal: (MealEntry) -> Unit = {},
    onDeleteMeal: (String) -> Unit = {},
    onUpdateActiveMinutes: (Int) -> Unit = {},
    onLogWeight: (Double) -> Unit = {},
    onRefreshHealthConnect: () -> Unit = {},
    onNavigateToScanner: () -> Unit = {},
    onOpenFavoritesAnalysis: () -> Unit = {},
    onRunFavoritesAnalysis: (UserAccount, List<SavedRecipe>) -> Unit,
    onDeleteSavedRecipe: (String) -> Unit,
    onLogRecipeAsMeal: (SavedRecipe) -> Unit,
    recipeHelpState: UiState<RecipeCookingHelp>? = null,
    onAutoEstimateMeal: (suspend (String, String, MealType) -> Result<ManualMealEstimate>)? = null,
    onLoadRecipeHelp: (DiscoveryRecipe) -> Unit = {},
    onClearRecipeHelp: () -> Unit = {},
    onAskShifoAboutRecipe: ((DiscoveryRecipe) -> Unit)? = null
) {
    val glass = LocalGlassColors.current
    val isArabic = LocalIsArabic.current

    // 0 = Today Summary, 1 = Weekly Summary, 2 = Goals & Progress
    var selectedSectionTab by remember { mutableIntStateOf(0) }
    var showAddMealDialog by remember { mutableStateOf(false) }
    var editingMeal by remember { mutableStateOf<MealEntry?>(null) }
    var preselectedMealType by remember { mutableStateOf(MealType.LUNCH) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var showActivityDialog by remember { mutableStateOf(false) }
    var selectedDaysWindow by remember { mutableIntStateOf(7) }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        onRefreshHealthConnect()
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        onRefreshHealthConnect()
    }

    androidx.compose.runtime.LaunchedEffect(shortcutSignal) {
        when (shortcutSignal?.second) {
            com.example.ui.components.NavShortcutAction.PERF_DAILY -> {
                selectedDaysWindow = 1
                selectedSectionTab = 0
            }
            com.example.ui.components.NavShortcutAction.PERF_WEEKLY -> {
                selectedDaysWindow = 7
                selectedSectionTab = 1
            }
            com.example.ui.components.NavShortcutAction.PERF_MONTHLY -> {
                selectedDaysWindow = 30
                selectedSectionTab = 1
            }
            else -> Unit
        }
    }

    val account = (userState as? UiState.Success)?.data
    val meals = (mealsState as? UiState.Success)?.data.orEmpty()
    val dailyLogs = (dailyLogsState as? UiState.Success)?.data.orEmpty()
    val savedRecipes = (savedRecipesState as? UiState.Success)?.data.orEmpty()

    val effectiveTodayKey = remember(todayDateKey) {
        NawashefHelpers.normalizeDateKey(todayDateKey, NawashefHelpers.todayDateKey())
    }
    val todayMeals = remember(meals, effectiveTodayKey) {
        meals.filter { it.dateKey.trim() == effectiveTodayKey }
    }
    val todayLog = remember(dailyLogs, effectiveTodayKey) {
        dailyLogs.firstOrNull { it.dateKey == effectiveTodayKey }
    }
    val hasTodayMealLogs = todayMeals.isNotEmpty()
    val hasAnyLogs = meals.isNotEmpty() || dailyLogs.isNotEmpty()
    val hasWaterTarget = (account?.dailyWaterTargetCups ?: 0) > 0
    val hasCalorieTarget = (account?.dailyCalorieTarget ?: 0) > 0

    val todayWaterCups = todayLog?.waterCups ?: 0
    val todayActiveMinutes = todayLog?.activeMinutes ?: 0
    val consumedCalories = todayMeals.sumOf { it.calories }
    val consumedProtein = todayMeals.sumOf { it.proteinG }
    val consumedCarbs = todayMeals.sumOf { it.carbsG }
    val consumedFat = todayMeals.sumOf { it.fatG }
    val targetCal = account?.dailyCalorieTarget?.takeIf { it > 0 } ?: 0
    val waterTarget = account?.dailyWaterTargetCups?.takeIf { it > 0 } ?: 0
    val goal = NutritionGoal.fromRaw(account?.nutritionGoal)
    val burnedCalories = healthConnectState.activeCaloriesToday
    val stepsToday = healthConnectState.stepsToday
    val stepsGoal = 8000L

    val last7KeySet = remember(effectiveTodayKey) {
        NawashefHelpers.dateKeyRangeEndingAt(effectiveTodayKey, 7).toSet()
    }
    val last30KeySet = remember(effectiveTodayKey) {
        NawashefHelpers.dateKeyRangeEndingAt(effectiveTodayKey, 30).toSet()
    }

    val periodSummary = remember(effectiveTodayKey, selectedDaysWindow, meals, dailyLogs, targetCal, account?.weightKg) {
        NawashefHelpers.calculatePeriodPerformance(
            todayDateKey = effectiveTodayKey,
            daysWindow = selectedDaysWindow,
            meals = meals,
            dailyLogs = dailyLogs,
            targetCalories = if (targetCal > 0) targetCal else 2000,
            profileWeightKg = account?.weightKg
        )
    }

    val adherencePercent = remember(consumedCalories, targetCal, hasTodayMealLogs) {
        if (!hasTodayMealLogs || targetCal <= 0) null
        else {
            val ratio = consumedCalories.toDouble() / targetCal.toDouble()
            ((1.0 - kotlin.math.abs(1.0 - ratio).coerceIn(0.0, 1.0)) * 100.0).toInt()
        }
    }

    val insights = remember(periodSummary, consumedCalories, targetCal, todayWaterCups, waterTarget, goal, isArabic, hasAnyLogs) {
        if (!hasAnyLogs) emptyList()
        else NawashefHelpers.buildPerformanceInsights(
            summary = periodSummary,
            todayCalories = consumedCalories,
            targetCalories = if (targetCal > 0) targetCal else 2000,
            todayWaterCups = todayWaterCups,
            targetWaterCups = if (waterTarget > 0) waterTarget else 8,
            goal = goal,
            isArabic = isArabic
        )
    }

    val windowKeySet = when (selectedDaysWindow) {
        1 -> setOf(effectiveTodayKey)
        7 -> last7KeySet
        else -> last30KeySet
    }
    val periodMeals = remember(meals, windowKeySet) { meals.filter { it.dateKey in windowKeySet } }
    val totalProtein = periodMeals.sumOf { it.proteinG }
    val totalCarbs = periodMeals.sumOf { it.carbsG }
    val totalFat = periodMeals.sumOf { it.fatG }

    val mealsByType = remember(todayMeals) {
        todayMeals.groupBy { MealType.fromRaw(it.mealType) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("performance_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header matching the approved mockup
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isArabic) "أدائي" else "My Performance",
                    style = MaterialTheme.typography.headlineMedium,
                    color = glass.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        hasTodayMealLogs -> if (isArabic) "ملخص اليوم • ${todayMeals.size} وجبات مسجلة" else "Today • ${todayMeals.size} meals logged"
                        else -> if (isArabic) "ملخص اليوم" else "Today's summary"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary
                )
            }
        }

        // Compact Section Tabs: Today | Weekly | Goals
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(glass.glassSurface)
                    .border(1.dp, glass.border.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PerfDualTabPill(
                    label = if (isArabic) "اليوم" else "Today",
                    selected = selectedSectionTab == 0,
                    onClick = { selectedSectionTab = 0 },
                    testTag = "perf_tab_nutrition",
                    modifier = Modifier.weight(1f)
                )
                PerfDualTabPill(
                    label = if (isArabic) "الأسبوع" else "Weekly",
                    selected = selectedSectionTab == 1,
                    onClick = {
                        selectedSectionTab = 1
                        if (selectedDaysWindow == 1) selectedDaysWindow = 7
                    },
                    testTag = "perf_tab_activity",
                    modifier = Modifier.weight(1f)
                )
                PerfDualTabPill(
                    label = if (isArabic) "الأهداف" else "Goals",
                    selected = selectedSectionTab == 2,
                    onClick = { selectedSectionTab = 2 },
                    testTag = "perf_tab_goals",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (selectedSectionTab) {
            0 -> {
                if (mealsState is UiState.Error) {
                    item {
                        GlassCard(
                            elevated = false,
                            cornerRadius = NawashefDimensions.CardCornerRadius,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("perf_meals_error_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = glass.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isArabic) {
                                        "تعذّر مزامنة الوجبات حالياً. تحقق من الاتصال ثم حاول مجدداً."
                                    } else {
                                        "Could not sync meals right now. Check connection and retry."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.error
                                )
                            }
                        }
                    }
                }
                if (userState is UiState.Loading || mealsState is UiState.Loading) {
                    item { GlassSkeletonCard(height = 280.dp) }
                } else {
                    // 1. Hero Calorie Ring Card (matching HTML mockup + glass surface)
                    item {
                        GlassCard(
                            elevated = true,
                            cornerRadius = NawashefDimensions.CardCornerRadius,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("performance_daily_ring_card")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                PerformanceHeroCalorieRing(
                                    consumedCalories = consumedCalories,
                                    targetCalories = targetCal,
                                    hasCalorieTarget = hasCalorieTarget,
                                    hasTodayMealLogs = hasTodayMealLogs
                                )

                                Spacer(Modifier.height(18.dp))

                                // 3 separate pills: Goal | Consumed | Burned (never mixed!)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PerformanceHeroStatPill(
                                        label = if (isArabic) "الهدف" else "Goal",
                                        value = if (hasCalorieTarget) "%,d".format(targetCal) else "—",
                                        valueColor = glass.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PerformanceHeroStatPill(
                                        label = if (isArabic) "المتناول" else "Consumed",
                                        value = if (hasTodayMealLogs) "%,d".format(consumedCalories) else "0",
                                        valueColor = glass.chartGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PerformanceHeroStatPill(
                                        label = if (isArabic) "المحروق" else "Burned",
                                        value = burnedCalories?.let { "%,d".format(it) } ?: "—",
                                        valueColor = glass.accent,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(Modifier.height(12.dp))

                                if (hasTodayMealLogs) {
                                    Text(
                                        text = "P ${consumedProtein.toInt()}g • C ${consumedCarbs.toInt()}g • F ${consumedFat.toInt()}g",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.accent,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Text(
                                    text = if (isArabic) {
                                        "هدفك: ${goal.arLabel}"
                                    } else {
                                        "Goal: ${goal.enLabel}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }

                    // 2. Activity Today Card (Steps + Health Connect Link)
                    item {
                        val healthConnected = healthConnectState.hasPermissions
                        val stepsProgress = if (stepsToday != null) {
                            (stepsToday.toFloat() / stepsGoal.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        GlassCard(
                            elevated = false,
                            cornerRadius = NawashefDimensions.CardCornerRadius,
                            contentPadding = PaddingValues(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("perf_activity_today_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "نشاطي اليوم" else "Today's Activity",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.textPrimary
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (healthConnected) {
                                        glass.chartGreen.copy(alpha = 0.14f)
                                    } else {
                                        Color.Transparent
                                    },
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (healthConnected) glass.chartGreen.copy(alpha = 0.5f) else glass.border
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (healthConnected || healthConnectState.availability != HealthConnectAvailability.AVAILABLE) {
                                                onRefreshHealthConnect()
                                            } else {
                                                try {
                                                    healthPermissionLauncher.launch(HealthConnectManager.requiredPermissions)
                                                } catch (_: Exception) {
                                                    onRefreshHealthConnect()
                                                }
                                            }
                                        }
                                        .testTag("perf_health_connect_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (healthConnected) Icons.Rounded.Sync else Icons.Rounded.FavoriteBorder,
                                            contentDescription = null,
                                            tint = if (healthConnected) glass.chartGreen else glass.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = when {
                                                healthConnected -> if (isArabic) "مربوط • تحديث" else "Connected • Sync"
                                                else -> if (isArabic) "ربط تطبيق الصحة" else "Connect Health"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (healthConnected) glass.chartGreen else glass.accent,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stepsToday?.let { "%,d".format(it) } ?: "—",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = if (isArabic) "خطوة" else "steps",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = if (isArabic) "من %,d".format(stepsGoal) else "of %,d".format(stepsGoal),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.textSecondary,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            // Linear step progress bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(glass.border.copy(alpha = 0.65f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(stepsProgress)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(glass.accent)
                                )
                            }

                            if (!healthConnected && stepsToday == null) {
                                Text(
                                    text = if (isArabic) {
                                        "اربط Health Connect لعرض الخطوات والسعرات المحروقة الحقيقية دون أرقام تقديرية."
                                    } else {
                                        "Connect Health Connect to display real steps and burned calories."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.textSecondary,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            } else if ((healthConnectState.exerciseMinutesToday ?: 0) > 0 || todayActiveMinutes > 0) {
                                val shownMinutes = healthConnectState.exerciseMinutesToday ?: todayActiveMinutes
                                Text(
                                    text = if (isArabic) {
                                        "دقائق التمرين اليوم: $shownMinutes دقيقة"
                                    } else {
                                        "Exercise today: $shownMinutes min"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.chartGreen,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }

                    // 3. Today's Meals Card (4 clean rows: Breakfast, Lunch, Dinner, Snack)
                    item {
                        GlassCard(
                            elevated = false,
                            cornerRadius = NawashefDimensions.CardCornerRadius,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("perf_today_meals_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "وجبات اليوم" else "Today's Meals",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.textPrimary
                                )
                                TextButton(
                                    onClick = {
                                        preselectedMealType = MealType.LUNCH
                                        showAddMealDialog = true
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("perf_add_meal_button")
                                ) {
                                    Text(
                                        text = if (isArabic) "+ إضافة وجبة" else "+ Log meal",
                                        color = glass.accent,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(Modifier.height(4.dp))

                            val mealSlots = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER, MealType.SNACK)
                            mealSlots.forEachIndexed { index, slot ->
                                val slotMeals = mealsByType[slot].orEmpty()
                                val hasLogged = slotMeals.isNotEmpty()
                                val slotCalories = slotMeals.sumOf { it.calories }
                                val slotSubtitle = when {
                                    hasLogged -> slotMeals.joinToString(" • ") { it.title }
                                    else -> if (isArabic) "لم تُسجّل بعد" else "Not logged yet"
                                }

                                if (index > 0) {
                                    HorizontalDivider(
                                        color = glass.border.copy(alpha = 0.5f),
                                        thickness = 1.dp
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isArabic) slot.arLabel else slot.enLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = glass.textPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = slotSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (hasLogged) glass.textPrimary.copy(alpha = 0.85f) else glass.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (hasLogged) {
                                        Text(
                                            text = if (isArabic) "$slotCalories سعرة" else "$slotCalories kcal",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = glass.chartGreen,
                                            maxLines = 1
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            preselectedMealType = slot
                                            showAddMealDialog = true
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("perf_meal_slot_add_${slot.name.lowercase(Locale.ROOT)}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (hasLogged) glass.chartGreen.copy(alpha = 0.16f)
                                                    else glass.bgTop.copy(alpha = if (glass.isDark) 0.55f else 0.7f)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (hasLogged) glass.chartGreen.copy(alpha = 0.6f) else glass.border,
                                                    CircleShape
                                                )
                                        ) {
                                            Icon(
                                                imageVector = if (hasLogged) Icons.Rounded.Check else Icons.Rounded.Add,
                                                contentDescription = if (isArabic) "إضافة ${slot.arLabel}" else "Log ${slot.enLabel}",
                                                tint = if (hasLogged) glass.chartGreen else glass.accent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Compact delete chip row for logged today meals so users can remove any meal easily
                            if (todayMeals.isNotEmpty()) {
                                HorizontalDivider(
                                    color = glass.border.copy(alpha = 0.5f),
                                    thickness = 1.dp,
                                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    todayMeals.forEach { meal ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(glass.bgTop.copy(alpha = if (glass.isDark) 0.42f else 0.6f))
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = meal.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = glass.textPrimary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val typeLabel = MealType.fromRaw(meal.mealType).let {
                                                    if (isArabic) it.arLabel else it.enLabel
                                                }
                                                Text(
                                                    text = "$typeLabel • ${meal.calories} kcal • P ${meal.proteinG.toInt()}g • C ${meal.carbsG.toInt()}g • F ${meal.fatG.toInt()}g",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = glass.textSecondary
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { editingMeal = meal },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("perf_edit_meal_${meal.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Edit,
                                                        contentDescription = if (isArabic) "تعديل الوجبة" else "Edit meal",
                                                        tint = glass.accent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onDeleteMeal(meal.id) },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("perf_delete_meal_${meal.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = if (isArabic) "حذف الوجبة" else "Delete meal",
                                                        tint = glass.error,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Animated Water Cup Card (matching HTML mockup)
                    item {
                        val effectiveWaterTarget = if (hasWaterTarget) waterTarget else 8
                        GlassCard(
                            elevated = false,
                            cornerRadius = NawashefDimensions.CardCornerRadius,
                            contentPadding = PaddingValues(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("perf_water_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                AnimatedWaterGlassCup(
                                    currentCups = todayWaterCups,
                                    targetCups = effectiveWaterTarget
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) "الماء" else "Water",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = glass.textPrimary
                                        )
                                        IconButton(
                                            onClick = onSendWaterReminder,
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.NotificationsActive,
                                                contentDescription = if (isArabic) "تذكير الماء" else "Water reminder",
                                                tint = glass.accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = when {
                                            todayLog == null && todayWaterCups == 0 ->
                                                if (isArabic) "لم يُسجّل شرب الماء بعد" else "No water logged yet"
                                            hasWaterTarget ->
                                                if (isArabic) "$todayWaterCups من $waterTarget أكواب" else "$todayWaterCups of $waterTarget cups"
                                            else ->
                                                if (isArabic) "$todayWaterCups أكواب" else "$todayWaterCups cups"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.textSecondary
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IconButton(
                                        onClick = { onAdjustWater(todayWaterCups, -1) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("water_minus_btn")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(glass.bgTop.copy(alpha = if (glass.isDark) 0.55f else 0.7f))
                                                .border(1.dp, glass.border, CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Remove,
                                                contentDescription = if (isArabic) "إنقاص كوب ماء" else "Decrease water",
                                                tint = glass.textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onAdjustWater(todayWaterCups, 1) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("water_plus_btn")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(NawashefPalette.ButtonPrimary)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = if (isArabic) "إضافة كوب ماء" else "Add water cup",
                                                tint = NawashefPalette.OnButtonPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. Adherence & Weight Compact Dual Cards
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassCard(
                                elevated = false,
                                cornerRadius = NawashefDimensions.CardCornerRadius,
                                contentPadding = PaddingValues(14.dp),
                                onClick = { showActivityDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("perf_kpi_adherence")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = glass.chartGreen, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (isArabic) "الالتزام" else "Adherence",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.textSecondary
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = adherencePercent?.let { "$it%" } ?: "—",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = if (isArabic) {
                                        "السلسلة: ${periodSummary.currentStreakDays} يوم"
                                    } else {
                                        "Streak: ${periodSummary.currentStreakDays}d"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.chartGreen
                                )
                            }
                            GlassCard(
                                elevated = false,
                                cornerRadius = NawashefDimensions.CardCornerRadius,
                                contentPadding = PaddingValues(14.dp),
                                onClick = { showWeightDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("perf_kpi_activity")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Scale, contentDescription = null, tint = glass.gold, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (isArabic) "الوزن" else "Weight",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.textSecondary
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = periodSummary.latestWeightKg?.let { "$it kg" } ?: "—",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = if (isArabic) "اضغط للتحديث" else "Tap to log",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.accent
                                )
                            }
                        }
                    }

                    // 6. Full-Width Primary Scanner Button (matches HTML mockup CTA)
                    item {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(NawashefPalette.ButtonPrimary)
                                .clickable(onClick = onNavigateToScanner)
                                .testTag("perf_quick_scanner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = null,
                                    tint = NawashefPalette.OnButtonPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isArabic) "صوّر طبقك لتسجيل وجبة" else "Scan plate to log meal",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NawashefPalette.OnButtonPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                // Weekly / Monthly Summary Tab
                item {
                    PerformancePeriodSwitcher(
                        selectedDaysWindow = selectedDaysWindow,
                        isArabic = isArabic,
                        onSelectDaysWindow = { selectedDaysWindow = it }
                    )
                }
                if (!hasAnyLogs) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, tint = glass.accent, modifier = Modifier.size(34.dp))
                                Text(
                                    text = if (isArabic) "لا توجد سجلات أسبوعية بعد" else "No weekly records yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isArabic) {
                                        "سجّل وجباتك أو نشاطك لتظهر هنا تقارير الالتزام والاتجاهات الحقيقية."
                                    } else {
                                        "Log meals or activity to generate honest weekly adherence and trend charts."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    item {
                        PerformanceTrendAnalyticsCard(
                            summary = periodSummary,
                            targetCalories = if (targetCal > 0) targetCal else 2000,
                            isArabic = isArabic
                        )
                    }
                    item {
                        PerformanceConsistencyAndMacrosCard(
                            summary = periodSummary,
                            totalProtein = totalProtein,
                            totalCarbs = totalCarbs,
                            totalFat = totalFat,
                            isArabic = isArabic
                        )
                    }
                    if (insights.isNotEmpty()) {
                        item {
                            PerformanceInsightsCard(insights = insights, isArabic = isArabic)
                        }
                    }
                }
                item {
                    PerformanceHealthConnectCard(
                        snapshot = healthConnectState,
                        isArabic = isArabic,
                        onRequestPermissions = {
                            try {
                                healthPermissionLauncher.launch(HealthConnectManager.requiredPermissions)
                            } catch (_: Exception) {
                                onRefreshHealthConnect()
                            }
                        },
                        onSyncNow = onRefreshHealthConnect
                    )
                }
                item {
                    PerformanceActivityCard(
                        todayActiveMinutes = todayActiveMinutes,
                        summary = periodSummary,
                        isArabic = isArabic,
                        onQuickAddMinutes = { delta ->
                            onUpdateActiveMinutes((todayActiveMinutes + delta).coerceIn(0, 1440))
                        },
                        onOpenLogActivity = { showActivityDialog = true }
                    )
                }
                item {
                    PerformanceWeightCard(
                        summary = periodSummary,
                        dailyLogs = dailyLogs,
                        isArabic = isArabic,
                        onOpenLogWeight = { showWeightDialog = true }
                    )
                }
            }

            else -> {
                // Goals & Progress Tab (no age/height/allergies exposed!)
                item {
                    GlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, tint = TurquoiseBright)
                            Text(
                                text = if (isArabic) "الأهداف والتقدم" else "Goals & Progress",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        if (!hasCalorieTarget && !hasWaterTarget) {
                            Text(
                                text = if (isArabic) {
                                    "لم تحدد أهدافك اليومية بعد. أكمل تفضيلاتك الغذائية من ملفك الشخصي."
                                } else {
                                    "Daily targets are not set yet. Complete your nutrition preferences from your profile."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(glass.accentSoft.copy(alpha = 0.45f))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MetricMiniCol(if (isArabic) "الهدف" else "Goal", if (isArabic) goal.arLabel else goal.enLabel)
                                MetricMiniCol(if (isArabic) "السعرات" else "Calories", if (hasCalorieTarget) "$targetCal kcal" else "—")
                                MetricMiniCol(if (isArabic) "الماء" else "Water", if (hasWaterTarget) "$waterTarget cups" else "—")
                            }
                            Spacer(Modifier.height(10.dp))
                            GlassMacroBar(
                                label = if (isArabic) "الالتزام خلال ${selectedDaysWindow} أيام" else "${selectedDaysWindow}D Logging Consistency",
                                current = periodSummary.activeDaysCount.toDouble(),
                                target = selectedDaysWindow.coerceAtLeast(1),
                                unit = if (isArabic) " يوم" else "d",
                                color = SuccessGreen
                            )
                        }
                    }
                }
                item {
                    PerformanceNutritionHistoryCard(
                        meals = meals,
                        todayDateKey = effectiveTodayKey,
                        last7Keys = last7KeySet,
                        last30Keys = last30KeySet,
                        isArabic = isArabic,
                        onDeleteMeal = onDeleteMeal,
                        onEditMeal = { editingMeal = it }
                    )
                }
                item {
                    GlassCard(
                        elevated = true,
                        onClick = {
                            if (account != null && favoritesAnalysisState == null) {
                                onRunFavoritesAnalysis(account, savedRecipes)
                            }
                            onOpenFavoritesAnalysis()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("perf_open_favorites_analysis")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "تحليل الأنماط والتفضيلات" else "Nutrition Patterns Analysis",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (favoritesAnalysisState is UiState.Success) {
                                        favoritesAnalysisState.data.preferenceSummary
                                    } else if (isArabic) {
                                        "عرض الرسوم البيانية لأدائك وتناسق وجباتك ومطابخك"
                                    } else {
                                        "Visual charts of meal consistency and culinary patterns"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary,
                                    maxLines = 2
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = glass.accent)
                        }
                    }
                }
            }
        }
    }

    if (showAddMealDialog || editingMeal != null) {
        val targetEdit = editingMeal
        AddOrEditMealDialog(
            initialMeal = targetEdit,
            defaultSlot = preselectedMealType,
            isArabic = isArabic,
            onAutoEstimateMeal = onAutoEstimateMeal,
            onDismiss = {
                showAddMealDialog = false
                editingMeal = null
            },
            onSave = { title, type, serving, cal, pro, carbs, fat ->
                if (targetEdit != null) {
                    onUpdateMeal(
                        targetEdit.copy(
                            title = title,
                            mealType = type.name,
                            servingSize = serving,
                            calories = cal,
                            proteinG = pro,
                            carbsG = carbs,
                            fatG = fat
                        )
                    )
                } else {
                    onAddManualMeal(title, type, serving, cal, pro, carbs, fat)
                }
                showAddMealDialog = false
                editingMeal = null
            },
            onSaveWithIngredients = { title, type, serving, cal, pro, carbs, fat, ingredients, notes ->
                if (targetEdit != null) {
                    onUpdateMeal(
                        targetEdit.copy(
                            title = title,
                            mealType = type.name,
                            servingSize = serving,
                            calories = cal,
                            proteinG = pro,
                            carbsG = carbs,
                            fatG = fat,
                            notes = notes
                        )
                    )
                } else if (onAddManualMealWithIngredients != null) {
                    onAddManualMealWithIngredients(title, type, serving, cal, pro, carbs, fat, ingredients, notes)
                } else {
                    onAddManualMeal(title, type, serving, cal, pro, carbs, fat)
                }
                showAddMealDialog = false
                editingMeal = null
            }
        )
    }

    if (showWeightDialog) {
        LogWeightDialog(
            initialWeightKg = periodSummary.latestWeightKg ?: account?.weightKg,
            isArabic = isArabic,
            onDismiss = { showWeightDialog = false },
            onConfirm = { kg ->
                onLogWeight(kg)
                showWeightDialog = false
            }
        )
    }

    if (showActivityDialog) {
        LogActivityDialog(
            initialMinutes = todayActiveMinutes,
            isArabic = isArabic,
            onDismiss = { showActivityDialog = false },
            onConfirm = { mins ->
                onUpdateActiveMinutes(mins)
                showActivityDialog = false
            }
        )
    }
}

@Composable
private fun ExpandableKpiCard(
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    subtitle: String,
    expanded: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    expandedContent: @Composable () -> Unit
) {
    val glass = LocalGlassColors.current
    GlassCard(
        elevated = expanded,
        selectedGlow = expanded,
        onClick = onClick,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = glass.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = glass.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = glass.textPrimary,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                expandedContent()
            }
        }
    }
}

@Composable
private fun PerfDualTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) NawashefPalette.ButtonPrimary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) NawashefPalette.OnButtonPrimary else glass.textSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun MetricMiniCol(label: String, value: String) {
    val glass = LocalGlassColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = glass.textPrimary, fontWeight = FontWeight.Bold)
    }
}
