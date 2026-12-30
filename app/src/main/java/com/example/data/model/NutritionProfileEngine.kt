package com.example.data.model

import java.security.MessageDigest
import java.util.Locale

object NutritionProfileEngine {
    const val CURRENT_ANALYSIS_VERSION = 2

    fun computeAnalysisInputHash(account: UserAccount): String {
        val canonical = buildString {
            append("w=").append(account.weightKg?.let { String.format(Locale.US, "%.1f", it) }.orEmpty())
            append("|h=").append(account.heightCm?.let { String.format(Locale.US, "%.1f", it) }.orEmpty())
            append("|a=").append(account.age?.toString().orEmpty())
            append("|g=").append(account.gender.trim().uppercase(Locale.US))
            append("|goal=").append(account.nutritionGoal.trim().uppercase(Locale.US))
            append("|dgoal=").append(account.detailedGoal.trim().uppercase(Locale.US))
            append("|act=").append(account.activityLevel.trim().uppercase(Locale.US))
            append("|diet=").append(account.dietaryStyle.trim().uppercase(Locale.US))
            append("|alg=").append(canonicalList(account.allergies))
            append("|cond=").append(canonicalList(account.healthConditions))
            append("|fav=").append(canonicalList(account.favoriteFoods))
            append("|avd=").append(canonicalList(account.avoidedFoods))
            append("|cui=").append(canonicalList(account.preferredCuisines))
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    private fun canonicalList(values: List<String>): String =
        values.map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
            .joinToString(",")

    fun hasCalculationImpactChange(previous: UserAccount, updated: UserAccount): Boolean =
        computeAnalysisInputHash(previous) != computeAnalysisInputHash(updated)

    fun shouldRunPreferenceAnalysis(
        account: UserAccount,
        manualRequest: Boolean = false,
        currentVersion: Int = CURRENT_ANALYSIS_VERSION
    ): Boolean {
        if (manualRequest) return true
        if (!account.analysisCompleted) return true
        if (account.analysisVersion < currentVersion) return true
        val expectedHash = computeAnalysisInputHash(account)
        if (account.analysisInputHash.isBlank() || account.analysisInputHash != expectedHash) return true
        return false
    }

    fun withCalculatedTargets(account: UserAccount): UserAccount {
        val validAge = account.age?.takeIf { it in 12..100 }
        val validHeight = account.heightCm?.takeIf { it in 110.0..240.0 }
        val validWeight = account.weightKg?.takeIf { it in 30.0..300.0 }
        val targets = NutritionCalculator.calculateTargetsOptional(
            age = validAge,
            heightCm = validHeight,
            weightKg = validWeight,
            gender = Gender.fromRaw(account.gender),
            activityLevel = ActivityLevel.fromRaw(account.activityLevel),
            goal = NutritionGoal.fromRaw(account.nutritionGoal)
        )
        return account.copy(
            age = validAge,
            heightCm = validHeight,
            weightKg = validWeight,
            dailyCalorieTarget = targets.calories,
            dailyProteinTarget = targets.proteinG,
            dailyCarbsTarget = targets.carbsG,
            dailyFatTarget = targets.fatG,
            dailyFiberTargetG = targets.fiberG,
            dailyWaterTargetCups = targets.waterCups,
            bmr = targets.bmr,
            tdee = targets.tdee
        )
    }

    fun analysisReasonLabel(account: UserAccount, isArabic: Boolean): String {
        return when {
            !account.analysisCompleted -> if (isArabic) "تحليل أولي مطلوب" else "Initial analysis needed"
            account.analysisVersion < CURRENT_ANALYSIS_VERSION ->
                if (isArabic) "تم تحديث محرك التحليل (v$CURRENT_ANALYSIS_VERSION)" else "Analysis engine updated (v$CURRENT_ANALYSIS_VERSION)"
            account.analysisInputHash != computeAnalysisInputHash(account) ->
                if (isArabic) "تغيّرت بياناتك المؤثرة على الخطة" else "Profile inputs changed"
            else -> if (isArabic) "التحليل محدّث ومُحفوظ" else "Analysis is up to date"
        }
    }
}
