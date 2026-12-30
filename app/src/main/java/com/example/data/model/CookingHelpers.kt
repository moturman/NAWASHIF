package com.example.data.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class CookingCompletionStatus(
    val onFinalStep: Boolean,
    val allIngredientsChecked: Boolean,
    val checkedIngredientsCount: Int,
    val totalIngredientsCount: Int,
    val currentStepNumber: Int,
    val totalStepsCount: Int
) {
    val isFullyComplete: Boolean
        get() = onFinalStep && (totalIngredientsCount == 0 || allIngredientsChecked)
}

/**
 * Deterministic helpers for interactive cooking:
 * - Numeric ingredient scaling (Arabic-Indic digits, Unicode fractions, decimals, ratios)
 * - Temperature & duration extraction from step text (avoids scaling oven temps / cook times)
 * - Ingredient-to-step linking (Arabic `الـ` normalization + English token matching)
 * - Honest completion checking before logging a recipe as cooked
 */
object CookingHelpers {
    private val UNICODE_FRACTIONS = mapOf(
        '½' to 0.5,
        '¼' to 0.25,
        '¾' to 0.75,
        '⅓' to (1.0 / 3.0),
        '⅔' to (2.0 / 3.0),
        '⅛' to 0.125,
        '⅜' to 0.375,
        '⅝' to 0.625,
        '⅞' to 0.875
    )

    private val NON_SCALABLE_UNIT_REGEX = Regex(
        """^\s*(?:°|c\b|f\b|درجة|درجه|دقائق|دقيقة|دقيقه|ساعة|ساعات|ساعه|ثانية|ثوان|ثواني|mins?\b|minutes?\b|hrs?\b|hours?\b|secs?\b|seconds?\b|سم\b|cm\b|mm\b)""",
        RegexOption.IGNORE_CASE
    )

    private val NUMBER_TOKEN_REGEX = Regex(
        """(?<![\p{L}\d])(\d+\s*/\s*\d+|\d+(?:[.,]\d+)?|[½¼¾⅓⅔⅛⅜⅝⅞])"""
    )

    private val TEMP_REGEX = Regex(
        """(\d{2,3})\s*(?:°\s*[CFcf]|درجة(?:\s*مئوية)?|درجه(?:\s*مئويه)?|degrees?\s*[CFcf]?)"""
    )

    private val MINUTES_REGEX = Regex(
        """(\d{1,3})\s*(?:دقيقة|دقيقه|دقائق|د\.|mins?\b|minutes?\b)""",
        RegexOption.IGNORE_CASE
    )

    private val HOURS_REGEX = Regex(
        """(\d{1,2}(?:[.,]\d+)?)\s*(?:ساعة|ساعه|ساعات|hrs?\b|hours?\b)""",
        RegexOption.IGNORE_CASE
    )

    private val SECONDS_REGEX = Regex(
        """(\d{1,3})\s*(?:ثانية|ثانيه|ثوان|ثواني|secs?\b|seconds?\b)""",
        RegexOption.IGNORE_CASE
    )

    private val STOP_WORDS = setOf(
        "في", "من", "على", "إلى", "الى", "مع", "عن", "أو", "او", "و", "ثم", "حتى",
        "كوب", "أكواب", "ملعقة", "ملاعق", "كبيرة", "صغيرة", "كبير", "صغير", "جرام", "جم",
        "غ", "غم", "كجم", "مل", "لتر", "حبة", "حبات", "فص", "فصوص", "رشة", "شريحة", "شرائح",
        "مفروم", "مفرومة", "مقطع", "مقطعة", "مطحون", "مسلوق", "طازج", "طازجة", "ناعم", "نصف",
        "ربع", "cup", "cups", "tbsp", "tsp", "tablespoon", "teaspoon", "gram", "grams",
        "kg", "ml", "oz", "lb", "lbs", "pinch", "clove", "cloves", "slice", "slices",
        "chopped", "diced", "minced", "fresh", "ground", "large", "small", "medium", "to",
        "of", "and", "or", "for", "with", "the", "a", "an"
    )

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(NawashefHelpers.normalizeAsciiDigit(ch) ?: ch)
        }
        return sb.toString()
    }

    private fun formatScaledNumber(value: Double): String {
        val roundedInt = value.roundToInt()
        if (abs(value - roundedInt) < 0.04) {
            return roundedInt.toString()
        }
        val roundedQuarter = (value * 4.0).roundToInt() / 4.0
        val whole = roundedQuarter.toInt()
        val frac = roundedQuarter - whole
        val unicode = when {
            abs(frac - 0.25) < 0.02 -> "¼"
            abs(frac - 0.5) < 0.02 -> "½"
            abs(frac - 0.75) < 0.02 -> "¾"
            else -> null
        }
        if (unicode != null) {
            return if (whole > 0) "$whole $unicode" else unicode
        }
        val oneDec = (value * 10.0).roundToInt() / 10.0
        return if (abs(oneDec - oneDec.toInt()) < 0.05) {
            oneDec.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", oneDec)
        }
    }

    fun scaleIngredientLine(rawLine: String, servings: Int): String {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty() || servings <= 1) return trimmed

        val normalized = normalizeDigits(trimmed)
        var scaledAny = false

        val result = NUMBER_TOKEN_REGEX.replace(normalized) { match ->
            val token = match.value
            val after = normalized.substring(match.range.last + 1)
            if (NON_SCALABLE_UNIT_REGEX.containsMatchIn(after)) {
                return@replace token
            }
            val parsed: Double? = when {
                token.length == 1 && token[0] in UNICODE_FRACTIONS -> UNICODE_FRACTIONS[token[0]]
                token.contains('/') -> {
                    val parts = token.split('/').map { it.trim().toDoubleOrNull() }
                    val numerator = if (parts.size == 2) parts[0] else null
                    val denominator = if (parts.size == 2) parts[1] else null
                    if (numerator != null && denominator != null && denominator > 0.0) {
                        numerator / denominator
                    } else null
                }
                else -> token.replace(',', '.').toDoubleOrNull()
            }
            if (parsed != null && parsed > 0.0 && parsed < 5000.0) {
                scaledAny = true
                formatScaledNumber(parsed * servings)
            } else {
                token
            }
        }

        // Collapse accidental "2 ½" style mixed number edge case if original had "1½" -> already handled or show multiplier when no numeric qty exists
        return if (scaledAny) result else "$trimmed (×$servings)"
    }

    private val STEP_SCALABLE_UNIT_REGEX = Regex(
        """^\s*(?:كوب|أكواب|اكواب|ملعقة|ملاعق|م\.ك|م\.ص|جرام|جم|غم|غرام|كجم|كيلو|مل|لتر|فص|فصوص|حبة|حبات|شريحة|شرائح|cup|cups|tbsp|tsp|tablespoons?|teaspoons?|grams?|g\b|kg\b|ml\b|l\b|oz\b|lbs?\b|cloves?|slices?)""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Scales ingredient amounts referenced inside cooking step text (1x..4x)
     * strictly when followed by a recognized culinary quantity unit.
     * Cooking times, temperatures, pan dimensions, and step counts are NEVER scaled.
     */
    fun scaleStepInstruction(stepText: String, servings: Int): String {
        val trimmed = stepText.trim()
        if (trimmed.isEmpty() || servings <= 1) return trimmed
        val normalized = normalizeDigits(trimmed)
        return NUMBER_TOKEN_REGEX.replace(normalized) { match ->
            val token = match.value
            val after = normalized.substring(match.range.last + 1)
            if (NON_SCALABLE_UNIT_REGEX.containsMatchIn(after)) {
                return@replace token
            }
            if (!STEP_SCALABLE_UNIT_REGEX.containsMatchIn(after)) {
                return@replace token
            }
            val parsed: Double? = when {
                token.length == 1 && token[0] in UNICODE_FRACTIONS -> UNICODE_FRACTIONS[token[0]]
                token.contains('/') -> {
                    val parts = token.split('/').map { it.trim().toDoubleOrNull() }
                    val numerator = if (parts.size == 2) parts[0] else null
                    val denominator = if (parts.size == 2) parts[1] else null
                    if (numerator != null && denominator != null && denominator > 0.0) {
                        numerator / denominator
                    } else null
                }
                else -> token.replace(',', '.').toDoubleOrNull()
            }
            if (parsed != null && parsed > 0.0 && parsed < 5000.0) {
                formatScaledNumber(parsed * servings)
            } else {
                token
            }
        }
    }

    fun formatCaloriesSummary(caloriesPerServing: Int, servings: Int, isArabic: Boolean): String {
        if (caloriesPerServing <= 0) {
            return if (isArabic) "السعرات غير محددة بعد" else "Calories pending verification"
        }
        val total = caloriesPerServing * servings.coerceAtLeast(1)
        return if (servings > 1) {
            if (isArabic) {
                "$total سعرة إجمالاً ($caloriesPerServing سعرة / حصة)"
            } else {
                "$total kcal total ($caloriesPerServing kcal / serving)"
            }
        } else {
            if (isArabic) {
                "$caloriesPerServing سعرة / حصة"
            } else {
                "$caloriesPerServing kcal / serving"
            }
        }
    }

    fun extractStepTemperatureHint(stepText: String): String? {
        val normalized = normalizeDigits(stepText)
        val match = TEMP_REGEX.find(normalized) ?: return null
        val value = match.groupValues.getOrNull(1) ?: return null
        val raw = match.value.uppercase(Locale.US)
        return if ("F" in raw && "C" !in raw) "$value°F" else "$value°C"
    }

    fun extractStepDurationSeconds(stepText: String): Int? {
        val normalized = normalizeDigits(stepText)
        HOURS_REGEX.find(normalized)?.groupValues?.getOrNull(1)?.replace(',', '.')?.toDoubleOrNull()?.let { hrs ->
            val secs = (hrs * 3600.0).roundToInt()
            if (secs in 60..21_600) return secs
        }
        MINUTES_REGEX.find(normalized)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { mins ->
            val secs = mins * 60
            if (secs in 60..10_800) return secs
        }
        SECONDS_REGEX.find(normalized)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { secs ->
            if (secs in 10..600) return secs
        }
        return null
    }

    private fun tokenizeForMatch(text: String): Set<String> {
        return text
            .lowercase(Locale.ROOT)
            .replace(Regex("""[^\p{L}\s]"""), " ")
            .split(Regex("""\s+"""))
            .map { tok ->
                var clean = tok.trim()
                if (clean.length > 4 && clean.startsWith("ال")) {
                    clean = clean.removePrefix("ال")
                }
                clean = clean.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ة', 'ه').replace('ى', 'ي')
                clean
            }
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .toSet()
    }

    fun findIngredientsForStep(stepText: String, ingredients: List<String>): List<String> {
        if (stepText.isBlank() || ingredients.isEmpty()) return emptyList()
        val stepTokens = tokenizeForMatch(stepText)
        if (stepTokens.isEmpty()) return emptyList()

        return ingredients.filter { ing ->
            val ingTokens = tokenizeForMatch(ing)
            ingTokens.any { token ->
                token in stepTokens || stepTokens.any { st -> st.contains(token) || token.contains(st) }
            }
        }
    }

    fun evaluateCompletion(
        currentStepIndex: Int,
        totalSteps: Int,
        checkedIndices: Set<Int>,
        totalIngredients: Int
    ): CookingCompletionStatus {
        val safeSteps = totalSteps.coerceAtLeast(1)
        val clampedStep = currentStepIndex.coerceIn(0, safeSteps - 1)
        val validCheckedCount = checkedIndices.count { it in 0 until totalIngredients }
        return CookingCompletionStatus(
            onFinalStep = clampedStep >= safeSteps - 1,
            allIngredientsChecked = totalIngredients == 0 || validCheckedCount >= totalIngredients,
            checkedIngredientsCount = validCheckedCount,
            totalIngredientsCount = totalIngredients,
            currentStepNumber = clampedStep + 1,
            totalStepsCount = safeSteps
        )
    }
}
