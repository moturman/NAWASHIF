package com.example.data.model

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class HumanReviewDecision(val arLabel: String, val enLabel: String) {
    PENDING_REVIEW("بانتظار المراجعة البشرية", "Pending Review"),
    APPROVED("معتمد بشرياً", "Approved"),
    REJECTED("مرفوض بشرياً", "Rejected");

    companion object {
        fun fromRaw(raw: String?): HumanReviewDecision =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PENDING_REVIEW
    }
}

data class ReviewNutritionSnapshot(
    val calories: Int? = null,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val fiberG: Double? = null,
    val sugarG: Double? = null,
    val saturatedFatG: Double? = null,
    val sodiumMg: Double? = null
)

data class RecipeDiffReviewItem(
    val id: String,
    val source: String,
    val titleAr: String,
    val titleEn: String,
    val originalStatus: RecipePublicationStatus,
    val currentStatus: RecipePublicationStatus,
    val humanDecision: HumanReviewDecision = HumanReviewDecision.PENDING_REVIEW,
    val originalIngredients: List<String> = emptyList(),
    val originalSteps: List<String> = emptyList(),
    val originalNutrition: ReviewNutritionSnapshot = ReviewNutritionSnapshot(),
    val reconstructedIngredientsAr: List<String> = emptyList(),
    val reconstructedIngredientsEn: List<String> = emptyList(),
    val reconstructedStepsAr: List<String> = emptyList(),
    val reconstructedStepsEn: List<String> = emptyList(),
    val reconstructedNutrition: ReviewNutritionSnapshot = ReviewNutritionSnapshot(),
    val fdcIds: List<String> = emptyList(),
    val validationFailures: List<String> = emptyList(),
    val imagePreviewKey: String = "",
    val reviewerNote: String = "",
    val reviewedByEmail: String = "",
    val reviewedAtEpochMs: Long = 0L
)

data class HumanApprovalOutcome(
    val updatedItem: RecipeDiffReviewItem,
    val gatePassedForVerification: Boolean,
    val messageAr: String,
    val messageEn: String
)

object RecipeReviewWorkflowEngine {
    const val REVIEW_QUEUE_ASSET_PATH = "nawashef_review_queue.json"

    fun parseReviewQueue(jsonText: String): List<RecipeDiffReviewItem> {
        val root = JSONObject(jsonText)
        val arr = root.optJSONArray("items") ?: JSONArray()
        val out = ArrayList<RecipeDiffReviewItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val orig = obj.optJSONObject("original") ?: JSONObject()
            val recon = obj.optJSONObject("reconstructed") ?: JSONObject()
            out += RecipeDiffReviewItem(
                id = obj.optString("id"),
                source = obj.optString("source"),
                titleAr = obj.optString("title_ar"),
                titleEn = obj.optString("title_en"),
                originalStatus = RecipePublicationStatus.fromRaw(obj.optString("original_status", "REJECTED")),
                currentStatus = RecipePublicationStatus.fromRaw(obj.optString("new_status", "NEEDS_REVIEW")),
                humanDecision = HumanReviewDecision.fromRaw(obj.optString("human_review_status", "PENDING_REVIEW")),
                originalIngredients = strList(orig.optJSONArray("ingredients")),
                originalSteps = strList(orig.optJSONArray("instructions")),
                originalNutrition = parseNut(orig.optJSONObject("nutrition")),
                reconstructedIngredientsAr = strList(recon.optJSONArray("ingredients_ar")),
                reconstructedIngredientsEn = strList(recon.optJSONArray("ingredients_en")),
                reconstructedStepsAr = strList(recon.optJSONArray("steps_ar")),
                reconstructedStepsEn = strList(recon.optJSONArray("steps_en")),
                reconstructedNutrition = parseNut(recon.optJSONObject("nutrition_per_serving")),
                fdcIds = strList(recon.optJSONArray("fdc_ids")),
                validationFailures = strList(obj.optJSONArray("validation_failures")),
                imagePreviewKey = obj.optString("image_preview_key")
            )
        }
        return out
    }

    fun loadReviewQueue(context: Context): List<RecipeDiffReviewItem> = runCatching {
        context.assets.open(REVIEW_QUEUE_ASSET_PATH).bufferedReader().use { parseReviewQueue(it.readText()) }
    }.getOrElse { emptyList() }

    /**
     * Enforces that human approval NEVER bypasses [RecipeQualityGate].
     * If validation blockers remain (e.g., MISSING_IMAGE), approval logs human sign-off
     * on the content/nutrition diff while keeping publication status honestly blocked.
     */
    fun applyHumanDecision(
        item: RecipeDiffReviewItem,
        decision: HumanReviewDecision,
        reviewerEmail: String,
        note: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): HumanApprovalOutcome {
        if (decision == HumanReviewDecision.REJECTED) {
            return HumanApprovalOutcome(
                updatedItem = item.copy(
                    humanDecision = HumanReviewDecision.REJECTED,
                    currentStatus = RecipePublicationStatus.REJECTED,
                    reviewerNote = note,
                    reviewedByEmail = reviewerEmail,
                    reviewedAtEpochMs = nowMs
                ),
                gatePassedForVerification = false,
                messageAr = "تم رفض الوصفة بشرياً وإبقاؤها محجوبة عن المستخدمين.",
                messageEn = "Recipe rejected by reviewer and kept quarantined from users."
            )
        }

        val canVerify = item.validationFailures.isEmpty() &&
            item.reconstructedIngredientsAr.size >= 2 &&
            item.reconstructedStepsAr.size >= 3 &&
            item.reconstructedNutrition.calories != null &&
            item.reconstructedNutrition.sugarG != null &&
            item.reconstructedNutrition.saturatedFatG != null &&
            item.reconstructedNutrition.sodiumMg != null &&
            item.imagePreviewKey.isNotBlank()

        val nextStatus = if (canVerify) {
            RecipePublicationStatus.VERIFIED
        } else {
            item.currentStatus.takeIf { it != RecipePublicationStatus.VERIFIED }
                ?: RecipePublicationStatus.NEEDS_REVIEW
        }

        return HumanApprovalOutcome(
            updatedItem = item.copy(
                humanDecision = HumanReviewDecision.APPROVED,
                currentStatus = nextStatus,
                reviewerNote = note,
                reviewedByEmail = reviewerEmail,
                reviewedAtEpochMs = nowMs
            ),
            gatePassedForVerification = canVerify,
            messageAr = if (canVerify) {
                "تم الاعتماد البشري واجتازت الوصفة بوابة الجودة للنشر."
            } else {
                "سُجّلت موافقة المراجع على المحتوى، لكن بوابة الجودة تمنع النشر بسبب: ${item.validationFailures.joinToString("، ")}"
            },
            messageEn = if (canVerify) {
                "Approved by reviewer and passed Quality Gate for publication."
            } else {
                "Reviewer sign-off recorded, but Quality Gate blocks VERIFIED status due to: ${item.validationFailures.joinToString(", ")}"
            }
        )
    }

    private fun parseNut(obj: JSONObject?): ReviewNutritionSnapshot {
        if (obj == null) return ReviewNutritionSnapshot()
        fun d(k: String): Double? = if (obj.has(k) && !obj.isNull(k)) obj.optDouble(k) else null
        fun i(k: String): Int? = if (obj.has(k) && !obj.isNull(k)) obj.optInt(k) else null
        return ReviewNutritionSnapshot(
            calories = i("calories_kcal"),
            proteinG = d("protein_g"),
            carbsG = d("carbs_g"),
            fatG = d("fat_g"),
            fiberG = d("fiber_g"),
            sugarG = d("sugar_g"),
            saturatedFatG = d("saturated_fat_g"),
            sodiumMg = d("sodium_mg")
        )
    }

    private fun strList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf(String::isNotEmpty) }
    }
}
