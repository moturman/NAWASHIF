package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UserPreferencesStore
import com.example.data.model.AllergenDetector
import com.example.data.model.AppLanguage
import com.example.data.model.DiscoverGoalFilter
import com.example.data.model.DiscoveryRecipe
import com.example.data.model.FavoritesAnalysisSummary
import com.example.data.model.FoodCategoryFilter
import com.example.data.model.GlobalRecipeSearchEngine
import com.example.data.model.NawashefDiscoveryCatalog
import com.example.data.model.NutritionProfileEngine
import com.example.data.model.RecipeDifficulty
import com.example.data.model.RecipeLibraryEngine
import com.example.data.model.RecipePageRequest
import com.example.data.model.RecipePersonalizationEngine
import com.example.data.model.RecipeSearchFilter
import com.example.data.model.ReliabilityGrade
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class NutritionProfileAndLibraryTest {

    @Test
    fun nutritionProfileHashIsDeterministicAndOrderIndependent() {
        val a = UserAccount(
            userId = "u1",
            age = 30,
            heightCm = 175.0,
            weightKg = 78.0,
            gender = "MALE",
            nutritionGoal = "LOSE_WEIGHT",
            activityLevel = "MODERATE",
            dietaryStyle = "HIGH_PROTEIN",
            allergies = listOf("Peanuts", "Dairy"),
            favoriteFoods = listOf("Chicken", "Salmon"),
            preferredCuisines = listOf("Jordanian", "Italian")
        )
        val b = a.copy(
            allergies = listOf("Dairy", "Peanuts"),
            favoriteFoods = listOf("Salmon", "Chicken"),
            preferredCuisines = listOf("Italian", "Jordanian")
        )
        assertEquals(
            NutritionProfileEngine.computeAnalysisInputHash(a),
            NutritionProfileEngine.computeAnalysisInputHash(b)
        )
    }

    @Test
    fun shouldRunAnalysisGatesOnCompletionVersionHashAndManualRequest() {
        val base = NutritionProfileEngine.withCalculatedTargets(
            UserAccount(
                userId = "u1",
                age = 28,
                heightCm = 172.0,
                weightKg = 70.0,
                gender = "MALE",
                nutritionGoal = "MAINTAIN",
                activityLevel = "MODERATE"
            )
        )
        assertTrue(base.bmr > 1000)
        assertTrue(base.tdee > base.bmr)
        assertTrue(base.dailyFiberTargetG in 15..80)

        // Not completed yet -> should run
        assertTrue(NutritionProfileEngine.shouldRunPreferenceAnalysis(base, manualRequest = false))

        val completed = base.copy(
            analysisCompleted = true,
            analysisVersion = NutritionProfileEngine.CURRENT_ANALYSIS_VERSION,
            analysisInputHash = NutritionProfileEngine.computeAnalysisInputHash(base)
        )
        // Unchanged -> MUST NOT re-run
        assertFalse(NutritionProfileEngine.shouldRunPreferenceAnalysis(completed, manualRequest = false))
        // Explicit manual request -> MUST run
        assertTrue(NutritionProfileEngine.shouldRunPreferenceAnalysis(completed, manualRequest = true))
        // Weight change -> hash changes -> MUST run
        val heavier = completed.copy(weightKg = 76.0)
        assertTrue(NutritionProfileEngine.hasCalculationImpactChange(completed, heavier))
        assertTrue(NutritionProfileEngine.shouldRunPreferenceAnalysis(heavier, manualRequest = false))
        // Version bump -> MUST run
        val oldVersion = completed.copy(analysisVersion = NutritionProfileEngine.CURRENT_ANALYSIS_VERSION - 1)
        assertTrue(NutritionProfileEngine.shouldRunPreferenceAnalysis(oldVersion, manualRequest = false))
    }

    @Test
    fun userPreferencesStorePersistsOfflineProfileAndClearsOnLogout() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val store = UserPreferencesStore(context)
        val uid = "test_uid_session_01"

        store.setThemeMode(ThemeMode.DARK)
        store.setLanguage(AppLanguage.ARABIC)
        store.setOnboardingCompleted(uid, true)
        store.addRecentSearch("مجدرة")

        val account = NutritionProfileEngine.withCalculatedTargets(
            UserAccount(
                userId = uid,
                displayName = "Test User",
                age = 31,
                heightCm = 178.0,
                weightKg = 82.0,
                gender = "MALE",
                nutritionGoal = "GAIN_MUSCLE",
                activityLevel = "ACTIVE",
                allergies = listOf("Sesame"),
                onboardingCompleted = true,
                onboardingStatus = "completed",
                analysisCompleted = true,
                analysisVersion = NutritionProfileEngine.CURRENT_ANALYSIS_VERSION,
                analysisInputHash = "hash1234567890",
                analysisSummary = "High protein balanced profile"
            )
        )
        store.saveCachedAccountSnapshot(uid, account)
        store.saveCachedAnalysisSummary(
            uid = uid,
            summary = FavoritesAnalysisSummary(
                preferenceSummary = "High protein balanced profile",
                topIngredients = emptyList(),
                suitableCuisines = emptyList(),
                suggestedRecipes = emptyList(),
                healthyAlternatives = emptyList(),
                conflictWarnings = emptyList(),
                hasRecordedData = true
            ),
            inputHash = account.analysisInputHash,
            version = account.analysisVersion,
            analyzedAtMs = 1_700_000_000_000L
        )

        val restored = store.loadCachedAccountSnapshot(uid)
        assertNotNull(restored)
        assertEquals(account.dailyCalorieTarget, restored!!.dailyCalorieTarget)
        assertEquals(account.dailyFiberTargetG, restored.dailyFiberTargetG)
        assertEquals(account.bmr, restored.bmr)
        assertEquals(account.tdee, restored.tdee)
        assertTrue(restored.analysisCompleted)
        assertEquals("hash1234567890", restored.analysisInputHash)

        val restoredAnalysis = store.loadCachedAnalysisSummary(uid)
        assertNotNull(restoredAnalysis)
        assertEquals("High protein balanced profile", restoredAnalysis!!.summary.preferenceSummary)

        // Explicit logout clears sensitive local session data while preserving theme & language
        store.clearSensitiveSessionState(uid)
        assertNull(store.loadCachedAccountSnapshot(uid))
        assertNull(store.loadCachedAnalysisSummary(uid))
        assertFalse(store.isOnboardingCompletedFlow(uid).first())
        assertTrue(store.recentSearchesFlow.first().isEmpty())
        val settings = store.settingsFlow.first()
        assertEquals(ThemeMode.DARK, settings.themeMode)
        assertEquals(AppLanguage.ARABIC, settings.language)
    }

    @Test
    fun allergenDetectorCatchesHiddenAllergensWhenDeclaredListIsEmpty() {
        val hiddenDish = DiscoveryRecipe(
            id = "hidden_01",
            titleAr = "فيليه سلمون بالطحينة واللوز",
            titleEn = "Salmon Fillet with Tahini and Almonds",
            summaryAr = "طبق تجريبي",
            summaryEn = "Test dish",
            cuisineAr = "عالمي",
            cuisineEn = "Global",
            category = FoodCategoryFilter.DINNER,
            goalTags = listOf(DiscoverGoalFilter.EAT_HEALTHY),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 25,
            calories = 420,
            proteinG = 32.0,
            carbsG = 20.0,
            fatG = 22.0,
            imageResId = R.drawable.img_recipe_salmon,
            publishedAtEpochMs = 1_735_000_000_000L,
            ingredientsAr = listOf("سلمون", "طحينة", "لوز", "زبادي", "خبز قمح", "بيض", "روبيان", "فول سوداني"),
            ingredientsEn = emptyList(),
            stepsAr = listOf("اطبخ المكونات"),
            stepsEn = listOf("Cook ingredients"),
            allergens = emptyList() // deliberately empty like raw imported JSON!
        )
        val eff = AllergenDetector.effectiveAllergens(hiddenDish)
        assertTrue(eff.contains("Fish"))
        assertTrue(eff.contains("Sesame"))
        assertTrue(eff.contains("Tree Nuts"))
        assertTrue(eff.contains("Dairy"))
        assertTrue(eff.contains("Wheat/Gluten"))
        assertTrue(eff.contains("Eggs"))
        assertTrue(eff.contains("Shellfish"))
        assertTrue(eff.contains("Peanuts"))

        assertFalse(AllergenDetector.isSafeForUser(hiddenDish, listOf("ألبان")))
        assertFalse(AllergenDetector.isSafeForUser(hiddenDish, listOf("Fish")))
        assertFalse(AllergenDetector.isSafeForUser(hiddenDish, listOf("سمسم")))
        assertFalse(AllergenDetector.isSafeForUser(hiddenDish, listOf("غلوتين")))
        assertTrue(AllergenDetector.isSafeForUser(hiddenDish, listOf("Soy")))
    }

    @Test
    fun dedupedImportedAssetReportsHonestCountsAndFlags() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val jsonText = context.assets.open(RecipeLibraryEngine.DEDUPED_ASSET_PATH)
            .bufferedReader().use { it.readText() }
        val (meta, imported) = RecipeLibraryEngine.parseDedupedJson(jsonText)

        assertEquals(1320, meta.rawRowCount)
        assertEquals(33, meta.uniqueIndependentDishCount)
        assertEquals(7, meta.overlappingBuiltinCount)
        assertEquals(26, meta.netNewIndependentDishCount)
        assertEquals(26, imported.size)

        // Ensure no superficial variation names exist and Phase 2 reconstruction holds
        imported.forEach { r ->
            assertFalse("Unexpected variation suffix in ${r.titleEn}", r.titleEn.contains(" - Light"))
            assertFalse("Unexpected variation suffix in ${r.titleEn}", r.titleEn.contains(" - Quick"))
            assertFalse("Unexpected variation suffix in ${r.titleAr}", r.titleAr.contains("نسخة خفيفة"))
            assertEquals(ReliabilityGrade.VERIFIED, r.reliabilityGrade)
            assertTrue("Expected 3+ steps for ${r.id}", r.stepsAr.size >= 3)
            assertTrue("Expected complete 8-field micronutrients for ${r.id}", r.sugarG != null && r.saturatedFatG != null && r.sodiumMg != null)
            assertEquals("Expected VERIFIED image status for ${r.id}", com.example.data.model.RecipeImageStatus.VERIFIED, r.imageStatus)
            assertEquals("Expected VERIFIED publication status for ${r.id}", com.example.data.model.RecipePublicationStatus.VERIFIED, r.publicationStatus)
        }

        // Baked salmon must carry inferred Fish allergen
        val salmon = imported.firstOrNull { it.titleEn.contains("Salmon", ignoreCase = true) }
        assertNotNull(salmon)
        assertTrue(AllergenDetector.effectiveAllergens(salmon!!).contains("Fish"))

        // Pagination check
        RecipeLibraryEngine.clearCacheForTest()
        val page0 = RecipeLibraryEngine.loadPage(
            request = RecipePageRequest(pageIndex = 0, pageSize = 20, filter = RecipeSearchFilter()),
            account = UserAccount(userId = "u1", allergies = listOf("Fish")),
            isArabic = true,
            context = context
        )
        assertEquals(20, page0.items.size)
        assertTrue(page0.hasMore)
        assertTrue(page0.items.none { !AllergenDetector.isSafeForUser(it, listOf("Fish")) })
    }

    @Test
    fun personalizationAndSearchEngineExcludeInferredAllergensAndExplainReasons() {
        val account = UserAccount(
            userId = "u1",
            nutritionGoal = "GAIN_MUSCLE",
            dietaryStyle = "HIGH_PROTEIN",
            allergies = listOf("Dairy", "Fish"),
            preferredCuisines = listOf("Jordanian")
        )
        val hiddenDairy = DiscoveryRecipe(
            id = "trap_dairy",
            titleAr = "طبق بالجبنة",
            titleEn = "Cheese Dish",
            summaryAr = "طبق تجريبي",
            summaryEn = "Test dish",
            cuisineAr = "عالمي",
            cuisineEn = "Global",
            category = FoodCategoryFilter.LUNCH,
            goalTags = listOf(DiscoverGoalFilter.HIGH_PROTEIN),
            difficulty = RecipeDifficulty.EASY,
            prepMinutes = 15,
            calories = 450,
            proteinG = 35.0,
            carbsG = 30.0,
            fatG = 18.0,
            imageResId = R.drawable.food_grilled_bowl_1796849263737,
            publishedAtEpochMs = 1_735_000_000_000L,
            ingredientsAr = listOf("جبنة موزاريلا", "أرز"),
            ingredientsEn = listOf("mozzarella cheese", "rice"),
            stepsAr = listOf("اطبخ"),
            stepsEn = listOf("Cook"),
            allergens = emptyList()
        )
        val pool = NawashefDiscoveryCatalog.allRecipes + hiddenDairy
        val recs = RecipePersonalizationEngine.recommend(account, emptyList(), pool, isArabic = true, limit = 20)
        assertTrue(recs.none { it.recipe.id == "trap_dairy" })
        assertTrue(recs.all { AllergenDetector.isSafeForUser(it.recipe, account.allergies) })
        assertTrue(recs.all { it.primaryReason(true).isNotBlank() && it.primaryReason(false).isNotBlank() })

        val searchResults = GlobalRecipeSearchEngine.search(
            filter = RecipeSearchFilter(query = "Cheese"),
            account = account,
            isArabic = false,
            recipes = pool
        )
        assertTrue(searchResults.none { it.id == "trap_dairy" })
    }

    @Test
    fun firestoreRulesIncludeNewNutritionAnalysisFields() {
        val candidates = listOf(
            File("firestore.rules"),
            File("../firestore.rules")
        )
        val rulesFile = candidates.firstOrNull { it.exists() }
        assertNotNull("firestore.rules should be accessible from test runner", rulesFile)
        val text = rulesFile!!.readText()
        listOf(
            "bmr",
            "tdee",
            "dailyFiberTargetG",
            "analysisCompleted",
            "analysisVersion",
            "analysisInputHash",
            "analysisSummary",
            "lastAnalyzedAt"
        ).forEach { field ->
            assertTrue("Missing Firestore rule field: $field", text.contains("'$field'"))
        }
        assertNotEquals(0, text.length)
    }
}
