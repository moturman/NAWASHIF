package com.example.data.model

import kotlin.math.abs

/**
 * Dynamic, preference-aware recommendation & diversification engine for the Home Discovery feed.
 * Strictly reorders verified and displayable real catalog entries without fabricating recipes or metrics.
 */
object HomeDiscoveryEngine {
    const val DEFAULT_STALENESS_MS = 5 * 60 * 1000L // 5 minutes
    const val MAX_RECENT_HISTORY = 24

    fun shouldRefreshOnResume(
        lastUpdatedEpochMs: Long,
        nowEpochMs: Long,
        stalenessMs: Long = DEFAULT_STALENESS_MS
    ): Boolean {
        if (lastUpdatedEpochMs <= 0L) return true
        return (nowEpochMs - lastUpdatedEpochMs) >= stalenessMs
    }

    /**
     * Produces a diversified, fresh-feeling ordering using:
     * - publication/verification quality & known nutrition
     * - user nutrition goal & dietary style alignment
     * - saved/viewed recipe cuisine affinity
     * - recently-shown de-duplication penalty
     * - deterministic seed rotation on manual pull-to-refresh
     * - cuisine & category interleaving to avoid repetitive consecutive rows
     */
    fun diversifyRecipes(
        recipes: List<DiscoveryRecipe>,
        account: UserAccount? = null,
        savedRecipes: List<SavedRecipe> = emptyList(),
        recentlyShownIds: Set<String> = emptySet(),
        viewedRecipeIds: Set<String> = emptySet(),
        refreshSeed: Int = 0
    ): List<DiscoveryRecipe> {
        if (recipes.size <= 1) return recipes

        val goalTag = when (NutritionGoal.fromRaw(account?.nutritionGoal)) {
            NutritionGoal.LOSE_WEIGHT -> DiscoverGoalFilter.LOSE_WEIGHT
            NutritionGoal.GAIN_MUSCLE -> DiscoverGoalFilter.GAIN_MUSCLE
            NutritionGoal.MAINTAIN, NutritionGoal.EAT_HEALTHY -> DiscoverGoalFilter.EAT_HEALTHY
        }

        val savedTitlesLower = savedRecipes.map { it.title.lowercase() }.toSet()
        val preferredCuisines = buildSet {
            account?.preferredCuisines.orEmpty().forEach { add(it.lowercase()) }
            recipes.filter { it.id in viewedRecipeIds || it.titleAr.lowercase() in savedTitlesLower || it.titleEn.lowercase() in savedTitlesLower }
                .forEach { add(it.cuisineEn.lowercase()) }
        }
        val favIngredients = account?.favoriteFoods.orEmpty().map { it.lowercase() }.filter { it.isNotBlank() }

        val scored = recipes.map { recipe ->
            var score = 0
            // 1. Quality & nutrition integrity
            if (recipe.publicationStatus == RecipePublicationStatus.VERIFIED) score += 28
            if (recipe.hasKnownNutrition) score += 16
            if (recipe.reliabilityGrade != ReliabilityGrade.ESTIMATED) score += 8
            if (recipe.stepsAr.isNotEmpty() && recipe.ingredientsAr.isNotEmpty()) score += 6

            // 2. Goal & dietary alignment
            if (recipe.goalTags.contains(goalTag)) score += 10
            if (preferredCuisines.contains(recipe.cuisineEn.lowercase())) score += 9
            if (favIngredients.isNotEmpty()) {
                val ingBlob = (recipe.ingredientsAr + recipe.ingredientsEn).joinToString(" ").lowercase()
                if (favIngredients.any { it in ingBlob }) score += 6
            }

            // 3. Freshness boost for newer records
            if (recipe.publishedAtEpochMs > 1_795_000_000_000L) score += 4

            // 4. De-duplication / freshness rotation
            if (recipe.id in recentlyShownIds && refreshSeed > 0) score -= 22
            if (recipe.id in viewedRecipeIds && refreshSeed > 0) score -= 6

            // 5. Controlled rotation jitter when user refreshes so top slots visibly rotate
            val jitter = if (refreshSeed == 0) {
                0
            } else {
                val h = abs(recipe.id.hashCode() * 31 + refreshSeed * 977)
                h % 19
            }
            recipe to (score + jitter)
        }.sortedByDescending { it.second }

        // Interleave cuisines so consecutive cards are varied whenever possible
        return interleaveByCuisine(scored.map { it.first })
    }

    fun pickRecipeOfTheDay(
        candidates: List<DiscoveryRecipe>,
        recentlyShownIds: Set<String> = emptySet(),
        refreshSeed: Int = 0,
        fallback: DiscoveryRecipe
    ): DiscoveryRecipe {
        if (candidates.isEmpty()) return fallback
        val verifiedPool = candidates.filter { it.publicationStatus == RecipePublicationStatus.VERIFIED && it.hasKnownNutrition }
        val pool = verifiedPool.ifEmpty { candidates.filter { it.hasKnownNutrition } }.ifEmpty { candidates }
        val freshPool = pool.filterNot { it.id in recentlyShownIds }.ifEmpty { pool }
        val idx = abs(refreshSeed) % freshPool.size
        return freshPool[idx]
    }

    private fun interleaveByCuisine(ordered: List<DiscoveryRecipe>): List<DiscoveryRecipe> {
        if (ordered.size <= 2) return ordered
        val remaining = ArrayDeque(ordered)
        val result = ArrayList<DiscoveryRecipe>(ordered.size)
        var lastCuisine = ""

        while (remaining.isNotEmpty()) {
            val nextIdx = remaining.indexOfFirst { it.cuisineEn.lowercase() != lastCuisine }
            val chosen = if (nextIdx >= 0) {
                val item = remaining.elementAt(nextIdx)
                remaining.removeAt(nextIdx)
                item
            } else {
                remaining.removeFirst()
            }
            result.add(chosen)
            lastCuisine = chosen.cuisineEn.lowercase()
        }
        return result
    }
}
