package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NotificationHelper
import com.example.data.model.FoodCategoryFilter
import com.example.data.model.NawashefHelpers
import com.example.data.model.RecipeDishType
import com.example.data.model.RecipeImageMatcher
import com.example.data.model.RecipeImageStatus
import com.example.data.model.RecipeImageValidator
import com.example.data.model.RecipeLibraryEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class RecipeImageSystemTest {

    @Test
    fun `image matcher identifies exact dishes and beverage types`() {
        assertTrue(
            RecipeImageMatcher.buildDishSearchQuery("منسف أردني باللبن", "", "أردني", FoodCategoryFilter.LUNCH)
                .contains("mansaf", ignoreCase = true)
        )
        assertTrue(
            RecipeImageMatcher.buildDishSearchQuery("مقلوبة باذنجان بالدجاج", "", "فلسطيني", FoodCategoryFilter.LUNCH)
                .contains("maqluba", ignoreCase = true)
        )
        assertTrue(
            RecipeImageMatcher.buildDishSearchQuery("كنافة نابلسية", "", "فلسطيني", FoodCategoryFilter.DESSERTS)
                .contains("kunafa", ignoreCase = true)
        )
        assertEquals(
            RecipeDishType.SMOOTHIE,
            RecipeImageMatcher.classifyDishType(FoodCategoryFilter.DRINKS, "سموذي فراولة", "Strawberry smoothie")
        )
        assertEquals(
            RecipeDishType.COLD_DRINK,
            RecipeImageMatcher.classifyDishType(FoodCategoryFilter.DRINKS, "قهوة مثلجة", "Iced coffee")
        )
        assertEquals(
            RecipeDishType.HOT_DRINK,
            RecipeImageMatcher.classifyDishType(FoodCategoryFilter.DRINKS, "قهوة عربية", "Arabic coffee")
        )
    }

    @Test
    fun `image url validator blocks watermarked http and temporary signed urls`() {
        assertFalse(RecipeImageValidator.validateUrlSyntaxAndPolicy("").first)
        assertFalse(RecipeImageValidator.validateUrlSyntaxAndPolicy("http://images.unsplash.com/photo.jpg").first)
        assertFalse(RecipeImageValidator.validateUrlSyntaxAndPolicy("https://www.shutterstock.com/image/123").first)
        assertFalse(RecipeImageValidator.validateUrlSyntaxAndPolicy("https://images.unsplash.com/p.jpg?X-Amz-Expires=300").first)
        assertTrue(RecipeImageValidator.validateUrlSyntaxAndPolicy("https://images.unsplash.com/photo-1546069901-ba9599a7e63c").first)
    }

    @Test
    fun `extended 4195 recipe dataset loads cleanly without duplicates and reports honest image migration stats`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        RecipeLibraryEngine.clearCacheForTest()
        val extended = RecipeLibraryEngine.ensureExtendedLoaded(context)
        assertEquals(4195, extended.size)
        assertEquals(extended.size, extended.map { it.id.lowercase() }.toSet().size)
        assertTrue(extended.all { it.imageStatus == RecipeImageStatus.PENDING_VERIFICATION })
        assertTrue(extended.all { it.imageSearchQuery.isNotBlank() })

        val report = RecipeLibraryEngine.buildImageMigrationReport(context)
        assertTrue(report.totalRecipesScanned >= 4200)
        assertEquals(0, report.duplicateCount)
        assertEquals(0, report.failedCount)
        assertTrue(report.storageUsageBytes > 1_000_000L)
        println(
            "NAWASHEF_IMAGE_MIGRATION_REPORT total=${report.totalRecipesScanned} " +
                "assignedExternal=${report.assignedExternalUrls} verified=${report.verifiedCount} " +
                "pending=${report.pendingVerificationCount} failed=${report.failedCount} " +
                "duplicates=${report.duplicateCount} missingUrl=${report.missingImageUrlCount} " +
                "storageBytes=${report.storageUsageBytes}"
        )
    }

    @Test
    fun `default notification reminder interval is 5 minutes and custom handle omits email fallback`() {
        assertEquals(5, NotificationHelper.DEFAULT_REMINDER_INTERVAL_MINUTES)
        assertTrue(NotificationHelper.supportedIntervalsMinutes.contains(5))
        assertEquals("", NawashefHelpers.formatHandle("mohammad1212445@gmail.com", "Mohammad"))
        assertEquals("@nawashef_chef", NawashefHelpers.formatHandle("mohammad1212445@gmail.com", "Mohammad", "nawashef_chef"))
    }

    @Test
    fun `extended recipes with missing nutrition report honest unknown labels`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        RecipeLibraryEngine.clearCacheForTest()
        val all = RecipeLibraryEngine.getAllRecipesIncludingExtended(context)
        assertTrue("Expected >= 4299 unified recipes, got ${all.size}", all.size >= 4299)
        val nw1 = all.first { it.id == "NW-0001" }
        assertFalse(nw1.hasKnownNutrition)
        assertEquals("قيمة غير محددة", nw1.formattedCaloriesLabel(isArabic = true))
        assertEquals("Nutrition N/A", nw1.formattedCaloriesLabel(isArabic = false))

        val builtIn = all.first { it.id == "disc_salmon_quinoa" }
        assertTrue(builtIn.hasKnownNutrition)
        assertTrue(builtIn.formattedCaloriesLabel(isArabic = false).contains("kcal"))
    }
}

