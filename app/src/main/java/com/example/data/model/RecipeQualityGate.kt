package com.example.data.model

import java.util.Locale
import kotlin.math.abs

const val RECIPE_LIBRARY_VERSION = "2026.12.25-qg1"

/**
 * Mandatory honest publication status enforced across all recipe sources.
 * Only [VERIFIED] recipes pass strict full-library publication checks.
 */
enum class RecipePublicationStatus(val arLabel: String, val enLabel: String) {
    VERIFIED("موثّق ومنشور", "Verified"),
    NEEDS_REVIEW("بانتظار مراجعة المحتوى", "Needs Review"),
    NUTRITION_PENDING("بانتظار التغذية", "Nutrition Pending"),
    IMAGE_PENDING("بانتظار الصورة", "Image Pending"),
    REJECTED("مرفوض / محجوب", "Rejected");

    companion object {
        fun fromRaw(raw: String?): RecipePublicationStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NEEDS_REVIEW
    }
}

/**
 * Scientific 8-field nutrition breakdown. Optional micronutrients remain null
 * when unverified so the app NEVER fabricates fake zero values.
 */
data class RecipeNutritionBreakdown(
    val calories: Int?,
    val proteinG: Double?,
    val carbsG: Double?,
    val fatG: Double?,
    val fiberG: Double?,
    val sugarG: Double?,
    val saturatedFatG: Double?,
    val sodiumMg: Double?,
    val servingsBase: Int = 1,
    val isEstimated: Boolean = false,
    val source: String = "",
    val calculationVersion: String = RECIPE_LIBRARY_VERSION,
    val rawVsCookedNote: String = "",
    val oilAbsorptionNote: String = "",
    val discardedLiquidNote: String = ""
) {
    val hasCoreMacros: Boolean
        get() = (calories ?: 0) > 0 && ((proteinG ?: 0.0) > 0.0 || (carbsG ?: 0.0) > 0.0 || (fatG ?: 0.0) > 0.0)

    val missingMicronutrients: List<String>
        get() = buildList {
            if (fiberG == null) add("fiberG")
            if (sugarG == null) add("sugarG")
            if (saturatedFatG == null) add("saturatedFatG")
            if (sodiumMg == null) add("sodiumMg")
        }

    val isCompleteEightField: Boolean
        get() = hasCoreMacros && missingMicronutrients.isEmpty() && !isEstimated

    fun scaledTotals(servings: Int): RecipeNutritionBreakdown {
        val mult = servings.coerceAtLeast(1)
        return copy(
            calories = calories?.times(mult),
            proteinG = proteinG?.let { round1(it * mult) },
            carbsG = carbsG?.let { round1(it * mult) },
            fatG = fatG?.let { round1(it * mult) },
            fiberG = fiberG?.let { round1(it * mult) },
            sugarG = sugarG?.let { round1(it * mult) },
            saturatedFatG = saturatedFatG?.let { round1(it * mult) },
            sodiumMg = sodiumMg?.let { round1(it * mult) }
        )
    }

    private fun round1(value: Double): Double = kotlin.math.round(value * 10.0) / 10.0
}

data class RecipeQualityAuditResult(
    val recipeId: String,
    val titleValid: Boolean,
    val ingredientsSufficient: Boolean,
    val quantitiesExact: Boolean,
    val stepsSufficient: Boolean,
    val stepsUniqueAndNonGeneric: Boolean,
    val identityValid: Boolean,
    val identityCriticalFailure: Boolean,
    val nutritionPresent: Boolean,
    val nutritionMacroConsistent: Boolean,
    val nutritionEightFieldComplete: Boolean,
    val imageUniqueAndValid: Boolean,
    val timingValid: Boolean,
    val issues: List<String>,
    val status: RecipePublicationStatus
) {
    val isStrictVerified: Boolean
        get() = status == RecipePublicationStatus.VERIFIED
}

data class LibraryQualitySummary(
    val libraryVersion: String = RECIPE_LIBRARY_VERSION,
    val totalAudited: Int = 0,
    val verifiedCount: Int = 0,
    val needsReviewCount: Int = 0,
    val nutritionPendingCount: Int = 0,
    val imagePendingCount: Int = 0,
    val rejectedCount: Int = 0,
    val quarantinedJsonCount: Int = 0,
    val coreCuratedCount: Int = 0,
    val uniqueStepSequences: Int = 0,
    val macroMismatchCount: Int = 0,
    val identityFailureCount: Int = 0,
    val missingImageCount: Int = 0,
    val sharedDrawableCount: Int = 0
)

internal fun normalizeAuditText(text: String): String {
    return text.trim().lowercase(Locale.ROOT)
        .replace(Regex("[ًٌٍَُِّْـ]"), "")
        .replace(Regex("[إأآا]"), "ا")
        .replace('ة', 'ه')
        .replace('ى', 'ي')
        .replace(Regex("""[^\p{L}\d]+"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()
}

object RecipeIdentityValidator {
    private data class IdentityRule(
        val id: String,
        val titleRegex: Regex,
        val requiredAnyTokens: List<String>,
        val forbiddenTokens: List<String> = emptyList(),
        val stepCueRegex: Regex? = null
    )

    private val RULES = listOf(
        IdentityRule(
            "MANSAF_IDENTITY",
            Regex("""(?:^|\s)(?:منسف|mansaf)(?:\s|$)""", RegexOption.IGNORE_CASE),
            requiredAnyTokens = listOf("جميد", "لبن", "jameed"),
            forbiddenTokens = listOf("سمك", "salmon", "shrimp")
        ),
        IdentityRule(
            "MAQLUBA_IDENTITY",
            Regex("""(?:^|\s)(?:مقلوبة|maqluba|maklouba)(?:\s|$)""", RegexOption.IGNORE_CASE),
            requiredAnyTokens = listOf("أرز", "رز", "rice"),
            stepCueRegex = Regex("""(?:قلب|اقلب|مقلوب|flip|invert|turn\s+upside)""", RegexOption.IGNORE_CASE)
        ),
        IdentityRule(
            "KABSA_IDENTITY",
            Regex("""(?:^|\s)(?:كبسة|kabsa)(?:\s|$)""", RegexOption.IGNORE_CASE),
            requiredAnyTokens = listOf("أرز", "رز", "بسمتي", "rice")
        ),
        IdentityRule(
            "MANDI_IDENTITY",
            Regex("""(?:^|\s)(?:مندي|mandi)(?:\s|$)""", RegexOption.IGNORE_CASE),
            requiredAnyTokens = listOf("أرز", "رز", "بسمتي", "rice")
        ),
        IdentityRule(
            "SHAKSHOUKA_IDENTITY",
            Regex("""(?:^|\s)(?:شكشوكة|shakshouka|shakshuka)(?:\s|$)""", RegexOption.IGNORE_CASE),
            requiredAnyTokens = listOf("بيض", "egg"),
            forbiddenTokens = listOf("شوفان", "oats")
        ),
        IdentityRule(
            "HUMMUS_IDENTITY",
            Regex("""(?:^|\s)(?:حمص\s*بالطحينة|حمص\s*كلاسيك|hummus)(?:\s|$)""", RegexOption.IGNORE_CASE),
            requiredAnyTokens = listOf("حمص", "طحينة", "chickpea", "tahini"),
            forbiddenTokens = listOf("شوفان", "سمك")
        ),
        IdentityRule(
            "FATTOUSH_IDENTITY",
            Regex("""(?:^|\s)(?:فتوش|fattoush)(?:\s|$)""", RegexOption.IGNORE_CASE),
            requiredAnyTokens = listOf("خبز", "خس", "خيار", "طماطم", "سماق", "bread", "sumac")
        ),
        IdentityRule(
            "TABBOULEH_IDENTITY",
            Regex("""(?:^|\s)(?:تبولة|tabbouleh|tabbouli)(?:\s|$)""", RegexOption.IGNORE_CASE),
            requiredAnyTokens = listOf("بقدونس", "برغل", "parsley", "bulgur")
        ),
        IdentityRule(
            "SALMON_IDENTITY",
            Regex("""(?:^|\s)(?:سلمون|salmon)(?:\s|$)""", RegexOption.IGNORE_CASE),
            requiredAnyTokens = listOf("سلمون", "salmon")
        ),
        IdentityRule(
            "CHICKEN_IDENTITY",
            Regex("""(?:^|\s)(?:دجاج|chicken)(?:\s|$)""", RegexOption.IGNORE_CASE),
            requiredAnyTokens = listOf("دجاج", "chicken")
        )
    )

    data class IdentityResult(val issues: List<String>, val hasCriticalFailure: Boolean)

    fun validate(recipe: DiscoveryRecipe): IdentityResult {
        val titleBlob = "${recipe.titleAr} ${recipe.titleEn}".trim()
        val ingBlob = (recipe.ingredientsAr + recipe.ingredientsEn).joinToString(" ").lowercase(Locale.ROOT)
        val stepsBlob = (recipe.stepsAr + recipe.stepsEn).joinToString(" ").lowercase(Locale.ROOT)
        val issues = mutableListOf<String>()
        var critical = false

        for (rule in RULES) {
            if (!rule.titleRegex.containsMatchIn(titleBlob)) continue
            if (rule.requiredAnyTokens.isNotEmpty() && rule.requiredAnyTokens.none { ingBlob.contains(it.lowercase(Locale.ROOT)) }) {
                issues += "${rule.id}_MISSING_SIGNATURE_INGREDIENT"
            }
            if (rule.forbiddenTokens.isNotEmpty() && rule.forbiddenTokens.any { ingBlob.contains(it.lowercase(Locale.ROOT)) }) {
                issues += "${rule.id}_FORBIDDEN_INGREDIENT"
                critical = true
            }
            if (rule.stepCueRegex != null && !rule.stepCueRegex.containsMatchIn(stepsBlob)) {
                issues += "${rule.id}_MISSING_SIGNATURE_TECHNIQUE"
            }
        }
        return IdentityResult(issues, critical)
    }
}

object CookingInstructionsValidator {
    private val GENERIC_PHRASES = listOf(
        "حضّر المكونات واطهِ حسب النوع حتى النضج",
        "اغسل المكونات وجهّزها وقطّع ما يلزم",
        "حضّر التتبيلة أو خليط الطهي المناسب",
        "prepare ingredients and cook until properly done",
        "prepare according to listed ingredients",
        "حسب طبيعة الطبق",
        "حسب نوع الحلوى",
        "حتى تنضج المكونات تمامًا وتتماسك النكهات",
        "يُقدم الطبق دافئًا أو باردًا"
    )

    private val QTY_REGEX = Regex(
        """(?:^|[\s(])(?:\d+(?:[.,/]\d+)?|[٠-٩]+(?:[.,/][٠-٩]+)?|[½¼¾⅓⅔⅛])"""
    )

    private val UNIT_REGEX = Regex(
        """(?:\b(?:g|gr|gram|grams|kg|ml|l|tbsp|tsp|cup|cups|oz|lb|clove|cloves|slice|slices|piece|pieces|pinch)\b|جم|غم|غرام|جرام|كجم|كيلو|مل|لتر|م\.ك|م\.ص|ملعقة|ملاعق|كوب|أكواب|فص|فصوص|حبة|حبات|شريحة|شرائح|رشة|ضمة|بصلة)""",
        RegexOption.IGNORE_CASE
    )

    fun hasExactQuantities(recipe: DiscoveryRecipe): Boolean {
        if (recipe.structuredIngredients.isNotEmpty()) {
            return recipe.structuredIngredients.all { it.amountG > 0.0 }
        }
        val lines = recipe.ingredientsAr.ifEmpty { recipe.ingredientsEn }
        if (lines.isEmpty()) return false
        val matched = lines.count { line -> QTY_REGEX.containsMatchIn(line) && UNIT_REGEX.containsMatchIn(line) }
        return matched.toDouble() / lines.size.toDouble() >= 0.7
    }

    fun stepSignature(steps: List<String>): String =
        steps.mapNotNull { s -> normalizeAuditText(s).takeIf { it.isNotEmpty() } }.joinToString(" | ")

    fun containsGenericTemplate(steps: List<String>): Boolean {
        val blob = steps.joinToString(" ").lowercase(Locale.ROOT)
        return GENERIC_PHRASES.any { blob.contains(it.lowercase(Locale.ROOT)) }
    }
}

object RecipeNutritionIntegrityValidator {
    fun macroCalories(proteinG: Double, carbsG: Double, fatG: Double): Double =
        proteinG * 4.0 + carbsG * 4.0 + fatG * 9.0

    fun isMacroConsistent(calories: Int, proteinG: Double, carbsG: Double, fatG: Double): Boolean {
        if (calories <= 0) return false
        val computed = macroCalories(proteinG, carbsG, fatG)
        val delta = abs(computed - calories.toDouble())
        val tolerance = maxOf(65.0, calories * 0.22)
        return delta <= tolerance
    }

    fun toBreakdown(recipe: DiscoveryRecipe): RecipeNutritionBreakdown {
        val hasMacros = recipe.calories > 0 && (recipe.proteinG > 0.0 || recipe.carbsG > 0.0 || recipe.fatG > 0.0)
        return RecipeNutritionBreakdown(
            calories = if (recipe.calories > 0) recipe.calories else null,
            proteinG = if (hasMacros) recipe.proteinG else null,
            carbsG = if (hasMacros) recipe.carbsG else null,
            fatG = if (hasMacros) recipe.fatG else null,
            fiberG = if (hasMacros && recipe.hasVerifiedFiber) recipe.fiberG else null,
            sugarG = recipe.sugarG,
            saturatedFatG = recipe.saturatedFatG,
            sodiumMg = recipe.sodiumMg,
            servingsBase = recipe.servings.coerceAtLeast(1),
            isEstimated = recipe.reliabilityGrade == ReliabilityGrade.ESTIMATED,
            source = recipe.nutritionSource,
            calculationVersion = recipe.nutritionCalcVersion.ifBlank { RECIPE_LIBRARY_VERSION },
            rawVsCookedNote = recipe.nutritionMethodNote
        )
    }
}

object RecipeQualityGate {
    private val WATERMARK_REGEX = Regex(
        """(?:shutterstock|gettyimages|istockphoto|alamy|depositphotos|123rf|dreamstime|watermark)""",
        RegexOption.IGNORE_CASE
    )

    fun evaluate(
        recipe: DiscoveryRecipe,
        stepSignatureCounts: Map<String, Int> = emptyMap(),
        imageKeyCounts: Map<String, Int> = emptyMap(),
        duplicateIds: Set<String> = emptySet(),
        firstStepCounts: Map<String, Int> = emptyMap()
    ): RecipeQualityAuditResult {
        val issues = mutableListOf<String>()
        val titleValid = recipe.titleAr.isNotBlank() || recipe.titleEn.isNotBlank()
        if (!titleValid) issues += "MISSING_TITLE"
        if (recipe.id.lowercase(Locale.ROOT) in duplicateIds) issues += "DUPLICATE_ID"

        val ingredients = recipe.ingredientsAr.ifEmpty { recipe.ingredientsEn }
        val ingredientsSufficient = ingredients.size >= 2
        if (!ingredientsSufficient) issues += "INSUFFICIENT_INGREDIENTS"

        val quantitiesExact = CookingInstructionsValidator.hasExactQuantities(recipe)
        if (!quantitiesExact) issues += "MISSING_EXACT_QUANTITIES"

        val steps = recipe.stepsAr.ifEmpty { recipe.stepsEn }
        val stepsSufficient = steps.size >= 3
        if (!stepsSufficient) issues += "INSUFFICIENT_STEPS"

        val sig = CookingInstructionsValidator.stepSignature(steps)
        val duplicatedSteps = sig.isNotEmpty() && (stepSignatureCounts[sig] ?: 0) > 1
        val genericTemplate = CookingInstructionsValidator.containsGenericTemplate(steps)
        val repeatedFirst = steps.firstOrNull()?.let { (firstStepCounts[normalizeAuditText(it)] ?: 0) >= 20 } == true
        val stepsUniqueAndNonGeneric = !duplicatedSteps && !genericTemplate && !repeatedFirst
        if (duplicatedSteps) issues += "DUPLICATE_STEP_TEMPLATE"
        else if (genericTemplate) issues += "GENERIC_TEMPLATE_STEP"
        if (repeatedFirst) issues += "GENERIC_REPEATED_FIRST_STEP"

        val identityRes = RecipeIdentityValidator.validate(recipe)
        issues.addAll(identityRes.issues)

        val breakdown = RecipeNutritionIntegrityValidator.toBreakdown(recipe)
        val nutritionPresent = breakdown.hasCoreMacros
        val nutritionMacroConsistent = nutritionPresent &&
            RecipeNutritionIntegrityValidator.isMacroConsistent(
                recipe.calories, recipe.proteinG, recipe.carbsG, recipe.fatG
            )
        val rangeOk = nutritionPresent &&
            recipe.calories in 15..3500 &&
            recipe.proteinG >= 0.0 && recipe.carbsG >= 0.0 && recipe.fatG >= 0.0
        val nutritionEightFieldComplete = breakdown.isCompleteEightField && nutritionMacroConsistent && rangeOk

        if (!nutritionPresent) {
            issues += "MISSING_NUTRITION"
        } else {
            if (recipe.reliabilityGrade == ReliabilityGrade.ESTIMATED) {
                issues += "ESTIMATED_UNCALCULATED_NUTRITION"
            }
            if (!nutritionMacroConsistent) {
                issues += "MACRO_CALORIE_MISMATCH"
            }
            if (!rangeOk) {
                issues += "IMPLAUSIBLE_NUTRITION_RANGE"
            }
        }
        if (breakdown.missingMicronutrients.isNotEmpty()) {
            issues += "INCOMPLETE_MICRONUTRITION(${breakdown.missingMicronutrients.joinToString(",")})"
        }

        val timingValid = recipe.prepMinutes > 0 && recipe.servings > 0
        if (recipe.prepMinutes <= 0) issues += "INVALID_COOKING_TIME"
        if (recipe.servings <= 0) issues += "INVALID_SERVINGS"

        val imageKey = recipe.imageUrl.trim().ifBlank {
            if (recipe.imageResId != 0) "drawable:${recipe.imageResId}" else ""
        }
        val imageUniqueAndValid = when {
            imageKey.isEmpty() -> {
                issues += "MISSING_IMAGE"
                false
            }
            recipe.imageUrl.isNotBlank() -> when {
                !recipe.imageUrl.trim().startsWith("https://", ignoreCase = true) -> {
                    issues += "NON_HTTPS_IMAGE_URL"
                    false
                }
                WATERMARK_REGEX.containsMatchIn(recipe.imageUrl) -> {
                    issues += "WATERMARKED_IMAGE_URL"
                    false
                }
                (imageKeyCounts[imageKey] ?: 0) > 1 -> {
                    issues += "DUPLICATE_IMAGE_URL"
                    false
                }
                recipe.imageStatus != RecipeImageStatus.VERIFIED -> {
                    issues += "IMAGE_PENDING_VERIFICATION"
                    false
                }
                else -> true
            }
            else -> {
                if ((imageKeyCounts[imageKey] ?: 0) > 1) {
                    issues += "SHARED_DRAWABLE_PLACEHOLDER"
                    false
                } else {
                    recipe.imageStatus == RecipeImageStatus.VERIFIED
                }
            }
        }

        val hasCriticalFailure = !titleValid ||
            (recipe.id.lowercase(Locale.ROOT) in duplicateIds) ||
            !ingredientsSufficient ||
            !stepsSufficient ||
            identityRes.hasCriticalFailure

        val hasContentReviewBlocker = !quantitiesExact ||
            !stepsUniqueAndNonGeneric ||
            identityRes.issues.isNotEmpty() ||
            !timingValid

        val hasNutritionBlocker = !nutritionEightFieldComplete

        val status = when {
            hasCriticalFailure -> RecipePublicationStatus.REJECTED
            hasContentReviewBlocker -> RecipePublicationStatus.NEEDS_REVIEW
            hasNutritionBlocker -> RecipePublicationStatus.NUTRITION_PENDING
            !imageUniqueAndValid -> RecipePublicationStatus.IMAGE_PENDING
            else -> RecipePublicationStatus.VERIFIED
        }

        return RecipeQualityAuditResult(
            recipeId = recipe.id,
            titleValid = titleValid,
            ingredientsSufficient = ingredientsSufficient,
            quantitiesExact = quantitiesExact,
            stepsSufficient = stepsSufficient,
            stepsUniqueAndNonGeneric = stepsUniqueAndNonGeneric,
            identityValid = identityRes.issues.isEmpty(),
            identityCriticalFailure = identityRes.hasCriticalFailure,
            nutritionPresent = nutritionPresent,
            nutritionMacroConsistent = nutritionMacroConsistent,
            nutritionEightFieldComplete = nutritionEightFieldComplete,
            imageUniqueAndValid = imageUniqueAndValid,
            timingValid = timingValid,
            issues = issues,
            status = status
        )
    }

    fun evaluateLibrary(recipes: List<DiscoveryRecipe>): Pair<List<DiscoveryRecipe>, LibraryQualitySummary> {
        val idCounts = recipes.groupingBy { it.id.lowercase(Locale.ROOT) }.eachCount()
        val duplicateIds = idCounts.filterValues { it > 1 }.keys
        val stepSigCounts = recipes
            .map { CookingInstructionsValidator.stepSignature(it.stepsAr.ifEmpty { it.stepsEn }) }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
        val firstStepCounts = recipes
            .mapNotNull { it.stepsAr.ifEmpty { it.stepsEn }.firstOrNull()?.let(::normalizeAuditText) }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
        val imageKeyCounts = recipes
            .map { r -> r.imageUrl.trim().ifBlank { if (r.imageResId != 0) "drawable:${r.imageResId}" else "" } }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()

        var verified = 0
        var needsReview = 0
        var nutritionPending = 0
        var imagePending = 0
        var rejected = 0
        var macroMismatch = 0
        var identityFailure = 0
        var missingImage = 0
        var sharedDrawable = 0
        var quarantined = 0
        var coreCurated = 0

        val updated = recipes.map { r ->
            val result = evaluate(r, stepSigCounts, imageKeyCounts, duplicateIds, firstStepCounts)
            when (result.status) {
                RecipePublicationStatus.VERIFIED -> verified++
                RecipePublicationStatus.NEEDS_REVIEW -> needsReview++
                RecipePublicationStatus.NUTRITION_PENDING -> nutritionPending++
                RecipePublicationStatus.IMAGE_PENDING -> imagePending++
                RecipePublicationStatus.REJECTED -> rejected++
            }
            if (result.nutritionPresent && !result.nutritionMacroConsistent) macroMismatch++
            if (!result.identityValid) identityFailure++
            if ("MISSING_IMAGE" in result.issues) missingImage++
            if ("SHARED_DRAWABLE_PLACEHOLDER" in result.issues) sharedDrawable++

            val isQuarantined = r.isQuarantinedSource || result.status == RecipePublicationStatus.REJECTED
            if (isQuarantined) quarantined++
            if (r.isCoreCuratedKotlin) coreCurated++

            r.copy(
                publicationStatus = result.status,
                auditIssues = result.issues,
                libraryVersion = RECIPE_LIBRARY_VERSION
            )
        }

        val summary = LibraryQualitySummary(
            libraryVersion = RECIPE_LIBRARY_VERSION,
            totalAudited = updated.size,
            verifiedCount = verified,
            needsReviewCount = needsReview,
            nutritionPendingCount = nutritionPending,
            imagePendingCount = imagePending,
            rejectedCount = rejected,
            quarantinedJsonCount = quarantined,
            coreCuratedCount = coreCurated,
            uniqueStepSequences = stepSigCounts.size,
            macroMismatchCount = macroMismatch,
            identityFailureCount = identityFailure,
            missingImageCount = missingImage,
            sharedDrawableCount = sharedDrawable
        )
        return updated to summary
    }

    /**
     * Checks whether a Firestore [GlobalRecipeDoc] can be saved as VERIFIED.
     * Never allows unverified/corrupted recipes to masquerade as VERIFIED in production.
     */
    fun auditFirestoreDoc(doc: GlobalRecipeDoc): RecipeQualityAuditResult {
        val temp = DiscoveryRecipe(
            id = doc.id,
            titleAr = doc.titleAr,
            titleEn = doc.titleEn,
            summaryAr = doc.summaryAr,
            summaryEn = doc.summaryEn,
            cuisineAr = doc.cuisineAr,
            cuisineEn = doc.cuisineEn,
            category = FoodCategoryFilter.entries.firstOrNull { it.name.equals(doc.category, true) } ?: FoodCategoryFilter.LUNCH,
            goalTags = emptyList(),
            difficulty = RecipeDifficulty.MEDIUM,
            prepMinutes = doc.prepMinutes + doc.cookMinutes,
            cookMinutes = doc.cookMinutes,
            servings = doc.servings,
            calories = doc.calories,
            proteinG = doc.proteinG,
            carbsG = doc.carbsG,
            fatG = doc.fatG,
            fiberG = doc.fiberG,
            hasVerifiedFiber = doc.fiberG > 0.0,
            sugarG = doc.sugarG,
            saturatedFatG = doc.saturatedFatG,
            sodiumMg = doc.sodiumMg,
            imageResId = 0,
            imageUrl = doc.imageUrl,
            imageStatus = RecipeImageStatus.fromRaw(doc.imageStatus),
            publishedAtEpochMs = 0L,
            ingredientsAr = doc.ingredientsAr,
            ingredientsEn = doc.ingredientsEn,
            stepsAr = doc.stepsAr,
            stepsEn = doc.stepsEn,
            allergens = doc.allergens,
            reliabilityGrade = ReliabilityGrade.fromRaw(doc.reliabilityGrade),
            verificationStatus = VerificationStatus.fromRaw(doc.verificationStatus),
            recipeSource = doc.recipeSource,
            nutritionSource = doc.nutritionSource
        )
        return evaluate(temp)
    }
}
