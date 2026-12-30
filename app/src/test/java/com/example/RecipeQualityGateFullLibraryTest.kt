package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CookingHelpers
import com.example.data.model.DiscoveryRecipe
import com.example.data.model.FoodCategoryFilter
import com.example.data.model.NawashefDiscoveryCatalog
import com.example.data.model.RECIPE_LIBRARY_VERSION
import com.example.data.model.RecipeDifficulty
import com.example.data.model.RecipeIdentityValidator
import com.example.data.model.RecipeImageStatus
import com.example.data.model.RecipeLibraryEngine
import com.example.data.model.RecipeNutritionIntegrityValidator
import com.example.data.model.RecipePublicationStatus
import com.example.data.model.RecipeQualityGate
import com.example.data.model.RecipeReviewWorkflowEngine
import com.example.data.model.HumanReviewDecision
import com.example.data.model.ReliabilityGrade
import com.example.data.model.VerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class RecipeQualityGateFullLibraryTest {

    @Test
    fun `full 4299 library is 100 percent audited and zero corrupted JSON recipes leak to users`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        RecipeLibraryEngine.clearCacheForTest()

        val all = RecipeLibraryEngine.getAllRecipesIncludingExtended(context)
        assertEquals(4319, all.size)

        val (audited, summary) = RecipeLibraryEngine.getAuditedFullLibrary(context)
        assertEquals(4319, audited.size)
        assertEquals(4319, summary.totalAudited)
        assertEquals(RECIPE_LIBRARY_VERSION, summary.libraryVersion)

        // Strict conservation: status buckets sum exactly to 100% of audited library
        val bucketTotal = summary.verifiedCount +
            summary.needsReviewCount +
            summary.nutritionPendingCount +
            summary.imagePendingCount +
            summary.rejectedCount
        assertEquals(4319, bucketTotal)

        // All 4,195 unverified extended Arabic records must remain strictly quarantined
        val userVisible = RecipeLibraryEngine.getUserDisplayableCatalog(context)
        assertTrue(userVisible.none { it.isQuarantinedSource })
        assertTrue(userVisible.none { it.id.startsWith("NW-") })
        assertEquals(NawashefDiscoveryCatalog.allRecipes.size + 26, userVisible.size)

        // Strictly published list contains exactly the 51 VERIFIED dishes (5 flagship + 26 world JSON + 12 + 8 2026 expansions)
        val strictPublished = RecipeLibraryEngine.getPublishedRecipes(context)
        assertEquals(51, strictPublished.size)
        assertTrue(strictPublished.all { it.publicationStatus == RecipePublicationStatus.VERIFIED })
        assertTrue(strictPublished.none { it.isQuarantinedSource })
        assertEquals(
            "All 124 core+global+world+expansion recipes must have complete 8-field USDA nutrition",
            124,
            audited.count { RecipeNutritionIntegrityValidator.toBreakdown(it).isCompleteEightField }
        )

        val complete8FieldCount = audited.count { RecipeNutritionIntegrityValidator.toBreakdown(it).isCompleteEightField }
        val uniqueVerifiedImageCount = audited.count {
            it.imageStatus == RecipeImageStatus.VERIFIED && (it.imageResId != 0 || it.imageUrl.isNotBlank())
        }
        println(
            "NAWASHEF_PHASE2_KOTLIN_AUDIT version=${summary.libraryVersion} " +
                "total=${summary.totalAudited} verified=${summary.verifiedCount} " +
                "needsReview=${summary.needsReviewCount} nutritionPending=${summary.nutritionPendingCount} " +
                "imagePending=${summary.imagePendingCount} rejected=${summary.rejectedCount} " +
                "complete8Field=$complete8FieldCount verifiedImages=$uniqueVerifiedImageCount " +
                "macroMismatch=${summary.macroMismatchCount} missingImage=${summary.missingImageCount} " +
                "sharedDrawable=${summary.sharedDrawableCount} identityFailures=${summary.identityFailureCount} " +
                "uniqueStepSequences=${summary.uniqueStepSequences} quarantinedJson=${summary.quarantinedJsonCount} " +
                "coreCurated=${summary.coreCuratedCount}"
        )
        // Per-source honest breakdown
        val bySource = audited.groupBy {
            when {
                it.id.startsWith("NW-") -> "nawashef_extended_recipes_ar.json"
                it.id.startsWith("imp_") -> "nawashef_world_recipes_deduped.json"
                it.id.startsWith("disc_") -> "NawashefDiscoveryCatalog.kt"
                else -> "GlobalRecipesCatalog.kt"
            }
        }
        bySource.forEach { (src, list) ->
            val counts = list.groupingBy { it.publicationStatus }.eachCount()
            val c8 = list.count { RecipeNutritionIntegrityValidator.toBreakdown(it).isCompleteEightField }
            println("NAWASHEF_PHASE3_SOURCE source=$src total=${list.size} complete8Field=$c8 statuses=$counts")
            if (src == "NawashefDiscoveryCatalog.kt") {
                list.filter { it.publicationStatus == RecipePublicationStatus.NEEDS_REVIEW || it.publicationStatus == RecipePublicationStatus.REJECTED }
                    .forEach { println("NAWASHEF_PHASE3_FLAGGED id=${it.id} status=${it.publicationStatus} issues=${it.auditIssues}") }
            }
        }
    }

    @Test
    fun `extended JSON contains no fabricated fallback steps or fake reviewed status`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val parsed = RecipeLibraryEngine.parseExtendedJson(
            """{"recipes":[{"id":"NW-TEST-EMPTY","t":"وصفة تجريبية","c":"lunch","ig":["دجاج"],"st":[]}]}"""
        )
        assertEquals(1, parsed.size)
        assertTrue("Must not inject fake placeholder steps", parsed.first().stepsAr.isEmpty())
        assertTrue(parsed.first().isQuarantinedSource)
        assertEquals(VerificationStatus.AI_SUGGESTED, parsed.first().verificationStatus)

        val realExt = RecipeLibraryEngine.ensureExtendedLoaded(context)
        assertEquals(4195, realExt.size)
        assertTrue(realExt.all { it.isQuarantinedSource })
        assertTrue(realExt.all { it.verificationStatus != VerificationStatus.REVIEWED })
    }

    @Test
    fun `all 26 global world JSON recipes pass USDA 8-field, unique image, and VERIFIED gate`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        RecipeLibraryEngine.clearCacheForTest()
        val (audited, _) = RecipeLibraryEngine.getAuditedFullLibrary(context)
        val imported = audited.filter { it.id.startsWith("imp_") }
        assertEquals(26, imported.size)
        assertEquals("Every world recipe must have a distinct drawable resource", 26, imported.map { it.imageResId }.toSet().size)

        imported.forEach { recipe ->
            val audit = RecipeQualityGate.evaluate(recipe)
            assertTrue("Expected macro consistent for ${recipe.id}: ${audit.issues}", audit.nutritionMacroConsistent)
            assertTrue("Expected >=3 steps for ${recipe.id}", recipe.stepsAr.size >= 3)
            assertTrue("Expected complete 8-field nutrition for ${recipe.id}", RecipeNutritionIntegrityValidator.toBreakdown(recipe).isCompleteEightField)
            assertEquals("Expected VERIFIED image status for ${recipe.id}", RecipeImageStatus.VERIFIED, recipe.imageStatus)
            assertTrue("Expected AI-generated image disclosure for ${recipe.id}", recipe.isImageAiGenerated)
            assertEquals("Expected VERIFIED status for ${recipe.id}: ${recipe.auditIssues}", RecipePublicationStatus.VERIFIED, recipe.publicationStatus)
            assertTrue("Expected isStrictVerified for ${recipe.id}", audit.isStrictVerified)
            assertFalse("Verified world recipe must not be quarantined: ${recipe.id}", recipe.isQuarantinedSource)
        }
    }

    @Test
    fun `human review queue loads 83 prioritized real items with zero fabricated approvals and blocks bypassing quality gate`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val queue = RecipeReviewWorkflowEngine.loadReviewQueue(context)
        assertEquals(83, queue.size)
        assertTrue("Zero fabricated human approvals allowed", queue.none { it.humanDecision == HumanReviewDecision.APPROVED })
        assertTrue(queue.all { it.humanDecision == HumanReviewDecision.PENDING_REVIEW })

        val blockedItem = queue.first { it.validationFailures.isNotEmpty() }
        val outcome = RecipeReviewWorkflowEngine.applyHumanDecision(
            item = blockedItem,
            decision = HumanReviewDecision.APPROVED,
            reviewerEmail = "mohammad1212445@gmail.com"
        )
        assertFalse("Human approval must NOT bypass quality blockers", outcome.gatePassedForVerification)
        assertFalse(
            "Status must NOT become VERIFIED while blockers remain",
            outcome.updatedItem.currentStatus == RecipePublicationStatus.VERIFIED
        )
        assertEquals(HumanReviewDecision.APPROVED, outcome.updatedItem.humanDecision)
    }

    @Test
    fun `identity validator blocks mismatched shakshouka and mansaf and maqluba`() {
        val badShakshouka = DiscoveryRecipe(
            id = "bad_shak",
            titleAr = "شكشوكة بالزعتر",
            titleEn = "Za'atar Shakshouka",
            summaryAr = "", summaryEn = "", cuisineAr = "عربي", cuisineEn = "Arab",
            category = FoodCategoryFilter.BREAKFAST, goalTags = emptyList(),
            difficulty = RecipeDifficulty.EASY, prepMinutes = 15, calories = 300,
            proteinG = 15.0, carbsG = 25.0, fatG = 15.0, imageResId = 0, publishedAtEpochMs = 0L,
            ingredientsAr = listOf("خبز", "شوفان", "لبنة", "أفوكادو"),
            ingredientsEn = emptyList(),
            stepsAr = listOf("اخلط", "قدم", "بالهنا"),
            stepsEn = emptyList()
        )
        val shakRes = RecipeIdentityValidator.validate(badShakshouka)
        assertTrue(shakRes.hasCriticalFailure)
        assertTrue(shakRes.issues.any { it.contains("SHAKSHOUKA_IDENTITY_MISSING_SIGNATURE_INGREDIENT") })
        assertTrue(shakRes.issues.any { it.contains("SHAKSHOUKA_IDENTITY_FORBIDDEN_INGREDIENT") })

        val badMaqluba = badShakshouka.copy(
            id = "bad_maq",
            titleAr = "مقلوبة دجاج",
            titleEn = "Chicken Maqluba",
            ingredientsAr = listOf("دجاج", "باذنجان"),
            stepsAr = listOf("اقلي الباذنجان", "اطبخ الدجاج", "قدم في طبق")
        )
        val maqRes = RecipeIdentityValidator.validate(badMaqluba)
        assertTrue(maqRes.issues.any { it.contains("MAQLUBA_IDENTITY_MISSING_SIGNATURE_INGREDIENT") })
        assertTrue(maqRes.issues.any { it.contains("MAQLUBA_IDENTITY_MISSING_SIGNATURE_TECHNIQUE") })

        val badMansaf = badShakshouka.copy(
            id = "bad_mansaf",
            titleAr = "منسف أردني",
            titleEn = "Jordanian Mansaf",
            ingredientsAr = listOf("200 جم سمك", "1 كوب أرز")
        )
        val mansafRes = RecipeIdentityValidator.validate(badMansaf)
        assertTrue(mansafRes.hasCriticalFailure)
        assertTrue(mansafRes.issues.any { it.contains("MANSAF_IDENTITY_MISSING_SIGNATURE_INGREDIENT") })
    }

    @Test
    fun `quality gate approves strictly complete verified recipe and rejects duplicates and watermarks`() {
        val valid = DiscoveryRecipe(
            id = "valid_1",
            titleAr = "سلطة دجاج مشوي متوازنة",
            titleEn = "Balanced Grilled Chicken Salad",
            summaryAr = "سلطة صحية", summaryEn = "Healthy salad",
            cuisineAr = "متوسطي", cuisineEn = "Mediterranean",
            category = FoodCategoryFilter.LUNCH, goalTags = emptyList(),
            difficulty = RecipeDifficulty.EASY, prepMinutes = 20, servings = 1,
            calories = 400, proteinG = 35.0, carbsG = 30.0, fatG = 15.0,
            fiberG = 6.0, hasVerifiedFiber = true,
            sugarG = 4.0, saturatedFatG = 3.0, sodiumMg = 420.0,
            imageResId = 0,
            imageUrl = "https://cdn.nawashef.com/recipes/valid_1.jpg",
            imageStatus = RecipeImageStatus.VERIFIED,
            publishedAtEpochMs = 0L,
            ingredientsAr = listOf("150 جم صدر دجاج", "1 كوب خس", "1 ملعقة زيت زيتون"),
            ingredientsEn = listOf("150g chicken breast", "1 cup lettuce", "1 tbsp olive oil"),
            stepsAr = listOf("تبّل 150 جم دجاج بالبهارات.", "اشوِ الدجاج 6 دقائق لكل جانب.", "رتّب الخس مع 1 ملعقة زيت زيتون وقدمه."),
            stepsEn = listOf("Season 150g chicken.", "Grill 6 minutes per side.", "Assemble with 1 tbsp olive oil."),
            reliabilityGrade = ReliabilityGrade.VERIFIED,
            verificationStatus = VerificationStatus.REVIEWED
        )
        val ok = RecipeQualityGate.evaluate(valid)
        assertEquals(RecipePublicationStatus.VERIFIED, ok.status)
        assertTrue(ok.isStrictVerified)

        val watermarked = valid.copy(id = "wm_1", imageUrl = "https://www.shutterstock.com/photo/123.jpg")
        val wmRes = RecipeQualityGate.evaluate(watermarked)
        assertEquals(RecipePublicationStatus.IMAGE_PENDING, wmRes.status)
        assertTrue("WATERMARKED_IMAGE_URL" in wmRes.issues)

        val dupStepRes = RecipeQualityGate.evaluate(
            valid,
            stepSignatureCounts = mapOf(
                com.example.data.model.CookingInstructionsValidator.stepSignature(valid.stepsAr) to 5
            )
        )
        assertEquals(RecipePublicationStatus.NEEDS_REVIEW, dupStepRes.status)
        assertTrue("DUPLICATE_STEP_TEMPLATE" in dupStepRes.issues)

        val missingMicro = valid.copy(sodiumMg = null)
        val microRes = RecipeQualityGate.evaluate(missingMicro)
        assertEquals(RecipePublicationStatus.NUTRITION_PENDING, microRes.status)
        assertFalse(RecipeNutritionIntegrityValidator.toBreakdown(missingMicro).isCompleteEightField)
    }

    @Test
    fun `serving scaling updates step ingredient quantities without multiplying temps or cook times`() {
        val stepAr = "أضف 1 كوب أرز و 150 جم دجاج واخبز على 180 درجة مئوية لمدة 25 دقيقة"
        val scaled2x = CookingHelpers.scaleStepInstruction(stepAr, 2)
        assertTrue("Expected scaled rice: $scaled2x", scaled2x.contains("2 كوب أرز"))
        assertTrue("Expected scaled chicken: $scaled2x", scaled2x.contains("300 جم دجاج"))
        assertTrue("Temperature must stay 180: $scaled2x", scaled2x.contains("180 درجة"))
        assertTrue("Cook time must stay 25: $scaled2x", scaled2x.contains("25 دقيقة"))

        val stepEn = "Stir in 1/2 cup broth and 2 tbsp olive oil, simmer for 15 minutes at 350°F"
        val scaled3x = CookingHelpers.scaleStepInstruction(stepEn, 3)
        assertTrue("Expected 1 ½ cup broth: $scaled3x", scaled3x.contains("1 ½ cup broth"))
        assertTrue("Expected 6 tbsp olive oil: $scaled3x", scaled3x.contains("6 tbsp olive oil"))
        assertTrue("Cook time must stay 15 minutes: $scaled3x", scaled3x.contains("15 minutes"))
        assertTrue("Temp must stay 350°F: $scaled3x", scaled3x.contains("350°F"))

        // Total nutrition scales while base per-serving remains untouched
        val breakdown = RecipeNutritionIntegrityValidator.toBreakdown(NawashefDiscoveryCatalog.allRecipes.first())
        val total4x = breakdown.scaledTotals(4)
        assertEquals((breakdown.calories ?: 0) * 4, total4x.calories)
        assertEquals(1, breakdown.servingsBase)
    }

    @Test
    fun `library version mismatch invalidates cache cleanly`() {
        val invalidated = RecipeLibraryEngine.invalidateIfStaleVersion("9999.01.01-test")
        assertTrue(invalidated)
        // Restore canonical version
        assertTrue(RecipeLibraryEngine.invalidateIfStaleVersion(RECIPE_LIBRARY_VERSION))
        assertFalse(RecipeLibraryEngine.invalidateIfStaleVersion(RECIPE_LIBRARY_VERSION))
    }
}
