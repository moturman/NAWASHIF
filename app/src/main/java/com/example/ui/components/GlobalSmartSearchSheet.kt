package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tune
import com.example.data.model.CommunityPost
import com.example.data.model.CookingMethod
import com.example.data.model.DietaryStyleOption
import com.example.data.model.DiscoveryRecipe
import com.example.data.model.FoodIngredientItem
import com.example.data.model.GlobalCuisine
import com.example.data.model.GlobalCuisinesCatalog
import com.example.data.model.GlobalRecipeSearchEngine
import com.example.data.model.NawashefDiscoveryCatalog
import com.example.data.model.NawashefFoodCatalog
import com.example.data.model.PublicProfile
import com.example.data.model.RecipeLibraryEngine
import com.example.data.model.RecipeSearchFilter
import com.example.data.model.SavedRecipe
import com.example.data.model.SearchCategory
import com.example.data.model.UserAccount
import com.example.data.model.WorldRegion
import com.example.ui.screens.CuisineDetailSheet
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SkyBlue
import kotlin.math.roundToInt

@Composable
fun GlobalSmartSearchOverlay(
    visible: Boolean,
    account: UserAccount?,
    savedRecipes: List<SavedRecipe>,
    communityPosts: List<CommunityPost>,
    publicProfiles: List<PublicProfile>,
    recentSearches: List<String>,
    onClose: () -> Unit,
    onSaveRecentSearch: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onSelectFood: (FoodIngredientItem) -> Unit,
    onSelectRecipe: (DiscoveryRecipe) -> Unit,
    onSelectSavedRecipe: (SavedRecipe) -> Unit,
    onSelectPost: (CommunityPost) -> Unit,
    onSelectUser: (PublicProfile) -> Unit,
    onAskShifoQuery: (String) -> Unit,
    onSelectCuisine: ((GlobalCuisine) -> Unit)? = null
) {
    val glass = LocalGlassColors.current
    val isArabic = LocalIsArabic.current
    val reducedMotion = LocalReducedMotion.current

    BackHandler(enabled = visible) {
        onClose()
    }

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SearchCategory.ALL) }
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var selectedWorldRegion by remember { mutableStateOf<WorldRegion?>(null) }
    var selectedDietaryStyle by remember { mutableStateOf<DietaryStyleOption?>(null) }
    var maxCaloriesFilter by remember { mutableStateOf<Int?>(null) }
    var minProteinFilter by remember { mutableStateOf<Double?>(null) }
    var maxMinutesFilter by remember { mutableStateOf<Int?>(null) }
    var selectedCookingMethod by remember { mutableStateOf<CookingMethod?>(null) }
    var localCuisineDetail by remember { mutableStateOf<GlobalCuisine?>(null) }

    val activeRecipeFilter = remember(
        query,
        selectedWorldRegion,
        selectedDietaryStyle,
        maxCaloriesFilter,
        minProteinFilter,
        maxMinutesFilter,
        selectedCookingMethod
    ) {
        RecipeSearchFilter(
            query = query,
            worldRegion = selectedWorldRegion,
            dietaryStyle = selectedDietaryStyle,
            maxCalories = maxCaloriesFilter,
            minProteinG = minProteinFilter,
            maxTotalMinutes = maxMinutesFilter,
            cookingMethod = selectedCookingMethod
        )
    }

    var visibleRecipeCount by remember { mutableIntStateOf(30) }

    LaunchedEffect(query, selectedCategory, selectedWorldRegion, selectedDietaryStyle, maxCaloriesFilter, minProteinFilter, maxMinutesFilter, selectedCookingMethod) {
        visibleRecipeCount = 30
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(if (reducedMotion) 0 else 220)) +
            slideInVertically(initialOffsetY = { it / 8 }),
        exit = fadeOut(tween(if (reducedMotion) 0 else 180)) +
            slideOutVertically(targetOffsetY = { it / 8 })
    ) {
        val context = LocalContext.current
        var fullRecipePool by remember {
            mutableStateOf(
                RecipeLibraryEngine.peekUserDisplayableCatalog()
                    ?: NawashefDiscoveryCatalog.allRecipes.filterNot { it.isQuarantinedSource }
            )
        }

        LaunchedEffect(context) {
            if (RecipeLibraryEngine.peekUserDisplayableCatalog() == null) {
                val loaded = withContext(Dispatchers.IO) {
                    RecipeLibraryEngine.getUserDisplayableCatalog(context)
                }
                fullRecipePool = loaded
            }
        }

        val smartSuggestions = remember(account, isArabic) {
            NawashefFoodCatalog.smartSearchSuggestions(account, isArabic)
        }

        val baseResults = remember(
            query,
            selectedCategory,
            account,
            savedRecipes,
            communityPosts,
            publicProfiles,
            isArabic
        ) {
            NawashefFoodCatalog.searchAll(
                query = query,
                category = selectedCategory,
                account = account,
                savedRecipes = savedRecipes,
                communityPosts = communityPosts,
                publicProfiles = publicProfiles,
                isArabic = isArabic
            )
        }

        val filteredRecipes = remember(activeRecipeFilter, selectedCategory, account, isArabic, baseResults, fullRecipePool) {
            if (selectedCategory !in listOf(SearchCategory.ALL, SearchCategory.RECIPES, SearchCategory.FOODS, SearchCategory.NUTRITION)) {
                emptyList()
            } else if (activeRecipeFilter.hasActiveCriteria || selectedCategory == SearchCategory.RECIPES) {
                GlobalRecipeSearchEngine.search(activeRecipeFilter, account, isArabic, recipes = fullRecipePool)
            } else {
                val q = query.trim()
                if (q.isNotEmpty()) {
                    GlobalRecipeSearchEngine.search(activeRecipeFilter, account, isArabic, recipes = fullRecipePool)
                } else {
                    baseResults.recipes
                }
            }
        }

        val matchedCuisines = remember(query, selectedWorldRegion, selectedCategory) {
            if (selectedCategory !in listOf(SearchCategory.ALL, SearchCategory.RECIPES)) {
                emptyList()
            } else {
                val clean = query.trim().lowercase()
                GlobalCuisinesCatalog.cuisinesByRegion(selectedWorldRegion).filter { c ->
                    clean.isEmpty() ||
                        c.nameAr.lowercase().contains(clean) ||
                        c.nameEn.lowercase().contains(clean) ||
                        c.nativeName.lowercase().contains(clean) ||
                        c.countryCode.equals(clean, ignoreCase = true) ||
                        c.worldRegion.arLabel.lowercase().contains(clean) ||
                        c.worldRegion.enLabel.lowercase().contains(clean)
                }.let { list -> if (clean.isEmpty() && selectedWorldRegion == null) list.take(10) else list }
            }
        }

        val results = remember(baseResults, filteredRecipes) {
            baseResults.copy(recipes = filteredRecipes)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(glass.bgMid)
                .windowInsetsPadding(WindowInsets.statusBars)
                .testTag("global_search_overlay")
        ) {
            // Top Search Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("global_search_close")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (isArabic) "إغلاق البحث" else "Close Search",
                        tint = glass.textPrimary
                    )
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = if (isArabic) "ابحث عن وصفة أو مستخدم (@username)..." else "Search recipes or members (@username)...",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = glass.accent)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = glass.textSecondary)
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (query.isNotBlank()) onSaveRecentSearch(query)
                        }
                    ),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryBlue,
                        unfocusedBorderColor = glass.glassBorderTop,
                        focusedContainerColor = glass.glassSurfaceElevated,
                        unfocusedContainerColor = glass.glassSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("global_search_input")
                )

                IconButton(
                    onClick = { showAdvancedFilters = !showAdvancedFilters },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("global_search_filters_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = if (isArabic) "فلاتر متقدمة" else "Advanced Filters",
                        tint = if (showAdvancedFilters || activeRecipeFilter.hasActiveCriteria) PrimaryBlue else glass.textSecondary
                    )
                }
            }

            AnimatedVisibility(visible = showAdvancedFilters) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("global_search_advanced_filters"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            GlassChip(
                                label = if (isArabic) "كل المناطق" else "All Regions",
                                selected = selectedWorldRegion == null,
                                onClick = { selectedWorldRegion = null }
                            )
                        }
                        items(WorldRegion.entries.filter { it != WorldRegion.OTHER }) { reg ->
                            GlassChip(
                                label = "${reg.emoji} ${if (isArabic) reg.arLabel else reg.enLabel}",
                                selected = selectedWorldRegion == reg,
                                onClick = { selectedWorldRegion = if (selectedWorldRegion == reg) null else reg },
                                modifier = Modifier.testTag("search_region_${reg.name.lowercase()}")
                            )
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            GlassChip(
                                label = if (isArabic) "≤ 400 سعرة" else "≤ 400 kcal",
                                selected = maxCaloriesFilter == 400,
                                onClick = { maxCaloriesFilter = if (maxCaloriesFilter == 400) null else 400 },
                                modifier = Modifier.testTag("search_filter_lowcal")
                            )
                        }
                        item {
                            GlassChip(
                                label = if (isArabic) "≥ 25غ بروتين" else "≥ 25g Protein",
                                selected = minProteinFilter == 25.0,
                                onClick = { minProteinFilter = if (minProteinFilter == 25.0) null else 25.0 },
                                modifier = Modifier.testTag("search_filter_highpro")
                            )
                        }
                        item {
                            GlassChip(
                                label = if (isArabic) "سريع ≤ 20د" else "Quick ≤ 20m",
                                selected = maxMinutesFilter == 20,
                                onClick = { maxMinutesFilter = if (maxMinutesFilter == 20) null else 20 }
                            )
                        }
                        items(listOf(DietaryStyleOption.VEGAN, DietaryStyleOption.KETO, DietaryStyleOption.SEAFOOD)) { diet ->
                            GlassChip(
                                label = if (isArabic) diet.arLabel else diet.enLabel,
                                selected = selectedDietaryStyle == diet,
                                onClick = { selectedDietaryStyle = if (selectedDietaryStyle == diet) null else diet }
                            )
                        }
                        items(listOf(CookingMethod.GRILLED, CookingMethod.AIR_FRIED, CookingMethod.RAW_FRESH)) { m ->
                            GlassChip(
                                label = if (isArabic) m.arLabel else m.enLabel,
                                selected = selectedCookingMethod == m,
                                onClick = { selectedCookingMethod = if (selectedCookingMethod == m) null else m }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = glass.glassBorderTop.copy(alpha = 0.45f), thickness = 0.7.dp)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Recent Searches & Smart Suggestions when query is empty
                if (query.isBlank()) {
                    if (recentSearches.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isArabic) "عمليات البحث الأخيرة" else "Recent Searches",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = glass.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                TextButton(
                                    onClick = onClearRecentSearches,
                                    modifier = Modifier.testTag("clear_recent_searches_btn")
                                ) {
                                    Text(if (isArabic) "مسح الكل" else "Clear all", color = glass.accent)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(recentSearches) { recent ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(glass.glassSurfaceElevated)
                                            .border(1.dp, glass.glassBorderTop, RoundedCornerShape(18.dp))
                                            .clickable { query = recent }
                                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                                            .testTag("recent_search_chip_$recent")
                                    ) {
                                        Text(recent, style = MaterialTheme.typography.labelLarge, color = glass.textPrimary)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove",
                                            tint = glass.textSecondary,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onRemoveRecentSearch(recent) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (isArabic) "اقتراحات ذكية لهدفك" else "Smart Suggestions for Your Goal",
                            style = MaterialTheme.typography.titleSmall,
                            color = glass.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(smartSuggestions) { term ->
                                GlassChip(
                                    label = term,
                                    selected = false,
                                    onClick = {
                                        query = term
                                        onSaveRecentSearch(term)
                                    },
                                    modifier = Modifier.testTag("smart_suggestion_$term")
                                )
                            }
                        }
                    }
                }

                if (results.isEmpty && query.isNotBlank()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp)
                                .testTag("global_search_empty_state"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = glass.accent, modifier = Modifier.size(40.dp))
                            Text(
                                text = if (isArabic) "لا توجد نتائج مطابقة لـ \"$query\"" else "No matches found for \"$query\"",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) "جرّب تصنيف \"الكل\" أو اسأل شيفو مباشرة." else "Try switching to All or ask Chiefo AI directly.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                            GlassActionButton(
                                text = if (isArabic) "اسأل شيفو عن $query" else "Ask Chiefo about $query",
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = {
                                    onSaveRecentSearch(query)
                                    onAskShifoQuery(query)
                                }
                            )
                        }
                    }
                } else {
                    if (results.foods.isNotEmpty()) {
                        item {
                            SearchSectionHeader(
                                title = if (isArabic) "الأطعمة والمكونات (${results.foods.size})" else "Foods & Ingredients (${results.foods.size})"
                            )
                        }
                        items(results.foods, key = { "food_${it.id}" }) { food ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(glass.glassSurface)
                                    .clickable {
                                        if (query.isNotBlank()) onSaveRecentSearch(query)
                                        onSelectFood(food)
                                    }
                                    .padding(10.dp)
                                    .testTag("search_result_food_${food.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = food.imageResId),
                                    contentDescription = food.name(isArabic),
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(14.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(food.name(isArabic), style = MaterialTheme.typography.titleSmall, color = glass.textPrimary, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${food.serving(isArabic)} • ${food.calories} kcal • ${food.highlight(isArabic)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.accent
                                    )
                                }
                            }
                        }
                    }

                    if (matchedCuisines.isNotEmpty() && (query.isNotBlank() || selectedWorldRegion != null || showAdvancedFilters)) {
                        item {
                            SearchSectionHeader(
                                title = if (isArabic) "مطابخ العالم (${matchedCuisines.size})" else "World Cuisines (${matchedCuisines.size})"
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(matchedCuisines.take(15), key = { "cui_${it.id}" }) { cuisine ->
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(glass.glassSurfaceElevated)
                                            .border(1.dp, glass.glassBorderTop.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                            .clickable {
                                                if (onSelectCuisine != null) onSelectCuisine(cuisine)
                                                else localCuisineDetail = cuisine
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("search_result_cuisine_${cuisine.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Public, contentDescription = null, tint = glass.accent, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "${cuisine.flagEmoji} ${cuisine.name(isArabic)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = glass.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (results.recipes.isNotEmpty()) {
                        val pagedRecipes = results.recipes.take(visibleRecipeCount)
                        item {
                            SearchSectionHeader(
                                title = if (isArabic) "الوصفات الصحية (${results.recipes.size})" else "Healthy Recipes (${results.recipes.size})"
                            )
                        }
                        items(pagedRecipes, key = { "rec_${it.id}" }) { recipe ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(glass.glassSurface)
                                    .clickable {
                                        if (query.isNotBlank()) onSaveRecentSearch(query)
                                        onSelectRecipe(recipe)
                                    }
                                    .padding(10.dp)
                                    .testTag("search_result_recipe_${recipe.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RecipeImageView(
                                    recipe = recipe,
                                    isArabic = isArabic,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = recipe.title(isArabic),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = glass.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = glass.accent.copy(alpha = if (glass.isDark) 0.20f else 0.14f),
                                            border = androidx.compose.foundation.BorderStroke(
                                                0.75.dp,
                                                glass.accent.copy(alpha = 0.42f)
                                            ),
                                            modifier = Modifier.testTag("search_result_recipe_category_${recipe.id}")
                                        ) {
                                            Text(
                                                text = if (isArabic) recipe.category.arLabel else recipe.category.enLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = glass.accent,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    val macroLine = if (recipe.hasKnownNutrition) {
                                        "${recipe.cuisine(isArabic)} • ${recipe.calories} kcal • ${recipe.proteinG.roundToInt()}g P • ${recipe.fiberG.roundToInt()}g ${if (isArabic) "ألياف" else "fiber"}"
                                    } else {
                                        "${recipe.cuisine(isArabic)} • ${recipe.formattedCaloriesLabel(isArabic)}"
                                    }
                                    Text(
                                        text = macroLine,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (results.recipes.size > visibleRecipeCount) {
                            item(key = "load_more_recipes") {
                                TextButton(
                                    onClick = { visibleRecipeCount += 30 },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("global_search_load_more_recipes")
                                ) {
                                    Text(
                                        text = if (isArabic) {
                                            "عرض المزيد (${results.recipes.size - visibleRecipeCount} متبقية)"
                                        } else {
                                            "Load more (${results.recipes.size - visibleRecipeCount} remaining)"
                                        },
                                        color = glass.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (results.savedRecipes.isNotEmpty()) {
                        item {
                            SearchSectionHeader(
                                title = if (isArabic) "وصفاتي المحفوظة (${results.savedRecipes.size})" else "My Saved Recipes (${results.savedRecipes.size})"
                            )
                        }
                        items(results.savedRecipes, key = { "saved_${it.id}" }) { saved ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(glass.glassSurface)
                                    .clickable {
                                        if (query.isNotBlank()) onSaveRecentSearch(query)
                                        onSelectSavedRecipe(saved)
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RecipeImageView(
                                    imageUrl = saved.imageUrl,
                                    fallbackResId = com.example.data.model.RecipeImageMatcher.fallbackDrawableForRecipe(
                                        category = com.example.data.model.FoodCategoryFilter.LUNCH,
                                        titleAr = saved.title,
                                        titleEn = saved.title
                                    ),
                                    contentDescription = saved.title,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(46.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(saved.title, style = MaterialTheme.typography.titleSmall, color = glass.textPrimary, fontWeight = FontWeight.Bold)
                                    Text("${saved.calories} kcal • ${saved.cuisine}", style = MaterialTheme.typography.labelMedium, color = glass.textSecondary)
                                }
                            }
                        }
                    }

                    if (results.posts.isNotEmpty()) {
                        item {
                            SearchSectionHeader(
                                title = if (isArabic) "منشورات المجتمع (${results.posts.size})" else "Community Posts (${results.posts.size})"
                            )
                        }
                        items(results.posts, key = { "post_${it.id}" }) { post ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(glass.glassSurface)
                                    .clickable {
                                        if (query.isNotBlank()) onSaveRecentSearch(query)
                                        onSelectPost(post)
                                    }
                                    .padding(12.dp)
                            ) {
                                Text(post.authorName, style = MaterialTheme.typography.labelLarge, color = glass.accent, fontWeight = FontWeight.Bold)
                                Text(post.content, style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    if (results.users.isNotEmpty()) {
                        item {
                            SearchSectionHeader(
                                title = if (isArabic) "أعضاء Nawashef (${results.users.size})" else "Members (${results.users.size})"
                            )
                        }
                        items(results.users, key = { "usr_${it.userId}" }) { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(glass.glassSurface)
                                    .clickable {
                                        if (query.isNotBlank()) onSaveRecentSearch(query)
                                        onSelectUser(user)
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(glass.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (user.avatarUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = user.avatarUrl,
                                            contentDescription = user.displayName,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = glass.accent)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(user.displayName, style = MaterialTheme.typography.titleSmall, color = glass.textPrimary, fontWeight = FontWeight.Bold)
                                        if (user.subscriptionTier in listOf("MONTHLY", "YEARLY")) {
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = SkyBlue, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    if (user.username.isNotBlank()) {
                                        Text(
                                            text = "@${user.username}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (user.bio.isNotBlank()) {
                                        Text(user.bio, style = MaterialTheme.typography.bodySmall, color = glass.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    localCuisineDetail?.let { cuisine ->
        CuisineDetailSheet(
            cuisine = cuisine,
            account = account,
            isArabic = isArabic,
            onSelectRecipe = { rec ->
                localCuisineDetail = null
                onSelectRecipe(rec)
            },
            onAskShifoAboutCuisine = { c ->
                localCuisineDetail = null
                onAskShifoQuery(
                    if (isArabic) "اقترح لي وجبة صحية من المطبخ ${c.nameAr}" else "Recommend a healthy ${c.nameEn} recipe"
                )
            },
            onDismiss = { localCuisineDetail = null }
        )
    }
}

@Composable
private fun SearchSectionHeader(title: String) {
    val glass = LocalGlassColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = glass.textSecondary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
    )
}
