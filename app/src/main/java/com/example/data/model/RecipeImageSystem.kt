package com.example.data.model

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Nawashef 3.0 — Automatic Recipe Image Assignment & Validation System.
 *
 * Strictly enforces:
 * - Honest verification status (never marks an unverified or placeholder image as VERIFIED)
 * - Dish-level matching based on exact recipe name, ingredients, cuisine, and dish type
 * - Duplicate URL detection across unrelated recipes
 * - HTTPS-only stable image URL checks with watermark/ad/temporary-host blocking
 * - Minimum dimension verification (>= 1200x900 preferred)
 */
enum class RecipeImageStatus(val arLabel: String, val enLabel: String) {
    VERIFIED("تم التحقق", "Verified"),
    PENDING_VERIFICATION("بانتظار التحقق", "Pending verification"),
    MISSING("مفقودة", "Missing"),
    FAILED("فشل التحقق", "Failed"),
    DUPLICATE("مكررة", "Duplicate");

    companion object {
        fun fromRaw(raw: String?): RecipeImageStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MISSING
    }
}

enum class RecipeDishType(val arLabel: String, val enLabel: String) {
    BREAKFAST("فطور", "Breakfast"),
    LUNCH("غداء", "Lunch"),
    DINNER("عشاء", "Dinner"),
    APPETIZER("مقبلات", "Appetizer"),
    DESSERT("حلويات", "Dessert"),
    PASTRY("كيك ومعجنات", "Cakes & Pastries"),
    HOT_DRINK("مشروب ساخن", "Hot Drink"),
    COLD_DRINK("مشروب بارد", "Cold Drink"),
    SMOOTHIE("عصير وسموذي", "Juice & Smoothie");

    companion object {
        fun fromRaw(raw: String?): RecipeDishType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: LUNCH
    }
}

data class RecipeImageMetadata(
    val imageUrl: String = "",
    val imageSource: String = "",
    val imageLicense: String = "",
    val imageAttribution: String = "",
    val imageStatus: RecipeImageStatus = RecipeImageStatus.MISSING,
    val imageLastVerified: String = "",
    val dishType: RecipeDishType = RecipeDishType.LUNCH,
    val imageSearchQuery: String = ""
)

data class RecipeImageValidationResult(
    val recipeId: String,
    val url: String,
    val status: RecipeImageStatus,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val contentType: String = "",
    val reason: String = "",
    val meetsPreferredResolution: Boolean = false
)

data class RecipeImageMigrationReport(
    val totalRecipesScanned: Int,
    val verifiedBuiltInLocalAssets: Int,
    val assignedExternalUrls: Int,
    val verifiedCount: Int,
    val pendingVerificationCount: Int,
    val failedCount: Int,
    val duplicateCount: Int,
    val missingImageUrlCount: Int,
    val storageUsageBytes: Long,
    val categoryBreakdown: Map<String, Int>,
    val dishTypeBreakdown: Map<String, Int>,
    val generatedAtIso: String
)

object RecipeImageMatcher {

    private val dishKeywordQueries: List<Pair<String, String>> = listOf(
        "منسف" to "jordanian mansaf lamb rice yogurt",
        "mansaf" to "jordanian mansaf lamb rice yogurt",
        "مقلوبة" to "arabic maqluba upside down rice dish",
        "maqluba" to "arabic maqluba upside down rice dish",
        "كبسة" to "saudi kabsa spiced rice chicken",
        "kabsa" to "saudi kabsa spiced rice chicken",
        "مندي" to "yemeni mandi rice lamb",
        "مسخن" to "palestinian musakhan sumac chicken flatbread",
        "musakhan" to "palestinian musakhan sumac chicken flatbread",
        "مجدرة" to "mujadara lentils rice caramelized onions",
        "فريكة" to "freekeh roasted green wheat chicken",
        "شكشوكة" to "shakshuka eggs tomato skillet",
        "shakshuka" to "shakshuka eggs tomato skillet",
        "فول مدمس" to "ful medames fava beans breakfast",
        "حمص" to "hummus chickpeas olive oil bowl",
        "hummus" to "hummus chickpeas olive oil bowl",
        "متبل" to "mutabbal smoky eggplant dip",
        "بابا غنوج" to "baba ganoush eggplant dip",
        "تبولة" to "tabbouleh parsley bulgur salad",
        "فتوش" to "fattoush salad pita chips",
        "ورق عنب" to "stuffed grape leaves warak enab",
        "كبة" to "baked kibbeh middle eastern",
        "فلافل" to "crispy falafel chickpeas plate",
        "falafel" to "crispy falafel chickpeas plate",
        "شاورما" to "shawarma wrap grilled meat",
        "كباب" to "grilled kebab skewers",
        "شيش طاووق" to "shish tawook chicken skewers",
        "كشري" to "egyptian koshari rice lentils pasta",
        "ملوخية" to "molokhia soup rice chicken",
        "طاجن" to "moroccan tagine clay pot",
        "كسكس" to "moroccan couscous vegetables",
        "صيادية" to "sayadieh fish spiced rice",
        "سلمون" to "baked salmon fillet plate",
        "salmon" to "baked salmon fillet plate",
        "جمبري" to "garlic grilled shrimp plate",
        "روبيان" to "grilled prawns plate",
        "سمك" to "grilled fish fillet lemon herbs",
        "دجاج مشوي" to "grilled herb chicken breast",
        "أومليت" to "omelette eggs herbs breakfast",
        "لبنة" to "labneh olive oil zaatar breakfast",
        "شوفان" to "oatmeal bowl toppings",
        "بان كيك" to "fluffy pancakes stack",
        "فطيرة" to "savory baked pastry pie",
        "مناقيش" to "manakish zaatar flatbread",
        "سمبوسك" to "crispy samosa pastry",
        "شوربة عدس" to "red lentil soup bowl",
        "شوربة" to "homemade vegetable soup bowl",
        "سلطة كينوا" to "quinoa salad bowl vegetables",
        "سلطة" to "fresh healthy salad bowl",
        "كنافة" to "kunafa arabic cheese dessert pistachio",
        "kunafa" to "kunafa arabic cheese dessert pistachio",
        "بقلاوة" to "baklava pistachio pastry dessert",
        "قطايف" to "qatayef arabic stuffed pancake dessert",
        "بسبوسة" to "basbousa semolina syrup cake",
        "مهلبية" to "muhallebi milk pudding pistachio",
        "أم علي" to "om ali egyptian bread pudding",
        "رز بحليب" to "rice pudding cinnamon pistachio",
        "معمول" to "maamoul date cookies pastry",
        "كيك" to "homemade cake slice dessert",
        "تشيز كيك" to "cheesecake slice dessert",
        "براونيز" to "chocolate brownies dessert",
        "كوكيز" to "baked cookies dessert",
        "تارت" to "fruit tart pastry dessert",
        "سموذي فراولة" to "strawberry smoothie glass",
        "strawberry smoothie" to "strawberry smoothie glass",
        "سموذي" to "fruit smoothie glass",
        "smoothie" to "fruit smoothie glass",
        "قهوة مثلجة" to "iced coffee glass",
        "iced coffee" to "iced coffee glass",
        "قهوة" to "hot coffee cup",
        "شاي" to "hot tea cup herbs",
        "كركديه" to "hibiscus iced tea glass",
        "تمر هندي" to "tamarind iced drink glass",
        "قمر الدين" to "apricot qamar al din juice glass",
        "جلاب" to "jallab date pine nuts drink",
        "ليموناضة" to "fresh lemonade mint glass",
        "عصير" to "fresh fruit juice glass",
        "ماتشا" to "matcha latte drink",
        "سحلب" to "sahlab warm milk drink cinnamon",
        "كاكاو" to "hot chocolate cocoa cup"
    )

    fun classifyDishType(
        category: FoodCategoryFilter,
        titleAr: String,
        titleEn: String,
        ingredients: List<String> = emptyList()
    ): RecipeDishType {
        val text = "$titleAr $titleEn".lowercase()
        return when {
            listOf("سموذي", "smoothie", "عصير", "juice", "ليموناضة", "lemonade", "كركديه", "قمر الدين", "تمر هندي", "جلاب", "موهيتو").any { text.contains(it) } ->
                if (text.contains("سموذي") || text.contains("smoothie")) RecipeDishType.SMOOTHIE else RecipeDishType.COLD_DRINK
            listOf("قهوة مثلجة", "iced coffee", "ice latte", "cold brew", "مثلج").any { text.contains(it) } ->
                RecipeDishType.COLD_DRINK
            listOf("قهوة", "coffee", "شاي", "tea", "سحلب", "sahlab", "ماتشا", "matcha", "كاكاو ساخن", "hot cocoa", "يانسون", "زنجبيل").any { text.contains(it) } ->
                RecipeDishType.HOT_DRINK
            listOf("فطيرة", "مناقيش", "سمبوسك", "معجنات", "كيك", "cake", "تارت", "tart", "كوكيز", "cookie", "براونيز", "brownie", "كرواسون", "كعك", "معمول").any { text.contains(it) } ->
                RecipeDishType.PASTRY
            category == FoodCategoryFilter.DRINKS -> RecipeDishType.COLD_DRINK
            category == FoodCategoryFilter.DESSERTS -> RecipeDishType.DESSERT
            category == FoodCategoryFilter.SNACKS -> RecipeDishType.APPETIZER
            category == FoodCategoryFilter.BREAKFAST -> RecipeDishType.BREAKFAST
            category == FoodCategoryFilter.DINNER -> RecipeDishType.DINNER
            else -> RecipeDishType.LUNCH
        }
    }

    /**
     * Generates an exact dish-specific search query suitable for licensed stock APIs
     * (Unsplash, Pexels, Pixabay) — never relying on a single side ingredient.
     */
    fun buildDishSearchQuery(
        titleAr: String,
        titleEn: String,
        cuisine: String,
        category: FoodCategoryFilter,
        ingredients: List<String> = emptyList()
    ): String {
        val hay = "$titleAr $titleEn".lowercase()
        dishKeywordQueries.firstOrNull { (kw, _) -> hay.contains(kw) }?.let { (_, query) ->
            return "$query food photography"
        }
        if (titleEn.isNotBlank() && titleEn != titleAr) {
            return "${titleEn.trim().lowercase()} ${cuisine.trim().lowercase()} dish food photography"
                .replace(Regex("\\s+"), " ")
        }
        val dishType = classifyDishType(category, titleAr, titleEn, ingredients)
        return when (dishType) {
            RecipeDishType.BREAKFAST -> "healthy breakfast plate food photography"
            RecipeDishType.LUNCH -> "middle eastern lunch dish food photography"
            RecipeDishType.DINNER -> "healthy dinner meal food photography"
            RecipeDishType.APPETIZER -> "arabic mezze appetizer plate food photography"
            RecipeDishType.DESSERT -> "middle eastern dessert plate food photography"
            RecipeDishType.PASTRY -> "baked pastry cake dessert food photography"
            RecipeDishType.HOT_DRINK -> "hot coffee tea cup beverage photography"
            RecipeDishType.COLD_DRINK -> "fresh iced beverage glass photography"
            RecipeDishType.SMOOTHIE -> "fresh fruit smoothie glass photography"
        }
    }

    /**
     * Picks the best bundled Nawashef studio drawable as an offline loading/fallback visual.
     * Note: This fallback is NEVER marked as a unique verified external photo for imported dishes.
     */
    @DrawableRes
    fun fallbackDrawableForRecipe(
        category: FoodCategoryFilter,
        titleAr: String,
        titleEn: String,
        allergens: List<String> = emptyList()
    ): Int {
        val text = "$titleAr $titleEn".lowercase()
        return when {
            "Fish" in allergens || "Shellfish" in allergens ||
                listOf("سلمون", "salmon", "سمك", "fish", "تونة", "tuna", "روبيان", "جمبري", "shrimp", "صيادية").any { text.contains(it) } ->
                R.drawable.img_recipe_salmon
            category == FoodCategoryFilter.DESSERTS || category == FoodCategoryFilter.DRINKS ->
                R.drawable.food_berry_parfait_1796849255564
            category == FoodCategoryFilter.BREAKFAST ->
                R.drawable.food_avocado_labneh_1796849255502
            category == FoodCategoryFilter.SNACKS ->
                R.drawable.img_slide_community
            else ->
                R.drawable.food_grilled_bowl_1796849263737
        }
    }
}

object RecipeImageValidator {
    private val blockedHostFragments = listOf(
        "watermark",
        "shutterstock",
        "gettyimages",
        "istockphoto",
        "depositphotos",
        "dreamstime",
        "123rf",
        "alamy",
        "vecteezy"
    )

    private val tempUrlQueryTokens = listOf("signature=", "x-amz-expires=", "token=", "exp=")

    private val approvedLicensedHosts = listOf(
        "images.unsplash.com",
        "images.pexels.com",
        "cdn.pixabay.com",
        "upload.wikimedia.org",
        "firebasestorage.googleapis.com",
        "storage.googleapis.com"
    )

    const val PREFERRED_MIN_WIDTH = 1200
    const val PREFERRED_MIN_HEIGHT = 900

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun validateUrlSyntaxAndPolicy(url: String): Pair<Boolean, String> {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false to "Empty image URL"
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false to "Malformed URL"
        if (!uri.scheme.equals("https", ignoreCase = true)) return false to "Only HTTPS URLs are permitted"
        val host = uri.host?.lowercase().orEmpty()
        if (host.isEmpty()) return false to "Missing host"
        if (blockedHostFragments.any { host.contains(it) }) {
            return false to "Blocked watermarked/restricted stock host: $host"
        }
        val query = uri.rawQuery?.lowercase().orEmpty()
        if (tempUrlQueryTokens.any { query.contains(it) }) {
            return false to "Temporary signed URL rejected; use stable URL"
        }
        return true to if (approvedLicensedHosts.any { host.endsWith(it) }) {
            "Licensed/approved host"
        } else {
            "Custom HTTPS host (verify license manually)"
        }
    }

    fun detectDuplicateUrls(recipes: List<DiscoveryRecipe>): Set<String> {
        val counts = mutableMapOf<String, Int>()
        recipes.forEach { r ->
            val u = r.imageUrl.trim().lowercase()
            if (u.isNotEmpty()) counts[u] = (counts[u] ?: 0) + 1
        }
        return counts.filterValues { it > 1 }.keys
    }

    suspend fun verifyRemoteImage(recipeId: String, url: String): RecipeImageValidationResult =
        withContext(Dispatchers.IO) {
            val (policyOk, policyNote) = validateUrlSyntaxAndPolicy(url)
            if (!policyOk) {
                return@withContext RecipeImageValidationResult(
                    recipeId = recipeId,
                    url = url,
                    status = if (url.isBlank()) RecipeImageStatus.MISSING else RecipeImageStatus.FAILED,
                    reason = policyNote
                )
            }
            runCatching {
                val req = Request.Builder().url(url).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext RecipeImageValidationResult(
                            recipeId = recipeId,
                            url = url,
                            status = RecipeImageStatus.FAILED,
                            reason = "HTTP ${resp.code}"
                        )
                    }
                    val contentType = resp.header("Content-Type").orEmpty().lowercase()
                    if (!contentType.startsWith("image/")) {
                        return@withContext RecipeImageValidationResult(
                            recipeId = recipeId,
                            url = url,
                            status = RecipeImageStatus.FAILED,
                            contentType = contentType,
                            reason = "Invalid content-type: $contentType"
                        )
                    }
                    val bytes = resp.body?.bytes() ?: ByteArray(0)
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    val w = opts.outWidth
                    val h = opts.outHeight
                    val isCorrupt = w <= 0 || h <= 0
                    if (isCorrupt) {
                        RecipeImageValidationResult(
                            recipeId = recipeId,
                            url = url,
                            status = RecipeImageStatus.FAILED,
                            contentType = contentType,
                            reason = "Corrupt or unreadable image bytes"
                        )
                    } else {
                        val meetsPreferred = (w >= PREFERRED_MIN_WIDTH && h >= PREFERRED_MIN_HEIGHT) ||
                            (w >= PREFERRED_MIN_HEIGHT && h >= PREFERRED_MIN_WIDTH)
                        RecipeImageValidationResult(
                            recipeId = recipeId,
                            url = url,
                            status = if (meetsPreferred) RecipeImageStatus.VERIFIED else RecipeImageStatus.PENDING_VERIFICATION,
                            widthPx = w,
                            heightPx = h,
                            contentType = contentType,
                            meetsPreferredResolution = meetsPreferred,
                            reason = if (meetsPreferred) {
                                "Verified ${w}x${h} ($policyNote)"
                            } else {
                                "Resolution ${w}x${h} below preferred ${PREFERRED_MIN_WIDTH}x${PREFERRED_MIN_HEIGHT}"
                            }
                        )
                    }
                }
            }.getOrElse { ex ->
                RecipeImageValidationResult(
                    recipeId = recipeId,
                    url = url,
                    status = RecipeImageStatus.FAILED,
                    reason = ex.message ?: "Network error"
                )
            }
        }
}

object RecipeImageMigrationRunner {
    fun buildReport(
        recipes: List<DiscoveryRecipe>,
        extendedAssetSizeBytes: Long = 0L
    ): RecipeImageMigrationReport {
        val dupUrls = RecipeImageValidator.detectDuplicateUrls(recipes)
        val builtInVerified = recipes.count {
            it.imageUrl.isBlank() && it.imageStatus == RecipeImageStatus.VERIFIED && it.imageSource == "Nawashef Bundled Studio Asset"
        }
        val assignedExternal = recipes.count { it.imageUrl.isNotBlank() }
        val verified = recipes.count { it.imageStatus == RecipeImageStatus.VERIFIED }
        val pending = recipes.count { it.imageStatus == RecipeImageStatus.PENDING_VERIFICATION }
        val failed = recipes.count { it.imageStatus == RecipeImageStatus.FAILED }
        val missing = recipes.count { it.imageUrl.isBlank() && it.imageStatus != RecipeImageStatus.VERIFIED }
        val categoryCounts = recipes.groupingBy { it.category.name }.eachCount()
        val dishTypeCounts = recipes.groupingBy {
            RecipeImageMatcher.classifyDishType(it.category, it.titleAr, it.titleEn, it.ingredientsAr).name
        }.eachCount()

        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return RecipeImageMigrationReport(
            totalRecipesScanned = recipes.size,
            verifiedBuiltInLocalAssets = builtInVerified,
            assignedExternalUrls = assignedExternal,
            verifiedCount = verified,
            pendingVerificationCount = pending,
            failedCount = failed,
            duplicateCount = dupUrls.size,
            missingImageUrlCount = missing,
            storageUsageBytes = extendedAssetSizeBytes,
            categoryBreakdown = categoryCounts,
            dishTypeBreakdown = dishTypeCounts,
            generatedAtIso = fmt.format(Date())
        )
    }
}
