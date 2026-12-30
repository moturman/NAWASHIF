package com.example.ui.screens

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.AllergenDetector
import com.example.data.model.CommunityPost
import com.example.data.model.DailyLog
import com.example.data.model.DiscoverGoalFilter
import com.example.data.model.DiscoveryRecipe
import com.example.data.model.FavoritesAnalysisSummary
import com.example.data.model.FoodCategoryFilter
import com.example.data.model.FoodIngredientItem
import com.example.data.model.GlobalCuisine
import com.example.data.model.HomeDiscoveryEngine
import com.example.data.model.ManualMealEstimate
import com.example.data.model.MealEntry
import com.example.data.model.MealType
import com.example.data.model.NawashefDiscoveryCatalog
import com.example.data.model.PublicProfile
import com.example.data.model.RecipeCookingHelp
import com.example.data.model.RecipeCuisineRegion
import com.example.data.model.RecipeLibraryEngine
import com.example.data.model.RecipeReview
import com.example.data.model.SavedRecipe
import com.example.data.model.UserAccount
import com.example.data.model.toDiscoveryRecipe
import com.example.ui.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.components.GlassSkeletonCard
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    userState: UiState<UserAccount?>,
    savedRecipesState: UiState<List<SavedRecipe>>,
    communityPostsState: UiState<List<CommunityPost>> = UiState.Success(emptyList()),
    publicProfilesState: UiState<List<PublicProfile>> = UiState.Success(emptyList()),
    mealsState: UiState<List<MealEntry>> = UiState.Success(emptyList()),
    dailyLogsState: UiState<List<DailyLog>> = UiState.Success(emptyList()),
    favoritesAnalysisState: UiState<FavoritesAnalysisSummary>? = null,
    recipeHelpState: UiState<RecipeCookingHelp>? = null,
    todayDateKey: String = "",
    isGuest: Boolean = false,
    onRequestSignIn: () -> Unit = {},
    onAdjustWater: (Int, Int) -> Unit = { _, _ -> },
    onAddManualMeal: (String, MealType, String, Int, Double, Double, Double) -> Unit = { _, _, _, _, _, _, _ -> },
    onAutoEstimateMeal: (suspend (String, String, MealType) -> Result<ManualMealEstimate>)? = null,
    onUpdateMeal: (MealEntry) -> Unit = {},
    onDeleteMeal: (String) -> Unit = {},
    onSaveDiscoveryRecipe: (DiscoveryRecipe) -> Unit = {},
    onLogDiscoveryRecipe: (DiscoveryRecipe) -> Unit = {},
    observeRecipeReviews: (String) -> Flow<List<RecipeReview>> = { flowOf(emptyList()) },
    onSubmitRecipeReview: (recipeId: String, rating: Int, comment: String) -> Unit = { _, _, _ -> },
    onStartCooking: (DiscoveryRecipe, Int) -> Unit = { _, _ -> },
    onLoadRecipeHelp: (DiscoveryRecipe) -> Unit = {},
    onClearRecipeHelp: () -> Unit = {},
    onAskShifoAboutRecipe: ((DiscoveryRecipe) -> Unit)? = null,
    onOpenGlobalSearch: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onNavigateToScanner: () -> Unit,
    onNavigateToShifo: () -> Unit,
    onNavigateToPerformance: () -> Unit,
    onNavigateToCommunity: () -> Unit = {},
    onNavigateToFavoritesAnalysis: () -> Unit = {},
    onNavigateToSubscription: () -> Unit = {},
    onOpenNotifications: () -> Unit = {}
) {
    val glass = LocalGlassColors.current
    val isArabic = LocalIsArabic.current
    val listState = rememberLazyListState()
    val homeContext = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val refreshScope = rememberCoroutineScope()
    val pullRefreshState = rememberPullToRefreshState()

    val account = (userState as? UiState.Success)?.data
    val savedRecipes = (savedRecipesState as? UiState.Success)?.data.orEmpty()
    val savedTitleSet = remember(savedRecipes) { savedRecipes.map { it.title.lowercase() }.toSet() }
    val userAllergies = account?.allergies.orEmpty()

    var selectedGoalFilter by remember { mutableStateOf(DiscoverGoalFilter.ALL) }
    var selectedCategoryFilter by remember { mutableStateOf(FoodCategoryFilter.ALL) }
    var selectedCuisineRegion by remember { mutableStateOf(RecipeCuisineRegion.ALL) }
    var selectedRecipeForSheet by remember { mutableStateOf<DiscoveryRecipe?>(null) }
    var selectedCuisineForSheet by remember { mutableStateOf<GlobalCuisine?>(null) }
    var selectedIngredientForSheet by remember { mutableStateOf<FoodIngredientItem?>(null) }
    var showRecipesCatalogSheet by remember { mutableStateOf(false) }
    var catalogInitialCategory by remember { mutableStateOf(FoodCategoryFilter.ALL) }
    var showSavedFavoritesSheet by remember { mutableStateOf(false) }
    var mealDialogState by remember { mutableStateOf<Pair<MealEntry?, MealType>?>(null) }

    val initialCoreCatalog = remember(homeContext, userAllergies) {
        (RecipeLibraryEngine.peekUserDisplayableCatalog()
            ?: NawashefDiscoveryCatalog.allRecipes.filterNot { it.isQuarantinedSource })
            .filter { AllergenDetector.isSafeForUser(it, userAllergies) }
    }
    var fullSafeCatalog by remember(userAllergies) { mutableStateOf(initialCoreCatalog) }
    var isCatalogLoading by remember { mutableStateOf(initialCoreCatalog.isEmpty()) }
    var isRefreshing by remember { mutableStateOf(false) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var isOffline by remember { mutableStateOf(!isHomeNetworkAvailable(homeContext)) }
    var lastUpdatedEpochMs by remember { mutableLongStateOf(if (initialCoreCatalog.isNotEmpty()) System.currentTimeMillis() else 0L) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var recentlyShownIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var viewedRecipeIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val performRefresh: (isManual: Boolean) -> Unit = remember(homeContext, userAllergies, isArabic) {
        { isManual ->
            if (!isRefreshing) {
                refreshScope.launch {
                    if (isManual) isRefreshing = true
                    else if (fullSafeCatalog.isEmpty()) isCatalogLoading = true
                    catalogError = null
                    isOffline = !isHomeNetworkAvailable(homeContext)
                    try {
                        val loaded = withContext(Dispatchers.IO) {
                            RecipeLibraryEngine.getUserDisplayableCatalog(homeContext)
                                .filter { AllergenDetector.isSafeForUser(it, userAllergies) }
                        }
                        if (isManual) {
                            // Capture currently displayed top recipes so refresh surfaces fresh diversity
                            recentlyShownIds = (recentlyShownIds + fullSafeCatalog.take(8).map { it.id })
                                .toList()
                                .takeLast(HomeDiscoveryEngine.MAX_RECENT_HISTORY)
                                .toSet()
                            refreshNonce += 1
                            // Brief visual beat so Pull-to-Refresh indicator is clearly perceivable
                            delay(240L)
                        }
                        fullSafeCatalog = loaded
                        lastUpdatedEpochMs = System.currentTimeMillis()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        catalogError = if (isArabic) {
                            "تعذر تحديث الوصفات الآن. اسحب للتحديث أو أعد المحاولة."
                        } else {
                            "Could not refresh recipes right now. Pull down or retry."
                        }
                    } finally {
                        isRefreshing = false
                        isCatalogLoading = false
                    }
                }
            }
        }
    }

    LaunchedEffect(homeContext, userAllergies) {
        performRefresh(false)
    }

    // Lifecycle-aware refresh on returning to foreground ONLY when data is stale
    DisposableEffect(lifecycleOwner, lastUpdatedEpochMs) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isOffline = !isHomeNetworkAvailable(homeContext)
                if (HomeDiscoveryEngine.shouldRefreshOnResume(lastUpdatedEpochMs, System.currentTimeMillis())) {
                    performRefresh(false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val categoryCounts = remember(fullSafeCatalog) {
        buildMap {
            put(FoodCategoryFilter.ALL, fullSafeCatalog.size)
            FoodCategoryFilter.entries
                .filter { it != FoodCategoryFilter.ALL }
                .forEach { cat ->
                    put(cat, fullSafeCatalog.count { it.category == cat })
                }
        }
    }

    val diversifiedAllSafe = remember(
        fullSafeCatalog,
        account?.nutritionGoal,
        account?.preferredCuisines,
        account?.favoriteFoods,
        savedRecipes,
        recentlyShownIds,
        viewedRecipeIds,
        refreshNonce
    ) {
        HomeDiscoveryEngine.diversifyRecipes(
            recipes = fullSafeCatalog,
            account = account,
            savedRecipes = savedRecipes,
            recentlyShownIds = recentlyShownIds,
            viewedRecipeIds = viewedRecipeIds,
            refreshSeed = refreshNonce
        )
    }

    val safeFilteredRecipes = remember(
        diversifiedAllSafe,
        selectedGoalFilter,
        selectedCategoryFilter,
        selectedCuisineRegion
    ) {
        diversifiedAllSafe.filter { recipe ->
            val catOk = selectedCategoryFilter == FoodCategoryFilter.ALL || recipe.category == selectedCategoryFilter
            val regionOk = selectedCuisineRegion == RecipeCuisineRegion.ALL || recipe.cuisineRegion == selectedCuisineRegion
            val goalOk = selectedGoalFilter == DiscoverGoalFilter.ALL || recipe.goalTags.contains(selectedGoalFilter)
            catOk && regionOk && goalOk
        }
    }

    val safeRecipeOfDay = remember(safeFilteredRecipes, diversifiedAllSafe, recentlyShownIds, refreshNonce, userAllergies) {
        val fallback = NawashefDiscoveryCatalog.recipeOfTheDay()
        val pool = safeFilteredRecipes.ifEmpty { diversifiedAllSafe }
        val chosen = HomeDiscoveryEngine.pickRecipeOfTheDay(
            candidates = pool,
            recentlyShownIds = recentlyShownIds,
            refreshSeed = refreshNonce,
            fallback = fallback
        )
        if (AllergenDetector.isSafeForUser(chosen, userAllergies)) chosen
        else pool.firstOrNull() ?: fallback
    }

    val firstName = remember(account?.displayName, isArabic) {
        val raw = account?.displayName?.trim().orEmpty()
        raw.substringBefore(" ").takeIf { it.isNotBlank() }
            ?: if (isArabic) "بك" else "there"
    }

    val lastUpdatedLabel = remember(lastUpdatedEpochMs, isArabic) {
        if (lastUpdatedEpochMs <= 0L) ""
        else {
            val formatted = SimpleDateFormat("HH:mm", Locale.US).format(Date(lastUpdatedEpochMs))
            if (isArabic) "آخر تحديث $formatted" else "Updated $formatted"
        }
    }

    val openRecipe: (DiscoveryRecipe) -> Unit = { rec ->
        viewedRecipeIds = (viewedRecipeIds + rec.id)
            .toList()
            .takeLast(HomeDiscoveryEngine.MAX_RECENT_HISTORY)
            .toSet()
        selectedRecipeForSheet = rec
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { performRefresh(true) },
        state = pullRefreshState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_pull_to_refresh"),
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullRefreshState,
                isRefreshing = isRefreshing,
                containerColor = DeepNavy,
                color = SkyBlue,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_discovery_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isGuest) {
                item {
                    GuestSignInBannerStrip(
                        isArabic = isArabic,
                        onRequestSignIn = onRequestSignIn
                    )
                }
            }

            if (isOffline) {
                item {
                    GlassCard(
                        elevated = false,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_offline_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isArabic) {
                                    "وضع عدم الاتصال — تعرض المكتبة المحلية المحفوظة."
                                } else {
                                    "Offline mode — showing locally bundled recipes."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            catalogError?.takeIf { it.isNotBlank() }?.let { errText ->
                item {
                    GlassCard(
                        elevated = false,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_error_banner")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(errText, style = MaterialTheme.typography.bodySmall, color = glass.error)
                            GlassOutlinedButton(
                                text = if (isArabic) "إعادة المحاولة" else "Retry",
                                icon = Icons.Rounded.Refresh,
                                onClick = { performRefresh(true) },
                                testTag = "home_retry_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 1. Short Greeting + Last Updated / Refresh button
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isArabic) "أهلاً $firstName" else "Hello, $firstName",
                            style = MaterialTheme.typography.headlineSmall,
                            color = glass.textPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isArabic) "ماذا تود أن تطبخ اليوم؟" else "What would you like to cook today?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                    }
                }
            }

            if (isCatalogLoading && fullSafeCatalog.isEmpty()) {
                item { GlassSkeletonCard(height = 172.dp) }
                item { GlassSkeletonCard(height = 210.dp) }
            } else {
                // 2. Recipe of the Day
                item {
                    TodayPickHorizontalCard(
                        recipeOfDay = safeRecipeOfDay,
                        isArabic = isArabic,
                        onSelectRecipe = openRecipe,
                        onLogRecipe = { recipe -> if (isGuest) onRequestSignIn() else onLogDiscoveryRecipe(recipe) }
                    )
                }

                // 3. Food Categories (merged with complete displayable library & live counts)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "التصنيفات الغذائية" else "Food Categories",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (isArabic) "عرض الكل" else "Browse all",
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.accent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        catalogInitialCategory = selectedCategoryFilter
                                        showRecipesCatalogSheet = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("home_open_selected_category_catalog")
                            )
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FoodCategoryFilter.entries.forEach { cat ->
                                val chipLabel = if (isArabic) cat.arLabel else cat.enLabel
                                item(key = cat.name) {
                                    GlassChip(
                                        label = chipLabel,
                                        selected = selectedCategoryFilter == cat,
                                        onClick = { selectedCategoryFilter = cat },
                                        modifier = Modifier.testTag("home_cat_${cat.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Suggested Recipes (or clear Empty state when filter matches nothing)
                if (safeFilteredRecipes.isEmpty()) {
                    item {
                        GlassCard(
                            elevated = false,
                            contentPadding = PaddingValues(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_empty_state")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isArabic) {
                                        "لا توجد وصفات مطابقة للتصفية الحالية."
                                    } else {
                                        "No recipes match the current filters."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                GlassOutlinedButton(
                                    text = if (isArabic) "إعادة عرض جميع الوصفات" else "Show all recipes",
                                    icon = Icons.Rounded.Refresh,
                                    onClick = {
                                        selectedCategoryFilter = FoodCategoryFilter.ALL
                                        selectedGoalFilter = DiscoverGoalFilter.ALL
                                        selectedCuisineRegion = RecipeCuisineRegion.ALL
                                    },
                                    testTag = "home_clear_filters_button",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    item {
                        HomeTwoColumnSuggestionsSection(
                            recipes = safeFilteredRecipes,
                            savedTitleSet = savedTitleSet,
                            isArabic = isArabic,
                            onSelectRecipe = openRecipe,
                            onSaveRecipe = { recipe -> if (isGuest) onRequestSignIn() else onSaveDiscoveryRecipe(recipe) },
                            onOpenAllRecipes = {
                                catalogInitialCategory = selectedCategoryFilter
                                showRecipesCatalogSheet = true
                            },
                            categoryCount = safeFilteredRecipes.size,
                            categoryLabel = if (selectedCategoryFilter == FoodCategoryFilter.ALL) null
                            else if (isArabic) selectedCategoryFilter.arLabel else selectedCategoryFilter.enLabel
                        )
                    }
                }

                // 5. Trending & New Recipes
                item {
                    HomeTrendingWeekSection(
                        recipes = diversifiedAllSafe.sortedByDescending { it.publishedAtEpochMs }.ifEmpty { safeFilteredRecipes },
                        isArabic = isArabic,
                        onSelectRecipe = openRecipe,
                        onOpenAllRecipes = {
                            catalogInitialCategory = FoodCategoryFilter.ALL
                            showRecipesCatalogSheet = true
                        }
                    )
                }
            }

            // YANSON Technology Company Copyright Notice
            item {
                Text(
                    text = stringResource(R.string.yanson_copyright_notice),
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textSecondary.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("home_yanson_copyright")
                )
            }
        }
    }

    selectedRecipeForSheet?.let { recipe ->
        val isSaved = recipe.title(isArabic).lowercase() in savedTitleSet
        RecipeDetailsBottomSheet(
            recipe = recipe,
            userAllergies = userAllergies,
            reviewsFlow = observeRecipeReviews(recipe.id),
            recipeHelpState = recipeHelpState,
            isArabic = isArabic,
            isGuest = isGuest,
            isSaved = isSaved,
            onLoadRecipeHelp = { onLoadRecipeHelp(recipe) },
            onAskShifoAboutRecipe = { rec ->
                selectedRecipeForSheet = null
                onClearRecipeHelp()
                if (isGuest) onRequestSignIn()
                else onAskShifoAboutRecipe?.invoke(rec) ?: onNavigateToShifo()
            },
            onSave = { if (isGuest) onRequestSignIn() else onSaveDiscoveryRecipe(recipe) },
            onLogAsMeal = {
                if (isGuest) onRequestSignIn() else onLogDiscoveryRecipe(recipe)
                selectedRecipeForSheet = null
            },
            onStartCooking = { servings ->
                selectedRecipeForSheet = null
                onStartCooking(recipe, servings)
            },
            onSubmitReview = { rating, comment ->
                if (isGuest) onRequestSignIn() else onSubmitRecipeReview(recipe.id, rating, comment)
            },
            onOpenCuisine = { cuisine ->
                selectedRecipeForSheet = null
                onClearRecipeHelp()
                selectedCuisineForSheet = cuisine
            },
            onDismiss = {
                selectedRecipeForSheet = null
                onClearRecipeHelp()
            }
        )
    }

    selectedCuisineForSheet?.let { cuisine ->
        CuisineDetailSheet(
            cuisine = cuisine,
            account = account,
            isArabic = isArabic,
            recipesPool = fullSafeCatalog,
            onSelectRecipe = { rec ->
                selectedCuisineForSheet = null
                openRecipe(rec)
            },
            onAskShifoAboutCuisine = { _ ->
                selectedCuisineForSheet = null
                if (isGuest) onRequestSignIn() else onNavigateToShifo()
            },
            onDismiss = { selectedCuisineForSheet = null }
        )
    }

    selectedIngredientForSheet?.let { ing ->
        FoodIngredientDetailSheet(
            item = ing,
            userAllergies = userAllergies,
            isArabic = isArabic,
            isGuest = isGuest,
            onLogFood = { food ->
                if (isGuest) onRequestSignIn()
                else onAddManualMeal(
                    food.name(isArabic),
                    MealType.SNACK,
                    food.serving(isArabic),
                    food.calories,
                    food.proteinG,
                    food.carbsG,
                    food.fatG
                )
            },
            onOpenRecipe = { rec ->
                selectedIngredientForSheet = null
                openRecipe(rec)
            },
            onDismiss = { selectedIngredientForSheet = null }
        )
    }

    if (showRecipesCatalogSheet) {
        RecipesCatalogModalSheet(
            recipes = diversifiedAllSafe,
            savedTitleSet = savedTitleSet,
            isArabic = isArabic,
            initialCategory = catalogInitialCategory,
            onSelectRecipe = {
                showRecipesCatalogSheet = false
                openRecipe(it)
            },
            onDismiss = { showRecipesCatalogSheet = false }
        )
    }

    if (showSavedFavoritesSheet) {
        SavedFavoritesModalSheet(
            savedRecipes = savedRecipes,
            isArabic = isArabic,
            isGuest = isGuest,
            onSelectSavedRecipe = { saved ->
                showSavedFavoritesSheet = false
                openRecipe(saved.toDiscoveryRecipe(isArabic))
            },
            onOpenFavoritesAnalysis = {
                showSavedFavoritesSheet = false
                onNavigateToFavoritesAnalysis()
            },
            onRequestSignIn = {
                showSavedFavoritesSheet = false
                onRequestSignIn()
            },
            onDismiss = { showSavedFavoritesSheet = false }
        )
    }

    mealDialogState?.let { (editingMeal, defaultSlot) ->
        AddOrEditMealDialog(
            initialMeal = editingMeal,
            defaultSlot = defaultSlot,
            isArabic = isArabic,
            onAutoEstimateMeal = onAutoEstimateMeal,
            onDismiss = { mealDialogState = null },
            onSave = { title, type, serving, cal, pro, carbs, fat ->
                if (editingMeal != null) {
                    onUpdateMeal(
                        editingMeal.copy(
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
                mealDialogState = null
            }
        )
    }
}

private fun isHomeNetworkAvailable(context: Context): Boolean {
    return try {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Exception) {
        true
    }
}
