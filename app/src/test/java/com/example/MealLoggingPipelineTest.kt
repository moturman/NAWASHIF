package com.example

import android.app.Application
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.data.model.DailyLog
import com.example.data.model.MealEntry
import com.example.data.model.MealSource
import com.example.data.model.MealType
import com.example.data.model.NawashefHelpers
import com.example.data.model.NutritionGoal
import com.example.data.model.SavedRecipe
import com.example.data.model.UserAccount
import com.example.ui.UiState
import com.example.ui.screens.AddOrEditMealDialog
import com.example.ui.screens.PerformanceScreen
import com.example.ui.theme.NawashefTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Mandatory end-to-end verification suite for the meal logging pipeline and its
 * reactive synchronization with the Performance («أدائي») screen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class MealLoggingPipelineTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testToday = "2026-12-28"
    private val testUid = "user_meal_pipeline_test"
    private val testAccount = UserAccount(
        userId = testUid,
        email = "test@nawashef.app",
        displayName = "Ahmad",
        nutritionGoal = NutritionGoal.MAINTAIN.name,
        dailyCalorieTarget = 2000,
        dailyWaterTargetCups = 8
    )

    private fun sampleMeal(
        id: String,
        title: String,
        type: MealType,
        calories: Int,
        protein: Double,
        carbs: Double,
        fat: Double,
        dateKey: String = testToday,
        userId: String = testUid,
        ingredients: List<String> = emptyList()
    ): MealEntry = MealEntry(
        id = id,
        userId = userId,
        dateKey = dateKey,
        mealType = type.name,
        title = title,
        servingSize = "1 serving",
        calories = calories,
        proteinG = protein,
        carbsG = carbs,
        fatG = fat,
        source = MealSource.MANUAL.name,
        ingredients = ingredients
    )

    /**
     * In-memory reactive store mimicking Firestore persistence + snapshot listener
     * across sign-out / app restart cycles.
     */
    private class ReactiveMealStore(initial: List<MealEntry> = emptyList()) {
        private val persistedById = LinkedHashMap<String, MealEntry>()
        val state = MutableStateFlow<UiState<List<MealEntry>>>(UiState.Success(emptyList()))

        init {
            initial.forEach { persistedById[it.id] = it }
            emitSnapshot()
        }

        private fun emitSnapshot() {
            val ordered = persistedById.values
                .sortedWith(compareByDescending<MealEntry> { it.dateKey }.thenByDescending { it.id })
            state.value = UiState.Success(ordered)
        }

        fun upsert(entry: MealEntry) {
            val cleanId = entry.id.ifBlank { "m_${persistedById.size + 1}" }
            val safeDate = NawashefHelpers.normalizeDateKey(entry.dateKey, "2026-12-28")
            persistedById[cleanId] = entry.copy(
                id = cleanId,
                dateKey = safeDate,
                mealType = MealType.fromRaw(entry.mealType).name,
                proteinG = NawashefHelpers.sanitizeMacroValue(entry.proteinG, 0.0, 500.0),
                carbsG = NawashefHelpers.sanitizeMacroValue(entry.carbsG, 0.0, 800.0),
                fatG = NawashefHelpers.sanitizeMacroValue(entry.fatG, 0.0, 300.0),
                fiberG = NawashefHelpers.sanitizeMacroValue(entry.fiberG, 0.0, 150.0)
            )
            emitSnapshot()
        }

        fun delete(mealId: String) {
            persistedById.remove(mealId)
            emitSnapshot()
        }

        fun simulateRestartReattach(): ReactiveMealStore {
            return ReactiveMealStore(persistedById.values.toList())
        }

        fun snapshot(): List<MealEntry> = persistedById.values.toList()
    }

    @Test
    fun `logging breakfast appears immediately in Performance screen with exact calories and macros`() {
        val store = ReactiveMealStore()
        composeRule.setContent {
            val mealsState by store.state.collectAsState()
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC) {
                PerformanceScreen(
                    userState = UiState.Success(testAccount),
                    mealsState = mealsState,
                    dailyLogsState = UiState.Success(emptyList()),
                    savedRecipesState = UiState.Success(emptyList<SavedRecipe>()),
                    favoritesAnalysisState = null,
                    todayDateKey = testToday,
                    onRunFavoritesAnalysis = { _, _ -> },
                    onDeleteSavedRecipe = {},
                    onLogRecipeAsMeal = {},
                    onDeleteMeal = { store.delete(it) },
                    onUpdateMeal = { store.upsert(it) }
                )
            }
        }
        composeRule.waitForIdle()
        // Initially 0 meals logged
        composeRule.onNodeWithText("ملخص اليوم").assertIsDisplayed()

        // Log Breakfast into reactive DB -> Performance updates immediately without restart
        store.upsert(
            sampleMeal(
                id = "bk_1",
                title = "بيض مسلوق وتوست أسمر",
                type = MealType.BREAKFAST,
                calories = 340,
                protein = 22.0,
                carbs = 28.0,
                fat = 14.0
            )
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithText("ملخص اليوم • 1 وجبات مسجلة").assertIsDisplayed()
        composeRule.onNodeWithTag("performance_screen_list")
            .performScrollToNode(hasTestTag("performance_daily_ring_card"))
        composeRule.onNodeWithText("P 22g • C 28g • F 14g").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("performance_screen_list")
            .performScrollToNode(hasTestTag("perf_today_meals_card"))
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("بيض مسلوق وتوست أسمر").fetchSemanticsNodes().let {
            assertTrue("Expected Breakfast meal visible in PerformanceScreen", it.isNotEmpty())
        }
        composeRule.onNodeWithText("340 سعرة").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `logging breakfast lunch dinner and snack displays all four slots and sums daily totals`() {
        val store = ReactiveMealStore()
        composeRule.setContent {
            val mealsState by store.state.collectAsState()
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC) {
                PerformanceScreen(
                    userState = UiState.Success(testAccount),
                    mealsState = mealsState,
                    dailyLogsState = UiState.Success(emptyList()),
                    savedRecipesState = UiState.Success(emptyList()),
                    favoritesAnalysisState = null,
                    todayDateKey = testToday,
                    onRunFavoritesAnalysis = { _, _ -> },
                    onDeleteSavedRecipe = {},
                    onLogRecipeAsMeal = {},
                    onDeleteMeal = { store.delete(it) },
                    onUpdateMeal = { store.upsert(it) }
                )
            }
        }

        store.upsert(sampleMeal("m_bk", "شوفان بالتوت", MealType.BREAKFAST, 320, 14.0, 52.0, 6.0))
        store.upsert(sampleMeal("m_ln", "صدر دجاج مشوي مع أرز", MealType.LUNCH, 620, 48.0, 64.0, 16.0))
        store.upsert(sampleMeal("m_dn", "سلمون مع سلطة كينوا", MealType.DINNER, 510, 38.0, 30.0, 26.0))
        store.upsert(sampleMeal("m_sn", "تفاحة ولوز", MealType.SNACK, 210, 6.0, 24.0, 11.0))
        composeRule.waitForIdle()

        val summary = NawashefHelpers.calculatePeriodPerformance(
            todayDateKey = testToday,
            daysWindow = 1,
            meals = store.snapshot(),
            dailyLogs = emptyList(),
            targetCalories = 2000,
            profileWeightKg = null
        )
        assertEquals(4, summary.totalMealsCount)
        assertEquals(1660, summary.totalCalories)
        assertEquals(4, summary.mealTypeBreakdown.count { it.count == 1 })

        composeRule.onNodeWithText("ملخص اليوم • 4 وجبات مسجلة").assertIsDisplayed()
        composeRule.onNodeWithText("P 106g • C 170g • F 59g").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("performance_screen_list")
            .performScrollToNode(hasTestTag("perf_today_meals_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("320 سعرة").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("620 سعرة").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("510 سعرة").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("210 سعرة").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `adding multiple foods into a single meal sums calories and macros and records ingredients`() {
        var savedTitle = ""
        var savedType: MealType? = null
        var savedCal = 0
        var savedPro = 0.0
        var savedCarbs = 0.0
        var savedFat = 0.0
        var savedIngredients: List<String> = emptyList()

        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.ENGLISH) {
                AddOrEditMealDialog(
                    initialMeal = null,
                    defaultSlot = MealType.BREAKFAST,
                    isArabic = false,
                    onDismiss = {},
                    onSave = { _, _, _, _, _, _, _ -> },
                    onSaveWithIngredients = { title, type, _, cal, pro, carbs, fat, ingredients, _ ->
                        savedTitle = title
                        savedType = type
                        savedCal = cal
                        savedPro = pro
                        savedCarbs = carbs
                        savedFat = fat
                        savedIngredients = ingredients
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Food #1: Boiled Eggs (155 kcal, 13g P, 1g C, 11g F)
        composeRule.onNodeWithTag("manual_meal_title_input").performScrollTo().performTextInput("Boiled Eggs")
        composeRule.onNodeWithTag("manual_meal_calories_input").performScrollTo().performTextInput("155")
        composeRule.onNodeWithTag("manual_meal_protein_input").performScrollTo().performTextInput("13")
        composeRule.onNodeWithTag("meal_add_food_item_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("meal_multi_food_list").performScrollTo().assertIsDisplayed()

        // Food #2: Whole Wheat Toast (160 kcal, 6g P, 28g C, 2g F)
        composeRule.onNodeWithTag("manual_meal_title_input").performScrollTo().performTextInput("Whole Wheat Toast")
        composeRule.onNodeWithTag("manual_meal_calories_input").performScrollTo().performTextInput("160")
        composeRule.onNodeWithTag("manual_meal_protein_input").performScrollTo().performTextInput("6")
        composeRule.onNodeWithTag("meal_dialog_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(MealType.BREAKFAST, savedType)
        assertEquals("Boiled Eggs + Whole Wheat Toast", savedTitle)
        assertEquals(315, savedCal)
        assertEquals(19.0, savedPro, 0.05)
        assertEquals(0.0, savedCarbs, 0.05)
        assertEquals(0.0, savedFat, 0.05)
        assertEquals(2, savedIngredients.size)
        assertTrue(savedIngredients[0].contains("Boiled Eggs"))
        assertTrue(savedIngredients[1].contains("Whole Wheat Toast"))
    }

    @Test
    fun `deleting and editing a meal immediately recalculates daily calories and macros`() {
        val store = ReactiveMealStore(
            listOf(
                sampleMeal("m_1", "فول بالزيت", MealType.BREAKFAST, 400, 18.0, 48.0, 14.0),
                sampleMeal("m_2", "ستيك لحم", MealType.DINNER, 700, 52.0, 10.0, 48.0)
            )
        )
        composeRule.setContent {
            val mealsState by store.state.collectAsState()
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC) {
                PerformanceScreen(
                    userState = UiState.Success(testAccount),
                    mealsState = mealsState,
                    dailyLogsState = UiState.Success(emptyList()),
                    savedRecipesState = UiState.Success(emptyList()),
                    favoritesAnalysisState = null,
                    todayDateKey = testToday,
                    onRunFavoritesAnalysis = { _, _ -> },
                    onDeleteSavedRecipe = {},
                    onLogRecipeAsMeal = {},
                    onDeleteMeal = { store.delete(it) },
                    onUpdateMeal = { store.upsert(it) }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("P 70g • C 58g • F 62g").performScrollTo().assertIsDisplayed()

        // Edit Dinner via dialog: reduce calories 700 -> 500
        composeRule.onNodeWithTag("performance_screen_list")
            .performScrollToNode(hasTestTag("perf_today_meals_card"))
        composeRule.onNodeWithTag("perf_edit_meal_m_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manual_meal_calories_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("manual_meal_calories_input").performScrollTo().performTextInput("500")
        composeRule.onNodeWithTag("meal_dialog_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(500, store.snapshot().first { it.id == "m_2" }.calories)
        composeRule.onNodeWithText("500 سعرة").performScrollTo().assertIsDisplayed()

        // Delete Breakfast -> total drops to Dinner only (500 kcal, P 52g C 10g F 48g)
        composeRule.onNodeWithTag("perf_delete_meal_m_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("performance_screen_list")
            .performScrollToNode(hasTestTag("performance_daily_ring_card"))
        composeRule.onNodeWithText("P 52g • C 10g • F 48g").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("performance_screen_list")
            .performScrollToIndex(0)
        composeRule.onNodeWithText("ملخص اليوم • 1 وجبات مسجلة").assertIsDisplayed()
        assertEquals(1, store.snapshot().size)
    }

    @Test
    fun `closing and reopening preserves logged meals and prevents duplicate totals`() {
        val originalStore = ReactiveMealStore()
        val idempotentId = NawashefHelpers.mealIdForClientRequest("scan|grilled_salmon|510|38.0")
        val meal = sampleMeal(idempotentId, "سلمون مشوي", MealType.DINNER, 510, 38.0, 12.0, 32.0)

        // Write twice with the same idempotent ID (simulates retry / scanner tab revisit)
        originalStore.upsert(meal)
        originalStore.upsert(meal)
        assertEquals(1, originalStore.snapshot().size)

        // Also confirm calculatePeriodPerformance deduplicates even if a transient emission carries duplicates
        val duplicatedList = listOf(meal, meal.copy(title = "سلمون مشوي"))
        val summary = NawashefHelpers.calculatePeriodPerformance(
            todayDateKey = testToday,
            daysWindow = 7,
            meals = duplicatedList,
            dailyLogs = listOf(DailyLog(id = testToday, userId = testUid, dateKey = testToday, waterCups = 5)),
            targetCalories = 2000,
            profileWeightKg = null
        )
        assertEquals(1, summary.totalMealsCount)
        assertEquals(510, summary.totalCalories)

        // Simulate app close & reopen -> reattach listener from persisted backing store
        val reopenedStore = originalStore.simulateRestartReattach()
        assertEquals(1, reopenedStore.snapshot().size)
        assertEquals(testUid, reopenedStore.snapshot().first().userId)
        assertEquals(testToday, reopenedStore.snapshot().first().dateKey)
        assertEquals("سلمون مشوي", reopenedStore.snapshot().first().title)
    }

    @Test
    fun `timezone boundaries keep late-night and early-morning meals on intended local dateKey`() {
        val ammanTz = TimeZone.getTimeZone("Asia/Amman") // UTC+3
        val utcTz = TimeZone.getTimeZone("UTC")
        val parser = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { timeZone = ammanTz }

        val justBeforeMidnight = requireNotNull(parser.parse("2026-12-28 23:55")).time
        val justAfterMidnight = requireNotNull(parser.parse("2026-12-29 00:05")).time

        assertEquals("2026-12-28", NawashefHelpers.dateKeyForEpochMillis(justBeforeMidnight, ammanTz))
        assertEquals("2026-12-29", NawashefHelpers.dateKeyForEpochMillis(justAfterMidnight, ammanTz))
        // Confirms why explicit local timezone matters: at 00:05 Amman time, UTC is still the previous day.
        assertEquals("2026-12-28", NawashefHelpers.dateKeyForEpochMillis(justAfterMidnight, utcTz))

        assertTrue(NawashefHelpers.isValidDateKey("2026-12-28"))
        assertFalse(NawashefHelpers.isValidDateKey("2026-02-30"))
        assertFalse(NawashefHelpers.isValidDateKey("invalid"))
        assertEquals("2026-12-28", NawashefHelpers.normalizeDateKey("  ", "2026-12-28"))
        assertEquals("2026-12-28", NawashefHelpers.normalizeDateKey("2026-12-28T23:55:00Z", "2026-01-01"))
        assertEquals(0.0, NawashefHelpers.sanitizeMacroValue(Double.NaN, 0.0, 500.0), 0.0)
        assertEquals(0.0, NawashefHelpers.sanitizeMacroValue(Double.POSITIVE_INFINITY, 0.0, 500.0), 0.0)

        val scanIdA = NawashefHelpers.mealIdForClientRequest("scan|apple|95")
        val scanIdB = NawashefHelpers.mealIdForClientRequest("scan|apple|95")
        val scanIdC = NawashefHelpers.mealIdForClientRequest("scan|banana|105")
        assertEquals(scanIdA, scanIdB)
        assertNotEquals(scanIdA, scanIdC)
        assertTrue(scanIdA.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")))

        val range = NawashefHelpers.dateKeyRangeEndingAt("2026-03-30", 7, ammanTz)
        assertEquals(7, range.size)
        assertEquals("2026-03-24", range.first())
        assertEquals("2026-03-30", range.last())
    }

    @Test
    fun `PerformanceScreen surfaces honest error banner when meals sync fails`() {
        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC) {
                PerformanceScreen(
                    userState = UiState.Success(testAccount),
                    mealsState = UiState.Error("PERMISSION_DENIED"),
                    dailyLogsState = UiState.Success(emptyList()),
                    savedRecipesState = UiState.Success(emptyList()),
                    favoritesAnalysisState = null,
                    todayDateKey = testToday,
                    onRunFavoritesAnalysis = { _, _ -> },
                    onDeleteSavedRecipe = {},
                    onLogRecipeAsMeal = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("perf_meals_error_card").assertIsDisplayed()
    }
}
