package com.example

import com.example.data.billing.NawashefPlayBillingCatalog
import com.example.data.local.CrashLogRecord
import com.example.data.local.NawashefCrashReporter
import com.example.data.model.ActivityLevel
import com.example.data.model.CookingHelpers
import com.example.data.model.DailyLog
import com.example.data.model.Gender
import com.example.data.model.NawashefHelpers
import com.example.data.model.NutritionCalculator
import com.example.data.model.NutritionGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
class NawashefQaRegressionTest {

    @Test
    fun cookingHelpers_scaleIngredientLine_handlesArabicDigitsFractionsAndTempImmunity() {
        assertEquals("4 كوب أرز", CookingHelpers.scaleIngredientLine("٢ كوب أرز", 2))
        assertEquals("1 ½ كوب زيت زيتون", CookingHelpers.scaleIngredientLine("½ كوب زيت زيتون", 3))
        assertEquals("½ cup milk", CookingHelpers.scaleIngredientLine("1/4 cup milk", 2))
        assertEquals("3 tsp salt", CookingHelpers.scaleIngredientLine("1.5 tsp salt", 2))
        assertEquals("رشة ملح (×2)", CookingHelpers.scaleIngredientLine("رشة ملح", 2))

        // Temperatures and durations must NOT be scaled
        val ovenLine = "2 كوب دقيق مخبوز على 180°C لمدة 25 دقيقة"
        val scaledOven = CookingHelpers.scaleIngredientLine(ovenLine, 2)
        assertTrue("Expected doubled flour quantity, got: $scaledOven", scaledOven.startsWith("4 كوب دقيق"))
        assertTrue("Oven temperature must not scale, got: $scaledOven", scaledOven.contains("180°C"))
        assertTrue("Bake duration must not scale, got: $scaledOven", scaledOven.contains("25 دقيقة"))
    }

    @Test
    fun cookingHelpers_formatCaloriesSummary_showsPerServingExplicitly() {
        val singleAr = CookingHelpers.formatCaloriesSummary(320, 1, isArabic = true)
        assertTrue(singleAr.contains("320"))
        assertTrue(singleAr.contains("حصة"))

        val multiAr = CookingHelpers.formatCaloriesSummary(320, 3, isArabic = true)
        assertTrue(multiAr.contains("960"))
        assertTrue(multiAr.contains("320"))

        val multiEn = CookingHelpers.formatCaloriesSummary(250, 2, isArabic = false)
        assertTrue(multiEn.contains("500 kcal total"))
        assertTrue(multiEn.contains("250 kcal / serving"))

        val unknownEn = CookingHelpers.formatCaloriesSummary(0, 2, isArabic = false)
        assertTrue(unknownEn.lowercase().contains("pending"))
    }

    @Test
    fun cookingHelpers_extractsTemperatureAndDurationFromArabicAndEnglishSteps() {
        assertEquals("180°C", CookingHelpers.extractStepTemperatureHint("اخبز على ١٨٠ درجة مئوية"))
        assertEquals("350°F", CookingHelpers.extractStepTemperatureHint("Bake at 350°F until golden"))
        assertNull(CookingHelpers.extractStepTemperatureHint("Stir gently for a moment"))

        assertEquals(900, CookingHelpers.extractStepDurationSeconds("اطبخ لمدة ١٥ دقيقة"))
        assertEquals(5400, CookingHelpers.extractStepDurationSeconds("Simmer for 1.5 hours"))
        assertEquals(45, CookingHelpers.extractStepDurationSeconds("Sear for 45 seconds"))
        assertNull(CookingHelpers.extractStepDurationSeconds("Serve immediately"))
    }

    @Test
    fun cookingHelpers_linksIngredientsToStepsAndGatesCompletion() {
        val arIngredients = listOf("2 حبة طماطم", "ملعقة كبيرة زيت زيتون", "فص ثوم مهروس")
        val arMatched = CookingHelpers.findIngredientsForStep("سخّن الزيت ثم أضف الثوم والطماطم", arIngredients)
        assertTrue(arMatched.any { it.contains("طماطم") })
        assertTrue(arMatched.any { it.contains("ثوم") })

        val incompleteStep = CookingHelpers.evaluateCompletion(
            currentStepIndex = 0,
            totalSteps = 3,
            checkedIndices = setOf(0, 1, 2),
            totalIngredients = 3
        )
        assertFalse(incompleteStep.isFullyComplete)

        val incompleteIngredients = CookingHelpers.evaluateCompletion(
            currentStepIndex = 2,
            totalSteps = 3,
            checkedIndices = setOf(0),
            totalIngredients = 3
        )
        assertFalse(incompleteIngredients.isFullyComplete)

        val complete = CookingHelpers.evaluateCompletion(
            currentStepIndex = 2,
            totalSteps = 3,
            checkedIndices = setOf(0, 1, 2),
            totalIngredients = 3
        )
        assertTrue(complete.isFullyComplete)

        val completeNoIngredients = CookingHelpers.evaluateCompletion(
            currentStepIndex = 1,
            totalSteps = 2,
            checkedIndices = emptySet(),
            totalIngredients = 0
        )
        assertTrue(completeNoIngredients.isFullyComplete)
    }

    @Test
    fun nutritionCalculator_enforcesSafeFloorsAndMacroCalorieConsistency() {
        val minorLose = NutritionCalculator.calculateTargets(
            age = 15,
            heightCm = 160.0,
            weightKg = 50.0,
            gender = Gender.FEMALE,
            activityLevel = ActivityLevel.SEDENTARY,
            goal = NutritionGoal.LOSE_WEIGHT
        )
        assertTrue(minorLose.isMinorSafeMode)
        assertTrue("Minor floor >= 1600 kcal, got ${minorLose.calories}", minorLose.calories >= 1600)

        val adultMaleLose = NutritionCalculator.calculateTargets(
            age = 35,
            heightCm = 162.0,
            weightKg = 52.0,
            gender = Gender.MALE,
            activityLevel = ActivityLevel.SEDENTARY,
            goal = NutritionGoal.LOSE_WEIGHT
        )
        assertTrue("Adult male floor >= 1500 kcal, got ${adultMaleLose.calories}", adultMaleLose.calories >= 1500)

        val adultFemaleLose = NutritionCalculator.calculateTargets(
            age = 35,
            heightCm = 150.0,
            weightKg = 44.0,
            gender = Gender.FEMALE,
            activityLevel = ActivityLevel.SEDENTARY,
            goal = NutritionGoal.LOSE_WEIGHT
        )
        assertTrue("Adult female floor >= 1200 kcal, got ${adultFemaleLose.calories}", adultFemaleLose.calories >= 1200)

        listOf(minorLose, adultMaleLose, adultFemaleLose).forEach { t ->
            val macroKcal = t.proteinG * 4 + t.carbsG * 4 + t.fatG * 9
            assertTrue("Macro calories $macroKcal should stay close to target ${t.calories}", abs(macroKcal - t.calories) <= 25)
        }
    }

    @Test
    fun calculatePeriodPerformance_doesNotFabricateWeightDeltaFromProfileOnly() {
        val singleLog = listOf(DailyLog(userId = "u1", dateKey = "2026-12-20", weightKg = 74.5))
        val singleSummary = NawashefHelpers.calculatePeriodPerformance(
            todayDateKey = "2026-12-24",
            daysWindow = 7,
            meals = emptyList(),
            dailyLogs = singleLog,
            targetCalories = 2000,
            profileWeightKg = 80.0
        )
        assertNull("Single weight entry + profileWeightKg must not invent a delta", singleSummary.weightDeltaKg)

        val twoLogs = listOf(
            DailyLog(userId = "u1", dateKey = "2026-12-18", weightKg = 76.0),
            DailyLog(userId = "u1", dateKey = "2026-12-23", weightKg = 74.6)
        )
        val multiSummary = NawashefHelpers.calculatePeriodPerformance(
            todayDateKey = "2026-12-24",
            daysWindow = 7,
            meals = emptyList(),
            dailyLogs = twoLogs,
            targetCalories = 2000,
            profileWeightKg = 80.0
        )
        assertNotNull(multiSummary.weightDeltaKg)
        assertEquals(-1.4, multiSummary.weightDeltaKg!!, 0.01)
    }

    @Test
    fun playBillingCatalog_resolvesKnownPlansOrNullForUnifiedSku() {
        assertEquals("YEARLY", NawashefPlayBillingCatalog.resolvePlanOrNull(listOf(NawashefPlayBillingCatalog.PRODUCT_YEARLY)))
        assertEquals("MONTHLY", NawashefPlayBillingCatalog.resolvePlanOrNull(listOf(NawashefPlayBillingCatalog.PRODUCT_MONTHLY)))
        assertNull(NawashefPlayBillingCatalog.resolvePlanOrNull(listOf(NawashefPlayBillingCatalog.PRODUCT_UNIFIED)))
    }

    @Test
    fun crashReporter_capsRingBufferAndRedactsPiiAndSecrets() {
        var json = ""
        repeat(20) { idx ->
            json = NawashefCrashReporter.appendToJsonArray(
                existingRaw = json,
                record = CrashLogRecord(
                    timestampEpochMs = idx.toLong(),
                    tag = "test_$idx",
                    exceptionType = "IllegalStateException",
                    message = "user@example.com token=secret12345 err #$idx",
                    isFatal = idx == 19
                ),
                maxEntries = 15
            )
        }
        val entries = NawashefCrashReporter.parseEntriesJson(json)
        assertEquals(15, entries.size)
        assertEquals("test_19", entries.first().tag)
        assertTrue(entries.first().isFatal)
        assertFalse(entries.first().message.contains("user@example.com"))
        assertFalse(entries.first().message.contains("secret12345"))
        assertTrue(entries.first().message.contains("[email]"))
        assertTrue(entries.first().message.contains("[redacted]"))
    }
}
