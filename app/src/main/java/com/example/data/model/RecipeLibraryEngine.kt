package com.example.data.model

import android.content.Context
import com.example.R
import org.json.JSONArray
import org.json.JSONObject

data class ImportedRecipeMetadata(
    val datasetName: String = "",
    val version: String = "",
    val rawRowCount: Int = 0,
    val uniqueIndependentDishCount: Int = 0,
    val overlappingBuiltinCount: Int = 0,
    val netNewIndependentDishCount: Int = 0,
    val dataQualityNote: String = "",
    val deduplicationNote: String = ""
)

data class RecipePageRequest(
    val pageIndex: Int = 0,
    val pageSize: Int = 20,
    val filter: RecipeSearchFilter = RecipeSearchFilter(),
    val includeImportedEstimated: Boolean = true,
    val onlyWithExactQuantities: Boolean = false
)

data class RecipePageResult(
    val items: List<DiscoveryRecipe>,
    val totalCount: Int,
    val pageIndex: Int,
    val pageSize: Int,
    val hasMore: Boolean,
    val metadata: ImportedRecipeMetadata
)

data class PersonalizedRecipeRecommendation(
    val recipe: DiscoveryRecipe,
    val score: Int,
    val reasonsAr: List<String>,
    val reasonsEn: List<String>,
    val isEstimatedNutrition: Boolean,
    val hasIncompleteQuantities: Boolean
) {
    fun primaryReason(isArabic: Boolean): String =
        if (isArabic) reasonsAr.firstOrNull().orEmpty() else reasonsEn.firstOrNull().orEmpty()
}

/**
 * Unified lazy/paginated recipe library combining:
 * 1. Core verified/calculated built-in catalog (NawashefDiscoveryCatalog)
 * 2. Deduplicated imported dataset from assets/nawashef_world_recipes_deduped.json
 *
 * User-published community recipes and saved personal recipes remain strictly separated.
 */
object RecipeLibraryEngine {
    const val DEDUPED_ASSET_PATH = "nawashef_world_recipes_deduped.json"
    const val EXTENDED_ASSET_PATH = "nawashef_extended_recipes_ar.json"

    @Volatile
    private var cachedMetadata: ImportedRecipeMetadata? = null

    @Volatile
    private var cachedImportedRecipes: List<DiscoveryRecipe>? = null

    @Volatile
    private var cachedExtendedRecipes: List<DiscoveryRecipe>? = null

    @Volatile
    private var cachedExtendedSizeBytes: Long = 0L

    @Volatile
    private var cachedLibraryVersion: String = RECIPE_LIBRARY_VERSION

    @Volatile
    private var cachedAuditSummary: LibraryQualitySummary? = null

    @Volatile
    private var cachedUserDisplayableCatalog: List<DiscoveryRecipe>? = null

    fun invalidateIfStaleVersion(currentVersion: String = RECIPE_LIBRARY_VERSION): Boolean {
        if (cachedLibraryVersion != currentVersion) {
            clearCacheForTest()
            cachedLibraryVersion = currentVersion
            return true
        }
        return false
    }

    fun parseExtendedJson(jsonText: String): List<DiscoveryRecipe> {
        val root = JSONObject(jsonText)
        val array = root.optJSONArray("recipes") ?: JSONArray()
        val parsed = ArrayList<DiscoveryRecipe>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val titleAr = obj.optString("t").trim()
            if (id.isEmpty() || titleAr.isEmpty()) continue
            val catRaw = obj.optString("c", "lunch").trim().lowercase()
            val category = when (catRaw) {
                "breakfast" -> FoodCategoryFilter.BREAKFAST
                "dinner" -> FoodCategoryFilter.DINNER
                "appetizer", "snack" -> FoodCategoryFilter.SNACKS
                "dessert" -> FoodCategoryFilter.DESSERTS
                "drink" -> FoodCategoryFilter.DRINKS
                else -> FoodCategoryFilter.LUNCH
            }
            val cuisine = obj.optString("cu", "شرقي وعالمي").trim()
            val prepMin = obj.optInt("pt", 10).coerceAtLeast(1)
            val cookMin = obj.optInt("ct", 15).coerceAtLeast(0)
            val servings = obj.optInt("sv", 2).coerceAtLeast(1)
            val ingredients = jsonStringList(obj.optJSONArray("ig"))
            val steps = jsonStringList(obj.optJSONArray("st"))
            val inferredAllergens = AllergenDetector.inferFromText(titleAr, "", ingredients)
            val region = mapCuisineToRegion(cuisine, cuisine)
            val thumb = RecipeImageMatcher.fallbackDrawableForRecipe(category, titleAr, "", inferredAllergens)
            val imageUrl = obj.optString("img").trim()
            val imageSource = obj.optString("isrc").trim()
            val imageLicense = obj.optString("ilic").trim()
            val imageAttribution = obj.optString("iatt").trim()
            val imageStatus = RecipeImageStatus.fromRaw(obj.optString("ista", "PENDING_VERIFICATION"))
            val imageVerified = obj.optString("iver").trim()
            val imageQuery = obj.optString("iq").trim()

            parsed += DiscoveryRecipe(
                id = id,
                titleAr = titleAr,
                titleEn = titleAr,
                summaryAr = "$cuisine · ${category.arLabel} (بانتظار مراجعة المقادير والقيم الغذائية)",
                summaryEn = "$cuisine · ${category.enLabel} (Starter record — verify quantities & nutrition)",
                cuisineAr = cuisine,
                cuisineEn = cuisine,
                cuisineRegion = if (region == WorldRegion.ARAB || cuisine.contains("شرقي")) RecipeCuisineRegion.EASTERN else RecipeCuisineRegion.WESTERN,
                countryAr = cuisine,
                countryEn = cuisine,
                worldRegion = if (region == WorldRegion.OTHER) WorldRegion.ARAB else region,
                category = category,
                calories = 0,
                proteinG = 0.0,
                carbsG = 0.0,
                fatG = 0.0,
                fiberG = 0.0,
                prepMinutes = prepMin + cookMin,
                cookMinutes = cookMin,
                servings = servings,
                difficulty = mapDifficulty(obj.optString("df", "easy")),
                ingredientsAr = ingredients,
                ingredientsEn = ingredients,
                stepsAr = steps,
                stepsEn = steps,
                allergens = inferredAllergens,
                imageResId = thumb,
                publishedAtEpochMs = 1_735_000_000_000L,
                goalTags = listOf(DiscoverGoalFilter.EAT_HEALTHY),
                reliabilityGrade = ReliabilityGrade.ESTIMATED,
                verificationStatus = VerificationStatus.AI_SUGGESTED,
                recipeSource = obj.optString("src", "Nawashef Extended Dataset"),
                nutritionSource = "Pending editorial nutrition verification",
                imageUrl = imageUrl,
                imageSource = imageSource,
                imageLicense = imageLicense,
                imageAttribution = imageAttribution,
                imageStatus = imageStatus,
                imageLastVerified = imageVerified,
                imageSearchQuery = imageQuery.ifBlank {
                    RecipeImageMatcher.buildDishSearchQuery(titleAr, "", cuisine, category, ingredients)
                },
                publicationStatus = RecipePublicationStatus.fromRaw(obj.optString("publication_status", RecipePublicationStatus.NEEDS_REVIEW.name)),
                auditIssues = jsonStringList(obj.optJSONArray("audit_issues")),
                isQuarantinedSource = true,
                libraryVersion = obj.optString("quality_gate_version", RECIPE_LIBRARY_VERSION)
            )
        }
        return parsed
    }

    fun ensureExtendedLoaded(context: Context): List<DiscoveryRecipe> {
        cachedExtendedRecipes?.let { return it }
        synchronized(this) {
            cachedExtendedRecipes?.let { return it }
            return runCatching {
                val bytes = context.assets.open(EXTENDED_ASSET_PATH).use { it.readBytes() }
                cachedExtendedSizeBytes = bytes.size.toLong()
                val loaded = parseExtendedJson(String(bytes, Charsets.UTF_8))
                cachedExtendedRecipes = loaded
                loaded
            }.getOrElse {
                cachedExtendedRecipes = emptyList()
                emptyList()
            }
        }
    }

    fun buildImageMigrationReport(context: Context): RecipeImageMigrationReport {
        val core = getUnifiedCoreRecipes(context)
        val ext = ensureExtendedLoaded(context)
        val all = (core + ext).distinctBy { it.id.lowercase() }
        return RecipeImageMigrationRunner.buildReport(all, cachedExtendedSizeBytes)
    }

    fun parseDedupedJson(jsonText: String): Pair<ImportedRecipeMetadata, List<DiscoveryRecipe>> {
        val root = JSONObject(jsonText)
        val meta = ImportedRecipeMetadata(
            datasetName = root.optString("dataset_name"),
            version = root.optString("version"),
            rawRowCount = root.optInt("raw_row_count", 0),
            uniqueIndependentDishCount = root.optInt("unique_independent_dish_count", 0),
            overlappingBuiltinCount = root.optInt("overlapping_builtin_count", 0),
            netNewIndependentDishCount = root.optInt("net_new_independent_dish_count", 0),
            dataQualityNote = root.optString("data_quality_note"),
            deduplicationNote = root.optString("deduplication_note")
        )
        val array = root.optJSONArray("recipes") ?: JSONArray()
        val parsed = mutableListOf<DiscoveryRecipe>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            // Skip overlapping dishes already represented with structured USDA macros in built-in catalog
            if (obj.optBoolean("overlaps_builtin_catalog", false)) continue

            val id = obj.optString("id").trim()
            val nameAr = obj.optString("name_ar").trim()
            val nameEn = obj.optString("name_en").trim()
            if (id.isEmpty() || (nameAr.isEmpty() && nameEn.isEmpty())) continue

            val country = obj.optString("country").trim()
            val cuisine = obj.optString("cuisine").trim()
            val mealTypeAr = obj.optString("meal_type").trim()
            val est = obj.optJSONObject("nutrition_per_serving") ?: obj.optJSONObject("nutrition_per_serving_estimate")
            val calories = est?.optInt("calories_kcal", 0)?.coerceAtLeast(0) ?: 0
            val protein = est?.optDouble("protein_g", 0.0)?.coerceAtLeast(0.0) ?: 0.0
            val carbs = est?.optDouble("carbs_g", 0.0)?.coerceAtLeast(0.0) ?: 0.0
            val fat = est?.optDouble("fat_g", 0.0)?.coerceAtLeast(0.0) ?: 0.0
            val fiber = est?.optDouble("fiber_g", 0.0)?.coerceAtLeast(0.0) ?: 0.0
            val hasFiber = est?.has("fiber_g") == true && !est.isNull("fiber_g")
            val sugar = if (est?.has("sugar_g") == true && !est.isNull("sugar_g")) est.optDouble("sugar_g") else null
            val satFat = if (est?.has("saturated_fat_g") == true && !est.isNull("saturated_fat_g")) est.optDouble("saturated_fat_g") else null
            val sodium = if (est?.has("sodium_mg") == true && !est.isNull("sodium_mg")) est.optDouble("sodium_mg") else null

            val ingredients = jsonStringList(obj.optJSONArray("ingredients"))
            val ingredientsEn = jsonStringList(obj.optJSONArray("ingredients_en")).ifEmpty { ingredients }
            val instructions = jsonStringList(obj.optJSONArray("instructions"))
            val instructionsEn = jsonStringList(obj.optJSONArray("instructions_en")).ifEmpty { instructions }
            val inferredAllergens = jsonStringList(obj.optJSONArray("inferred_allergens")).ifEmpty {
                AllergenDetector.inferFromText(nameAr, nameEn, ingredients)
            }
            val tags = jsonStringList(obj.optJSONArray("dietary_tags"))
            val prepMin = obj.optInt("prep_time_min", 15).coerceAtLeast(1)
            val cookMin = obj.optInt("cook_time_min", 15).coerceAtLeast(0)
            val hasExactQty = obj.optBoolean("has_exact_quantities", false)
            val nutIsEstimate = obj.optBoolean("nutrition_is_estimate", true)
            val nutNote = obj.optString("nutrition_note")

            val category = mapMealTypeToCategory(mealTypeAr)
            val region = mapCuisineToRegion(cuisine, country)
            val diff = mapDifficulty(obj.optString("difficulty"))
            val goals = buildList {
                if (calories in 1..400) add(DiscoverGoalFilter.LOSE_WEIGHT)
                if (protein >= 22.0) add(DiscoverGoalFilter.HIGH_PROTEIN)
                if (prepMin + cookMin <= 25) add(DiscoverGoalFilter.QUICK_HEALTHY)
                add(DiscoverGoalFilter.EAT_HEALTHY)
            }.distinct()

            val imageDrawableName = obj.optString("image_drawable").trim()
            val uniqueDrawable = resolveWorldVerifiedDrawable(imageDrawableName)
            val isVerifiedImage = uniqueDrawable != 0 && obj.optString("image_status").equals("VERIFIED", ignoreCase = true)
            val isWorldVerified = isVerifiedImage && !nutIsEstimate && hasExactQty && instructions.size >= 3 &&
                sugar != null && satFat != null && sodium != null && hasFiber

            val qtyWarningAr = when {
                isWorldVerified -> " (محسوبة وفق USDA مع صورة فريدة)"
                hasExactQty -> " (محسوبة بمقادير دقيقة وفق USDA — بانتظار صورة فريدة)"
                else -> " (كميات غير محددة في المصدر — قيم تقديرية)"
            }
            val qtyWarningEn = when {
                isWorldVerified -> " (Verified USDA 8-field nutrition & unique dish image)"
                hasExactQty -> " (Quantified USDA 8-field nutrition — pending unique photo)"
                else -> " (Source quantities missing — estimated nutrition)"
            }
            val thumb = if (isVerifiedImage) {
                uniqueDrawable
            } else {
                RecipeImageMatcher.fallbackDrawableForRecipe(category, nameAr, nameEn, inferredAllergens)
            }

            val cuisineRegion = if (region == WorldRegion.ARAB) RecipeCuisineRegion.EASTERN else RecipeCuisineRegion.WESTERN
            parsed += DiscoveryRecipe(
                id = id,
                titleAr = nameAr.ifBlank { nameEn },
                titleEn = nameEn.ifBlank { nameAr },
                summaryAr = "${country.ifBlank { cuisine }} · $mealTypeAr$qtyWarningAr",
                summaryEn = "${country.ifBlank { cuisine }} · ${mealTypeEnLabel(mealTypeAr)}$qtyWarningEn",
                cuisineAr = cuisine.ifBlank { country.ifBlank { "عالمي" } },
                cuisineEn = cuisine.ifBlank { country.ifBlank { "Global" } },
                cuisineRegion = cuisineRegion,
                countryAr = country,
                countryEn = country,
                worldRegion = region,
                category = category,
                calories = calories,
                proteinG = protein,
                carbsG = carbs,
                fatG = fat,
                fiberG = fiber,
                hasVerifiedFiber = hasFiber,
                sugarG = sugar,
                saturatedFatG = satFat,
                sodiumMg = sodium,
                prepMinutes = prepMin + cookMin,
                cookMinutes = cookMin,
                servings = obj.optInt("servings", 4).coerceAtLeast(1),
                difficulty = diff,
                ingredientsAr = ingredients,
                ingredientsEn = ingredientsEn,
                stepsAr = instructions,
                stepsEn = instructionsEn,
                allergens = inferredAllergens,
                dietaryTags = tags,
                imageResId = thumb,
                imageSource = if (isVerifiedImage) obj.optString("image_source", "Nawashef Culinary Studio (AI-generated)") else "",
                imageLicense = if (isVerifiedImage) obj.optString("image_license", "Original Generated Asset — Nawashef Commercial Use") else "",
                imageAttribution = if (isVerifiedImage) obj.optString("image_attribution", "Nawashef") else "",
                isImageAiGenerated = isVerifiedImage && obj.optBoolean("is_image_ai_generated", true),
                publishedAtEpochMs = 1_735_000_000_000L,
                goalTags = goals,
                reliabilityGrade = when {
                    isWorldVerified -> ReliabilityGrade.VERIFIED
                    !nutIsEstimate && hasExactQty -> ReliabilityGrade.CALCULATED
                    else -> ReliabilityGrade.ESTIMATED
                },
                verificationStatus = if (isWorldVerified) VerificationStatus.REVIEWED else VerificationStatus.AI_SUGGESTED,
                recipeSource = obj.optString("source_note").ifBlank { "Imported world recipes dataset (reconstructed Phase 3)" },
                nutritionSource = nutNote.ifBlank { "USDA FoodData Central SR Legacy (2026.12.25-fdc1)" },
                nutritionCalcVersion = "2026.12.25-fdc1",
                imageStatus = if (isVerifiedImage) RecipeImageStatus.VERIFIED else RecipeImageStatus.PENDING_VERIFICATION,
                imageSearchQuery = RecipeImageMatcher.buildDishSearchQuery(nameAr, nameEn, cuisine, category, ingredients),
                publicationStatus = RecipePublicationStatus.fromRaw(obj.optString("publication_status", if (isWorldVerified) RecipePublicationStatus.VERIFIED.name else RecipePublicationStatus.IMAGE_PENDING.name)),
                auditIssues = if (isWorldVerified) emptyList() else jsonStringList(obj.optJSONArray("audit_issues")),
                isQuarantinedSource = !isWorldVerified,
                libraryVersion = obj.optString("quality_gate_version", RECIPE_LIBRARY_VERSION)
            )
        }
        return meta to parsed
    }

    private fun resolveWorldVerifiedDrawable(drawableName: String): Int = when (drawableName) {
        "img_w_baked_salmon_1798208475776" -> R.drawable.img_w_baked_salmon_1798208475776
        "img_w_banana_pancakes_1798208476033" -> R.drawable.img_w_banana_pancakes_1798208476033
        "img_w_chia_pudding_1798208475076" -> R.drawable.img_w_chia_pudding_1798208475076
        "img_w_chicken_biryani_1798208475422" -> R.drawable.img_w_chicken_biryani_1798208475422
        "img_w_chicken_fajitas_1798208476257" -> R.drawable.img_w_chicken_fajitas_1798208476257
        "img_w_chicken_musakhan_1798208479323" -> R.drawable.img_w_chicken_musakhan_1798208479323
        "img_w_chicken_ramen_1798208491864" -> R.drawable.img_w_chicken_ramen_1798208491864
        "img_w_date_energy_bites_1798208493339" -> R.drawable.img_w_date_energy_bites_1798208493339
        "img_w_fattoush_1798208491792" -> R.drawable.img_w_fattoush_1798208491792
        "img_w_fish_tacos_1798208491154" -> R.drawable.img_w_fish_tacos_1798208491154
        "img_w_overnight_oats_1798208493498" -> R.drawable.img_w_overnight_oats_1798208493498
        "img_w_greek_salad_1798208494619" -> R.drawable.img_w_greek_salad_1798208494619
        "img_w_guacamole_1798208492504" -> R.drawable.img_w_guacamole_1798208492504
        "img_w_harira_1798208507079" -> R.drawable.img_w_harira_1798208507079
        "img_w_herb_chicken_1798208506215" -> R.drawable.img_w_herb_chicken_1798208506215
        "img_w_indian_dal_1798208505829" -> R.drawable.img_w_indian_dal_1798208505829
        "img_w_lentil_burger_1798208508270" -> R.drawable.img_w_lentil_burger_1798208508270
        "img_w_moroccan_lemon_chicken_1798208508782" -> R.drawable.img_w_moroccan_lemon_chicken_1798208508782
        "img_w_moroccan_veg_tagine_1798208527694" -> R.drawable.img_w_moroccan_veg_tagine_1798208527694
        "img_w_mushroom_risotto_1798208509126" -> R.drawable.img_w_mushroom_risotto_1798208509126
        "img_w_pad_thai_1798208541169" -> R.drawable.img_w_pad_thai_1798208541169
        "img_w_pasta_pomodoro_1798208540384" -> R.drawable.img_w_pasta_pomodoro_1798208540384
        "img_w_quinoa_salad_1798208540668" -> R.drawable.img_w_quinoa_salad_1798208540668
        "img_w_stuffed_sweet_potato_1798208542041" -> R.drawable.img_w_stuffed_sweet_potato_1798208542041
        "img_w_thai_green_curry_1798208542199" -> R.drawable.img_w_thai_green_curry_1798208542199
        "img_w_veg_sushi_rolls_1798208540912" -> R.drawable.img_w_veg_sushi_rolls_1798208540912
        else -> 0
    }

    fun ensureLoaded(context: Context): Pair<ImportedRecipeMetadata, List<DiscoveryRecipe>> {
        val m = cachedMetadata
        val r = cachedImportedRecipes
        if (m != null && r != null) return m to r
        synchronized(this) {
            val m2 = cachedMetadata
            val r2 = cachedImportedRecipes
            if (m2 != null && r2 != null) return m2 to r2
            return runCatching {
                val jsonText = context.assets.open(DEDUPED_ASSET_PATH).bufferedReader().use { it.readText() }
                val loaded = parseDedupedJson(jsonText)
                cachedMetadata = loaded.first
                cachedImportedRecipes = loaded.second
                loaded
            }.getOrElse {
                val empty = ImportedRecipeMetadata() to emptyList<DiscoveryRecipe>()
                cachedMetadata = empty.first
                cachedImportedRecipes = empty.second
                empty
            }
        }
    }

    fun clearCacheForTest() {
        cachedMetadata = null
        cachedImportedRecipes = null
        cachedExtendedRecipes = null
        cachedExtendedSizeBytes = 0L
        cachedAuditSummary = null
        cachedUserDisplayableCatalog = null
        cachedLibraryVersion = RECIPE_LIBRARY_VERSION
    }

    fun getUnifiedCoreRecipes(context: Context?): List<DiscoveryRecipe> {
        invalidateIfStaleVersion()
        val builtin = NawashefDiscoveryCatalog.allRecipes
        val imported = context?.let { ensureLoaded(it).second }.orEmpty()
        return builtin + imported
    }

    fun getAllRecipesIncludingExtended(context: Context?): List<DiscoveryRecipe> {
        invalidateIfStaleVersion()
        val core = getUnifiedCoreRecipes(context)
        val ext = context?.let { ensureExtendedLoaded(it) }.orEmpty()
        return (core + ext).distinctBy { it.id.lowercase() }
    }

    /**
     * Strictly returns only recipes that pass every [RecipeQualityGate] check (VERIFIED).
     */
    fun getPublishedRecipes(context: Context?): List<DiscoveryRecipe> {
        val (audited, summary) = RecipeQualityGate.evaluateLibrary(getAllRecipesIncludingExtended(context))
        cachedAuditSummary = summary
        return audited.filter { it.publicationStatus == RecipePublicationStatus.VERIFIED }
    }

    fun peekUserDisplayableCatalog(): List<DiscoveryRecipe>? {
        invalidateIfStaleVersion()
        return cachedUserDisplayableCatalog
    }

    /**
     * Returns only non-quarantined curated Kotlin catalog recipes plus strictly VERIFIED
     * world JSON recipes, keeping all unverified extended Arabic records strictly hidden.
     */
    fun getUserDisplayableCatalog(context: Context? = null): List<DiscoveryRecipe> {
        invalidateIfStaleVersion()
        if (context != null) {
            cachedUserDisplayableCatalog?.let { return it }
            synchronized(this) {
                cachedUserDisplayableCatalog?.let { return it }
                val verifiedWorld = ensureLoaded(context).second
                    .filterNot { it.isQuarantinedSource }
                val all = (NawashefDiscoveryCatalog.allRecipes + verifiedWorld)
                    .filterNot { it.isQuarantinedSource }
                    .distinctBy { it.id.lowercase() }
                val (audited, _) = RecipeQualityGate.evaluateLibrary(all)
                val result = audited.filterNot { it.isQuarantinedSource }
                cachedUserDisplayableCatalog = result
                return result
            }
        }
        val all = NawashefDiscoveryCatalog.allRecipes
            .filterNot { it.isQuarantinedSource }
            .distinctBy { it.id.lowercase() }
        val (audited, _) = RecipeQualityGate.evaluateLibrary(all)
        return audited.filterNot { it.isQuarantinedSource }
    }

    fun getAuditSummary(context: Context?): LibraryQualitySummary {
        cachedAuditSummary?.let { if (it.libraryVersion == RECIPE_LIBRARY_VERSION) return it }
        val (_, summary) = RecipeQualityGate.evaluateLibrary(getAllRecipesIncludingExtended(context))
        cachedAuditSummary = summary
        return summary
    }

    fun getAuditedFullLibrary(context: Context?): Pair<List<DiscoveryRecipe>, LibraryQualitySummary> {
        val res = RecipeQualityGate.evaluateLibrary(getAllRecipesIncludingExtended(context))
        cachedAuditSummary = res.second
        return res
    }

    fun loadPage(
        request: RecipePageRequest,
        account: UserAccount?,
        isArabic: Boolean,
        context: Context? = null,
        extraCoreRecipes: List<DiscoveryRecipe> = emptyList()
    ): RecipePageResult {
        val meta = context?.let { ensureLoaded(it).first } ?: cachedMetadata ?: ImportedRecipeMetadata()
        val imported = if (request.includeImportedEstimated) {
            val world = context?.let { ensureLoaded(it).second } ?: cachedImportedRecipes.orEmpty()
            val extended = context?.let { ensureExtendedLoaded(it) } ?: cachedExtendedRecipes.orEmpty()
            world + extended
        } else {
            emptyList()
        }
        val pool = (NawashefDiscoveryCatalog.allRecipes + extraCoreRecipes + imported)
            .distinctBy { it.id.lowercase() }
            .let { list ->
                if (request.onlyWithExactQuantities) {
                    list.filter { it.reliabilityGrade != ReliabilityGrade.ESTIMATED }
                } else {
                    list
                }
            }
        val filtered = GlobalRecipeSearchEngine.search(
            filter = request.filter,
            account = account,
            isArabic = isArabic,
            recipes = pool
        )
        val safePageSize = request.pageSize.coerceIn(1, 100)
        val safePageIndex = request.pageIndex.coerceAtLeast(0)
        val from = (safePageIndex * safePageSize).coerceAtMost(filtered.size)
        val to = (from + safePageSize).coerceAtMost(filtered.size)
        return RecipePageResult(
            items = filtered.subList(from, to),
            totalCount = filtered.size,
            pageIndex = safePageIndex,
            pageSize = safePageSize,
            hasMore = to < filtered.size,
            metadata = meta
        )
    }

    private fun jsonStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { idx ->
            array.optString(idx).trim().takeIf { it.isNotEmpty() }
        }
    }

    private fun mapMealTypeToCategory(raw: String): FoodCategoryFilter = when {
        raw.contains("فطور") || raw.contains("breakfast", true) -> FoodCategoryFilter.BREAKFAST
        raw.contains("عشاء") || raw.contains("dinner", true) -> FoodCategoryFilter.DINNER
        raw.contains("سلطة") || raw.contains("مقبلات") || raw.contains("salad", true) -> FoodCategoryFilter.SNACKS
        raw.contains("سناك") || raw.contains("snack", true) -> FoodCategoryFilter.SNACKS
        raw.contains("حلو") || raw.contains("dessert", true) -> FoodCategoryFilter.DESSERTS
        raw.contains("مشروب") || raw.contains("drink", true) -> FoodCategoryFilter.DRINKS
        else -> FoodCategoryFilter.LUNCH
    }

    private fun mealTypeEnLabel(raw: String): String = when {
        raw.contains("فطور") -> "Breakfast"
        raw.contains("عشاء") -> "Dinner"
        raw.contains("سلطة") -> "Salad"
        raw.contains("مقبلات") -> "Appetizer"
        raw.contains("سناك") -> "Snack"
        raw.contains("شوربة") -> "Soup"
        else -> "Lunch"
    }

    private fun mapCuisineToRegion(cuisine: String, country: String): WorldRegion {
        val hay = "$cuisine $country".lowercase()
        return when {
            listOf("شام", "خليج", "مغرب", "أردن", "مصر", "فلسطين", "لبنان", "سوريا", "السعودية", "الإمارات", "عمان").any { hay.contains(it) } -> WorldRegion.ARAB
            listOf("آسيا", "اليابان", "الصين", "كوريا", "تايلاند", "الهند", "asian", "indian", "japanese", "thai", "korean").any { hay.contains(it) } -> WorldRegion.ASIAN
            listOf("أوروبا", "إيطاليا", "اليونان", "فرنسا", "إسبانيا", "متوسطي", "europe", "italian", "greek", "mediterranean").any { hay.contains(it) } -> WorldRegion.EUROPEAN
            listOf("أمريكا", "المكسيك", "البرازيل", "americas", "mexico").any { hay.contains(it) } -> WorldRegion.AMERICAS
            listOf("أفريقيا", "africa").any { hay.contains(it) } -> WorldRegion.AFRICAN
            else -> WorldRegion.OTHER
        }
    }

    private fun mapDifficulty(raw: String): RecipeDifficulty = when {
        raw.contains("سهل") || raw.contains("easy", true) -> RecipeDifficulty.EASY
        else -> RecipeDifficulty.MEDIUM
    }
}

object RecipePersonalizationEngine {
    fun recommend(
        account: UserAccount?,
        savedRecipes: List<SavedRecipe>,
        recipes: List<DiscoveryRecipe>,
        isArabic: Boolean,
        limit: Int = 12
    ): List<PersonalizedRecipeRecommendation> {
        val allergies = account?.allergies.orEmpty()
        val avoided = account?.avoidedFoods.orEmpty().map { it.lowercase() }
        val favorites = account?.favoriteFoods.orEmpty().map { it.lowercase() }
        val cuisines = account?.preferredCuisines.orEmpty().map { it.lowercase() }
        val goal = NutritionGoal.fromRaw(account?.nutritionGoal)
        val diet = DietaryStyleOption.fromRaw(account?.dietaryStyle)
        val perMealTarget = ((account?.dailyCalorieTarget ?: 2000) / 3).coerceIn(300, 1100)
        val savedKeywords = savedRecipes
            .flatMap { it.ingredients + listOf(it.cuisine) }
            .map { it.trim().lowercase() }
            .filter { it.length >= 3 }
            .toSet()

        return recipes
            .asSequence()
            // Strict zero-tolerance allergy exclusion (declared + ingredient-inferred)
            .filter { recipe -> AllergenDetector.isSafeForUser(recipe, allergies) }
            .map { recipe ->
                var score = 0
                val reasonsAr = mutableListOf<String>()
                val reasonsEn = mutableListOf<String>()
                val ingBlob = (recipe.ingredientsAr + recipe.ingredientsEn).joinToString(" ").lowercase()
                val titleBlob = "${recipe.titleAr} ${recipe.titleEn}".lowercase()

                // Goal alignment — strictly skip unknown-nutrition starter records
                if (recipe.hasKnownNutrition) {
                    when (goal) {
                        NutritionGoal.LOSE_WEIGHT -> if (recipe.calories in 1..430) {
                            score += 4
                            reasonsAr += "سعرات مناسبة لهدف خفض الوزن"
                            reasonsEn += "Fits your weight-loss calorie goal"
                        }
                        NutritionGoal.GAIN_MUSCLE -> if (recipe.proteinG >= 24.0) {
                            score += 4
                            reasonsAr += "غنية بالبروتين لبناء العضل"
                            reasonsEn += "High protein for muscle gain"
                        }
                        NutritionGoal.MAINTAIN -> if (recipe.calories in (perMealTarget - 180)..(perMealTarget + 180)) {
                            score += 3
                            reasonsAr += "متوازنة مع هدفك اليومي للسعرات"
                            reasonsEn += "Balanced with your daily calorie target"
                        }
                        NutritionGoal.EAT_HEALTHY -> if (recipe.fiberG >= 4.0 || recipe.reliabilityGrade != ReliabilityGrade.ESTIMATED) {
                            score += 2
                            reasonsAr += "خيار متوازن للأكل الصحي اليومي"
                            reasonsEn += "Balanced everyday healthy choice"
                        }
                    }
                }

                // Preferred cuisine
                val cuisineBlob = "${recipe.cuisineAr} ${recipe.cuisineEn} ${recipe.countryAr} ${recipe.countryEn}".lowercase()
                if (cuisines.any { c -> c.isNotBlank() && cuisineBlob.contains(c) }) {
                    score += 4
                    reasonsAr += "من مطبخك المفضل (${recipe.cuisine(true)})"
                    reasonsEn += "Matches your preferred ${recipe.cuisine(false)} cuisine"
                }

                // Favorite foods
                val favMatch = favorites.firstOrNull { f -> f.length >= 2 && (ingBlob.contains(f) || titleBlob.contains(f)) }
                if (favMatch != null) {
                    score += 3
                    reasonsAr += "تتضمن مكونات تفضلها"
                    reasonsEn += "Includes ingredients you like"
                }

                // Dietary style alignment
                when (diet) {
                    DietaryStyleOption.HIGH_PROTEIN -> if (recipe.hasKnownNutrition && recipe.proteinG >= 25.0) {
                        score += 3
                        reasonsAr += "مناسبة لنمطك عالي البروتين"
                        reasonsEn += "Matches your high-protein style"
                    }
                    DietaryStyleOption.KETO -> if (recipe.hasKnownNutrition && recipe.carbsG <= 15.0) {
                        score += 4
                        reasonsAr += "منخفضة الكربوهيدرات (مناسبة للكيتو)"
                        reasonsEn += "Low-carb keto friendly"
                    }
                    DietaryStyleOption.LOW_CARB -> if (recipe.hasKnownNutrition && recipe.carbsG <= 25.0) {
                        score += 3
                        reasonsAr += "منخفضة الكربوهيدرات"
                        reasonsEn += "Low-carb match"
                    }
                    DietaryStyleOption.VEGAN -> if (recipe.dietaryTags.any { it.equals("Vegan", true) || it.contains("نباتي صرف") }) {
                        score += 4
                        reasonsAr += "خيار نباتي صرف"
                        reasonsEn += "Plant-based vegan match"
                    }
                    DietaryStyleOption.VEGETARIAN -> if (recipe.dietaryTags.any { it.equals("Vegetarian", true) || it.contains("نباتي") }) {
                        score += 3
                        reasonsAr += "خيار نباتي"
                        reasonsEn += "Vegetarian match"
                    }
                    DietaryStyleOption.SEAFOOD -> if ("Fish" in AllergenDetector.effectiveAllergens(recipe) || "Shellfish" in AllergenDetector.effectiveAllergens(recipe)) {
                        score += 4
                        reasonsAr += "مناسبة لمحبي المأكولات البحرية"
                        reasonsEn += "Seafood preference match"
                    }
                    else -> Unit
                }

                // Saved recipe affinity
                if (savedKeywords.any { kw -> ingBlob.contains(kw) || cuisineBlob.contains(kw) }) {
                    score += 2
                    if (reasonsAr.isEmpty()) {
                        reasonsAr += "تشبه الوصفات التي حفظتها"
                        reasonsEn += "Similar to your saved recipes"
                    }
                }

                // Penalize avoided foods
                if (avoided.any { av -> av.length >= 2 && (ingBlob.contains(av) || titleBlob.contains(av)) }) {
                    score -= 10
                }

                // Prefer verified/calculated structured nutrition over rough imported estimates
                val isEst = recipe.reliabilityGrade == ReliabilityGrade.ESTIMATED
                if (!isEst) score += 2

                if (allergies.isNotEmpty() && reasonsAr.isEmpty()) {
                    reasonsAr += "آمنة من مسببات الحساسية المسجلة لديك"
                    reasonsEn += "Checked against your recorded allergies"
                }
                if (reasonsAr.isEmpty()) {
                    reasonsAr += "وصفة متوازنة مقترحة لك"
                    reasonsEn += "Balanced pick for your plan"
                }

                PersonalizedRecipeRecommendation(
                    recipe = recipe,
                    score = score,
                    reasonsAr = reasonsAr.distinct(),
                    reasonsEn = reasonsEn.distinct(),
                    isEstimatedNutrition = isEst,
                    hasIncompleteQuantities = isEst && (
                        recipe.nutritionSource.contains("الكميات", true) ||
                            recipe.summaryEn.contains("quantities missing", true)
                        )
                )
            }
            .sortedByDescending { it.score }
            .take(limit)
            .toList()
    }
}
