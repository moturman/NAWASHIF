package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.GeminiTtsAudioEngine
import com.example.data.model.AppLanguage
import com.example.data.model.CookingInstructionsValidator
import com.example.data.model.FoodCategoryFilter
import com.example.data.model.GlobalRecipesExpansion2026Catalog
import com.example.data.model.NawashefDiscoveryCatalog
import com.example.data.model.NawashefHelpers
import com.example.data.model.RecipeLibraryEngine
import com.example.data.model.RecipeNutritionIntegrityValidator
import com.example.data.model.RecipePublicationStatus
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import com.example.data.model.calculateIngredientNutritionTotals
import com.example.ui.screens.EditProfileDialog
import com.example.ui.screens.RecipeDetailsBottomSheet
import com.example.ui.theme.NawashefTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class NawashefPromptFixes2026Test {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `edit profile dialog renders cleanly without lazy row measurement crash in arabic`() {
        val sampleAccount = UserAccount(
            userId = "u_settings_test",
            displayName = "محمد",
            username = "mohammad_fit",
            age = 29,
            heightCm = 178.0,
            weightKg = 76.0,
            nutritionGoal = "MAINTAIN",
            activityLevel = "MODERATE",
            gender = "MALE",
            allergies = listOf("Peanuts"),
            preferredCuisines = listOf("Arabic")
        )
        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK) {
                EditProfileDialog(
                    account = sampleAccount,
                    isArabic = true,
                    onDismiss = {},
                    onSave = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_edit_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_edit_username_input").assertIsDisplayed()
    }

    @Test
    fun `recipe details sheet hides provenance reliability and usda block completely`() {
        val kibbeh = GlobalRecipesExpansion2026Catalog.recipes.first {
            it.id == "exp_syrian_kibbeh_bil_saniyeh"
        }
        composeRule.setContent {
            NawashefTheme(themeMode = ThemeMode.DARK) {
                RecipeDetailsBottomSheet(
                    recipe = kibbeh,
                    isArabic = true,
                    isGuest = false,
                    isSaved = false,
                    onSave = {},
                    onLogAsMeal = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("الموثوقية", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("USDA FoodData Central", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("SR Legacy", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Nawashef Kitchen Studio", substring = true).assertCountEquals(0)
        composeRule.onNodeWithText("كبة بالصينية صحية بالفرن").assertExists()
    }

    @Test
    fun `gemini tts chunks long arabic replies and cleans speech text`() {
        val raw = """
            ### طريقة التحضير
            1. **الطهي البطيء (Slow cook):** سخّن الزيت في قدر عميق على نار هادئة لمدة 10 دقائق ثم أضف البصل المفروم وقلّب جيداً حتى يذبل ويصبح ذهبياً.
            2. أضف الدجاج والتوابل مع ربع كوب ماء ساخن (Low heat) واتركه ينضج لمدة 25 دقيقة حتى يصبح طرياً تماماً.
            3. قدّم الطبق ساخناً مع سلطة خضراء طازجة وعصير ليمون طبيعي. 🔥 https://example.com
            4. يمكنك حفظ الوصفة لإعادة تحضيرها خلال الأسبوع ضمن خطتك الغذائية المتوازنة.
        """.trimIndent()

        val cleaned = NawashefHelpers.cleanTextForSpeech(raw)
        assertFalse(cleaned.contains("###"))
        assertFalse(cleaned.contains("**"))
        assertFalse(cleaned.contains("https://"))
        assertFalse(cleaned.contains("Slow cook"))
        assertFalse(cleaned.contains("Low heat"))

        val chunks = GeminiTtsAudioEngine.splitIntoSpeechChunks(cleaned)
        assertTrue(chunks.isNotEmpty())
        assertTrue("Expected <= 3 chunks, got ${chunks.size}", chunks.size <= 3)
        chunks.forEach { chunk ->
            assertTrue("Chunk too long: ${chunk.length}", chunk.length <= 240)
        }
    }

    @Test
    fun `all 12 new expansion recipes have unique images valid 8 field nutrition and detailed steps`() {
        val expansion = GlobalRecipesExpansion2026Catalog.recipes
        assertEquals(12, expansion.size)
        assertEquals(12, expansion.map { it.id }.toSet().size)
        assertEquals(12, expansion.map { it.imageResId }.toSet().size)
        assertTrue(expansion.all { it.imageResId != 0 })
        assertTrue(expansion.all { it.publicationStatus == RecipePublicationStatus.VERIFIED })

        expansion.forEach { rec ->
            val totals = calculateIngredientNutritionTotals(rec.structuredIngredients)
            assertEquals("Calories sum mismatch for ${rec.id}", totals.calories, rec.calories)
            assertEquals("Protein sum mismatch for ${rec.id}", totals.proteinG, rec.proteinG, 0.05)
            assertEquals("Carbs sum mismatch for ${rec.id}", totals.carbsG, rec.carbsG, 0.05)
            assertEquals("Fat sum mismatch for ${rec.id}", totals.fatG, rec.fatG, 0.05)
            assertEquals("Fiber sum mismatch for ${rec.id}", totals.fiberG, rec.fiberG, 0.05)

            val breakdown = RecipeNutritionIntegrityValidator.toBreakdown(rec)
            assertTrue("Incomplete 8-field nutrition for ${rec.id}", breakdown.isCompleteEightField)

            val atwater = 4.0 * rec.proteinG + 4.0 * rec.carbsG + 9.0 * rec.fatG
            assertTrue("Atwater mismatch for ${rec.id}: cal=${rec.calories}, atw=$atwater", abs(atwater - rec.calories) <= 35.0)
            assertFalse("Generic step phrase found in ${rec.id}", CookingInstructionsValidator.containsGenericTemplate(rec.stepsAr))
            assertFalse("Generic EN step phrase found in ${rec.id}", CookingInstructionsValidator.containsGenericTemplate(rec.stepsEn))

            val minSteps = if (rec.category == FoodCategoryFilter.DRINKS) 5 else 6
            assertTrue("Too few AR steps on ${rec.id}: ${rec.stepsAr.size}", rec.stepsAr.size >= minSteps)
            assertTrue("Too few EN steps on ${rec.id}: ${rec.stepsEn.size}", rec.stepsEn.size >= minSteps)
        }

        // Verify all 12 + 8 part-2 expansion recipes are included in NawashefDiscoveryCatalog.allRecipes (78 + 12 + 8 = 98)
        assertEquals(98, NawashefDiscoveryCatalog.allRecipes.size)
    }

    @Test
    fun `musakhan world recipe has detailed cooking steps in world json library`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        RecipeLibraryEngine.clearCacheForTest()
        val userCatalog = RecipeLibraryEngine.getUserDisplayableCatalog(context)
        val musakhan = userCatalog.firstOrNull { it.id == "imp_006_chicken_musakhan" }
        assertTrue("Expected imp_006_chicken_musakhan in user catalog", musakhan != null)
        assertTrue(
            "Expected >= 6 detailed Arabic steps for musakhan, got ${musakhan!!.stepsAr.size}",
            musakhan.stepsAr.size >= 6
        )
    }
}
